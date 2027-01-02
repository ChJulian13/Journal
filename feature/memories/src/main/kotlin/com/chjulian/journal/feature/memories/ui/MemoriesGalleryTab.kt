package com.chjulian.journal.feature.memories.ui

import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveMediaViewerDialog
import com.chjulian.journal.designsystem.component.MediaItemUi
import com.chjulian.journal.domain.model.GalleryMemoryItem
import com.chjulian.journal.feature.memories.GalleryMediaFilter
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val GalleryThumbShape = RoundedCornerShape(14.dp)
private val GalleryGridSpacing = 5.dp
private val TargetRowHeight = 148.dp
private val MinRowHeight = 104.dp
private val MaxRowHeight = 216.dp
private val TrailingRowDefaultHeight = 160.dp
private const val MinAspectRatio = 0.55f
private const val MaxAspectRatio = 2.2f
private const val TrailingStretchThreshold = 0.68f

private data class GalleryMonthGroup(
    val key: String,
    val title: String,
    val rows: List<GalleryJustifiedRow>,
)

private data class GalleryJustifiedRow(
    val key: String,
    val items: List<MeasuredGalleryItem>,
    val heightDp: Dp,
    val isJustified: Boolean,
)

private data class IndexedGalleryItem(
    val item: GalleryMemoryItem,
    val resolvedPath: String,
    val resolvedThumbPath: String,
    val viewerIndex: Int,
)

private data class MeasuredGalleryItem(
    val indexed: IndexedGalleryItem,
    val aspectRatio: Float,
)

