package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppColorPalette
import com.example.data.AppFontFamily
import com.example.data.AppThemeMode
import com.example.data.SmartListType
import com.example.data.ThemeSettings
import com.example.ui.components.toColor
import com.example.ui.components.toPersianDigits
import com.example.ui.components.toVector
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.swatchColor
import com.example.ui.theme.toComposeFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceCategoryContent(
    settings: ThemeSettings,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onToggleAmoledDark: (Boolean) -> Unit,
    onSelectFontFamily: (AppFontFamily) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Live Preview
        SettingsThemePreviewCard()

        // Brightness mode section
        SettingsGroupSection(title = "حالت روشنایی") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                AppThemeMode.entries.forEachIndexed { index, mode ->
                    val icon = when (mode) {
                        AppThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                    }
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, AppThemeMode.entries.size),
                        icon = {
                            SegmentedButtonDefaults.Icon(active = settings.themeMode == mode) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        label = { Text(mode.labelFa, maxLines = 1) },
                        modifier = Modifier.testTag("settings_theme_mode_${mode.key}"),
                    )
                }
            }
        }

        // App font selector
        SettingsGroupSection(title = "فونت برنامه") {
            AppFontFamily.entries.forEachIndexed { index, fontOption ->
                val selected = settings.fontFamily == fontOption
                val previewFamily = fontOption.toComposeFontFamily()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectFontFamily(fontOption) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("settings_font_${fontOption.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FontDownload,
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fontOption.labelFa,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = previewFamily,
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${fontOption.subtitleFa} • روزت رو ساده و روشن بچین",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = previewFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectFontFamily(fontOption) },
                    )
                }
                if (index < AppFontFamily.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
        }

        // Material You & AMOLED toggles
        SettingsGroupSection(title = "رنگ و کنتراست") {
            if (supportsDynamicColor) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = "رنگ پویا (Material You)",
                    subtitle = "هماهنگی خودکار رنگ‌ها با تصویر زمینه گوشی",
                    checked = settings.dynamicColor,
                    onCheckedChange = onToggleDynamicColor,
                    testTag = "settings_dynamic_color_toggle",
                )
                AnimatedVisibility(visible = settings.themeMode != AppThemeMode.LIGHT) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
            AnimatedVisibility(visible = settings.themeMode != AppThemeMode.LIGHT) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Contrast,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    title = "حالت تاریک خالص (AMOLED)",
                    subtitle = "پس‌زمینه مشکی مطلق برای مصرف کمتر باتری",
                    checked = settings.amoledDark,
                    onCheckedChange = onToggleAmoledDark,
                    testTag = "settings_amoled_dark_toggle",
                )
            }
            if (!supportsDynamicColor && settings.themeMode == AppThemeMode.LIGHT) {
                Text(
                    text = "برای فعال‌سازی حالت تاریک خالص، ابتدا حالت تاریک یا سیستم را انتخاب کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }

        // Curated palettes
        SettingsGroupSection(title = "پالت رنگی برنامه") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (supportsDynamicColor && settings.dynamicColor) 0.65f else 1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (supportsDynamicColor && settings.dynamicColor) {
                    Text(
                        text = "با انتخاب هر رنگ، حالت رنگ پویا به‌طور خودکار خاموش می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppColorPalette.entries.forEach { palette ->
                        val selected = settings.palette == palette && !(supportsDynamicColor && settings.dynamicColor)
                        val swatch = palette.swatchColor(isDark)
                        val borderColor by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            label = "settingsPaletteBorder",
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) swatch.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (supportsDynamicColor && settings.dynamicColor) {
                                        onToggleDynamicColor(false)
                                    }
                                    onSelectPalette(palette)
                                }
                                .testTag("settings_palette_${palette.key}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(2.dp, borderColor, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (isDark) Color.Black else Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = palette.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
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
internal fun HomeLayoutCategoryContent(
    settings: ThemeSettings,
    onToggleGridView: (Boolean) -> Unit,
    onToggleSmartListVisible: (SmartListType, Boolean) -> Unit,
    onResetSmartLists: () -> Unit,
) {
    val visibleSmartCount = remember(settings.hiddenSmartListKeys) {
        SmartListType.entries.count { settings.isSmartListVisible(it) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Default layout (List vs Keep Grid)
        SettingsGroupSection(title = "چیدمان پیش‌فرض نمایش کارها") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                SegmentedButton(
                    selected = !settings.isGridView,
                    onClick = { onToggleGridView(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("فهرستی") },
                )
                SegmentedButton(
                    selected = settings.isGridView,
                    onClick = { onToggleGridView(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("شبکه‌ای (کیپ)") },
                )
            }
        }

        // Customize smart lists
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "فهرست‌های اصلی صفحه اول",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${visibleSmartCount.toPersianDigits()} از ${SmartListType.entries.size.toPersianDigits()} مورد در صفحه اول و منو نمایش داده می‌شوند",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (settings.hiddenSmartListKeys.isNotEmpty()) {
                    TextButton(
                        onClick = onResetSmartLists,
                        modifier = Modifier.testTag("reset_smart_lists_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("همه")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SmartListType.entries.forEachIndexed { idx, type ->
                        val isVisible = settings.isSmartListVisible(type)
                        val isLastVisible = isVisible && visibleSmartCount <= 1
                        val tint = type.toColor()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLastVisible) {
                                    onToggleSmartListVisible(type, !isVisible)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("toggle_smart_list_${type.routeKey}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = if (isVisible) 0.14f else 0.06f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = type.toVector(),
                                    contentDescription = null,
                                    tint = if (isVisible) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = type.titleFa,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (isLastVisible) {
                                    Text(
                                        text = "حداقل یک فهرست باید فعال بماند",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Switch(
                                checked = isVisible,
                                enabled = !isLastVisible,
                                onCheckedChange = { checked ->
                                    onToggleSmartListVisible(type, checked)
                                },
                            )
                        }
                        if (idx < SmartListType.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsThemePreviewCard() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    Box(Modifier.size(11.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                    Box(Modifier.size(11.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                }
                Text(
                    text = "پیش‌نمایش زنده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرور برنامه هفته جدید",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "برنامه‌ریزی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "امروز",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}
