package com.chjulian.journal.feature.entries.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveMilestoneBadge
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.SegmentedList
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.resources.R as StringsR

private val DarkCollectionContentColor = Color(0xFF1A1C22)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntryCollectionsRow(
    allCollections: List<JournalCollection>,
    entryCollectionIds: Set<String>,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chipLabelStyle = LocalJournalFonts.current.chipLabel
    val assignedCollections = remember(allCollections, entryCollectionIds) {
        allCollections.filter { it.id in entryCollectionIds }
    }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        assignedCollections.forEach { collection ->
            val containerColor = remember(collection.colorSeedArgb) {
                Color(collection.colorSeedArgb)
            }
            val contentColor = remember(containerColor) {
                collectionContentColorFor(containerColor)
            }
            AssistChip(
                onClick = onOpenSheet,
                leadingIcon = {
                    Icon(
                        imageVector = collection.iconKey.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = collection.name,
                        style = chipLabelStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = containerColor,
                    labelColor = contentColor,
                    leadingIconContentColor = contentColor,
                ),
                border = null,
            )
        }

        AssistChip(
            onClick = onOpenSheet,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.CollectionsBookmark,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            label = {
                Text(
                    text = stringResource(StringsR.string.entries_collections_title),
                    style = chipLabelStyle,
                    maxLines = 1,
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                leadingIconContentColor = MaterialTheme.colorScheme.primary,
            ),
            border = null,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryCollectionsSheet(
    allCollections: List<JournalCollection>,
    entryCollectionIds: Set<String>,
    onToggleCollection: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(StringsR.string.entries_collections_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.entries_collections_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (allCollections.isEmpty()) {
                EmptyCollectionsMessage()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    SegmentedList(items = allCollections) { index, count, collection ->
                        val isSelected = collection.id in entryCollectionIds
                        val badgeColor = remember(collection.colorSeedArgb) {
                            Color(collection.colorSeedArgb)
                        }
                        val badgeContentColor = remember(badgeColor) {
                            collectionContentColorFor(badgeColor)
                        }
                        SegmentedListRow(
                            index = index,
                            count = count,
                            title = collection.name,
                            subtitle = collection.description.ifBlank {
                                formatCollectionEntryCount(collection.entryCount)
                            },
                            selected = isSelected,
                            onClick = { onToggleCollection(collection.id) },
                            leadingContent = {
                                ExpressiveMilestoneBadge(
                                    shapeToken = collection.shapeToken.toExpressiveShapeToken(),
                                    icon = collection.iconKey.toImageVector(),
                                    unlocked = true,
                                    size = 40.dp,
                                    unlockedContainerColor = badgeColor,
                                    unlockedContentColor = badgeContentColor,
                                )
                            },
                            trailingContent = {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = null,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCollectionsMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CollectionsBookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = stringResource(StringsR.string.entries_collections_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(StringsR.string.entries_collections_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun formatCollectionEntryCount(count: Int): String = if (count == 0) {
    stringResource(StringsR.string.entries_collections_count_empty)
} else {
    pluralStringResource(StringsR.plurals.entries_collections_count, count, count)
}

private fun collectionContentColorFor(containerColor: Color): Color =
    if (containerColor.luminance() > 0.45f) DarkCollectionContentColor else Color.White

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

private fun ProfileAvatarShape.toExpressiveShapeToken(): ExpressiveShapeToken = when (this) {
    ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
    ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
    ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
    ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
    ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
    ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
    ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
    ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
}
