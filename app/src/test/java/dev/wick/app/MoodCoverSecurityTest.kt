package dev.wick.app

import dev.wick.app.data.MoodCoverStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodCoverSecurityTest {

    @Test
    fun coverFileNameValidatorBlocksTraversalAndUnsafeNames() {
        assertTrue(MoodCoverStore.isValidCoverFileName("mood_a1b2c3d4e5f67890.webp"))
        assertTrue(MoodCoverStore.isValidCoverFileName("custom-123_abc.webp"))

        assertFalse(MoodCoverStore.isValidCoverFileName(null))
        assertFalse(MoodCoverStore.isValidCoverFileName(""))
        assertFalse(MoodCoverStore.isValidCoverFileName("../secret.webp"))
        assertFalse(MoodCoverStore.isValidCoverFileName("subdir/mood.webp"))
        assertFalse(MoodCoverStore.isValidCoverFileName("..\\secret.webp"))
        assertFalse(MoodCoverStore.isValidCoverFileName("/etc/passwd"))
        assertFalse(MoodCoverStore.isValidCoverFileName("mood.png"))
        assertFalse(MoodCoverStore.isValidCoverFileName("mood.svg"))
        assertFalse(MoodCoverStore.isValidCoverFileName("mood\u0000.webp"))
        assertFalse(MoodCoverStore.isValidCoverFileName("a".repeat(80) + ".webp"))
    }

    @Test
    fun mimeAllowlistPermitsSafeRastersAndBlocksSvgAndNonImages() {
        assertTrue(MoodCoverStore.isAllowedMimeType("image/jpeg"))
        assertTrue(MoodCoverStore.isAllowedMimeType("image/png"))
        assertTrue(MoodCoverStore.isAllowedMimeType("image/webp"))
        assertTrue(MoodCoverStore.isAllowedMimeType("IMAGE/HEIC"))
        assertTrue(MoodCoverStore.isAllowedMimeType("image/avif"))

        assertFalse(MoodCoverStore.isAllowedMimeType("image/svg+xml"))
        assertFalse(MoodCoverStore.isAllowedMimeType("text/html"))
        assertFalse(MoodCoverStore.isAllowedMimeType("application/pdf"))
        assertFalse(MoodCoverStore.isAllowedMimeType(""))
        assertFalse(MoodCoverStore.isAllowedMimeType(null))
    }

    @Test
    fun pixelBudgetRejectsDecompressionBombsAndZeroDimensions() {
        assertTrue(MoodCoverStore.isWithinPixelBudget(4000, 3000))
        assertTrue(MoodCoverStore.isWithinPixelBudget(8000, 6000))
        assertFalse(MoodCoverStore.isWithinPixelBudget(0, 100))
        assertFalse(MoodCoverStore.isWithinPixelBudget(-10, 100))
        assertFalse(MoodCoverStore.isWithinPixelBudget(15_000, 15_000))
        assertFalse(MoodCoverStore.isWithinPixelBudget(12_001, 100))
        assertFalse(MoodCoverStore.isWithinPixelBudget(9000, 9000)) // 81 MP > 64 MP cap
    }

    @Test
    fun computeSampleSizeDownsamplesLargeImagesByPowerOfTwo() {
        assertEquals(1, MoodCoverStore.computeSampleSize(480, 320))
        assertEquals(2, MoodCoverStore.computeSampleSize(1920, 1080))
        assertEquals(8, MoodCoverStore.computeSampleSize(4000, 3000))
    }
}
