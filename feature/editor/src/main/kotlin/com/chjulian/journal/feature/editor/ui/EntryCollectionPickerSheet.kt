package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedList
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryCollectionPickerSheet(
    availableCollections: List<JournalCollection>,
    selectedCollectionIds: Set<String>,
    onToggleCollection: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            CollectionPickerHeader(onDismiss = onDismiss)
            Spacer(modifier = Modifier.height(16.dp))
            if (availableCollections.isEmpty()) {
                EmptyCollectionsHint()
            } else {
                SegmentedList(
                    items = availableCollections,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) { index, count, collection ->
                    val isSelected = collection.id in selectedCollectionIds
                    SegmentedListRow(
                        index = index,
                        count = count,
                        title = collection.name,
                        subtitle = collection.description.takeIf { it.isNotBlank() }
                            ?: formatEntryCountLabel(collection.entryCount),
                        leadingIcon = collection.iconKey.toImageVector(),
                        selected = isSelected,
                        trailingContent = {
                            Icon(
                                imageVector = if (isSelected) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = if (isSelected) {
                                    stringResource(StringsR.string.editor_collection_selected_cd)
                                } else {
                                    stringResource(StringsR.string.editor_collection_not_selected_cd)
                                },
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        onClick = { onToggleCollection(collection.id) },
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(StringsR.string.common_done))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CollectionPickerHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(StringsR.string.editor_add_collections),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
            onClick = onDismiss,
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(StringsR.string.common_close),
            )
        }
    }
}

@Composable
private fun EmptyCollectionsHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CollectionsBookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = stringResource(StringsR.string.editor_collection_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(StringsR.string.editor_collection_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun formatEntryCountLabel(count: Int): String = if (count <= 0) {
    stringResource(StringsR.string.editor_collection_no_entries)
} else {
    pluralStringResource(StringsR.plurals.editor_collection_entry_count, count, count)
}

private fun CollectionIconKey.toImageVector(): ImageVector = when (this) {
    CollectionIconKey.BOOK -> Icons.Rounded.AutoStories
    CollectionIconKey.FLIGHT -> Icons.Rounded.Flight
    CollectionIconKey.FAVORITE -> Icons.Rounded.Favorite
    CollectionIconKey.LIGHTBULB -> Icons.Rounded.Lightbulb
    CollectionIconKey.NATURE -> Icons.Rounded.Forest
    CollectionIconKey.HOME -> Icons.Rounded.Home
    CollectionIconKey.CAMERA -> Icons.Rounded.CameraAlt
    CollectionIconKey.STAR -> Icons.Rounded.Star
}
