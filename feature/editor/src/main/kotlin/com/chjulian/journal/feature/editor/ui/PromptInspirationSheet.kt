package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonGroupDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.resources.R as StringsR

private val PromptCardShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PromptInspirationSheet(
    suggestedPrompts: List<WritingPrompt>,
    templates: List<WritingPrompt>,
    selectedCategory: PromptCategory?,
    onSelectCategory: (PromptCategory?) -> Unit,
    onRefreshPrompts: () -> Unit,
    onSelectPrompt: (WritingPrompt) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showTemplates by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PromptSheetHeader(
                showTemplates = showTemplates,
                onRefresh = onRefreshPrompts,
            )
            PromptModeToggle(
                showTemplates = showTemplates,
                onModeChange = { showTemplates = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (!showTemplates) {
                PromptCategoryRow(
                    selectedCategory = selectedCategory,
                    onSelectCategory = onSelectCategory,
                )
            }
            val rawItems = if (showTemplates) templates else suggestedPrompts
            val displayedItems = remember(rawItems, context) {
                rawItems.map { it.resolveLocalized(context) }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = displayedItems,
                    key = { it.id },
                    contentType = { if (it.isTemplate) "template" else "prompt" },
                ) { item ->
                    PromptSuggestionCard(
                        prompt = item,
                        onClick = { onSelectPrompt(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptSheetHeader(
    showTemplates: Boolean,
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (showTemplates) Icons.Rounded.Description else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (showTemplates) {
                    stringResource(StringsR.string.editor_prompts_title_templates)
                } else {
                    stringResource(StringsR.string.editor_prompts_title_prompts)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!showTemplates) {
            TextButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(StringsR.string.editor_prompts_refresh))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PromptModeToggle(
    showTemplates: Boolean,
    onModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        ToggleButton(
            checked = !showTemplates,
            onCheckedChange = { onModeChange(false) },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            colors = colors,
            modifier = Modifier.weight(1f),
        ) {
            Text(stringResource(StringsR.string.editor_prompts_title_prompts))
        }
        ToggleButton(
            checked = showTemplates,
            onCheckedChange = { onModeChange(true) },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            colors = colors,
            modifier = Modifier.weight(1f),
        ) {
            Text(stringResource(StringsR.string.editor_prompts_title_templates))
        }
    }
}

@Composable
private fun PromptCategoryRow(
    selectedCategory: PromptCategory?,
    onSelectCategory: (PromptCategory?) -> Unit,
) {
    val categories = remember {
        PromptCategory.entries.filter { it != PromptCategory.TEMPLATE }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpressiveTagChip(
            label = stringResource(StringsR.string.editor_prompts_filter_all),
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
        )
        categories.forEach { category ->
            ExpressiveTagChip(
                label = "${category.emoji} ${stringResource(category.labelRes())}",
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun PromptSuggestionCard(
    prompt: WritingPrompt,
    onClick: () -> Unit,
) {
    Surface(
        shape = PromptCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(PromptCardShape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${prompt.category.emoji} ${prompt.title}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = prompt.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (prompt.isTemplate) 4 else 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (prompt.isTemplate) {
                    stringResource(StringsR.string.editor_prompts_action_template)
                } else {
                    stringResource(StringsR.string.editor_prompts_action_prompt)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
