package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorTagSheet(
    selectedTags: List<Tag>,
    availableTags: List<Tag>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tagInput by remember { mutableStateOf("") }

    fun submitTag() {
        if (tagInput.isNotBlank()) {
            onAddTag(tagInput)
            tagInput = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.editor_tags_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            TagInputRow(
                value = tagInput,
                onValueChange = { tagInput = it },
                onSubmit = ::submitTag,
            )
            if (selectedTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(StringsR.string.editor_tags_in_entry),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    selectedTags.forEach { tag ->
                        ExpressiveTagChip(
                            label = "#${tag.name}",
                            selected = true,
                            onRemove = { onRemoveTag(tag.name) },
                        )
                    }
                }
            }
            val suggestions = remember(availableTags, selectedTags) {
                val selectedNames = selectedTags.mapTo(mutableSetOf()) { it.name.lowercase() }
                availableTags.filter { it.name.lowercase() !in selectedNames }
            }
            if (suggestions.isNotEmpty()) {
                val chipLabelStyle = LocalJournalFonts.current.chipLabel
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(StringsR.string.editor_tags_suggestions),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggestions.forEach { tag ->
                        AssistChip(
                            onClick = { onAddTag(tag.name) },
                            label = {
                                Text(
                                    text = "#${tag.name}",
                                    style = chipLabelStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                                )
                            },
                            border = null,
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(stringResource(StringsR.string.editor_tags_new_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Tag,
                    contentDescription = null,
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
            onClick = onSubmit,
            enabled = value.isNotBlank(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(StringsR.string.editor_tags_add_cd),
            )
        }
    }
}
