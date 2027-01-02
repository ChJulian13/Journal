package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.resources.R as StringsR

private val ToolbarButtonSize = 42.dp
private val ToolbarIconSize = 24.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditorFloatingToolbar(
    isBoldActive: Boolean,
    isItalicActive: Boolean,
    activeBlockType: RichBlockType,
    onToggleInlineStyle: (InlineStyle) -> Unit,
    onToggleBlockType: (RichBlockType) -> Unit,
    onOpenPrompts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        contentPadding = PaddingValues(horizontal = 8.dp),
        modifier = modifier,
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides ToolbarButtonSize) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                ToolbarToggleButton(
                    icon = Icons.Rounded.FormatBold,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_bold),
                    checked = isBoldActive,
                    onToggle = { onToggleInlineStyle(InlineStyle.BOLD) },
                )
                ToolbarToggleButton(
                    icon = Icons.Rounded.FormatItalic,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_italic),
                    checked = isItalicActive,
                    onToggle = { onToggleInlineStyle(InlineStyle.ITALIC) },
                )
                ToolbarToggleButton(
                    icon = Icons.Rounded.Title,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_heading),
                    checked = activeBlockType == RichBlockType.HEADING,
                    onToggle = { onToggleBlockType(RichBlockType.HEADING) },
                )
                ToolbarToggleButton(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_bullet_list),
                    checked = activeBlockType == RichBlockType.BULLET,
                    onToggle = { onToggleBlockType(RichBlockType.BULLET) },
                )
                ToolbarToggleButton(
                    icon = Icons.Rounded.CheckBox,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_checklist),
                    checked = activeBlockType == RichBlockType.CHECKLIST,
                    onToggle = { onToggleBlockType(RichBlockType.CHECKLIST) },
                )
                ToolbarToggleButton(
                    icon = Icons.Rounded.FormatQuote,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_quote),
                    checked = activeBlockType == RichBlockType.QUOTE,
                    onToggle = { onToggleBlockType(RichBlockType.QUOTE) },
                )
                ToolbarDivider()
                ToolbarIconButton(
                    icon = Icons.Rounded.TipsAndUpdates,
                    contentDescription = stringResource(StringsR.string.editor_toolbar_prompts),
                    onClick = onOpenPrompts,
                )
            }
        }
    }
}

@Composable
private fun ToolbarToggleButton(
    icon: ImageVector,
    contentDescription: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onToggle() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.size(ToolbarButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(ToolbarIconSize),
        )
    }
}

@Composable
private fun ToolbarDivider() {
    VerticalDivider(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .height(24.dp),
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f),
    )
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(ToolbarButtonSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(ToolbarIconSize),
        )
    }
}
