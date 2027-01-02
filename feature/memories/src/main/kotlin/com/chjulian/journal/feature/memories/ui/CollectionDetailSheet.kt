package com.chjulian.journal.feature.memories.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CollectionDetailSheet(
    collection: JournalCollection,
    entriesInCollection: List<JournalEntry>,
    allPublishedEntries: List<JournalEntry>,
    onToggleEntry: (String) -> Unit,
    onOpenEntry: (String) -> Unit,
    onEditCollection: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isManagingEntries by remember { mutableStateOf(false) }

    val memberIds = remember(entriesInCollection) {
        entriesInCollection.map { it.id }.toSet()
    }
    val accentColor = remember(collection.colorSeedArgb) { Color(collection.colorSeedArgb) }
    val iconTint = remember(accentColor) { collectionContentColor(accentColor) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = collection.shapeToken.toExpressiveShapeToken().toMaterialShape(),
                    color = accentColor,
                    contentColor = iconTint,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = collection.iconKey.toImageVector(),
                            contentDescription = stringResource(collection.iconKey.labelRes()),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatEntryCountText(entriesInCollection.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                FilledTonalIconButton(
                    onClick = onEditCollection,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(StringsR.string.memories_collection_edit),
                    )
                }
            }

            if (collection.description.isNotBlank()) {
                Text(
                    text = collection.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isManagingEntries) {
                            StringsR.string.memories_collection_pick_entries
                        } else {
                            StringsR.string.memories_collection_saved_entries
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = { isManagingEntries = !isManagingEntries },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        stringResource(
                            if (isManagingEntries) {
                                StringsR.string.common_done
                            } else {
                                StringsR.string.memories_collection_manage_toggle
                            },
                        ),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
            ) {
                if (isManagingEntries) {
                    if (allPublishedEntries.isEmpty()) {
                        item(
                            key = "no_published_entries",
                            contentType = "collection_detail_empty",
                        ) {
                            Text(
                                text = stringResource(StringsR.string.memories_collection_no_published),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    } else {
                        segmentedListItems(
                            items = allPublishedEntries,
                            key = { _, entry -> "manage_${entry.id}" },
                            contentType = { _, _ -> "collection_manage_row" },
                        ) { index, count, entry ->
                            val isMember = memberIds.contains(entry.id)
                            SegmentedListRow(
                                index = index,
                                count = count,
                                title = entry.title.ifBlank {
                                    stringResource(StringsR.string.memories_untitled_entry)
                                },
                                subtitle = formatShortDate(entry.createdAtEpochMs),
                                selected = isMember,
                                onClick = { onToggleEntry(entry.id) },
                                trailingContent = {
                                    FilledTonalIconButton(
                                        onClick = { onToggleEntry(entry.id) },
                                        colors = if (isMember) {
                                            IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            )
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isMember) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = stringResource(
                                                if (isMember) {
                                                    StringsR.string.memories_collection_remove_cd
                                                } else {
                                                    StringsR.string.memories_collection_add_cd
                                                },
                                            ),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                } else {
                    if (entriesInCollection.isEmpty()) {
                        item(
                            key = "collection_entries_empty",
                            contentType = "collection_detail_empty",
                        ) {
                            Text(
                                text = stringResource(StringsR.string.memories_collection_empty_detail),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    } else {
                        segmentedListItems(
                            items = entriesInCollection,
                            key = { _, entry -> "entry_${entry.id}" },
                            contentType = { _, _ -> "collection_entry_row" },
                        ) { index, count, entry ->
                            SegmentedListRow(
                                index = index,
                                count = count,
                                title = entry.title.ifBlank {
                                    stringResource(StringsR.string.memories_untitled_entry)
                                },
                                subtitle = formatShortDate(entry.createdAtEpochMs),
                                onClick = { onOpenEntry(entry.id) },
                                trailingContent = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
