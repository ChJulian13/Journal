package com.chjulian.journal.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedList
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.resources.R as StringsR

private data class StorageCategoryUi(
    val id: String,
    val label: String,
    val subtitle: String,
    val bytes: Long,
    val color: Color,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StorageBreakdownSheet(
    storage: StorageBreakdown,
    onOpenTrash: () -> Unit,
    onOpenDataExport: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val imagesLabel = stringResource(StringsR.string.profile_storage_photos)
    val imagesSubtitle = if (storage.imagesCount == 0) {
        stringResource(StringsR.string.profile_storage_files_zero)
    } else {
        pluralStringResource(StringsR.plurals.profile_storage_files_count, storage.imagesCount, storage.imagesCount)
    }
    val videosLabel = stringResource(StringsR.string.profile_storage_videos)
    val videosSubtitle = if (storage.videosCount == 0) {
        stringResource(StringsR.string.profile_storage_files_zero)
    } else {
        pluralStringResource(StringsR.plurals.profile_storage_files_count, storage.videosCount, storage.videosCount)
    }
    val audioLabel = stringResource(StringsR.string.profile_storage_audio)
    val audioSubtitle = if (storage.audioCount == 0) {
        stringResource(StringsR.string.profile_storage_audio_zero)
    } else {
        pluralStringResource(StringsR.plurals.profile_storage_audio_count, storage.audioCount, storage.audioCount)
    }
    val drawingsLabel = stringResource(StringsR.string.profile_storage_drawings)
    val drawingsSubtitle = if (storage.drawingsCount == 0) {
        stringResource(StringsR.string.profile_storage_drawings_zero)
    } else {
        pluralStringResource(StringsR.plurals.profile_storage_drawings_count, storage.drawingsCount, storage.drawingsCount)
    }
    val profileLabel = stringResource(StringsR.string.profile_storage_profile)
    val profileSubtitle = stringResource(
        if (storage.profileBytes > 0L) {
            StringsR.string.profile_storage_profile_has_photo
        } else {
            StringsR.string.profile_storage_profile_no_photo
        },
    )

    val categories = remember(
        storage,
        colorScheme,
        imagesLabel,
        imagesSubtitle,
        videosLabel,
        videosSubtitle,
        audioLabel,
        audioSubtitle,
        drawingsLabel,
        drawingsSubtitle,
        profileLabel,
        profileSubtitle,
    ) {
        listOf(
            StorageCategoryUi(
                id = "images",
                label = imagesLabel,
                subtitle = imagesSubtitle,
                bytes = storage.imagesBytes,
                color = colorScheme.primary,
                icon = Icons.Rounded.Photo,
            ),
            StorageCategoryUi(
                id = "videos",
                label = videosLabel,
                subtitle = videosSubtitle,
                bytes = storage.videosBytes,
                color = colorScheme.secondary,
                icon = Icons.Rounded.Videocam,
            ),
            StorageCategoryUi(
                id = "audio",
                label = audioLabel,
                subtitle = audioSubtitle,
                bytes = storage.audioBytes,
                color = colorScheme.tertiary,
                icon = Icons.Rounded.GraphicEq,
            ),
            StorageCategoryUi(
                id = "drawings",
                label = drawingsLabel,
                subtitle = drawingsSubtitle,
                bytes = storage.drawingsBytes,
                color = colorScheme.primaryContainer,
                icon = Icons.Rounded.Brush,
            ),
            StorageCategoryUi(
                id = "profile",
                label = profileLabel,
                subtitle = profileSubtitle,
                bytes = storage.profileBytes,
                color = colorScheme.outline,
                icon = Icons.Rounded.Person,
            ),
        )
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StorageTotalHeader(totalBytes = storage.totalBytes)

            StorageSegmentedBar(
                categories = categories,
                totalBytes = storage.totalBytes,
            )

            SegmentedList(
                items = categories,
                title = stringResource(StringsR.string.profile_storage_breakdown_title),
            ) { index, count, item ->
                SegmentedListRow(
                    index = index,
                    count = count,
                    title = item.label,
                    subtitle = item.subtitle,
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(item.color.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    trailingContent = {
                        Text(
                            text = formatBytes(item.bytes),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = {},
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenTrash()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(StringsR.string.profile_trash_title))
                }
                Button(
                    onClick = {
                        onDismiss()
                        onOpenDataExport()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(StringsR.string.profile_storage_export_backup))
                }
            }
        }
    }
}

@Composable
private fun StorageTotalHeader(totalBytes: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(StringsR.string.profile_storage_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatBytes(totalBytes),
            style = LocalJournalFonts.current.heroMetric,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageSegmentedBar(
    categories: List<StorageCategoryUi>,
    totalBytes: Long,
) {
    val nonEmpty = remember(categories) { categories.filter { it.bytes > 0L } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            if (totalBytes > 0L && nonEmpty.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    nonEmpty.forEach { category ->
                        val fraction = (category.bytes.toFloat() / totalBytes.toFloat())
                            .coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(fraction)
                                .fillMaxHeight()
                                .background(category.color),
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { category ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(category.color),
                    )
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
