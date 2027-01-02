package com.chjulian.journal.feature.entries.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.core.richtext.RichBlockType
import com.chjulian.journal.core.richtext.RichMarkdownCodec
import com.chjulian.journal.designsystem.component.AudioAttachmentCard
import com.chjulian.journal.designsystem.component.ContextBadgesRow
import com.chjulian.journal.designsystem.component.EntryBackgroundLayer
import com.chjulian.journal.designsystem.component.EntryBackgroundPreset
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveMediaStrip
import com.chjulian.journal.designsystem.component.ExpressiveMediaViewerDialog
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.MapLibreLocationView
import com.chjulian.journal.designsystem.component.MediaItemUi
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.RichJournalContent
import com.chjulian.journal.designsystem.component.SongReferenceSection
import com.chjulian.journal.designsystem.component.SongReferenceUi
import com.chjulian.journal.designsystem.component.launchExternalMusicUrl
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.i18n.AppErrorMessageResolver
import com.chjulian.journal.designsystem.theme.EntryStyleSurfaceProvider
import com.chjulian.journal.feature.entries.list.toBackgroundPreset
import com.chjulian.journal.feature.entries.list.toFontPreset
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.feature.entries.ui.formatFullEditorialDate
import com.chjulian.journal.feature.entries.ui.formatWordCountLabel
import com.chjulian.journal.feature.entries.ui.localizedLabel
import com.chjulian.journal.feature.entries.ui.resolveAudioAttachments
import com.chjulian.journal.feature.entries.ui.resolveMediaFilePath
import com.chjulian.journal.feature.entries.ui.resolveMediaItems
import com.chjulian.journal.feature.entries.ui.toMediaStripMode
import com.chjulian.journal.resources.R as StringsR
import java.io.File

