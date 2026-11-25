package com.cavelen.jhotpothisab.ui.settings

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.ui.components.displayLabel
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import com.cavelen.jhotpothisab.ui.theme.jhotpotColors

@Immutable
data class SettingsPalette(
    val background: Color,
    val cardBackground: Color,
    val secondarySurface: Color,
    val primaryEmerald: Color,
    val accentMint: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val selectedSurface: Color,
    val iconBadgeBackground: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val headerBackButtonBg: Color,
    val headerBackIconTint: Color,
    val headerTitle: Color,
    val headerSubtitle: Color
)

fun settingsPalette(useDarkTheme: Boolean): SettingsPalette {
    val c = jhotpotColors(useDarkTheme)
    return SettingsPalette(
        background = c.appBackground,
        cardBackground = c.cardSurface,
        secondarySurface = c.secondarySurface,
        primaryEmerald = c.primaryAccent,
        accentMint = c.highlightText,
        primaryText = c.primaryText,
        secondaryText = c.secondaryText,
        border = c.cardBorder,
        selectedSurface = c.selectedSurface,
        iconBadgeBackground = c.iconBadgeBg,
        headerStart = c.headerGradientStart,
        headerEnd = c.headerGradientEnd,
        headerBackButtonBg = c.secondarySurface,
        headerBackIconTint = c.primaryText,
        headerTitle = c.primaryText,
        headerSubtitle = c.secondaryText
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun SettingsHeader(
    title: String,
    subtitle: String,
    palette: SettingsPalette,
    compact: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = JhotpotShapes.HeaderBottom
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.headerStart, palette.headerEnd)
                    )
                )
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(
                    horizontal = if (compact) JhotpotDimens.SpaceMd else JhotpotDimens.SpaceLg,
                    vertical = if (compact) 10.dp else 14.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceMd)
            ) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier
                        .size(JhotpotDimens.MinTouchTarget)
                        .testTag("settings_back_button"),
                    shape = JhotpotShapes.Button,
                    color = palette.headerBackButtonBg,
                    border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = palette.headerBackIconTint,
                            modifier = Modifier.size(JhotpotDimens.IconMedium)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.headerTitle,
                        fontSize = if (compact) 20.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("settings_header_title")
                    )
                    if (subtitle.isNotBlank() && subtitle != title) {
                        Text(
                            text = subtitle,
                            color = palette.headerSubtitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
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
fun SettingsSectionCard(
    palette: SettingsPalette,
    compact: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) JhotpotDimens.SpaceMd else JhotpotDimens.SpaceLg),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else JhotpotDimens.SpaceMd),
            content = content
        )
    }
}

@Composable
fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    palette: SettingsPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 38.dp else 42.dp)
                .clip(JhotpotShapes.Input)
                .background(palette.iconBadgeBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentMint,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = if (compact) 15.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank() && subtitle != title) {
                Text(
                    text = subtitle,
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LanguageOption(
    title: String,
    subtitle: String?,
    selected: Boolean,
    palette: SettingsPalette,
    reducedMotion: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryEmerald else palette.border,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "lang_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.selectedSurface else palette.secondarySurface,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "lang_bg"
    )

    Surface(
        modifier = modifier
            .heightIn(min = if (compact) 54.dp else 58.dp)
            .semantics { this.selected = selected }
            .clip(JhotpotShapes.Button)
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = JhotpotShapes.Button,
        color = containerColor,
        border = BorderStroke(
            if (selected) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
            borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.accentMint,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .border(1.5.dp, palette.secondaryText.copy(alpha = 0.65f), CircleShape)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.primaryText,
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.secondaryText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeOption(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    selected: Boolean,
    palette: SettingsPalette,
    reducedMotion: Boolean,
    horizontalCompactRow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryEmerald else palette.border,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "theme_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.selectedSurface else palette.secondarySurface,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "theme_bg"
    )

    Surface(
        modifier = modifier
            .heightIn(min = if (horizontalCompactRow) 56.dp else 94.dp)
            .semantics { this.selected = selected }
            .clip(JhotpotShapes.Button)
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = JhotpotShapes.Button,
        color = containerColor,
        border = BorderStroke(
            if (selected) JhotpotDimens.FocusBorderWidth else JhotpotDimens.BorderWidth,
            borderColor
        )
    ) {
        if (horizontalCompactRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) palette.accentMint else palette.secondaryText,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank() && subtitle != title) {
                        Text(
                            text = subtitle,
                            color = palette.secondaryText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.accentMint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 12.dp)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.accentMint,
                        modifier = Modifier
                            .size(17.dp)
                            .align(Alignment.TopEnd)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) palette.accentMint else palette.secondaryText,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = title,
                        color = palette.primaryText,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank() && subtitle != title) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            color = palette.secondaryText,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CurrencySelectionCard(
    title: String,
    subtitle: String,
    currency: BillCurrency,
    onSelectCurrency: (BillCurrency) -> Unit,
    palette: SettingsPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val labels = BillCurrency.entries.associateWith { it.displayLabel() }

    SettingsSectionCard(
        palette = palette,
        compact = compact,
        modifier = modifier.testTag("currency_info_card")
    ) {
        SettingsSectionHeader(
            icon = Icons.Rounded.Payments,
            title = title,
            subtitle = subtitle,
            palette = palette,
            compact = compact
        )
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().testTag("currency_value_text"),
                shape = JhotpotShapes.Input,
                color = palette.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labels.getValue(currency),
                        color = palette.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = palette.secondaryText)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                labels.forEach { (option, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            expanded = false
                            onSelectCurrency(option)
                        },
                        modifier = Modifier
                            .testTag("currency_option_${option.name}")
                            .semantics { selected = option == currency }
                    )
                }
            }
        }
    }
}

