package com.cavelen.jhotpothisab.ui.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.components.LocalBillCurrency
import com.cavelen.jhotpothisab.ui.components.displayLabel
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.jhotpotColors

@Immutable
data class AboutPalette(
    val isDark: Boolean,
    val background: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val headerAccent: Color,
    val headerBackBg: Color,
    val headerBackBorder: Color,
    val headerTitle: Color,
    val headerSubtitle: Color,
    val heroBackgroundTop: Color,
    val heroBackgroundBottom: Color,
    val heroBorder: Color,
    val cardBackground: Color,
    val secondarySurface: Color,
    val primaryEmerald: Color,
    val brightMint: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val bodyText: Color,
    val subtleBorder: Color,
    val divider: Color,
    val pillBackground: Color,
    val versionBadgeBg: Color,
    val versionBadgeBorder: Color
)

fun aboutPalette(useDarkTheme: Boolean): AboutPalette {
    val c = jhotpotColors(useDarkTheme)
    return AboutPalette(
        isDark = c.isDark,
        background = c.appBackground,
        headerStart = c.headerGradientStart,
        headerEnd = c.headerGradientEnd,
        headerAccent = c.primaryAccent,
        headerBackBg = c.secondarySurface,
        headerBackBorder = c.cardBorder,
        headerTitle = c.primaryText,
        headerSubtitle = c.secondaryText,
        heroBackgroundTop = c.cardSurface,
        heroBackgroundBottom = c.secondarySurface,
        heroBorder = c.cardBorder,
        cardBackground = c.cardSurface,
        secondarySurface = c.secondarySurface,
        primaryEmerald = c.primaryAccent,
        brightMint = c.highlightText,
        primaryText = c.primaryText,
        secondaryText = c.secondaryText,
        bodyText = c.primaryText.copy(alpha = 0.88f),
        subtleBorder = c.cardBorder,
        divider = c.dividerColor,
        pillBackground = c.selectedSurface,
        versionBadgeBg = c.secondarySurface,
        versionBadgeBorder = c.cardBorder
    )
}

@Composable
fun AboutHeader(
    title: String,
    subtitle: String,
    palette: AboutPalette,
    compact: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = JhotpotShapes.HeaderBottom
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.subtleBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.headerStart, palette.headerEnd)
                    )
                )
        ) {
            // Curved lower-right decorative highlight matching reference
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val swoosh = Path().apply {
                    moveTo(w * 0.44f, h)
                    cubicTo(
                        w * 0.64f, h * 0.94f,
                        w * 0.78f, h * 0.25f,
                        w * 1.02f, 0f
                    )
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = swoosh,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.headerAccent.copy(alpha = if (palette.isDark) 0.10f else 0.16f),
                            palette.headerAccent.copy(alpha = if (palette.isDark) 0.28f else 0.30f)
                        ),
                        start = Offset(w * 0.48f, h),
                        end = Offset(w, 0f)
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(
                        horizontal = if (compact) 14.dp else 16.dp,
                        vertical = if (compact) 12.dp else 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = JhotpotShapes.Button,
                    color = palette.headerBackBg,
                    border = BorderStroke(JhotpotDimens.BorderWidth, palette.headerBackBorder),
                    modifier = Modifier
                        .size(if (compact) 42.dp else 44.dp)
                        .testTag("about_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = palette.headerTitle,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.headerTitle,
                        fontSize = if (compact) 20.sp else 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = palette.headerSubtitle,
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppHeroCard(
    appName: String,
    secondaryAppName: String,
    tagline: String,
    description: String,
    palette: AboutPalette,
    compact: Boolean,
    narrowWidth: Boolean,
    modifier: Modifier = Modifier
) {
    val cardShape = JhotpotShapes.LargeCard
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.heroBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.heroBackgroundTop, palette.heroBackgroundBottom)
                    )
                )
        ) {
            // Subtle curved wave shapes in the lower hero area behind text
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.56f)
                    cubicTo(
                        w * 0.25f, h * 0.42f,
                        w * 0.48f, h * 0.72f,
                        w * 0.76f, h * 0.54f
                    )
                    cubicTo(
                        w * 0.88f, h * 0.46f,
                        w * 0.95f, h * 0.48f,
                        w, h * 0.52f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wave1,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.primaryEmerald.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                            palette.primaryEmerald.copy(alpha = if (palette.isDark) 0.03f else 0.02f)
                        ),
                        startY = h * 0.44f,
                        endY = h
                    )
                )

                val wave2 = Path().apply {
                    moveTo(0f, h * 0.68f)
                    cubicTo(
                        w * 0.30f, h * 0.80f,
                        w * 0.68f, h * 0.54f,
                        w, h * 0.66f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = wave2,
                    color = palette.primaryEmerald.copy(alpha = if (palette.isDark) 0.08f else 0.06f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 12.dp else 14.dp,
                        vertical = if (compact) 16.dp else 18.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppIdentityIcon(
                    size = if (compact) 80.dp else 94.dp,
                    palette = palette
                )

                Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))

                Text(
                    text = appName,
                    color = palette.primaryText,
                    fontSize = if (compact) 25.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("about_app_name")
                )

                if (secondaryAppName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = secondaryAppName,
                        color = palette.secondaryText,
                        fontSize = if (compact) 15.sp else 17.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))

                AppTaglinePill(
                    tagline = tagline,
                    palette = palette,
                    showSideLines = !narrowWidth
                )

                Spacer(modifier = Modifier.height(if (compact) 14.dp else 18.dp))

                Text(
                    text = description,
                    color = palette.bodyText,
                    fontSize = if (compact) 13.5.sp else 14.5.sp,
                    lineHeight = if (compact) 20.sp else 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 2.dp else 6.dp)
                )
            }
        }
    }
}