private val DetailMapShape = RoundedCornerShape(24.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryDetailScreen(
    entryId: String,
    onBack: () -> Unit,
    onEditEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    onMediaClick: ((MediaItemUi) -> Unit)? = null,
    viewModel: EntryDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(entryId) {
        viewModel.loadEntry(entryId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val filesDirPath = remember(context) { context.filesDir.absolutePath }
    var showTrashDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel, snackbarHostState, context) {
        viewModel.events.collect { event ->
            when (event) {
                EntryDetailEvent.MovedToTrash -> onBack()
                is EntryDetailEvent.ShowError -> {
                    val resolvedMessage = event.error?.let {
                        AppErrorMessageResolver.resolve(context, it)
                    } ?: event.message
                    snackbarHostState.showSnackbar(
                        message = resolvedMessage,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    val entryStyle = uiState.entry?.style

    EntryStyleSurfaceProvider(
        fontPreset = (entryStyle?.fontStyle ?: EntryFontStyle.SANS).toFontPreset(),
        colorSeedArgb = entryStyle?.colorTheme?.seedColorArgb,
    ) {
        if (showTrashDialog) {
            ExpressiveConfirmDialog(
                title = stringResource(StringsR.string.entries_trash_dialog_title),
                message = stringResource(StringsR.string.entries_trash_dialog_message),
                confirmLabel = stringResource(StringsR.string.entries_trash_dialog_confirm),
                onConfirm = {
                    showTrashDialog = false
                    viewModel.moveToTrash()
                },
                onDismiss = { showTrashDialog = false },
            )
        }

        if (uiState.showCollectionsSheet && uiState.entry != null) {
            EntryCollectionsSheet(
                allCollections = uiState.allCollections,
                entryCollectionIds = uiState.entryCollectionIds,
                onToggleCollection = viewModel::toggleCollection,
                onDismiss = viewModel::dismissCollectionsSheet,
            )
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            EntryBackgroundLayer(
                preset = (entryStyle?.backgroundStyle ?: EntryBackgroundStyle.NONE).toBackgroundPreset(),
                modifier = Modifier.fillMaxSize(),
            )
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                EntryDetailTopBar(
                    showBackButton = showBackButton,
                    hasEntry = uiState.entry != null,
                    isFavorite = uiState.entry?.isFavorite == true,
                    onBack = onBack,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onRequestTrash = { showTrashDialog = true },
                )
            },
            floatingActionButton = {
                uiState.entry?.let { currentEntry ->
                    MediumFloatingActionButton(
                        onClick = { onEditEntry(currentEntry.id) },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(StringsR.string.entries_action_edit_entry),
                            modifier = Modifier.size(FloatingActionButtonDefaults.MediumIconSize),
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            EntryDetailBody(
                uiState = uiState,
                filesDirPath = filesDirPath,
                contentPadding = innerPadding,
                onBack = onBack,
                onMediaClick = onMediaClick,
                onToggleChecklistItem = viewModel::toggleChecklistItem,
                onOpenCollectionsSheet = viewModel::openCollectionsSheet,
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDetailTopBar(
    showBackButton: Boolean,
    hasEntry: Boolean,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestTrash: () -> Unit,
) {
    TopAppBar(
        title = {},
        navigationIcon = {
            if (showBackButton) {
                ExpressiveTopBarBackButton(onClick = onBack)
            }
        },
        actions = {
            if (hasEntry) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isFavorite) {
                                StringsR.string.entries_action_unfavorite
                            } else {
                                StringsR.string.entries_action_favorite
                            },
                        ),
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onRequestTrash) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(StringsR.string.entries_action_move_to_trash),
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun EntryDetailBody(
    uiState: EntryDetailUiState,
    filesDirPath: String,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onMediaClick: ((MediaItemUi) -> Unit)?,
    onToggleChecklistItem: (blockIndex: Int, checked: Boolean) -> Unit,
    onOpenCollectionsSheet: () -> Unit,
) {
    when {
        uiState.isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveLoadingState(
                    message = stringResource(StringsR.string.entries_detail_loading),
                    contained = true,
                )
            }
        }

        uiState.notFound || uiState.entry == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.FindInPage,
                    title = stringResource(StringsR.string.entries_detail_not_found_title),
                    body = stringResource(StringsR.string.entries_detail_not_found_body),
                    actionLabel = stringResource(StringsR.string.entries_detail_back_to_journal),
                    onAction = onBack,
                )
            }
        }

        else -> {
            EntryEditorialContent(
                entry = uiState.entry,
                mediaLayoutMode = uiState.mediaLayoutMode,
                allCollections = uiState.allCollections,
                entryCollectionIds = uiState.entryCollectionIds,
                filesDirPath = filesDirPath,
                contentPadding = contentPadding,
                onMediaClick = onMediaClick,
                onToggleChecklistItem = onToggleChecklistItem,
                onOpenCollectionsSheet = onOpenCollectionsSheet,
            )
        }
    }
}

@Composable
private fun EntryEditorialContent(
    entry: JournalEntry,
    mediaLayoutMode: MediaLayoutMode,
    allCollections: List<JournalCollection>,
    entryCollectionIds: Set<String>,
    filesDirPath: String,
    contentPadding: PaddingValues,
    onMediaClick: ((MediaItemUi) -> Unit)?,
    onToggleChecklistItem: (blockIndex: Int, checked: Boolean) -> Unit,
    onOpenCollectionsSheet: () -> Unit,
) {
    val formattedDate = remember(entry.createdAtEpochMs) {
        formatFullEditorialDate(entry.createdAtEpochMs)
    }
    val mediaItems = remember(entry.attachments, filesDirPath) {
        resolveMediaItems(entry.attachments, filesDirPath)
    }
    val audioAttachments = remember(entry.attachments) {
        resolveAudioAttachments(entry.attachments)
    }
    val drawingItems = remember(entry.drawings, filesDirPath) {
        entry.drawings.map { drawing ->
            val previewPath = resolveMediaFilePath(filesDirPath, drawing.previewPath)
            MediaItemUi(
                id = drawing.id,
                path = previewPath,
                thumbnailPath = previewPath,
                isVideo = false,
            )
        }
    }
    val songItems = remember(entry.songs, filesDirPath) {
        entry.songs.map { song ->
            SongReferenceUi(
                id = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                providerLabel = song.provider.shortLabel,
                isSpotify = song.provider == MusicProvider.SPOTIFY,
                launchUrl = song.resolveLaunchUrl(),
                artworkFilePath = song.artworkRelativePath
                    ?.takeIf { it.isNotBlank() }
                    ?.let { resolveMediaFilePath(filesDirPath, it) },
            )
        }
    }
    val context = LocalContext.current

    val scrollState = rememberScrollState()
    val topBlurZone = contentPadding.calculateTopPadding()
    var mediaViewerState by remember { mutableStateOf<Pair<List<MediaItemUi>, Int>?>(null) }

    mediaViewerState?.let { (items, initialIndex) ->
        ExpressiveMediaViewerDialog(
            items = items,
            initialIndex = initialIndex,
            onDismiss = { mediaViewerState = null },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlur(
                    blurZoneHeight = topBlurZone,
                    scrollProgress = { scrollState.topScrollProgress() },
                )
                .verticalScroll(scrollState)
                .consumeWindowInsets(contentPadding)
                .padding(contentPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val layoutStyle = entry.style.layoutStyle
            val isCentered = layoutStyle == EntryLayoutStyle.CENTERED
            when (layoutStyle) {
                EntryLayoutStyle.MEDIA_FIRST -> {
                    EntryVisualMediaSection(
                        mediaItems = mediaItems,
                        drawingItems = drawingItems,
                        mediaLayoutMode = mediaLayoutMode,
                        onMediaClick = onMediaClick,
                        onOpenViewer = { items, index -> mediaViewerState = items to index },
                    )
                    EntryHeaderSection(
                        entry = entry,
                        formattedDate = formattedDate,
                        centered = false,
                    )
                }

                EntryLayoutStyle.STANDARD,
                EntryLayoutStyle.CENTERED -> {
                    EntryHeaderSection(
                        entry = entry,
                        formattedDate = formattedDate,
                        centered = isCentered,
                    )
                    EntryVisualMediaSection(
                        mediaItems = mediaItems,
                        drawingItems = drawingItems,
                        mediaLayoutMode = mediaLayoutMode,
                        onMediaClick = onMediaClick,
                        onOpenViewer = { items, index -> mediaViewerState = items to index },
                    )
                }
            }

            if (audioAttachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    audioAttachments.forEach { audio ->
                        val audioPath = remember(filesDirPath, audio.relativePath) {
                            resolveMediaFilePath(filesDirPath, audio.relativePath)
                        }
                        AudioAttachmentCard(
                            filePath = audioPath,
                            durationMs = audio.durationMs,
                        )
                    }
                }
            }

            if (songItems.isNotEmpty()) {
                SongReferenceSection(
                    songs = songItems,
                    editable = false,
                    onOpenSong = { song -> launchExternalMusicUrl(context, song.launchUrl) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val blocks = remember(entry.bodyMarkdown) {
                RichMarkdownCodec.parseMarkdownToBlocks(entry.bodyMarkdown)
            }
            val hasReadableBody = remember(blocks) {
                blocks.any { it.text.isNotBlank() || it.type == RichBlockType.CHECKLIST }
            }
            if (hasReadableBody) {
                RichJournalContent(
                    blocks = blocks,
                    centered = isCentered,
                    onToggleChecklistItem = onToggleChecklistItem,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            entry.location?.let { location ->
                MapLibreLocationView(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    placeName = location.placeName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(DetailMapShape),
                )
            }

            if (entry.tags.isNotEmpty()) {
                DetailTagsRow(tags = entry.tags)
            }

            EntryCollectionsRow(
                allCollections = allCollections,
                entryCollectionIds = entryCollectionIds,
                onOpenSheet = onOpenCollectionsSheet,
            )

            Spacer(modifier = Modifier.height(88.dp))
        }

        ProgressiveTopBarScrim(
            scrimHeight = topBlurZone,
            scrollProgress = { scrollState.topScrollProgress() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun EntryHeaderSection(
    entry: JournalEntry,
    formattedDate: String,
    centered: Boolean,
) {
    EditorialDateAndMoodHeader(
        formattedDate = formattedDate,
        mood = entry.mood,
        wordCount = entry.wordCount,
        centered = centered,
    )

    ContextBadgesRow(
        locationLabel = entry.location?.placeName,
        stepsCount = entry.health?.stepsCount,
        sleepMinutes = entry.health?.sleepMinutes,
        activeMinutes = entry.health?.activeMinutes,
        modifier = Modifier.fillMaxWidth(),
    )

    if (entry.title.isNotBlank()) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
        )
    }
}

@Composable
private fun EntryVisualMediaSection(
    mediaItems: List<MediaItemUi>,
    drawingItems: List<MediaItemUi>,
    mediaLayoutMode: MediaLayoutMode,
    onMediaClick: ((MediaItemUi) -> Unit)?,
    onOpenViewer: (List<MediaItemUi>, Int) -> Unit,
) {
    val stripMode = mediaLayoutMode.toMediaStripMode()
    if (mediaItems.isNotEmpty()) {
        ExpressiveMediaStrip(
            items = mediaItems,
            mode = stripMode,
            onClick = { tapped ->
                onMediaClick?.invoke(tapped)
                val idx = mediaItems.indexOfFirst { it.id == tapped.id }
                if (idx >= 0) onOpenViewer(mediaItems, idx)
            },
        )
    }

    if (drawingItems.isNotEmpty()) {
        ExpressiveMediaStrip(
            items = drawingItems,
            mode = stripMode,
            onClick = { tapped ->
                onMediaClick?.invoke(tapped)
                val idx = drawingItems.indexOfFirst { it.id == tapped.id }
                if (idx >= 0) onOpenViewer(drawingItems, idx)
            },
        )
    }
}

@Composable
private fun EditorialDateAndMoodHeader(
    formattedDate: String,
    mood: Mood?,
    wordCount: Int,
    centered: Boolean,
) {
    val journalFonts = LocalJournalFonts.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = formattedDate.uppercase(),
            style = journalFonts.editorialDate,
            color = MaterialTheme.colorScheme.primary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Row(
            modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                space = 8.dp,
                alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            ),
        ) {
            if (mood != null) {
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            text = "${mood.emoji} ${mood.localizedLabel()}",
                            style = journalFonts.chipLabel,
                            maxLines = 1,
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    border = null,
                )
            }
            if (wordCount > 0) {
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            text = formatWordCountLabel(wordCount),
                            style = journalFonts.chipLabel,
                            maxLines = 1,
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    border = null,
                )
            }
        }
    }
}

@Composable
private fun DetailTagsRow(tags: List<Tag>) {
    val chipLabelStyle = LocalJournalFonts.current.chipLabel
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            SuggestionChip(
                onClick = {},
                label = {
                    Text(
                        text = "#${tag.name}",
                        style = chipLabelStyle,
                        maxLines = 1,
                    )
                },
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = null,
            )
        }
    }
}