@Composable
fun AboutAppCard(
    title: String,
    secondaryTitle: String,
    developerText: String,
    palette: SettingsPalette,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(JhotpotShapes.StandardCard)
            .clickable(onClick = onClick)
            .testTag("settings_about_card"),
        shape = JhotpotShapes.StandardCard,
        color = palette.cardBackground,
        border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) JhotpotDimens.SpaceMd else JhotpotDimens.SpaceLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JhotpotDimens.SpaceMd)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 38.dp else 42.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.iconBadgeBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.accentMint,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    color = palette.primaryText,
                    fontSize = if (compact) 15.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (secondaryTitle.isNotBlank() && secondaryTitle != title) {
                    Text(
                        text = secondaryTitle,
                        color = palette.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = developerText,
                    color = palette.accentMint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.about_title),
                tint = palette.secondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun OfflineInfoFooter(
    text: String,
    palette: SettingsPalette,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compact) 4.dp else 8.dp, bottom = 12.dp)
            .testTag("offline_info_footer"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Storefront,
            contentDescription = null,
            tint = palette.primaryEmerald.copy(alpha = 0.72f),
            modifier = Modifier.size(if (compact) 24.dp else 28.dp)
        )
        Text(
            text = text,
            color = palette.secondaryText,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
    }
}

@Composable
fun AppUpdateNotificationsCard(
    checked: Boolean,
    isSyncing: Boolean,
    showPermissionRequired: Boolean,
    showRetryError: Boolean,
    desiredEnabled: Boolean,
    palette: SettingsPalette,
    compact: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onCancelOptIn: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(
        palette = palette,
        compact = compact,
        modifier = modifier.testTag("update_notifications_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = JhotpotDimens.MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT: Bell icon inside emerald-green rounded-square container
            Box(
                modifier = Modifier
                    .size(if (compact) 38.dp else 42.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.iconBadgeBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = palette.accentMint,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
            }

            // CENTER: Title & short wrapping description
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.notifications_toggle_title),
                    color = palette.primaryText,
                    fontSize = if (compact) 15.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.notifications_toggle_desc),
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            // RIGHT: Material 3 Switch (plus subtle syncing indicator when active)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.accentMint
                    )
                }

                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("update_notifications_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = JhotpotTheme.colors.onPrimaryButton,
                        checkedTrackColor = palette.primaryEmerald,
                        checkedBorderColor = palette.primaryEmerald,
                        uncheckedThumbColor = palette.secondaryText,
                        uncheckedTrackColor = palette.secondarySurface,
                        uncheckedBorderColor = palette.border
                    )
                )
            }
        }

        if (showPermissionRequired) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = JhotpotShapes.Input,
                color = palette.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = palette.accentMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.notifications_permission_required),
                            color = palette.primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notification_permission_required_text")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = JhotpotDimens.MinTouchTarget)
                                .clip(JhotpotShapes.Input)
                                .clickable(onClick = onOpenSystemSettings)
                                .testTag("open_system_notification_settings_button"),
                            shape = JhotpotShapes.Input,
                            color = palette.selectedSurface,
                            border = BorderStroke(JhotpotDimens.BorderWidth, palette.primaryEmerald)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.notifications_open_system_settings),
                                    color = palette.accentMint,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = palette.accentMint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (desiredEnabled) {
                            TextButton(
                                onClick = onCancelOptIn,
                                modifier = Modifier
                                    .heightIn(min = JhotpotDimens.MinTouchTarget)
                                    .testTag("cancel_update_notifications_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.notifications_turn_off),
                                    color = palette.secondaryText,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
        } else if (showRetryError) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = JhotpotShapes.Input,
                color = palette.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.notifications_unable_to_enable),
                        color = JhotpotTheme.colors.errorColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("notification_error_text")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onRetry,
                            enabled = !isSyncing,
                            shape = JhotpotShapes.Input,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JhotpotTheme.colors.primaryButton,
                                contentColor = JhotpotTheme.colors.onPrimaryButton
                            ),
                            modifier = Modifier
                                .heightIn(min = JhotpotDimens.MinTouchTarget)
                                .testTag("retry_update_notifications_button")
                        ) {
                            Text(
                                text = stringResource(R.string.notifications_retry),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (desiredEnabled) {
                            TextButton(
                                onClick = onCancelOptIn,
                                modifier = Modifier
                                    .heightIn(min = JhotpotDimens.MinTouchTarget)
                                    .testTag("cancel_update_notifications_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.notifications_turn_off),
                                    color = palette.secondaryText,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationPermissionRationaleDialog(
    palette: SettingsPalette,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("notification_rationale_dialog"),
        containerColor = palette.cardBackground,
        titleContentColor = palette.primaryText,
        textContentColor = palette.secondaryText,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(JhotpotShapes.Input)
                    .background(palette.iconBadgeBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = palette.accentMint,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.notifications_permission_title),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Text(
                text = stringResource(R.string.notifications_permission_body),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                modifier = Modifier.testTag("notification_rationale_allow"),
                shape = JhotpotShapes.Button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = JhotpotTheme.colors.primaryButton,
                    contentColor = JhotpotTheme.colors.onPrimaryButton
                )
            ) {
                Text(
                    text = stringResource(R.string.notifications_permission_allow),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("notification_rationale_later")
            ) {
                Text(
                    text = stringResource(R.string.notifications_permission_not_now),
                    color = palette.secondaryText
                )
            }
        }
    )
}
