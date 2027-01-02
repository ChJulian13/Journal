package com.chjulian.journal.feature.editor.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.PhotoSizeSelectActual
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.EntryBackgroundLayer
import com.chjulian.journal.designsystem.component.EntryBackgroundPreset
import com.chjulian.journal.designsystem.theme.EntryFontPreset
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.designsystem.theme.resolveEntryPreviewFontFamily
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.resources.R as StringsR

private enum class PersonalizationTab(val labelRes: Int) {
    FONTS(StringsR.string.editor_style_tab_fonts),
    COLORS(StringsR.string.editor_style_tab_colors),
    BACKGROUND(StringsR.string.editor_style_tab_background),
    LAYOUT(StringsR.string.editor_style_tab_layout),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryPersonalizationSheet(
    entryStyle: EntryStyle,
    defaultColorScheme: ColorScheme,
    onSelectFontStyle: (EntryFontStyle) -> Unit,
    onSelectColorTheme: (EntryColorTheme) -> Unit,
    onSelectBackgroundStyle: (EntryBackgroundStyle) -> Unit,
    onSelectLayoutStyle: (EntryLayoutStyle) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(PersonalizationTab.FONTS) }
    val hasCustomStyle = entryStyle != EntryStyle()
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            PersonalizationHeader(
                hasCustomStyle = hasCustomStyle,
                onReset = onReset,
                onDone = onDismiss,
            )
            Spacer(modifier = Modifier.height(16.dp))
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "personalization_tab_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) { tab ->
                when (tab) {
                    PersonalizationTab.FONTS -> FontsPickerSection(
                        selectedFontStyle = entryStyle.fontStyle,
                        onSelectFontStyle = onSelectFontStyle,
                    )

                    PersonalizationTab.COLORS -> ColorsPickerSection(
                        selectedColorTheme = entryStyle.colorTheme,
                        defaultColorScheme = defaultColorScheme,
                        isDark = isDark,
                        onSelectColorTheme = onSelectColorTheme,
                    )

                    PersonalizationTab.BACKGROUND -> BackgroundPickerSection(
                        selectedBackgroundStyle = entryStyle.backgroundStyle,
                        selectedColorTheme = entryStyle.colorTheme,
                        defaultColorScheme = defaultColorScheme,
                        isDark = isDark,
                        onSelectBackgroundStyle = onSelectBackgroundStyle,
                    )

                    PersonalizationTab.LAYOUT -> LayoutPickerSection(
                        selectedLayoutStyle = entryStyle.layoutStyle,
                        onSelectLayoutStyle = onSelectLayoutStyle,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            PersonalizationTabBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PersonalizationHeader(
    hasCustomStyle: Boolean,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(StringsR.string.editor_style_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (hasCustomStyle) {
            TextButton(onClick = onReset) {
                Text(text = stringResource(StringsR.string.editor_style_reset), maxLines = 1)
            }
        }
        Button(
            onClick = onDone,
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(start = 18.dp, top = 0.dp, end = 18.dp, bottom = 0.dp),
        ) {
            Text(text = stringResource(StringsR.string.common_done), maxLines = 1)
        }
    }
}

@Composable
private fun FontsPickerSection(
    selectedFontStyle: EntryFontStyle,
    onSelectFontStyle: (EntryFontStyle) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = EntryFontStyle.entries,
            key = { it.name },
            contentType = { "font_style_card" },
        ) { fontStyle ->
            FontPreviewCard(
                fontStyle = fontStyle,
                selected = selectedFontStyle == fontStyle,
                onClick = { onSelectFontStyle(fontStyle) },
            )
        }
    }
}

@Composable
private fun FontPreviewCard(
    fontStyle: EntryFontStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceContainerLowest,
        label = "font_card_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
        label = "font_card_content",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 28.dp else 48.dp,
        label = "font_card_corner",
    )
    val sampleFontFamily = remember(fontStyle) {
        resolveEntryPreviewFontFamily(fontStyle.toFontPreset())
    }