@Composable
fun AppIdentityIcon(
    size: Dp,
    palette: AboutPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryEmerald.copy(alpha = if (palette.isDark) 0.25f else 0.16f),
                        Color.Transparent
                    ),
                    radius = this.size.minDimension * 0.52f
                )
            )
        }

        Image(
            painter = painterResource(id = R.drawable.jhotpot_hisab_logo),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .testTag("about_official_logo")
        )
    }
}

@Composable
fun AppTaglinePill(
    tagline: String,
    palette: AboutPalette,
    showSideLines: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (showSideLines) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, palette.primaryEmerald.copy(alpha = 0.7f))
                        )
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = palette.pillBackground,
            border = BorderStroke(1.dp, palette.primaryEmerald.copy(alpha = 0.85f))
        ) {
            Text(
                text = tagline,
                color = palette.brightMint,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            )
        }

        if (showSideLines) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(palette.primaryEmerald.copy(alpha = 0.7f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

@Composable
fun AppInformationCard(
    versionName: String,
    palette: AboutPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 14.dp else 16.dp, vertical = 4.dp)
        ) {
            AppInformationRow(
                icon = Icons.Outlined.Layers,
                title = stringResource(R.string.version_label),
                subtitle = stringResource(R.string.version_subtitle_en),
                palette = palette,
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.versionBadgeBg,
                        border = BorderStroke(1.dp, palette.versionBadgeBorder),
                        modifier = Modifier.testTag("about_version_badge")
                    ) {
                        Text(
                            text = versionName,
                            color = palette.primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
            )

            HorizontalDivider(color = palette.divider, thickness = 1.dp)

            AppInformationRow(
                icon = Icons.Outlined.MonetizationOn,
                title = stringResource(R.string.currency_label),
                subtitle = stringResource(R.string.about_currency_subtitle_en),
                palette = palette,
                trailingContent = {
                    Text(
                        text = LocalBillCurrency.current.displayLabel(),
                        color = palette.primaryText,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )

            HorizontalDivider(color = palette.divider, thickness = 1.dp)

            AppInformationRow(
                icon = Icons.Outlined.VerifiedUser,
                title = stringResource(R.string.offline_mode_label),
                subtitle = stringResource(R.string.offline_mode_subtitle_en),
                palette = palette,
                trailingContent = {
                    Text(
                        text = stringResource(R.string.offline_mode_value),
                        color = palette.primaryText,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
fun AppInformationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: AboutPalette,
    trailingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(JhotpotShapes.Input)
                .background(palette.secondarySurface)
                .border(JhotpotDimens.BorderWidth, palette.subtleBorder, JhotpotShapes.Input),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.brightMint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(0.9f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier.weight(1.1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            trailingContent()
        }
    }
}

data class AboutFeatureSpec(
    val icon: ImageVector,
    val label: String
)

@Composable
fun CoreFeaturesCard(
    palette: AboutPalette,
    compact: Boolean,
    useTwoByTwoGrid: Boolean,
    modifier: Modifier = Modifier
) {
    val features = listOf(
        AboutFeatureSpec(Icons.Outlined.Calculate, stringResource(R.string.feature_fast_calc)),
        AboutFeatureSpec(Icons.Outlined.Description, stringResource(R.string.feature_bill_creation)),
        AboutFeatureSpec(Icons.Outlined.BarChart, stringResource(R.string.feature_sales_reports)),
        AboutFeatureSpec(Icons.Outlined.WifiOff, stringResource(R.string.feature_offline_usage))
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 14.dp else 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = palette.brightMint,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = stringResource(R.string.about_features_title),
                    color = palette.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (useTwoByTwoGrid) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeatureItem(
                            spec = features[0],
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = palette.divider,
                            modifier = Modifier.height(54.dp)
                        )
                        FeatureItem(
                            spec = features[1],
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FeatureItem(
                            spec = features[2],
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = palette.divider,
                            modifier = Modifier.height(54.dp)
                        )
                        FeatureItem(
                            spec = features[3],
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    features.forEachIndexed { index, spec ->
                        FeatureItem(
                            spec = spec,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        if (index < features.lastIndex) {
                            VerticalDivider(
                                color = palette.divider,
                                modifier = Modifier.height(56.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureItem(
    spec: AboutFeatureSpec,
    palette: AboutPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(JhotpotShapes.Input)
                .background(palette.secondarySurface)
                .border(JhotpotDimens.BorderWidth, palette.subtleBorder, JhotpotShapes.Input),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = palette.brightMint,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = spec.label,
            color = palette.bodyText,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

const val CAVELEN_MORE_APPS_URL = "https://www.software.cavelen.com"

@Composable
fun ExploreMoreAppsCard(
    palette: AboutPalette,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = JhotpotShapes.StandardCard
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("about_more_apps_card"),
        shape = shape,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.subtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 14.dp else 16.dp,
                    vertical = if (compact) 12.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.secondarySurface)
                    .border(JhotpotDimens.BorderWidth, palette.subtleBorder, JhotpotShapes.Input),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = palette.brightMint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.more_apps_title),
                    color = palette.primaryText,
                    fontSize = if (compact) 14.5.sp else 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.more_apps_subtitle),
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = stringResource(R.string.more_apps_title),
                tint = palette.brightMint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DeveloperBrandingFooter(
    palette: AboutPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("about_developed_by")
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.secondarySurface)
                    .border(JhotpotDimens.BorderWidth, palette.subtleBorder, JhotpotShapes.Input),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = palette.brightMint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column {
                Text(
                    text = stringResource(R.string.developed_by_prefix),
                    color = palette.secondaryText,
                    fontSize = 12.sp
                )
                Text(
                    text = stringResource(R.string.developer_company),
                    color = palette.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(18.dp)
        ) {
            val w = size.width
            val h = size.height
            val arcPath = Path().apply {
                moveTo(0f, h * 0.85f)
                quadraticBezierTo(w * 0.5f, h * 0.08f, w, h * 0.85f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryEmerald.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = w * 0.24f
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.24f
            )
            drawPath(
                path = arcPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.primaryEmerald.copy(alpha = 0.78f),
                        palette.brightMint.copy(alpha = 0.85f),
                        palette.primaryEmerald.copy(alpha = 0.78f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
