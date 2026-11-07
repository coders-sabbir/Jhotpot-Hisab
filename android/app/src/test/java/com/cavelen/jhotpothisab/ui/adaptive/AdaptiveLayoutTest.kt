package com.cavelen.jhotpothisab.ui.adaptive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun `320dp phone triggers compact narrow bucket and wraps input row cleanly`() {
        val spec = computeAdaptiveUiSpec(maxWidth = 320.dp, maxHeight = 568.dp, fontScale = 1.0f)
        assertEquals(WidthBucket.COMPACT_NARROW, spec.widthBucket)
        assertEquals(HeightBucket.COMPACT, spec.heightBucket)
        assertFalse(spec.useTwoPane)
        assertTrue(spec.wrapInputRow)
        assertTrue(spec.compactHeader)
        assertTrue(spec.hideNonEssentialHints)
        assertTrue(spec.keypadKeyMinHeight >= 44.dp)
    }

    @Test
    fun `360dp and 393dp phones keep single horizontal input row`() {
        val phone360 = computeAdaptiveUiSpec(maxWidth = 360.dp, maxHeight = 760.dp, fontScale = 1.0f)
        assertEquals(WidthBucket.COMPACT_STANDARD, phone360.widthBucket)
        assertFalse(phone360.useTwoPane)
        assertFalse(phone360.wrapInputRow)

        val phone393 = computeAdaptiveUiSpec(maxWidth = 393.dp, maxHeight = 851.dp, fontScale = 1.0f)
        assertEquals(WidthBucket.COMPACT_STANDARD, phone393.widthBucket)
        assertFalse(phone393.wrapInputRow)
    }

    @Test
    fun `393dp phone with large accessibility font scale wraps input row to avoid clipping`() {
        val largeFont = computeAdaptiveUiSpec(maxWidth = 393.dp, maxHeight = 851.dp, fontScale = 1.4f)
        assertTrue(largeFont.wrapInputRow)
        assertTrue(largeFont.keypadKeyMinHeight >= 44.dp)
    }

    @Test
    fun `tablet and foldable 600dp+ enable two-pane layout`() {
        val tablet = computeAdaptiveUiSpec(maxWidth = 800.dp, maxHeight = 1280.dp, fontScale = 1.0f)
        assertEquals(WidthBucket.EXPANDED, tablet.widthBucket)
        assertTrue(tablet.useTwoPane)
        assertFalse(tablet.wrapInputRow)

        val foldable = computeAdaptiveUiSpec(
            maxWidth = 674.dp,
            maxHeight = 841.dp,
            fontScale = 1.0f,
            foldablePosture = FoldablePosture(
                hasVerticalHinge = true,
                hingeBoundsLeftDp = 330.dp,
                hingeBoundsRightDp = 344.dp,
                hingeGapDp = 16.dp
            )
        )
        assertTrue(foldable.useTwoPane)
        assertTrue(foldable.foldablePosture.hasVerticalHinge)
    }

    @Test
    fun `short landscape screen enables ultra-compact height mode without two-pane overflow`() {
        val landscape = computeAdaptiveUiSpec(maxWidth = 640.dp, maxHeight = 360.dp, fontScale = 1.0f)
        assertEquals(HeightBucket.ULTRA_COMPACT, landscape.heightBucket)
        assertTrue(landscape.useTwoPane)
        assertTrue(landscape.compactHeader)
        assertTrue(landscape.hideNonEssentialHints)
        assertTrue(landscape.keypadKeyMinHeight >= 42.dp)
    }
}
