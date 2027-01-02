package com.chjulian.journal.feature.memories.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.resources.R as StringsR
import java.io.File

private val CollectionCardShape = RoundedCornerShape(24.dp)
private val CoverShape = RoundedCornerShape(16.dp)
private const val CollectionsPerRow = 2

private data class CollectionGridRow(
    val key: String,
    val items: List<CollectionCardUi>,
)

private data class CollectionCardUi(
    val collection: JournalCollection,
    val resolvedCoverPath: String?,
)

@Composable
internal fun MemoriesCollectionsTab(
    tabBar: @Composable () -> Unit,
    collections: List<JournalCollection>,
    filesDir: File,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpenCollection: (JournalCollection) -> Unit,
    onEditCollection: (JournalCollection) -> Unit,
    onCreateCollection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(collections, filesDir) {
        collections
            .map { collection ->
                CollectionCardUi(
                    collection = collection,
                    resolvedCoverPath = resolveMediaFilePath(filesDir, collection.coverMediaPath),
                )
            }
            .chunked(CollectionsPerRow)
            .mapIndexed { index, pair ->
                CollectionGridRow(
                    key = "col_row_${index}_${pair.first().collection.id}",
                    items = pair,
                )
            }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(
            key = "memories_tab_bar",
            contentType = "memories_tab_bar",
        ) {
            tabBar()
        }
        if (rows.isEmpty()) {
            item(
                key = "collections_empty_state",
                contentType = "collections_empty_state",
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.FolderSpecial,
                    title = stringResource(StringsR.string.memories_collections_empty_title),
                    body = stringResource(StringsR.string.memories_collections_empty_body),
                    actionLabel = stringResource(StringsR.string.memories_collection_new),
                    onAction = onCreateCollection,
                )
            }
        } else {
            item(
                key = "collections_header",
                contentType = "collections_header",
            ) {
                Text(
                    text = pluralStringResource(
                        StringsR.plurals.memories_collections_count,
                        collections.size,
                        collections.size,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }

            items(
                items = rows,
                key = { row -> row.key },
                contentType = { "collection_grid_row" },
            ) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.items.forEach { cardUi ->
                        CollectionCard(
                            collection = cardUi.collection,
                            coverPath = cardUi.resolvedCoverPath,
                            onClick = { onOpenCollection(cardUi.collection) },
                            onEdit = { onEditCollection(cardUi.collection) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat((CollectionsPerRow - row.items.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(
    collection: JournalCollection,
    coverPath: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = remember(collection.colorSeedArgb) { Color(collection.colorSeedArgb) }
    val iconTint = remember(accentColor) { collectionContentColor(accentColor) }
    val badgeShape = collection.shapeToken.toExpressiveShapeToken().toMaterialShape()

    Surface(
        onClick = onClick,
        shape = CollectionCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = badgeShape,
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

                FilledTonalIconButton(
                    onClick = onEdit,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(StringsR.string.memories_collection_edit),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (!coverPath.isNullOrBlank()) {
                val coverFile = remember(coverPath) { File(coverPath) }
                AsyncImage(
                    model = coverFile,
                    contentDescription = collection.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(CoverShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (collection.description.isNotBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatEntryCountText(collection.entryCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
