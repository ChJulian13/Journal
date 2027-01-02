package com.chjulian.journal.feature.ink.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chjulian.journal.feature.ink.InkColorOption
import com.chjulian.journal.feature.ink.InkPalette
import com.chjulian.journal.feature.ink.InkTool
import com.chjulian.journal.resources.R as StringsR

@Composable
fun InkToolbarDock(
    activeTool: InkTool,
    selectedColorLong: Long,
    brushSize: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    hasStrokes: Boolean,
    onSelectTool: (InkTool) -> Unit,
    onSelectColor: (Long) -> Unit,
    onSelectBrushSize: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InkPaletteRow(
            selectedColorLong = selectedColorLong,
            brushSize = brushSize,
            onSelectColor = onSelectColor,
            onSelectBrushSize = onSelectBrushSize,
        )
        InkToolbar(
            activeTool = activeTool,
            canUndo = canUndo,
            canRedo = canRedo,
            hasStrokes = hasStrokes,
            onSelectTool = onSelectTool,
            onUndo = onUndo,
            onRedo = onRedo,
            onClearClick = onClearClick,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InkToolbar(
    activeTool: InkTool,
    canUndo: Boolean,
    canRedo: Boolean,
    hasStrokes: Boolean,
    onSelectTool: (InkTool) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            InkTool.entries.forEach { tool ->
                ToolToggleButton(
                    icon = tool.toIcon(),
                    contentDescription = stringResource(tool.labelRes),
                    selected = activeTool == tool,
                    onClick = { onSelectTool(tool) },
                )
            }
            ToolbarDivider()
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(StringsR.string.ink_action_undo),
                )
            }
            IconButton(onClick = onRedo, enabled = canRedo) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = stringResource(StringsR.string.ink_action_redo),
                )
            }
            IconButton(onClick = onClearClick, enabled = hasStrokes) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(StringsR.string.ink_action_clear_canvas),
                )
            }
        }
    }
}

@Composable
private fun InkPaletteRow(
    selectedColorLong: Long,
    brushSize: Float,
    onSelectColor: (Long) -> Unit,
    onSelectBrushSize: (Float) -> Unit,
) {
    val selectedArgb = InkPalette.colorLongToArgb(selectedColorLong) and 0x00FF_FFFF
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InkPalette.colors.forEach { option ->
                val isSelected = (option.argb and 0x00FF_FFFF) == selectedArgb
                ColorSwatchButton(
                    option = option,
                    isSelected = isSelected,
                    onClick = { onSelectColor(option.colorLong) },
                )
            }
            ToolbarDivider()
            InkPalette.brushSizes.forEachIndexed { index, size ->
                val label = stringResource(
                    InkPalette.sizeLabelRes.getOrElse(index) { StringsR.string.ink_size_fallback },
                )
                SizeSwatchButton(
                    sizePx = size,
                    label = label,
                    isSelected = brushSize == size,
                    onClick = { onSelectBrushSize(size) },
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchButton(
    option: InkColorOption,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val swatchColor = Color(option.argb)
    val label = stringResource(option.labelRes)
    val ringColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .border(width = if (isSelected) 2.5.dp else 1.dp, color = ringColor, shape = CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) 20.dp else 22.dp)
                .clip(CircleShape)
                .background(swatchColor),
        )
    }
}

@Composable
private fun SizeSwatchButton(
    sizePx: Float,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }
    val dotColor = if (isSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dotSize = when {
        sizePx <= 5f -> 6.dp
        sizePx <= 10f -> 10.dp
        else -> 14.dp
    }
    val sizeDescription = stringResource(StringsR.string.ink_size_cd, label)
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = sizeDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(dotColor),
        )
    }
}

@Composable
private fun ToolToggleButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    IconToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun ToolbarDivider() {
    VerticalDivider(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .height(22.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

private fun InkTool.toIcon(): ImageVector = when (this) {
    InkTool.PRESSURE_PEN -> Icons.Rounded.Draw
    InkTool.MARKER -> Icons.Rounded.Brush
    InkTool.HIGHLIGHTER -> Icons.Rounded.BorderColor
    InkTool.DASHED_LINE -> Icons.Rounded.MoreHoriz
    InkTool.ERASER -> Icons.Rounded.CleaningServices
}