    val fontLabel = stringResource(fontStyle.labelRes())
    val fontCd = stringResource(StringsR.string.editor_style_font_cd, fontLabel)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .size(width = 96.dp, height = 96.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = fontCd
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Aa",
                fontFamily = sampleFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 34.sp,
            )
            Text(
                text = fontLabel,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

internal fun EntryFontStyle.toFontPreset(): EntryFontPreset = when (this) {
    EntryFontStyle.SANS -> EntryFontPreset.SANS
    EntryFontStyle.SERIF -> EntryFontPreset.SERIF
    EntryFontStyle.ROUNDED -> EntryFontPreset.ROUNDED
    EntryFontStyle.CONDENSED -> EntryFontPreset.CONDENSED
    EntryFontStyle.MONO -> EntryFontPreset.MONO
    EntryFontStyle.CURSIVE -> EntryFontPreset.CURSIVE
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColorsPickerSection(
    selectedColorTheme: EntryColorTheme,
    defaultColorScheme: ColorScheme,
    isDark: Boolean,
    onSelectColorTheme: (EntryColorTheme) -> Unit,
) {
    val themes = EntryColorTheme.entries
    val swatchSchemes = remember(defaultColorScheme, isDark) {
        themes.associateWith { theme ->
            val seed = theme.seedColorArgb
            if (seed == null) {
                defaultColorScheme
            } else {
                buildSeededColorScheme(seedColor = Color(seed), darkTheme = isDark)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            contentPadding = PaddingValues(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(
                items = themes,
                key = { _, theme -> theme.name },
                contentType = { _, _ -> "color_theme_swatch" },
            ) { index, theme ->
                val isSelected = selectedColorTheme == theme
                val scheme = swatchSchemes[theme] ?: defaultColorScheme
                val shapes = when {
                    themes.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    index == themes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                val isDefault = theme == EntryColorTheme.DEFAULT
                val containerColor = if (isDefault) scheme.surfaceContainerLowest else scheme.primaryContainer
                val contentColor = if (isDefault) scheme.onSurface else scheme.onPrimaryContainer
                val checkedContainerColor = if (isDefault) scheme.secondaryContainer else scheme.primary
                val checkedContentColor = if (isDefault) scheme.onSecondaryContainer else scheme.onPrimary

                val themeLabel = stringResource(theme.labelRes())

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { onSelectColorTheme(theme) },
                    shapes = shapes,
                    colors = ToggleButtonDefaults.colors(
                        containerColor = containerColor,
                        contentColor = contentColor,
                        checkedContainerColor = checkedContainerColor,
                        checkedContentColor = checkedContentColor,
                    ),
                    contentPadding = PaddingValues(
                        start = if (isSelected) 12.dp else 0.dp,
                        top = 0.dp,
                        end = if (isSelected) 14.dp else 0.dp,
                        bottom = 0.dp,
                    ),
                    modifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier.height(44.dp)
                            } else {
                                Modifier.size(44.dp)
                            },
                        )
                        .semantics { contentDescription = themeLabel },
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = themeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    } else if (isDefault) {
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

internal fun EntryBackgroundStyle.toBackgroundPreset(): EntryBackgroundPreset = when (this) {
    EntryBackgroundStyle.NONE -> EntryBackgroundPreset.NONE
    EntryBackgroundStyle.SUNSET_ARCHES -> EntryBackgroundPreset.SUNSET_ARCHES
    EntryBackgroundStyle.BOTANICAL -> EntryBackgroundPreset.BOTANICAL
    EntryBackgroundStyle.STARRY_NIGHT -> EntryBackgroundPreset.STARRY_NIGHT
    EntryBackgroundStyle.WAVES -> EntryBackgroundPreset.WAVES
    EntryBackgroundStyle.EXPRESSIVE_SHAPES -> EntryBackgroundPreset.EXPRESSIVE_SHAPES
    EntryBackgroundStyle.NOTEBOOK_LINED -> EntryBackgroundPreset.NOTEBOOK_LINED
    EntryBackgroundStyle.DOT_GRID -> EntryBackgroundPreset.DOT_GRID
    EntryBackgroundStyle.MOUNTAINS -> EntryBackgroundPreset.MOUNTAINS
    EntryBackgroundStyle.RAIN -> EntryBackgroundPreset.RAIN
    EntryBackgroundStyle.SAKURA -> EntryBackgroundPreset.SAKURA
    EntryBackgroundStyle.CLOUDS -> EntryBackgroundPreset.CLOUDS
    EntryBackgroundStyle.SUNBURST -> EntryBackgroundPreset.SUNBURST
    EntryBackgroundStyle.AURORA -> EntryBackgroundPreset.AURORA
    EntryBackgroundStyle.GEOMETRIC_GRID -> EntryBackgroundPreset.GEOMETRIC_GRID
    EntryBackgroundStyle.PAPER_CORNERS -> EntryBackgroundPreset.PAPER_CORNERS
    EntryBackgroundStyle.LOVE_HEARTS -> EntryBackgroundPreset.LOVE_HEARTS
    EntryBackgroundStyle.LOVE_COUPLE_MW -> EntryBackgroundPreset.LOVE_COUPLE_MW
    EntryBackgroundStyle.LOVE_COUPLE_WW -> EntryBackgroundPreset.LOVE_COUPLE_WW
    EntryBackgroundStyle.LOVE_COUPLE_MM -> EntryBackgroundPreset.LOVE_COUPLE_MM
    EntryBackgroundStyle.LOVE_PRIDE -> EntryBackgroundPreset.LOVE_PRIDE
}

@Composable
private fun BackgroundPickerSection(
    selectedBackgroundStyle: EntryBackgroundStyle,
    selectedColorTheme: EntryColorTheme,
    defaultColorScheme: ColorScheme,
    isDark: Boolean,
    onSelectBackgroundStyle: (EntryBackgroundStyle) -> Unit,
) {
    val previewScheme = remember(selectedColorTheme, defaultColorScheme, isDark) {
        val seed = selectedColorTheme.seedColorArgb
        if (seed == null) {
            defaultColorScheme
        } else {
            buildSeededColorScheme(seedColor = Color(seed), darkTheme = isDark)
        }
    }

    MaterialTheme(colorScheme = previewScheme) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 4.dp, top = 6.dp, end = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(
                items = EntryBackgroundStyle.entries,
                key = { it.name },
                contentType = { "background_style_circle" },
            ) { style ->
                BackgroundOptionCircle(
                    style = style,
                    selected = selectedBackgroundStyle == style,
                    onClick = { onSelectBackgroundStyle(style) },
                )
            }
        }
    }
}

@Composable
private fun BackgroundOptionCircle(
    style: EntryBackgroundStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.outlineVariant,
        label = "bg_option_border",
    )

    val bgLabel = stringResource(style.labelRes())
    val bgCd = stringResource(StringsR.string.editor_style_background_cd, bgLabel)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = if (style == EntryBackgroundStyle.NONE) {
                    colorScheme.surfaceContainerLowest
                } else {
                    colorScheme.surface
                },
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = borderColor,
                ),
                modifier = Modifier
                    .size(62.dp)
                    .semantics {
                        role = Role.RadioButton
                        this.selected = selected
                        contentDescription = bgCd
                    },
            ) {
                if (style == EntryBackgroundStyle.NONE) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    EntryBackgroundLayer(
                        preset = style.toBackgroundPreset(),
                        preview = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = bgLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LayoutPickerSection(
    selectedLayoutStyle: EntryLayoutStyle,
    onSelectLayoutStyle: (EntryLayoutStyle) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EntryLayoutStyle.entries.forEach { layoutStyle ->
            LayoutOptionCard(
                layoutStyle = layoutStyle,
                selected = selectedLayoutStyle == layoutStyle,
                onClick = { onSelectLayoutStyle(layoutStyle) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LayoutOptionCard(
    layoutStyle: EntryLayoutStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerLowest,
        label = "layout_card_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        label = "layout_card_content",
    )
    val icon: ImageVector = when (layoutStyle) {
        EntryLayoutStyle.STANDARD -> Icons.Rounded.ViewAgenda
        EntryLayoutStyle.CENTERED -> Icons.Rounded.FormatAlignCenter
        EntryLayoutStyle.MEDIA_FIRST -> Icons.Rounded.PhotoSizeSelectActual
    }

    val layoutLabel = stringResource(layoutStyle.labelRes())

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .height(92.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = layoutLabel
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = layoutLabel,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PersonalizationTabBar(
    activeTab: PersonalizationTab,
    onSelectTab: (PersonalizationTab) -> Unit,
) {
    val tabs = PersonalizationTab.entries
    val colorScheme = MaterialTheme.colorScheme
    val colors = ToggleButtonDefaults.colors(
        containerColor = colorScheme.surfaceContainerLowest,
        contentColor = colorScheme.onSurfaceVariant,
        checkedContainerColor = colorScheme.primary,
        checkedContentColor = colorScheme.onPrimary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val shapes = when {
                tabs.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = activeTab == tab,
                onCheckedChange = { onSelectTab(tab) },
                shapes = shapes,
                colors = colors,
                contentPadding = PaddingValues(start = 8.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
