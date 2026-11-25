package com.cavelen.jhotpothisab.ui.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map

enum class WidthBucket {
    COMPACT_NARROW,   // 320–359dp
    COMPACT_STANDARD, // 360–599dp
    EXPANDED          // 600dp+ (tablets, unfolded foldables, wide landscape)
}

enum class HeightBucket {
    ULTRA_COMPACT,    // < 480dp (landscape phone / split-screen)
    COMPACT,          // 480–639dp (small portrait phones)
    STANDARD          // 640dp+
}

data class FoldablePosture(
    val hasVerticalHinge: Boolean = false,
    val hingeBoundsLeftDp: Dp = 0.dp,
    val hingeBoundsRightDp: Dp = 0.dp,
    val hingeGapDp: Dp = 0.dp
)

data class AdaptiveUiSpec(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val fontScale: Float,
    val widthBucket: WidthBucket,
    val heightBucket: HeightBucket,
    val useTwoPane: Boolean,
    val wrapInputRow: Boolean,
    val compactHeader: Boolean,
    val hideNonEssentialHints: Boolean,
    val useScrollableSinglePaneBody: Boolean,
    val outerHorizontalPadding: Dp,
    val outerVerticalPadding: Dp,
    val sectionSpacing: Dp,
    val keypadKeyMinHeight: Dp,
    val keypadSpacing: Dp,
    val inputFieldMinHeight: Dp,
    val totalBillFontSize: TextUnit,
    val previewPriceFontSize: TextUnit,
    val foldablePosture: FoldablePosture = FoldablePosture()
)

fun computeAdaptiveUiSpec(
    maxWidth: Dp,
    maxHeight: Dp,
    fontScale: Float,
    foldablePosture: FoldablePosture = FoldablePosture()
): AdaptiveUiSpec {
    val widthBucket = when {
        maxWidth < 360.dp -> WidthBucket.COMPACT_NARROW
        maxWidth < 600.dp -> WidthBucket.COMPACT_STANDARD
        else -> WidthBucket.EXPANDED
    }

    val heightBucket = when {
        maxHeight < 480.dp -> HeightBucket.ULTRA_COMPACT
        maxHeight < 640.dp -> HeightBucket.COMPACT
        else -> HeightBucket.STANDARD
    }

    val isNarrow = widthBucket == WidthBucket.COMPACT_NARROW
    val isLargeFont = fontScale >= 1.25f
    val useTwoPane = widthBucket == WidthBucket.EXPANDED || foldablePosture.hasVerticalHinge

    // Wrap UNIT -> QUANTITY -> RATE when < 360dp or large accessibility font scaling in single-pane,
    // or when a two-pane right column is narrower than 350dp.
    val effectiveControlsWidth = if (useTwoPane) maxWidth * 0.45f else maxWidth
    val wrapInputRow = (effectiveControlsWidth < 355.dp && !useTwoPane) ||
        (isNarrow) ||
        (isLargeFont && effectiveControlsWidth < 430.dp)

    val compactHeader = isNarrow || heightBucket != HeightBucket.STANDARD
    val hideNonEssentialHints = heightBucket != HeightBucket.STANDARD || isNarrow
    val useScrollableSinglePaneBody = !useTwoPane && (
        heightBucket == HeightBucket.ULTRA_COMPACT ||
            (heightBucket == HeightBucket.COMPACT && (isLargeFont || isNarrow))
        )

    return AdaptiveUiSpec(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        fontScale = fontScale,
        widthBucket = widthBucket,
        heightBucket = heightBucket,
        useTwoPane = useTwoPane,
        wrapInputRow = wrapInputRow,
        compactHeader = compactHeader,
        hideNonEssentialHints = hideNonEssentialHints,
        useScrollableSinglePaneBody = useScrollableSinglePaneBody,
        outerHorizontalPadding = when {
            isNarrow -> 8.dp
            widthBucket == WidthBucket.COMPACT_STANDARD -> 12.dp
            else -> 20.dp
        },
        outerVerticalPadding = when {
            heightBucket == HeightBucket.ULTRA_COMPACT -> 4.dp
            heightBucket == HeightBucket.COMPACT -> 6.dp
            else -> 10.dp
        },
        sectionSpacing = when {
            heightBucket == HeightBucket.ULTRA_COMPACT -> 4.dp
            isNarrow || heightBucket == HeightBucket.COMPACT -> 6.dp
            else -> 10.dp
        },
        keypadKeyMinHeight = when {
            heightBucket == HeightBucket.ULTRA_COMPACT -> 42.dp
            heightBucket == HeightBucket.COMPACT -> 44.dp
            else -> 48.dp
        },
        keypadSpacing = when {
            heightBucket == HeightBucket.ULTRA_COMPACT -> 4.dp
            isNarrow || heightBucket == HeightBucket.COMPACT -> 6.dp
            else -> 8.dp
        },
        inputFieldMinHeight = if (isNarrow && heightBucket == HeightBucket.COMPACT) 42.dp else 46.dp,
        totalBillFontSize = when {
            isNarrow || heightBucket == HeightBucket.ULTRA_COMPACT -> 24.sp
            heightBucket == HeightBucket.COMPACT -> 28.sp
            else -> 32.sp
        },
        previewPriceFontSize = when {
            isNarrow || heightBucket == HeightBucket.ULTRA_COMPACT -> 18.sp
            else -> 22.sp
        },
        foldablePosture = foldablePosture
    )
}

@Composable
fun rememberFoldablePosture(): State<FoldablePosture> {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = remember(context) { context.findActivity() }

    val postures = remember(activity, density) {
        if (activity == null) return@remember flowOf(FoldablePosture())
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .map { info ->
                val hinge = info.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull { feature ->
                        feature.orientation == FoldingFeature.Orientation.VERTICAL &&
                            (feature.isSeparating || feature.state == FoldingFeature.State.HALF_OPENED)
                    }
                if (hinge == null) {
                    FoldablePosture()
                } else {
                    with(density) {
                        FoldablePosture(
                            hasVerticalHinge = true,
                            hingeBoundsLeftDp = hinge.bounds.left.toDp(),
                            hingeBoundsRightDp = hinge.bounds.right.toDp(),
                            hingeGapDp = (hinge.bounds.width().toDp()).coerceAtLeast(16.dp)
                        )
                    }
                }
            }
    }
    return postures.collectAsStateWithLifecycle(initialValue = FoldablePosture())
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
