package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedList
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.resources.R as StringsR

private data class AddElementOption(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val onSelect: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddElementBottomSheet(
    canAddSong: Boolean,
    onTakePhoto: () -> Unit,
    onPickMedia: () -> Unit,
    onRecordAudio: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenSongPicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    val takePhotoTitle = stringResource(StringsR.string.editor_add_take_photo)
    val pickMediaTitle = stringResource(StringsR.string.editor_add_pick_media)
    val recordAudioTitle = stringResource(StringsR.string.editor_add_record_audio)
    val addSongTitle = stringResource(StringsR.string.editor_add_song)
    val addSongSubtitle = if (canAddSong) {
        stringResource(StringsR.string.editor_add_song_subtitle)
    } else {
        pluralStringResource(
            StringsR.plurals.editor_song_max_reached,
            SongReference.MAX_PER_ENTRY,
            SongReference.MAX_PER_ENTRY,
        )
    }
    val drawTitle = stringResource(StringsR.string.editor_add_draw)
    val healthTitle = stringResource(StringsR.string.editor_add_health)
    val locationTitle = stringResource(StringsR.string.editor_add_location)
    val collectionsTitle = stringResource(StringsR.string.editor_add_collections)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = remember(
        canAddSong,
        takePhotoTitle,
        pickMediaTitle,
        recordAudioTitle,
        addSongTitle,
        addSongSubtitle,
        drawTitle,
        healthTitle,
        locationTitle,
        collectionsTitle,
        onTakePhoto,
        onPickMedia,
        onRecordAudio,
        onOpenDrawing,
        onOpenHealth,
        onOpenLocation,
        onOpenCollections,
        onOpenSongPicker,
    ) {
        listOf(
            AddElementOption(
                id = "take_photo",
                title = takePhotoTitle,
                icon = Icons.Rounded.PhotoCamera,
                onSelect = onTakePhoto,
            ),
            AddElementOption(
                id = "pick_media",
                title = pickMediaTitle,
                icon = Icons.Rounded.AddPhotoAlternate,
                onSelect = onPickMedia,
            ),
            AddElementOption(
                id = "record_audio",
                title = recordAudioTitle,
                icon = Icons.Rounded.Mic,
                onSelect = onRecordAudio,
            ),
            AddElementOption(
                id = "song",
                title = addSongTitle,
                subtitle = addSongSubtitle,
                icon = Icons.Rounded.MusicNote,
                enabled = canAddSong,
                onSelect = onOpenSongPicker,
            ),
            AddElementOption(
                id = "draw",
                title = drawTitle,
                icon = Icons.Rounded.Draw,
                onSelect = onOpenDrawing,
            ),
            AddElementOption(
                id = "health",
                title = healthTitle,
                icon = Icons.Rounded.Favorite,
                onSelect = onOpenHealth,
            ),
            AddElementOption(
                id = "location",
                title = locationTitle,
                icon = Icons.Rounded.LocationOn,
                onSelect = onOpenLocation,
            ),
            AddElementOption(
                id = "collections",
                title = collectionsTitle,
                icon = Icons.Rounded.CollectionsBookmark,
                onSelect = onOpenCollections,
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
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(StringsR.string.editor_add_element_title),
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
            Spacer(modifier = Modifier.height(16.dp))
            SegmentedList(
                items = options,
                modifier = Modifier.fillMaxWidth(),
            ) { index, count, option ->
                SegmentedListRow(
                    index = index,
                    count = count,
                    title = option.title,
                    subtitle = option.subtitle,
                    leadingIcon = option.icon,
                    enabled = option.enabled,
                    onClick = {
                        onDismiss()
                        option.onSelect()
                    },
                )
            }
        }
    }
}
