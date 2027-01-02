package com.chjulian.journal.designsystem.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chjulian.journal.resources.R as StringsR
import java.io.File

data class SongReferenceUi(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val providerLabel: String,
    val isSpotify: Boolean,
    val launchUrl: String,
    val artworkFilePath: String?,
)

@Composable
fun SongReferenceSection(
    songs: List<SongReferenceUi>,
    editable: Boolean,
    onOpenSong: (SongReferenceUi) -> Unit,
    modifier: Modifier = Modifier,
    onRemoveSong: ((String) -> Unit)? = null,
) {
    if (songs.isEmpty()) return

    if (songs.size == 1) {
        SingleSongHeroCard(
            song = songs.first(),
            editable = editable,
            onOpen = { onOpenSong(songs.first()) },
            onRemove = onRemoveSong?.let { callback -> { callback(songs.first().id) } },
            modifier = modifier,
        )
    } else {
        SegmentedList(
            items = songs,
            title = stringResource(StringsR.string.ds_music_section_title, songs.size),
            modifier = modifier.fillMaxWidth(),
        ) { index, count, song ->
            SongListRow(
                index = index,
                count = count,
                song = song,
                editable = editable,
                onOpen = { onOpenSong(song) },
                onRemove = onRemoveSong?.let { callback -> { callback(song.id) } },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SingleSongHeroCard(
    song: SongReferenceUi,
    editable: Boolean,
    onOpen: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val subtitle = remember(song.artist, song.album) {
        listOf(song.artist, song.album)
            .filter { it.isNotBlank() }
            .joinToString(separator = " · ")
    }
    val badgeContainerColor = if (song.isSpotify) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeContentColor = if (song.isSpotify) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SongArtworkThumbnail(
                filePath = song.artworkFilePath,
                size = 60.dp,
                cornerRadius = 16.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeContainerColor,
                    contentColor = badgeContentColor,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (song.isSpotify) {
                                Icons.Rounded.QueueMusic
                            } else {
                                Icons.Rounded.PlayCircleOutline
                            },
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = song.providerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editable && onRemove != null) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(StringsR.string.ds_music_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onOpen,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.ds_music_open),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SongListRow(
    index: Int,
    count: Int,
    song: SongReferenceUi,
    editable: Boolean,
    onOpen: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val subtitle = remember(song.artist, song.providerLabel) {
        listOf(song.artist, song.providerLabel)
            .filter { it.isNotBlank() }
            .joinToString(separator = " · ")
    }

    SegmentedListRow(
        index = index,
        count = count,
        title = song.title,
        subtitle = subtitle,
        onClick = onOpen,
        leadingContent = {
            SongArtworkThumbnail(
                filePath = song.artworkFilePath,
                size = 44.dp,
                cornerRadius = 12.dp,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpen) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = stringResource(
                            StringsR.string.ds_music_open_in,
                            song.providerLabel,
                        ),
                    )
                }
                if (editable && onRemove != null) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(StringsR.string.ds_music_remove),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun SongArtworkThumbnail(
    filePath: String?,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val localFile = remember(filePath) {
        filePath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    }
    Surface(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius)),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        if (localFile != null) {
            AsyncImage(
                model = localFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(size * 0.48f),
                )
            }
        }
    }
}

fun launchExternalMusicUrl(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) return false
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
