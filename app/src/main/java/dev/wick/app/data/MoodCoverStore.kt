package dev.wick.app.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Security-hardened local store for user-selected CustomMood cover images.
 *
 * Defenses enforced on every import and lookup:
 * 1. Content-URI only (rejects file://, http://, data:).
 * 2. Strict raster MIME allowlist (rejects SVG, PDF, HTML, executables).
 * 3. Bounded byte read (<= 20 MB) to prevent ContentProvider stream exhaustion.
 * 4. Bounds-first decode (inJustDecodeBounds) with max dimension/megapixel caps (pixel-bomb defense).
 * 5. Downsampled decode + center-crop to 480x320 + fresh WebP re-encode (strips all EXIF/GPS/metadata).
 * 6. Strict filename regex + canonical path confinement inside app-private filesDir/moods/.
 */
object MoodCoverStore {

    const val TARGET_WIDTH = 480
    const val TARGET_HEIGHT = 320
    const val MAX_INPUT_BYTES = 20 * 1024 * 1024 // 20 MB
    const val MAX_SOURCE_DIMENSION = 12_000
    const val MAX_SOURCE_PIXELS = 64_000_000L // 64 MP

    private const val MOODS_DIR = "moods"
    private val SAFE_FILENAME = Regex("^[a-zA-Z0-9_-]{1,64}\\.webp$")

    private val ALLOWED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/heic",
        "image/heif",
        "image/avif",
    )

    sealed class ImportResult {
        data class Success(val fileName: String) : ImportResult()
        data class Failure(val reason: String) : ImportResult()
    }

    /** Pure validator: only flat alphanumeric/dash/underscore `.webp` filenames are ever accepted. */
    fun isValidCoverFileName(fileName: String?): Boolean {
        if (fileName.isNullOrBlank()) return false
        if (fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) return false
        return SAFE_FILENAME.matches(fileName)
    }

    /** Pure validator: only raster image MIME types are permitted (explicitly excludes SVG). */
    fun isAllowedMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        return mimeType.trim().lowercase() in ALLOWED_MIME_TYPES
    }

    /** Pure validator: rejects invalid, zero, or decompression-bomb pixel dimensions. */
    fun isWithinPixelBudget(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        if (width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION) return false
        return width.toLong() * height.toLong() <= MAX_SOURCE_PIXELS
    }

    /** Computes a safe power-of-2 BitmapFactory inSampleSize for downsampling before pixel allocation. */
    fun computeSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int = TARGET_WIDTH,
        reqHeight: Int = TARGET_HEIGHT,
    ): Int {
        var sample = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfH = srcHeight / 2
            val halfW = srcWidth / 2
            while (halfH / sample >= reqHeight && halfW / sample >= reqWidth) {
                sample *= 2
            }
        }
        return sample.coerceAtLeast(1)
    }

    /** Returns the verified canonical file inside app-private `filesDir/moods/`, or null if unsafe/missing. */
    fun resolveSafeFile(context: Context, fileName: String?): File? {
        if (!isValidCoverFileName(fileName)) return null
        val dir = File(context.filesDir, MOODS_DIR)
        val dirCanonical = runCatching { dir.canonicalPath }.getOrNull() ?: return null
        val candidate = File(dir, fileName!!)
        val candidateCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!candidateCanonical.startsWith(dirCanonical + File.separator)) return null
        return candidate
    }

    fun decodeSavedCover(context: Context, fileName: String?): Bitmap? {
        val file = resolveSafeFile(context, fileName) ?: return null
        if (!file.exists() || !file.isFile || file.length() > 2 * 1024 * 1024) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (!isWithinPixelBudget(bounds.outWidth, bounds.outHeight)) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun deleteCover(context: Context, fileName: String?) {
        val file = resolveSafeFile(context, fileName) ?: return
        runCatching { if (file.exists()) file.delete() }
    }

    fun pruneOrphans(context: Context, activeFileNames: Set<String>) {
        val dir = File(context.filesDir, MOODS_DIR)
        if (!dir.exists() || !dir.isDirectory) return
        dir.listFiles()?.forEach { child ->
            if (child.isFile && child.name !in activeFileNames) {
                runCatching { child.delete() }
            }
        }
    }

    /**
     * Imports a user-picked image URI into a sanitized, EXIF-stripped 480x320 WebP inside app storage.
     * Call from Dispatchers.IO.
     */
    fun importCover(context: Context, uri: Uri): ImportResult {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) {
            return ImportResult.Failure("Only gallery content URIs are allowed")
        }
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (mime != null && !isAllowedMimeType(mime)) {
            return ImportResult.Failure("Unsupported image format")
        }

        val rawBytes = readBoundedBytes(context.contentResolver, uri)
            ?: return ImportResult.Failure("Image is too large (max 20 MB) or unreadable")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (!isWithinPixelBudget(bounds.outWidth, bounds.outHeight)) {
            return ImportResult.Failure("Image dimensions are invalid or too large")
        }
        // Double-check decoded raster MIME if ContentResolver didn't report one
        if (mime == null && !isAllowedMimeType(bounds.outMimeType)) {
            return ImportResult.Failure("Unsupported image format")
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return ImportResult.Failure("Could not decode image")

        val cropped = try {
            centerCropAndScale(decoded, TARGET_WIDTH, TARGET_HEIGHT)
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }

        val dir = File(context.filesDir, MOODS_DIR).apply { mkdirs() }
        val safeName = "mood_${UUID.randomUUID().toString().replace("-", "").take(16)}.webp"
        val target = resolveSafeFile(context, safeName)
            ?: run {
                cropped.recycle()
                return ImportResult.Failure("Failed to allocate secure storage path")
            }
        val tmp = File(dir, "$safeName.tmp")

        return try {
            FileOutputStream(tmp).use { fos ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                val ok = cropped.compress(format, 82, fos)
                fos.flush()
                if (!ok) {
                    tmp.delete()
                    return ImportResult.Failure("Failed to compress image")
                }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            ImportResult.Success(safeName)
        } catch (_: Exception) {
            runCatching { tmp.delete() }
            ImportResult.Failure("Could not save image")
        } finally {
            if (!cropped.isRecycled) cropped.recycle()
        }
    }

    private fun readBoundedBytes(resolver: ContentResolver, uri: Uri): ByteArray? {
        return runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(16 * 1024)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val n = input.read(buffer)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_INPUT_BYTES) return null
                    out.write(buffer, 0, n)
                }
                if (total == 0) null else out.toByteArray()
            }
        }.getOrNull()
    }

    private fun centerCropAndScale(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()
        val cropRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).roundToInt().coerceAtMost(src.width)
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).roundToInt().coerceAtMost(src.height)
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        val scale = min(targetW.toFloat() / cropRect.width(), targetH.toFloat() / cropRect.height())
        val matrix = Matrix().apply {
            postTranslate(-cropRect.left.toFloat(), -cropRect.top.toFloat())
            postScale(scale, scale)
        }
        canvas.drawBitmap(src, matrix, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        return out
    }
}