@Composable
internal fun MemoriesGalleryTab(
    tabBar: @Composable () -> Unit,
    items: List<GalleryMemoryItem>,
    activeFilter: GalleryMediaFilter,
    filesDir: File,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onSelectFilter: (GalleryMediaFilter) -> Unit,
    onOpenEntry: (String) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val filteredItems = remember(items, activeFilter) {
        when (activeFilter) {
            GalleryMediaFilter.ALL -> items
            GalleryMediaFilter.PHOTOS -> items.filter { !it.isVideo && !it.isDrawing }
            GalleryMediaFilter.VIDEOS -> items.filter { it.isVideo }
            GalleryMediaFilter.DRAWINGS -> items.filter { it.isDrawing }
        }
    }

    val indexedItems = remember(filteredItems, filesDir) {
        filteredItems.mapIndexed { index, item ->
            val mainPath = resolveMediaFilePath(filesDir, item.path).orEmpty()
            val thumbPath = resolveMediaFilePath(filesDir, item.thumbnailPath ?: item.path).orEmpty()
            IndexedGalleryItem(
                item = item,
                resolvedPath = mainPath,
                resolvedThumbPath = thumbPath,
                viewerIndex = index,
            )
        }
    }

    val aspectRatios by produceState<Map<String, Float>>(
        initialValue = emptyMap(),
        key1 = indexedItems,
    ) {
        value = withContext(Dispatchers.IO) {
            indexedItems.associate { indexed ->
                val pathToMeasure = resolveBestReadableFile(
                    thumbPath = indexed.resolvedThumbPath,
                    mainPath = indexed.resolvedPath,
                    isVideo = indexed.item.isVideo,
                )?.absolutePath
                indexed.item.id to measureImageAspectRatio(pathToMeasure)
            }
        }
    }

    val viewerItems = remember(indexedItems) {
        indexedItems.map { indexed ->
            MediaItemUi(
                id = indexed.item.id,
                path = indexed.resolvedPath,
                thumbnailPath = indexed.resolvedThumbPath,
                isVideo = indexed.item.isVideo,
            )
        }
    }
    val entryIdByItemId = remember(indexedItems) {
        indexedItems.associate { it.item.id to it.item.entryId }
    }

    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalInsets = contentPadding.calculateStartPadding(layoutDirection) +
            contentPadding.calculateEndPadding(layoutDirection)
        val availableWidthDp = (maxWidth - horizontalInsets).coerceAtLeast(200.dp)

        val locale = Locale.getDefault()
        val monthGroups = remember(indexedItems, aspectRatios, availableWidthDp, locale) {
            buildMonthGroups(
                indexedItems = indexedItems,
                aspectRatios = aspectRatios,
                availableWidthDp = availableWidthDp,
                locale = locale,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(GalleryGridSpacing),
        ) {
            item(
                key = "memories_tab_bar",
                contentType = "memories_tab_bar",
            ) {
                tabBar()
            }
            item(
                key = "gallery_filter_row",
                contentType = "gallery_filter_row",
            ) {
                GalleryFilterRow(
                    activeFilter = activeFilter,
                    onSelectFilter = onSelectFilter,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            if (monthGroups.isEmpty()) {
                item(
                    key = "gallery_empty_state",
                    contentType = "gallery_empty_state",
                ) {
                    val (titleRes, bodyRes) = when (activeFilter) {
                        GalleryMediaFilter.ALL ->
                            StringsR.string.memories_gallery_empty_all_title to
                                StringsR.string.memories_gallery_empty_all_body
                        GalleryMediaFilter.PHOTOS ->
                            StringsR.string.memories_gallery_empty_photos_title to
                                StringsR.string.memories_gallery_empty_photos_body
                        GalleryMediaFilter.VIDEOS ->
                            StringsR.string.memories_gallery_empty_videos_title to
                                StringsR.string.memories_gallery_empty_videos_body
                        GalleryMediaFilter.DRAWINGS ->
                            StringsR.string.memories_gallery_empty_drawings_title to
                                StringsR.string.memories_gallery_empty_drawings_body
                    }
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = stringResource(titleRes),
                        body = stringResource(bodyRes),
                        actionLabel = if (activeFilter == GalleryMediaFilter.ALL) {
                            stringResource(StringsR.string.memories_new_entry)
                        } else {
                            null
                        },
                        onAction = if (activeFilter == GalleryMediaFilter.ALL) onCreateEntry else null,
                    )
                }
            } else {
                monthGroups.forEach { group ->
                    item(
                        key = group.key,
                        contentType = "gallery_month_header",
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                    }

                    items(
                        items = group.rows,
                        key = { row -> row.key },
                        contentType = { "gallery_grid_row" },
                    ) { row ->
                        GalleryJustifiedThumbnailRow(
                            row = row,
                            onOpenViewer = { viewerStartIndex = it },
                        )
                    }
                }
            }
        }
    }

    viewerStartIndex?.let { index ->
        if (viewerItems.isNotEmpty()) {
            ExpressiveMediaViewerDialog(
                items = viewerItems,
                initialIndex = index,
                onDismiss = { viewerStartIndex = null },
                bottomActionLabel = stringResource(StringsR.string.memories_view_entry),
                onBottomAction = { mediaItem ->
                    entryIdByItemId[mediaItem.id]?.let { entryId ->
                        viewerStartIndex = null
                        onOpenEntry(entryId)
                    }
                },
            )
        }
    }
}

private fun buildMonthGroups(
    indexedItems: List<IndexedGalleryItem>,
    aspectRatios: Map<String, Float>,
    availableWidthDp: Dp,
    locale: Locale,
): List<GalleryMonthGroup> {
    val targetAspectSum = (availableWidthDp.value / TargetRowHeight.value).coerceAtLeast(1.8f)
    val baseMaxItems = if (availableWidthDp > 560.dp) 5 else 3

    return indexedItems
        .groupBy { toYearMonth(it.item.createdAtEpochMs) }
        .entries
        .sortedByDescending { it.key }
        .map { (yearMonth, monthItems) ->
            val measured = monthItems.map { indexed ->
                val ratio = (aspectRatios[indexed.item.id] ?: 1f)
                    .coerceIn(MinAspectRatio, MaxAspectRatio)
                MeasuredGalleryItem(indexed = indexed, aspectRatio = ratio)
            }
            val rows = buildJustifiedRows(
                yearMonthKey = yearMonth.toString(),
                items = measured,
                availableWidthDp = availableWidthDp,
                targetAspectSum = targetAspectSum,
                baseMaxItems = baseMaxItems,
            )
            GalleryMonthGroup(
                key = "month_$yearMonth",
                title = formatMonthYear(yearMonth, locale),
                rows = rows,
            )
        }
}

private fun buildJustifiedRows(
    yearMonthKey: String,
    items: List<MeasuredGalleryItem>,
    availableWidthDp: Dp,
    targetAspectSum: Float,
    baseMaxItems: Int,
): List<GalleryJustifiedRow> {
    val rows = mutableListOf<GalleryJustifiedRow>()
    val currentRow = mutableListOf<MeasuredGalleryItem>()
    var aspectSum = 0f

    fun flushRow(isTrailing: Boolean) {
        if (currentRow.isEmpty()) return
        val count = currentRow.size
        val spacingTotal = GalleryGridSpacing * (count - 1).coerceAtLeast(0)
        val rowItems = currentRow.toList()
        val rowKey = "row_${yearMonthKey}_${rows.size}_${rowItems.first().indexed.item.id}"

        val isShortTrailing = isTrailing && aspectSum < targetAspectSum * TrailingStretchThreshold
        if (isShortTrailing) {
            val rowHeight = if (count == 1 && rowItems.first().aspectRatio > 1.35f) {
                (availableWidthDp / rowItems.first().aspectRatio).coerceIn(MinRowHeight, 200.dp)
            } else {
                TrailingRowDefaultHeight
            }
            rows.add(
                GalleryJustifiedRow(
                    key = rowKey,
                    items = rowItems,
                    heightDp = rowHeight,
                    isJustified = false,
                ),
            )
        } else {
            val rawHeight = (availableWidthDp - spacingTotal) / aspectSum.coerceAtLeast(0.5f)
            rows.add(
                GalleryJustifiedRow(
                    key = rowKey,
                    items = rowItems,
                    heightDp = rawHeight.coerceIn(MinRowHeight, MaxRowHeight),
                    isJustified = true,
                ),
            )
        }
        currentRow.clear()
        aspectSum = 0f
    }

    for (item in items) {
        currentRow.add(item)
        aspectSum += item.aspectRatio
        val hasOnlyNarrowPortraits = currentRow.all { it.aspectRatio < 0.8f }
        val effectiveMaxItems = if (hasOnlyNarrowPortraits && baseMaxItems == 3) 4 else baseMaxItems
        if (aspectSum >= targetAspectSum || currentRow.size >= effectiveMaxItems) {
            flushRow(isTrailing = false)
        }
    }
    flushRow(isTrailing = true)
    return rows
}

@Composable
private fun GalleryFilterRow(
    activeFilter: GalleryMediaFilter,
    onSelectFilter: (GalleryMediaFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GalleryMediaFilter.entries.forEach { filter ->
            FilterChip(
                selected = activeFilter == filter,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = stringResource(filter.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun GalleryJustifiedThumbnailRow(
    row: GalleryJustifiedRow,
    onOpenViewer: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(GalleryGridSpacing),
    ) {
        row.items.forEach { measured ->
            val tileModifier = if (row.isJustified) {
                Modifier
                    .weight(measured.aspectRatio)
                    .height(row.heightDp)
            } else {
                Modifier
                    .width(row.heightDp * measured.aspectRatio)
                    .height(row.heightDp)
            }
            GalleryThumbnailTile(
                indexed = measured.indexed,
                onClick = { onOpenViewer(measured.indexed.viewerIndex) },
                modifier = tileModifier,
            )
        }
    }
}

@Composable
private fun GalleryThumbnailTile(
    indexed: IndexedGalleryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modelFile = remember(indexed.resolvedThumbPath, indexed.resolvedPath, indexed.item.isVideo) {
        resolveBestReadableFile(
            thumbPath = indexed.resolvedThumbPath,
            mainPath = indexed.resolvedPath,
            isVideo = indexed.item.isVideo,
        )
    }

    Box(
        modifier = modifier
            .clip(GalleryThumbShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        if (modelFile != null) {
            AsyncImage(
                model = modelFile,
                contentDescription = indexed.item.entryTitle.ifBlank {
                    stringResource(StringsR.string.memories_gallery_item_cd)
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (indexed.item.isVideo || indexed.item.isDrawing) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (indexed.item.isVideo) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.Rounded.Brush
                        },
                        contentDescription = stringResource(
                            if (indexed.item.isVideo) {
                                StringsR.string.memories_gallery_video_cd
                            } else {
                                StringsR.string.memories_gallery_drawing_cd
                            },
                        ),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

private fun resolveBestReadableFile(
    thumbPath: String,
    mainPath: String,
    isVideo: Boolean,
): File? {
    val thumbFile = thumbPath.takeIf { it.isNotBlank() }?.let(::File)
    if (thumbFile != null && thumbFile.exists() && thumbFile.length() > 0L) {
        return thumbFile
    }
    if (!isVideo) {
        val mainFile = mainPath.takeIf { it.isNotBlank() }?.let(::File)
        if (mainFile != null && mainFile.exists() && mainFile.length() > 0L) {
            return mainFile
        }
    }
    return null
}

private fun measureImageAspectRatio(filePath: String?): Float {
    if (filePath.isNullOrBlank()) return 1f
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        val rawWidth = bounds.outWidth
        val rawHeight = bounds.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return@runCatching 1f

        val orientation = runCatching {
            ExifInterface(filePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE

        val width = if (rotated) rawHeight else rawWidth
        val height = if (rotated) rawWidth else rawHeight
        (width.toFloat() / height.toFloat()).coerceIn(MinAspectRatio, MaxAspectRatio)
    }.getOrDefault(1f)
}
