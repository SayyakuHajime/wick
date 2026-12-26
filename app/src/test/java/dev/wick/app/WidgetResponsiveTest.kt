package dev.wick.app

import dev.wick.app.domain.WidgetSize
import dev.wick.app.widget.WickWidgetRenderer
import dev.wick.app.widget.WickWidgetRenderer.ResponsiveBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResponsiveTest {

    @Test
    fun allResizedDimensionsMapToProgressiveResponsiveBuckets() {
        // 1-row widgets (short)
        assertEquals(ResponsiveBucket.MINI_2X1, WickWidgetRenderer.resolveResponsiveBucket(156, 106))
        assertEquals(ResponsiveBucket.STRIP_4X1, WickWidgetRenderer.resolveResponsiveBucket(334, 106))

        // 2-row widgets (medium)
        assertEquals(ResponsiveBucket.COMPACT_2X2, WickWidgetRenderer.resolveResponsiveBucket(156, 233))
        assertEquals(ResponsiveBucket.COMMAND_4X2, WickWidgetRenderer.resolveResponsiveBucket(334, 233))

        // 3-row & 4-row+ widgets (tall)
        assertEquals(ResponsiveBucket.TALL_2X3, WickWidgetRenderer.resolveResponsiveBucket(156, 360))
        assertEquals(ResponsiveBucket.DECK_4X4, WickWidgetRenderer.resolveResponsiveBucket(334, 360))
        assertEquals(ResponsiveBucket.DECK_4X4, WickWidgetRenderer.resolveResponsiveBucket(334, 488))

        // Bigger widgets progressively unlock more controls
        assertTrue(ResponsiveBucket.MINI_2X1.actionCount < ResponsiveBucket.STRIP_4X1.actionCount)
        assertTrue(ResponsiveBucket.STRIP_4X1.actionCount < ResponsiveBucket.COMPACT_2X2.actionCount)
        assertTrue(ResponsiveBucket.COMPACT_2X2.actionCount < ResponsiveBucket.COMMAND_4X2.actionCount)
        assertTrue(ResponsiveBucket.COMMAND_4X2.actionCount < ResponsiveBucket.DECK_4X4.actionCount)

        // Fallback when dimensions are unknown
        assertEquals(
            ResponsiveBucket.COMPACT_2X2,
            WickWidgetRenderer.resolveResponsiveBucket(0, 0, WidgetSize.COMPACT_2X2),
        )
    }

    @Test
    fun exactBucketResolverMatchesAllEightOneUiAndPixelSizes() {
        assertEquals(ResponsiveBucket.MINI_2X1, WickWidgetRenderer.resolveExactBucket(156f, 75f))
        assertEquals(ResponsiveBucket.STRIP_4X1, WickWidgetRenderer.resolveExactBucket(340f, 75f))
        assertEquals(ResponsiveBucket.COMPACT_2X2, WickWidgetRenderer.resolveExactBucket(160f, 175f))
        assertEquals(ResponsiveBucket.COMMAND_4X2, WickWidgetRenderer.resolveExactBucket(340f, 160f))
        assertEquals(ResponsiveBucket.COMMAND_4X2_TALL, WickWidgetRenderer.resolveExactBucket(340f, 210f))
        assertEquals(ResponsiveBucket.TALL_2X3, WickWidgetRenderer.resolveExactBucket(160f, 300f))
        assertEquals(ResponsiveBucket.DECK_4X3, WickWidgetRenderer.resolveExactBucket(340f, 320f))
        assertEquals(ResponsiveBucket.DECK_4X4, WickWidgetRenderer.resolveExactBucket(340f, 440f))
        assertEquals(
            ResponsiveBucket.STRIP_4X1,
            WickWidgetRenderer.resolveExactBucket(0f, 0f, WidgetSize.STRIP_4X1),
        )
    }
}
