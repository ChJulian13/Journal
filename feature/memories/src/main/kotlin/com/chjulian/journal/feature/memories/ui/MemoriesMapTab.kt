package com.chjulian.journal.feature.memories.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.MapLibreMultiPinView
import com.chjulian.journal.designsystem.component.MapPinUi
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.domain.model.MapMemoryPin
import com.chjulian.journal.resources.R as StringsR
import java.io.File

private val PreviewCardShape = RoundedCornerShape(24.dp)
private val PreviewThumbShape = RoundedCornerShape(14.dp)

@Composable
internal fun MemoriesMapTab(
    tabBar: @Composable () -> Unit,
    pins: List<MapMemoryPin>,
    selectedPinId: String?,
    filesDir: File,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onSelectPin: (String?) -> Unit,
    onOpenEntry: (String) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pins.isEmpty()) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item(
                key = "memories_tab_bar",
                contentType = "memories_tab_bar",
            ) {
                tabBar()
            }
            item(
                key = "map_empty_state",
                contentType = "map_empty_state",
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.Map,
                    title = stringResource(StringsR.string.memories_map_empty_title),
                    body = stringResource(StringsR.string.memories_map_empty_body),
                    actionLabel = stringResource(StringsR.string.memories_new_entry),
                    onAction = onCreateEntry,
                )
            }
        }
        return
    }

    val untitledLabel = stringResource(StringsR.string.memories_untitled)
    val mapPinsUi = remember(pins, untitledLabel) {
        pins.map { pin ->
            MapPinUi(
                id = pin.entryId,
                title = pin.entryTitle.ifBlank { untitledLabel },
                placeName = pin.placeName,
                latitude = pin.latitude,
                longitude = pin.longitude,
            )
        }
    }

    val selectedPin = remember(pins, selectedPinId) {
        pins.firstOrNull { it.entryId == selectedPinId } ?: pins.first()
    }

    val resolvedThumbnails = remember(pins, filesDir) {
        pins.associate { pin ->
            pin.entryId to resolveMediaFilePath(filesDir, pin.thumbnailPath)
        }
    }

    val mapPlacesSectionTitle = stringResource(StringsR.string.memories_map_places_section, pins.size)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
    ) {
        item(
            key = "memories_tab_bar",
            contentType = "memories_tab_bar",
        ) {
            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                tabBar()
            }
        }
        item(
            key = "memories_map_container",
            contentType = "memories_map_container",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MapLibreMultiPinView(
                    pins = mapPinsUi,
                    selectedPinId = selectedPin.entryId,
                    onSelectPin = { pinId -> onSelectPin(pinId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                )

                AnimatedContent(
                    targetState = selectedPin,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "selected_map_pin_preview",
                ) { pin ->
                    SelectedPinPreviewCard(
                        pin = pin,
                        thumbnailPath = resolvedThumbnails[pin.entryId],
                        onOpenEntry = { onOpenEntry(pin.entryId) },
                    )
                }
            }
        }

        segmentedListItems(
            items = pins,
            key = { _, pin -> "place_${pin.entryId}" },
            contentType = { _, _ -> "map_place_row" },
            sectionTitle = mapPlacesSectionTitle,
            sectionKey = "map_places_header",
        ) { index, count, pin ->
            val isSelected = pin.entryId == selectedPin.entryId
            val placeTitle = pin.placeName.ifBlank {
                pin.entryTitle.ifBlank { stringResource(StringsR.string.memories_map_location_fallback) }
            }
            val subtitle = buildString {
                if (pin.entryTitle.isNotBlank() && pin.placeName.isNotBlank()) {
                    append(pin.entryTitle)
                    append(" · ")
                }
                append(formatShortDate(pin.createdAtEpochMs))
            }
            val thumbPath = resolvedThumbnails[pin.entryId]

            SegmentedListRow(
                index = index,
                count = count,
                title = placeTitle,
                subtitle = subtitle,
                selected = isSelected,
                onClick = { onSelectPin(pin.entryId) },
                leadingContent = {
                    PlaceLeadingBadge(
                        thumbnailPath = thumbPath,
                        isSelected = isSelected,
                    )
                },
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectedPinPreviewCard(
    pin: MapMemoryPin,
    thumbnailPath: String?,
    onOpenEntry: () -> Unit,
) {
    Surface(
        shape = PreviewCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!thumbnailPath.isNullOrBlank()) {
                val thumbFile = remember(thumbnailPath) { File(thumbnailPath) }
                AsyncImage(
                    model = thumbFile,
                    contentDescription = pin.entryTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(PreviewThumbShape),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(PreviewThumbShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = pin.placeName.ifBlank {
                        stringResource(StringsR.string.memories_map_saved_location_fallback)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pin.entryTitle.ifBlank {
                        stringResource(StringsR.string.memories_untitled_entry)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatShortDate(pin.createdAtEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            FilledTonalButton(
                onClick = onOpenEntry,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            ) {
                Text(
                    text = stringResource(StringsR.string.memories_open_entry),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlaceLeadingBadge(
    thumbnailPath: String?,
    isSelected: Boolean,
) {
    if (!thumbnailPath.isNullOrBlank()) {
        val thumbFile = remember(thumbnailPath) { File(thumbnailPath) }
        AsyncImage(
            model = thumbFile,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
