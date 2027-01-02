package com.chjulian.journal.feature.settings.ui

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.theme.AppFontPreset
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.designsystem.theme.resolveAppPreviewFontFamily
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppearanceSettingsSection(
    themeMode: AppThemeMode,
    colorScheme: AppColorScheme,
    pureBlackDark: Boolean,
    appFontFamily: AppFontFamily,
    appLanguage: AppLanguage,
    entriesLayoutMode: EntriesLayoutMode,
    mediaLayoutMode: MediaLayoutMode,
    startDestination: AppStartDestination,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorSchemeChange: (AppColorScheme) -> Unit,
    onPureBlackDarkChange: (Boolean) -> Unit,
    onAppFontFamilyChange: (AppFontFamily) -> Unit,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onEntriesLayoutModeChange: (EntriesLayoutMode) -> Unit,
    onMediaLayoutModeChange: (MediaLayoutMode) -> Unit,
    onStartDestinationChange: (AppStartDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val groupCount = if (supportsDynamicColor) 4 else 3
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val motionScheme = MaterialTheme.motionScheme

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionDescription(
            text = stringResource(StringsR.string.settings_appearance_description),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            ThemeModeSegmentedCard(
                index = 0,
                count = groupCount,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
            )

            if (supportsDynamicColor) {
                DynamicColorSegmentedRow(
                    index = 1,
                    count = groupCount,
                    isDynamic = colorScheme == AppColorScheme.DYNAMIC,
                    onToggle = { enabled ->
                        onColorSchemeChange(
                            if (enabled) AppColorScheme.DYNAMIC else AppColorScheme.ROSE,
                        )
                    },
                )
            }

            ColorSchemePickerCard(
                index = if (supportsDynamicColor) 2 else 1,
                count = groupCount,
                selectedScheme = colorScheme,
                supportsDynamicColor = supportsDynamicColor,
                previewDark = previewDark,
                onSchemeSelected = onColorSchemeChange,
            )

            PureBlackThemeSegmentedRow(
                index = groupCount - 1,
                count = groupCount,
                pureBlackDark = pureBlackDark,
                onToggle = onPureBlackDarkChange,
            )
        }

        Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))

        AppFontPickerCard(
            selectedFont = appFontFamily,
            onSelectFont = onAppFontFamilyChange,
        )

        Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))

        EntriesLayoutSegmentedCard(
            entriesLayoutMode = entriesLayoutMode,
            onEntriesLayoutModeChange = onEntriesLayoutModeChange,
        )

        AnimatedVisibility(
            visible = entriesLayoutMode == EntriesLayoutMode.CARDS,
            enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(motionScheme.defaultSpatialSpec()) + fadeOut(motionScheme.defaultEffectsSpec()),
        ) {
            Column {
                Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))
                MediaLayoutSegmentedCard(
                    mediaLayoutMode = mediaLayoutMode,
                    onMediaLayoutModeChange = onMediaLayoutModeChange,
                )
            }
        }

        Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))

        StartDestinationSegmentedCard(
            startDestination = startDestination,
            onStartDestinationChange = onStartDestinationChange,
        )

        Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))

        AppLanguageSegmentedCard(
            selectedLanguage = appLanguage,
            onLanguageSelected = onAppLanguageChange,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeModeSegmentedCard(
    index: Int,
    count: Int,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val modes = AppThemeMode.entries
    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedContent(
                    targetState = themeMode,
                    label = "theme_mode_icon",
                ) { mode ->
                    Icon(
                        imageVector = mode.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(StringsR.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                modes.forEachIndexed { modeIndex, mode ->
                    val shapes = when (modeIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = themeMode == mode,
                        onCheckedChange = { if (it) onThemeModeChange(mode) },
                        shapes = shapes,
                        colors = buttonColors,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = mode.localizedLabel(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DynamicColorSegmentedRow(
    index: Int,
    count: Int,
    isDynamic: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SegmentedSwitchRow(
        index = index,
        count = count,
        icon = Icons.Rounded.FormatColorFill,
        title = stringResource(StringsR.string.settings_dynamic_color_title),
        subtitle = stringResource(StringsR.string.settings_dynamic_color_subtitle),
        checked = isDynamic,
        onCheckedChange = onToggle,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PureBlackThemeSegmentedRow(
    index: Int,
    count: Int,
    pureBlackDark: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SegmentedSwitchRow(
        index = index,
        count = count,
        icon = Icons.Rounded.Contrast,
        title = stringResource(StringsR.string.settings_pure_black_title),
        subtitle = stringResource(StringsR.string.settings_pure_black_subtitle),
        checked = pureBlackDark,
        onCheckedChange = onToggle,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SegmentedSwitchRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        selected = false,
        onClick = { onCheckedChange(!checked) },
        shapes = SegmentedListDefaults.itemShapes(index = index, count = count),
        colors = SegmentedListDefaults.itemColors(),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                },
            )
        },
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorSchemePickerCard(
    index: Int,
    count: Int,
    selectedScheme: AppColorScheme,
    supportsDynamicColor: Boolean,
    previewDark: Boolean,
    onSchemeSelected: (AppColorScheme) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val swatches = remember { AppColorScheme.entries.filter { it != AppColorScheme.DYNAMIC } }
    val totalItems = (if (supportsDynamicColor) 1 else 0) + swatches.size

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Text(
                        text = stringResource(StringsR.string.settings_color_scheme_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(StringsR.string.settings_color_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (supportsDynamicColor) {
                    item(key = AppColorScheme.DYNAMIC.name) {
                        val isSelected = selectedScheme == AppColorScheme.DYNAMIC
                        val dynamicColors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { if (it) onSchemeSelected(AppColorScheme.DYNAMIC) },
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            colors = dynamicColors,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.FormatColorFill,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = AppColorScheme.DYNAMIC.localizedLabel(),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = swatches,
                    key = { _, scheme -> scheme.name },
                ) { swatchIndex, scheme ->
                    val itemIndex = (if (supportsDynamicColor) 1 else 0) + swatchIndex
                    val shapes = when (itemIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        totalItems - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    val seedArgb = scheme.seedColorArgb ?: return@itemsIndexed
                    val seedColor = Color(seedArgb)
                    val swatchScheme = remember(scheme, previewDark) {
                        buildSeededColorScheme(seedColor = seedColor, darkTheme = previewDark)
                    }
                    val isSelected = selectedScheme == scheme
                    val swatchColors = ToggleButtonDefaults.colors(
                        containerColor = if (previewDark) swatchScheme.primaryContainer else seedColor,
                        contentColor = swatchScheme.onPrimaryContainer,
                        checkedContainerColor = swatchScheme.primary,
                        checkedContentColor = swatchScheme.onPrimary,
                    )

                    val schemeLabel = scheme.localizedLabel()
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { if (it) onSchemeSelected(scheme) },
                        shapes = shapes,
                        colors = swatchColors,
                        contentPadding = if (isSelected) {
                            PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        } else {
                            PaddingValues(0.dp)
                        },
                        modifier = Modifier
                            .height(44.dp)
                            .widthIn(min = 44.dp)
                            .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                            .semantics { contentDescription = schemeLabel },
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = schemeLabel,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
                            Box(modifier = Modifier.size(1.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MediaLayoutSegmentedCard(
    mediaLayoutMode: MediaLayoutMode,
    onMediaLayoutModeChange: (MediaLayoutMode) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = 0, count = 1).shape
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(StringsR.string.settings_media_layout_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.settings_media_layout_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToggleButton(
                    checked = mediaLayoutMode == MediaLayoutMode.COMPACT,
                    onCheckedChange = { if (it) onMediaLayoutModeChange(MediaLayoutMode.COMPACT) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(StringsR.string.settings_media_layout_compact),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                ToggleButton(
                    checked = mediaLayoutMode == MediaLayoutMode.FULL,
                    onCheckedChange = { if (it) onMediaLayoutModeChange(MediaLayoutMode.FULL) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewAgenda,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(StringsR.string.settings_media_layout_full),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun AppThemeMode.icon(): ImageVector = when (this) {
    AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
    AppThemeMode.DARK -> Icons.Rounded.DarkMode
}

@Composable
private fun AppFontPickerCard(
    selectedFont: AppFontFamily,
    onSelectFont: (AppFontFamily) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = 0, count = 1).shape
    val previewFamily = remember(selectedFont) {
        resolveAppPreviewFontFamily(selectedFont.toFontPreset())
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TextFields,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column {
                    Text(
                        text = stringResource(StringsR.string.settings_font_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = selectedFont.localizedLabel(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(StringsR.string.settings_font_preview_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = previewFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(StringsR.string.settings_font_preview_body),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = previewFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(
                    items = AppFontFamily.entries,
                    key = { it.name },
                    contentType = { "app_font_option_card" },
                ) { font ->
                    AppFontOptionCard(
                        font = font,
                        selected = selectedFont == font,
                        onClick = { onSelectFont(font) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppFontOptionCard(
    font: AppFontFamily,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceContainerHigh,
        label = "app_font_card_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
        label = "app_font_card_content",
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary.copy(alpha = 0.85f) else colorScheme.onSurfaceVariant,
        label = "app_font_card_subtitle",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 26.dp else 18.dp,
        label = "app_font_card_corner",
    )
    val sampleFamily = remember(font) {
        resolveAppPreviewFontFamily(font.toFontPreset())
    }

    val fontLabel = font.localizedLabel()
    val fontTagline = font.localizedTagline()
    val fontA11y = stringResource(StringsR.string.settings_font_a11y, fontLabel, fontTagline)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .width(112.dp)
            .height(104.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = fontA11y
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Aa",
                fontFamily = sampleFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = fontLabel,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = fontTagline,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = subtitleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun AppFontFamily.toFontPreset(): AppFontPreset = when (this) {
    AppFontFamily.GOOGLE_SANS_FLEX -> AppFontPreset.GOOGLE_SANS_FLEX
    AppFontFamily.INTER -> AppFontPreset.INTER
    AppFontFamily.PLUS_JAKARTA_SANS -> AppFontPreset.PLUS_JAKARTA_SANS
    AppFontFamily.OUTFIT -> AppFontPreset.OUTFIT
    AppFontFamily.QUICKSAND -> AppFontPreset.QUICKSAND
    AppFontFamily.SPACE_GROTESK -> AppFontPreset.SPACE_GROTESK
    AppFontFamily.LORA -> AppFontPreset.LORA
    AppFontFamily.MERRIWEATHER -> AppFontPreset.MERRIWEATHER
    AppFontFamily.PLAYFAIR_DISPLAY -> AppFontPreset.PLAYFAIR_DISPLAY
    AppFontFamily.BITTER -> AppFontPreset.BITTER
    AppFontFamily.CAVEAT -> AppFontPreset.CAVEAT
    AppFontFamily.JETBRAINS_MONO -> AppFontPreset.JETBRAINS_MONO
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EntriesLayoutSegmentedCard(
    entriesLayoutMode: EntriesLayoutMode,
    onEntriesLayoutModeChange: (EntriesLayoutMode) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = 0, count = 1).shape
    val modes = EntriesLayoutMode.entries
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val description = when (entriesLayoutMode) {
        EntriesLayoutMode.CARDS -> stringResource(StringsR.string.settings_entries_layout_cards_desc)
        EntriesLayoutMode.LIST -> stringResource(StringsR.string.settings_entries_layout_list_desc)
        EntriesLayoutMode.MASONRY -> stringResource(StringsR.string.settings_entries_layout_masonry_desc)
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(StringsR.string.settings_entries_layout_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                modes.forEachIndexed { modeIndex, mode ->
                    val shapes = when (modeIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    val icon = when (mode) {
                        EntriesLayoutMode.CARDS -> Icons.Rounded.ViewAgenda
                        EntriesLayoutMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                        EntriesLayoutMode.MASONRY -> Icons.Rounded.Dashboard
                    }
                    ToggleButton(
                        checked = entriesLayoutMode == mode,
                        onCheckedChange = { if (it) onEntriesLayoutModeChange(mode) },
                        shapes = shapes,
                        colors = colors,
                        contentPadding = PaddingValues(start = 8.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(5.dp))
                        Text(
                            text = mode.localizedLabel(),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppLanguageSegmentedCard(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    val systemLabel = stringResource(StringsR.string.settings_language_system)
    val currentLabel = if (selectedLanguage == AppLanguage.SYSTEM) {
        systemLabel
    } else {
        selectedLanguage.nativeName
    }

    SegmentedListItem(
        selected = false,
        onClick = { showDialog = true },
        shapes = SegmentedListDefaults.itemShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.itemColors(),
        leadingContent = {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        supportingContent = {
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(StringsR.string.settings_language_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(text = stringResource(StringsR.string.settings_language_dialog_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppLanguage.entries.forEach { language ->
                        val isSelected = language == selectedLanguage
                        val title = if (language == AppLanguage.SYSTEM) {
                            systemLabel
                        } else {
                            language.nativeName
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    showDialog = false
                                    if (!isSelected) {
                                        onLanguageSelected(language)
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (language == AppLanguage.SYSTEM) {
                                    Text(
                                        text = stringResource(StringsR.string.settings_language_system_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = stringResource(StringsR.string.common_close))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StartDestinationSegmentedCard(
    startDestination: AppStartDestination,
    onStartDestinationChange: (AppStartDestination) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = 0, count = 1).shape
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(StringsR.string.settings_start_destination_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.settings_start_destination_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToggleButton(
                    checked = startDestination == AppStartDestination.HOME,
                    onCheckedChange = { if (it) onStartDestinationChange(AppStartDestination.HOME) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = AppStartDestination.HOME.localizedLabel(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                ToggleButton(
                    checked = startDestination == AppStartDestination.NEW_ENTRY,
                    onCheckedChange = { if (it) onStartDestinationChange(AppStartDestination.NEW_ENTRY) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = colors,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = AppStartDestination.NEW_ENTRY.localizedLabel(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
