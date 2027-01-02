package com.chjulian.journal.designsystem.component

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val AudioCardShape = RoundedCornerShape(20.dp)
private const val PLAYBACK_POLL_INTERVAL_MS = 200L

private enum class AudioFileStatus {
    CHECKING,
    AVAILABLE,
    MISSING,
}

@Composable
fun AudioAttachmentCard(
    filePath: String,
    durationMs: Long,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val fileStatus by produceState(initialValue = AudioFileStatus.CHECKING, key1 = filePath) {
        value = withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (filePath.isNotBlank() && file.exists() && file.length() > 0L) {
                AudioFileStatus.AVAILABLE
            } else {
                AudioFileStatus.MISSING
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AudioCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        when (fileStatus) {
            AudioFileStatus.CHECKING -> {
                AudioPlaceholderRow(
                    message = stringResource(StringsR.string.ds_audio_loading),
                    onRemove = onRemove,
                )
            }
            AudioFileStatus.MISSING -> {
                AudioPlaceholderRow(
                    message = stringResource(StringsR.string.ds_audio_unavailable),
                    onRemove = onRemove,
                )
            }
            AudioFileStatus.AVAILABLE -> {
                AudioPlayerContent(
                    filePath = filePath,
                    durationMs = durationMs,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun AudioPlayerContent(
    filePath: String,
    durationMs: Long,
    onRemove: (() -> Unit)?,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPlaying by remember(filePath) { mutableStateOf(false) }
    var hasPlaybackError by remember(filePath) { mutableStateOf(false) }
    var positionMs by remember(filePath) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(filePath, durationMs) { mutableLongStateOf(durationMs.coerceAtLeast(0L)) }

    val player = remember(filePath) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(filePath))))
            prepare()
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && totalDurationMs <= 0L && player.duration > 0L) {
                    totalDurationMs = player.duration
                }
                if (playbackState == Player.STATE_ENDED) {
                    player.pause()
                    player.seekTo(0L)
                    positionMs = 0L
                    isPlaying = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                hasPlaybackError = true
                isPlaying = false
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && player.isPlaying) {
                player.pause()
            }
        }

        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            delay(PLAYBACK_POLL_INTERVAL_MS)
        }
    }

    if (hasPlaybackError) {
        AudioPlaceholderRow(
            message = stringResource(StringsR.string.ds_audio_unavailable),
            onRemove = onRemove,
        )
        return
    }

    val safeDurationMs = totalDurationMs.coerceAtLeast(0L)
    val progress = if (safeDurationMs > 0L) {
        (positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    AudioControlsRow(
        isPlaying = isPlaying,
        progressProvider = { progress },
        positionLabel = "${formatAudioDuration(positionMs)} / ${formatAudioDuration(safeDurationMs)}",
        onTogglePlayPause = {
            if (isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                    positionMs = 0L
                }
                player.play()
            }
        },
        onRemove = onRemove,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AudioControlsRow(
    isPlaying: Boolean,
    progressProvider: () -> Float,
    positionLabel: String,
    onTogglePlayPause: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalIconButton(
            onClick = onTogglePlayPause,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) StringsR.string.ds_audio_pause else StringsR.string.ds_audio_play,
                ),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isPlaying) {
                LinearWavyProgressIndicator(
                    progress = progressProvider,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            } else {
                LinearProgressIndicator(
                    progress = progressProvider,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }

            Text(
                text = positionLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(StringsR.string.ds_audio_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AudioPlaceholderRow(
    message: String,
    onRemove: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(StringsR.string.ds_audio_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatAudioDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
