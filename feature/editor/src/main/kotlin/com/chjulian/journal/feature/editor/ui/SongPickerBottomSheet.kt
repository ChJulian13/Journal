package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.SongArtworkThumbnail
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ResolvedSongDraft
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.SongSearchCandidate
import com.chjulian.journal.domain.usecase.MusicUrlBuilder
import com.chjulian.journal.resources.R as StringsR

private enum class SongPickerMode(val labelRes: Int) {
    SEARCH(StringsR.string.editor_song_mode_search),
    LINK(StringsR.string.editor_song_mode_link),
    MANUAL(StringsR.string.editor_song_mode_manual),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SongPickerBottomSheet(
    selectedProvider: MusicProvider,
    searchQuery: String,
    searchResults: List<SongSearchCandidate>,
    previewThumbnails: Map<String, String>,
    isSearching: Boolean,
    isResolvingLink: Boolean,
    isAttaching: Boolean,
    resolvedDraft: ResolvedSongDraft?,
    errorMessage: String?,
    currentSongCount: Int,
    onSelectProvider: (MusicProvider) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onRequestThumbnail: (String) -> Unit,
    onSelectSearchCandidate: (SongSearchCandidate) -> Unit,
    onResolveLink: (String) -> Unit,
    onClearResolvedDraft: () -> Unit,
    onConfirmDraft: (ResolvedSongDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(SongPickerMode.SEARCH) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringsR.string.editor_add_song),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = pluralStringResource(
                            StringsR.plurals.editor_song_count_in_entry,
                            SongReference.MAX_PER_ENTRY,
                            currentSongCount,
                            SongReference.MAX_PER_ENTRY,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

            MusicProviderSelectorRow(
                selectedProvider = selectedProvider,
                enabled = !isAttaching,
                onSelectProvider = onSelectProvider,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SongPickerMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { mode = option },
                        leadingIcon = {
                            Icon(
                                imageVector = when (option) {
                                    SongPickerMode.SEARCH -> Icons.Rounded.Search
                                    SongPickerMode.LINK -> Icons.Rounded.Link
                                    SongPickerMode.MANUAL -> Icons.Rounded.Edit
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text(stringResource(option.labelRes)) },
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            when (mode) {
                SongPickerMode.SEARCH -> SongSearchTabContent(
                    query = searchQuery,
                    results = searchResults,
                    previewThumbnails = previewThumbnails,
                    isSearching = isSearching,
                    isAttaching = isAttaching,
                    provider = selectedProvider,
                    onQueryChanged = onSearchQueryChanged,
                    onRequestThumbnail = onRequestThumbnail,
                    onSelectCandidate = onSelectSearchCandidate,
                )

                SongPickerMode.LINK -> SongLinkTabContent(
                    selectedProvider = selectedProvider,
                    isResolving = isResolvingLink,
                    isAttaching = isAttaching,
                    resolvedDraft = resolvedDraft,
                    onResolveLink = onResolveLink,
                    onClearDraft = onClearResolvedDraft,
                    onConfirmDraft = onConfirmDraft,
                )

                SongPickerMode.MANUAL -> SongManualTabContent(
                    selectedProvider = selectedProvider,
                    isAttaching = isAttaching,
                    onConfirmDraft = onConfirmDraft,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MusicProviderSelectorRow(
    selectedProvider: MusicProvider,
    enabled: Boolean,
    onSelectProvider: (MusicProvider) -> Unit,
) {
    val providers = MusicProvider.entries
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        providers.forEachIndexed { index, provider ->
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                providers.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selectedProvider == provider,
                onCheckedChange = { checked -> if (checked) onSelectProvider(provider) },
                enabled = enabled,
                shapes = shapes,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (provider == MusicProvider.SPOTIFY) {
                        Icons.Rounded.QueueMusic
                    } else {
                        Icons.Rounded.PlayCircleOutline
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = provider.shortLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SongSearchTabContent(
    query: String,
    results: List<SongSearchCandidate>,
    previewThumbnails: Map<String, String>,
    isSearching: Boolean,
    isAttaching: Boolean,
    provider: MusicProvider,
    onQueryChanged: (String) -> Unit,
    onRequestThumbnail: (String) -> Unit,
    onSelectCandidate: (SongSearchCandidate) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChanged,
            label = { Text(stringResource(StringsR.string.editor_song_search_label)) },
            placeholder = { Text(stringResource(StringsR.string.editor_song_search_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (isSearching || isAttaching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
            },
            singleLine = true,
            enabled = !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            query.trim().length < 2 -> {
                Text(
                    text = stringResource(StringsR.string.editor_song_search_hint, provider.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }

            isSearching && results.isEmpty() -> {
                Text(
                    text = stringResource(StringsR.string.editor_song_searching),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }

            results.isEmpty() -> {
                Text(
                    text = stringResource(StringsR.string.editor_song_search_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
                ) {
                    segmentedListItems(
                        items = results,
                        key = { index, item -> "${item.deezerId}_$index" },
                    ) { index, count, candidate ->
                        val thumbUrl = candidate.thumbnailUrl
                        LaunchedEffect(thumbUrl) {
                            if (!thumbUrl.isNullOrBlank() && thumbUrl !in previewThumbnails) {
                                onRequestThumbnail(thumbUrl)
                            }
                        }
                        val subtitle = listOf(candidate.artist, candidate.album)
                            .filter { it.isNotBlank() }
                            .joinToString(separator = " · ")
                        SegmentedListRow(
                            index = index,
                            count = count,
                            title = candidate.title,
                            subtitle = subtitle,
                            enabled = !isAttaching,
                            onClick = { onSelectCandidate(candidate) },
                            leadingContent = {
                                SongArtworkThumbnail(
                                    filePath = thumbUrl?.let { previewThumbnails[it] },
                                    size = 44.dp,
                                    cornerRadius = 12.dp,
                                )
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(StringsR.string.editor_add_song),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SongLinkTabContent(
    selectedProvider: MusicProvider,
    isResolving: Boolean,
    isAttaching: Boolean,
    resolvedDraft: ResolvedSongDraft?,
    onResolveLink: (String) -> Unit,
    onClearDraft: () -> Unit,
    onConfirmDraft: (ResolvedSongDraft) -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    var rawUrl by remember { mutableStateOf("") }
    var draftTitle by remember(resolvedDraft) { mutableStateOf(resolvedDraft?.title.orEmpty()) }
    var draftArtist by remember(resolvedDraft) { mutableStateOf(resolvedDraft?.artist.orEmpty()) }
    var draftAlbum by remember(resolvedDraft) { mutableStateOf(resolvedDraft?.album.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = rawUrl,
            onValueChange = {
                rawUrl = it
                if (resolvedDraft != null) onClearDraft()
            },
            label = { Text(stringResource(StringsR.string.editor_song_link_label)) },
            placeholder = { Text("https://open.spotify.com/track/...") },
            singleLine = true,
            enabled = !isResolving && !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotBlank()) {
                        rawUrl = clip
                        if (MusicUrlBuilder.detectProviderFromUrl(clip) != null) {
                            onResolveLink(clip)
                        }
                    }
                },
                enabled = !isResolving && !isAttaching,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(StringsR.string.editor_song_paste))
            }

            Button(
                onClick = { onResolveLink(rawUrl) },
                enabled = rawUrl.isNotBlank() && !isResolving && !isAttaching,
                modifier = Modifier.weight(1f),
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(StringsR.string.editor_song_fetch_details))
                }
            }
        }

        if (resolvedDraft != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(
                            StringsR.string.editor_song_preview_heading,
                            resolvedDraft.provider.label,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text(stringResource(StringsR.string.editor_song_field_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = draftArtist,
                        onValueChange = { draftArtist = it },
                        label = { Text(stringResource(StringsR.string.editor_song_field_artist)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = draftAlbum,
                        onValueChange = { draftAlbum = it },
                        label = { Text(stringResource(StringsR.string.editor_song_field_album_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onConfirmDraft(
                                resolvedDraft.copy(
                                    title = draftTitle,
                                    artist = draftArtist,
                                    album = draftAlbum,
                                    provider = resolvedDraft.provider,
                                ),
                            )
                        },
                        enabled = draftTitle.isNotBlank() && !isAttaching,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(StringsR.string.editor_song_attach))
                    }
                }
            }
        } else {
            Text(
                text = stringResource(
                    StringsR.string.editor_song_link_detect_hint,
                    selectedProvider.label,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SongManualTabContent(
    selectedProvider: MusicProvider,
    isAttaching: Boolean,
    onConfirmDraft: (ResolvedSongDraft) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var album by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(StringsR.string.editor_song_manual_title)) },
            singleLine = true,
            enabled = !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = artist,
            onValueChange = { artist = it },
            label = { Text(stringResource(StringsR.string.editor_song_field_artist)) },
            singleLine = true,
            enabled = !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = album,
            onValueChange = { album = it },
            label = { Text(stringResource(StringsR.string.editor_song_field_album_optional)) },
            singleLine = true,
            enabled = !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = link,
            onValueChange = { link = it },
            label = { Text(stringResource(StringsR.string.editor_song_manual_link_label)) },
            placeholder = {
                Text(
                    stringResource(
                        StringsR.string.editor_song_manual_link_placeholder,
                        selectedProvider.shortLabel,
                    ),
                )
            },
            singleLine = true,
            enabled = !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Button(
            onClick = {
                onConfirmDraft(
                    ResolvedSongDraft(
                        title = title,
                        artist = artist,
                        album = album,
                        provider = selectedProvider,
                        externalUrl = link,
                    ),
                )
            },
            enabled = title.isNotBlank() && !isAttaching,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(StringsR.string.editor_song_manual_save, selectedProvider.shortLabel))
        }
    }
}
