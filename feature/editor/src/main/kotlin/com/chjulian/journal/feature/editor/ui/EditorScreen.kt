package com.chjulian.journal.feature.editor.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.chjulian.journal.resources.R as StringsR
import com.chjulian.journal.core.richtext.InlineStyle
import com.chjulian.journal.designsystem.component.AudioAttachmentCard
import com.chjulian.journal.designsystem.component.ContextBadgesRow
import com.chjulian.journal.designsystem.component.EntryBackgroundLayer
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveMediaStrip
import com.chjulian.journal.designsystem.component.ExpressiveMediaViewerDialog
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.designsystem.component.MediaItemUi
import com.chjulian.journal.designsystem.component.MediaStripMode
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.SongReferenceSection
import com.chjulian.journal.designsystem.component.SongReferenceUi
import com.chjulian.journal.designsystem.component.launchExternalMusicUrl
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.EntryStyleSurfaceProvider
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.feature.editor.EditorEvent
import com.chjulian.journal.feature.editor.EditorUiState
import com.chjulian.journal.feature.editor.EditorViewModel
import com.chjulian.journal.feature.editor.navigation.EditorQuickStartAction
import java.io.File

private const val MAX_MEDIA_PICKER_ITEMS = 10

@Composable
fun EditorScreen(
    entryId: String?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    openPrompts: Boolean = false,
    initialMoodLevel: Int? = null,
    initialTitle: String? = null,
    initialBodyMarkdown: String? = null,
    quickStartAction: EditorQuickStartAction? = null,
    inkDialogContent: (@Composable (existing: InkDrawing?, entryId: String, onSaved: (InkDrawing) -> Unit, onDismiss: () -> Unit) -> Unit)? = null,
    aiSheetContent: (@Composable (entryText: String, onApplyFormatted: (String) -> Unit, onInsertReflection: (String) -> Unit, onDismiss: () -> Unit) -> Unit)? = null,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val baseColorScheme = MaterialTheme.colorScheme
    val snackbarHostState = remember { SnackbarHostState() }
    var previewMediaState by remember { mutableStateOf<Pair<List<MediaItemUi>, Int>?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_MEDIA_PICKER_ITEMS),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.onMediaSelected(uris.map { it.toString() })
    }

    val launchMediaPicker = {
        mediaPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
        )
    }

    LaunchedEffect(entryId, openPrompts, initialMoodLevel, initialTitle, initialBodyMarkdown, quickStartAction) {
        viewModel.initialize(
            entryId = entryId,
            openPrompts = openPrompts,
            initialMoodLevel = initialMoodLevel,
            initialTitle = initialTitle,
            initialBodyMarkdown = initialBodyMarkdown,
            quickStartAction = quickStartAction,
        )
    }

    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) onNavigateBack()
    }

    LaunchedEffect(state.errorMessage, state.errorMessageRes) {
        val message = state.errorMessageRes?.let { context.getString(it) } ?: state.errorMessage
            ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearError()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is EditorEvent.Exit) onNavigateBack()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.saveDraftImmediately() }

    val navigationState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigationState,
        isBackEnabled = state.hasUnsavedChanges,
        onBackCompleted = viewModel::requestExit,
    )

    EntryStyleSurfaceProvider(
        fontPreset = state.entryStyle.fontStyle.toFontPreset(),
        colorSeedArgb = state.entryStyle.colorTheme.seedColorArgb,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            EntryBackgroundLayer(
                preset = state.entryStyle.backgroundStyle.toBackgroundPreset(),
                modifier = Modifier.fillMaxSize(),
            )
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                EditorTopBar(
                    isFavorite = state.isFavorite,
                    isDraftSaved = state.isDraftSavedIndicator,
                    isSaving = state.isSaving,
                    isPersonalizationOpen = state.showPersonalizationSheet,
                    hasCustomStyle = state.entryStyle != EntryStyle(),
                    onCloseClick = viewModel::requestExit,
                    onOpenAi = viewModel::openAiSheet,
                    onOpenPersonalization = viewModel::openPersonalizationSheet,
                    onOpenAddElement = viewModel::openAddElementSheet,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSaveClick = viewModel::save,
                )
            },
        ) { innerPadding ->
            val scrollState = rememberScrollState()
            val layoutDirection = LocalLayoutDirection.current
            val topBlurZone = innerPadding.calculateTopPadding()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                        bottom = innerPadding.calculateBottomPadding(),
                    )
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            ) {
                if (state.isLoading) {
                    ExpressiveLoadingState(
                        message = stringResource(StringsR.string.editor_loading_entry),
                        contained = true,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = topBlurZone),
                    )
                } else {
                    EditorScrollContent(
                        state = state,
                        scrollState = scrollState,
                        topPadding = topBlurZone,
                        onTitleChange = viewModel::updateTitle,
                        onBlockFocused = viewModel::onBlockFocused,
                        onBlockTextChanged = viewModel::onBlockTextChanged,
                        onBlockSelectionChanged = viewModel::onBlockSelectionChanged,
                        onSplitBlock = viewModel::onSplitBlock,
                        onPasteMultiline = viewModel::onPasteMultiline,
                        onBackspaceAtStart = viewModel::onBackspaceAtStart,
                        onToggleChecklistChecked = viewModel::toggleChecklistItem,
                        onConsumeFocusRequest = viewModel::consumeFocusRequest,
                        onTapBelowBlocks = viewModel::focusTrailingBlock,
                        onToggleMoodExpanded = { viewModel.setMoodSheetVisible(!state.showMoodSheet) },
                        onOpenTags = { viewModel.setTagSheetVisible(true) },
                        onSelectMood = viewModel::toggleMood,
                        onRemoveTag = viewModel::removeTag,
                        onRemoveAttachment = viewModel::removeAttachment,
                        onPreviewMedia = { items, index -> previewMediaState = items to index },
                        onEditDrawing = viewModel::openInkDialog,
                        onRemoveDrawing = viewModel::removeDrawing,
                        onOpenLocation = viewModel::openLocationSheet,
                        onOpenHealth = viewModel::openHealthSheet,
                        onRemoveSong = viewModel::removeSong,
                        modifier = Modifier.progressiveTopBlur(
                            blurZoneHeight = topBlurZone,
                            scrollProgress = { scrollState.topScrollProgress() },
                        ),
                    )
                }

                ProgressiveTopBarScrim(
                    scrimHeight = topBlurZone,
                    scrollProgress = { scrollState.topScrollProgress() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 84.dp),
                )

                EditorFloatingToolbar(
                    isBoldActive = InlineStyle.BOLD in state.activeInlineStyles,
                    isItalicActive = InlineStyle.ITALIC in state.activeInlineStyles,
                    activeBlockType = state.focusedBlockType,
                    onToggleInlineStyle = viewModel::toggleInlineStyle,
                    onToggleBlockType = viewModel::toggleBlockType,
                    onOpenPrompts = viewModel::openPromptSheet,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
        }

        EditorOverlaySheets(
            state = state,
            entryText = state.bodyMarkdown,
            defaultColorScheme = baseColorScheme,
            onPickMedia = launchMediaPicker,
            viewModel = viewModel,
            inkDialogContent = inkDialogContent,
            aiSheetContent = aiSheetContent,
        )

        previewMediaState?.let { (items, index) ->
            ExpressiveMediaViewerDialog(
                items = items,
                initialIndex = index,
                onDismiss = { previewMediaState = null },
            )
        }
    }
}

@Composable
private fun EditorOverlaySheets(
    state: EditorUiState,
    entryText: String,
    defaultColorScheme: ColorScheme,
    onPickMedia: () -> Unit,
    viewModel: EditorViewModel,
    inkDialogContent: (@Composable (existing: InkDrawing?, entryId: String, onSaved: (InkDrawing) -> Unit, onDismiss: () -> Unit) -> Unit)?,
    aiSheetContent: (@Composable (entryText: String, onApplyFormatted: (String) -> Unit, onInsertReflection: (String) -> Unit, onDismiss: () -> Unit) -> Unit)?,
) {
    if (state.showAddElementSheet) {
        AddElementBottomSheet(
            canAddSong = state.songs.size < SongReference.MAX_PER_ENTRY,
            onTakePhoto = viewModel::openCamera,
            onPickMedia = onPickMedia,
            onRecordAudio = viewModel::openAudioRecorder,
            onOpenDrawing = { viewModel.openInkDialog(null) },
            onOpenHealth = viewModel::openHealthSheet,
            onOpenLocation = viewModel::openLocationSheet,
            onOpenCollections = viewModel::openCollectionSheet,
            onOpenSongPicker = viewModel::openSongPickerSheet,
            onDismiss = viewModel::dismissAddElementSheet,
        )
    }
    if (state.showSongPickerSheet) {
        SongPickerBottomSheet(
            selectedProvider = state.preferredMusicProvider,
            searchQuery = state.songSearchQuery,
            searchResults = state.songSearchResults,
            previewThumbnails = state.songPreviewThumbnails,
            isSearching = state.isSearchingSongs,
            isResolvingLink = state.isResolvingSongLink,
            isAttaching = state.isAttachingSong,
            resolvedDraft = state.resolvedSongDraft,
            errorMessage = state.songPickerError,
            currentSongCount = state.songs.size,
            onSelectProvider = viewModel::selectPreferredMusicProvider,
            onSearchQueryChanged = viewModel::onSongSearchQueryChanged,
            onRequestThumbnail = viewModel::requestSongPreviewThumbnail,
            onSelectSearchCandidate = viewModel::attachSongFromSearch,
            onResolveLink = viewModel::resolveSongLink,
            onClearResolvedDraft = viewModel::clearResolvedSongDraft,
            onConfirmDraft = viewModel::attachSongFromDraft,
            onDismiss = viewModel::dismissSongPickerSheet,
        )
    }
    if (state.showCollectionSheet) {
        EntryCollectionPickerSheet(
            availableCollections = state.availableCollections,
            selectedCollectionIds = state.selectedCollectionIds,
            onToggleCollection = viewModel::toggleCollection,
            onDismiss = viewModel::dismissCollectionSheet,
        )
    }
    if (state.showPersonalizationSheet) {
        EntryPersonalizationSheet(
            entryStyle = state.entryStyle,
            defaultColorScheme = defaultColorScheme,
            onSelectFontStyle = viewModel::updateFontStyle,
            onSelectColorTheme = viewModel::updateColorTheme,
            onSelectBackgroundStyle = viewModel::updateBackgroundStyle,
            onSelectLayoutStyle = viewModel::updateLayoutStyle,
            onReset = viewModel::resetEntryStyle,
            onDismiss = viewModel::dismissPersonalizationSheet,
        )
    }
    if (state.showTagSheet) {
        EditorTagSheet(
            selectedTags = state.tags,
            availableTags = state.availableTags,
            onAddTag = viewModel::addTag,
            onRemoveTag = viewModel::removeTag,
            onDismiss = { viewModel.setTagSheetVisible(false) },
        )
    }
    if (state.showAudioRecorderSheet) {
        AudioRecorderSheet(
            onAudioSaved = viewModel::onAudioRecorded,
            onDismiss = viewModel::dismissAudioRecorder,
        )
    }
    if (state.showCameraDialog) {
        CameraCaptureDialog(
            defaultSaveToGallery = state.saveCapturedPhotosToGallery,
            onPhotoCaptured = viewModel::onPhotoCaptured,
            onDismiss = viewModel::dismissCamera,
        )
    }
    if (state.showInkDialog && inkDialogContent != null) {
        inkDialogContent(
            state.editingDrawing,
            state.entryId,
            viewModel::onDrawingSaved,
            viewModel::dismissInkDialog,
        )
    }
    if (state.showAiSheet && aiSheetContent != null) {
        val aiReflectionHeading = stringResource(StringsR.string.editor_ai_reflection_heading)
        aiSheetContent(
            entryText,
            viewModel::applyAutoFormattedBody,
            { reflection -> viewModel.insertReflectionBlock(reflection, aiReflectionHeading) },
            viewModel::dismissAiSheet,
        )
    }
    if (state.showLocationSheet) {
        LocationPickerSheet(
            initialLocation = state.location,
            isLoadingLocation = state.isLoadingLocation,
            onFetchCurrentLocation = viewModel::fetchCurrentLocation,
            onSaveLocation = viewModel::setLocation,
            onClearLocation = viewModel::clearLocation,
            onDismiss = viewModel::dismissLocationSheet,
        )
    }
    if (state.showHealthSheet) {
        HealthContextSheet(
            initialHealth = state.health,
            availability = state.healthAvailability,
            isLoadingHealth = state.isLoadingHealth,
            onImportFromConnect = viewModel::importHealthFromConnect,
            onSaveManualHealth = viewModel::saveManualHealth,
            onClearHealth = viewModel::clearHealth,
            onDismiss = viewModel::dismissHealthSheet,
        )
    }
    if (state.showPromptSheet) {
        PromptInspirationSheet(
            suggestedPrompts = state.suggestedPrompts,
            templates = state.templates,
            selectedCategory = state.promptCategoryFilter,
            onSelectCategory = viewModel::filterPromptCategory,
            onRefreshPrompts = viewModel::refreshPrompts,
            onSelectPrompt = viewModel::insertPromptText,
            onDismiss = viewModel::dismissPromptSheet,
        )
    }
}

@Composable
private fun EditorScrollContent(
    state: EditorUiState,
    scrollState: ScrollState,
    topPadding: Dp,
    onTitleChange: (String) -> Unit,
    onBlockFocused: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onBlockTextChanged: (blockId: String, newText: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onBlockSelectionChanged: (blockId: String, selectionStart: Int, selectionEnd: Int) -> Unit,
    onSplitBlock: (blockId: String, textWithoutNewline: String, splitPosition: Int) -> Unit,
    onPasteMultiline: (blockId: String, pastedText: String) -> Unit,
    onBackspaceAtStart: (blockId: String) -> Unit,
    onToggleChecklistChecked: (blockId: String, checked: Boolean) -> Unit,
    onConsumeFocusRequest: (token: Long) -> Unit,
    onTapBelowBlocks: () -> Unit,
    onToggleMoodExpanded: () -> Unit,
    onOpenTags: () -> Unit,
    onSelectMood: (Int?) -> Unit,
    onRemoveTag: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPreviewMedia: (List<MediaItemUi>, Int) -> Unit,
    onEditDrawing: (InkDrawing) -> Unit,
    onRemoveDrawing: (String) -> Unit,
    onOpenLocation: () -> Unit,
    onOpenHealth: () -> Unit,
    onRemoveSong: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val filesDir = context.filesDir
    val songUiItems = remember(state.songs, filesDir) {
        state.songs.map { song -> song.toSongReferenceUi(filesDir) }
    }
    val visualItems = remember(state.attachments, filesDir) {
        state.attachments
            .filter { it.type != MediaType.AUDIO }
            .map { it.toMediaItemUi(filesDir) }
    }
    val drawingItems = remember(state.drawings, filesDir) {
        state.drawings.map { it.toMediaItemUi(filesDir) }
    }
    val drawingsById = remember(state.drawings) {
        state.drawings.associateBy { it.id }
    }
    val audioItems = remember(state.attachments) {
        state.attachments.filter { it.type == MediaType.AUDIO }
    }
    val isCentered = state.entryStyle.layoutStyle == EntryLayoutStyle.CENTERED
    val isMediaFirst = state.entryStyle.layoutStyle == EntryLayoutStyle.MEDIA_FIRST

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = topPadding),
    ) {
        if (isMediaFirst) {
            VisualMediaSection(
                visualItems = visualItems,
                drawingItems = drawingItems,
                onPreviewMedia = onPreviewMedia,
                onRemoveAttachment = onRemoveAttachment,
                onEditDrawing = { item -> drawingsById[item.id]?.let(onEditDrawing) },
                onRemoveDrawing = onRemoveDrawing,
            )
        }

        EditorContentFields(
            title = state.title,
            createdAtEpochMs = state.createdAtEpochMs,
            blocks = state.blocks,
            pendingFocusRequest = state.pendingFocusRequest,
            centeredHeader = isCentered,
            onTitleChange = onTitleChange,
            onBlockFocused = onBlockFocused,
            onBlockTextChanged = onBlockTextChanged,
            onBlockSelectionChanged = onBlockSelectionChanged,
            onSplitBlock = onSplitBlock,
            onPasteMultiline = onPasteMultiline,
            onBackspaceAtStart = onBackspaceAtStart,
            onToggleChecklistChecked = onToggleChecklistChecked,
            onConsumeFocusRequest = onConsumeFocusRequest,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = if (isCentered) Arrangement.Center else Arrangement.Start,
        ) {
            EditorQuickContextPill(
                selectedMood = state.selectedMood,
                isMoodExpanded = state.showMoodSheet,
                tagCount = state.tags.size,
                onToggleMood = onToggleMoodExpanded,
                onOpenTags = onOpenTags,
            )
        }

        EditorMoodRow(
            expanded = state.showMoodSheet,
            selectedMood = state.selectedMood,
            onSelectMood = onSelectMood,
        )

        SelectedTagsStrip(tags = state.tags, onRemoveTag = onRemoveTag)

        if (state.location != null || state.health?.hasData == true) {
            ContextBadgesRow(
                locationLabel = state.location?.placeName,
                stepsCount = state.health?.stepsCount,
                sleepMinutes = state.health?.sleepMinutes,
                activeMinutes = state.health?.activeMinutes,
                onLocationClick = onOpenLocation,
                onHealthClick = onOpenHealth,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }

        if (audioItems.isNotEmpty()) {
            AudioAttachmentsStack(
                audioItems = audioItems,
                filesDir = filesDir,
                onRemoveAttachment = onRemoveAttachment,
            )
        }

        if (songUiItems.isNotEmpty()) {
            SongReferenceSection(
                songs = songUiItems,
                editable = true,
                onOpenSong = { song -> launchExternalMusicUrl(context, song.launchUrl) },
                onRemoveSong = onRemoveSong,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }

        if (!isMediaFirst) {
            VisualMediaSection(
                visualItems = visualItems,
                drawingItems = drawingItems,
                onPreviewMedia = onPreviewMedia,
                onRemoveAttachment = onRemoveAttachment,
                onEditDrawing = { item -> drawingsById[item.id]?.let(onEditDrawing) },
                onRemoveDrawing = onRemoveDrawing,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 160.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTapBelowBlocks,
                ),
        )
        Spacer(modifier = Modifier.height(104.dp))
    }
}

@Composable
private fun VisualMediaSection(
    visualItems: List<MediaItemUi>,
    drawingItems: List<MediaItemUi>,
    onPreviewMedia: (List<MediaItemUi>, Int) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onEditDrawing: (MediaItemUi) -> Unit,
    onRemoveDrawing: (String) -> Unit,
) {
    if (visualItems.isNotEmpty()) {
        ExpressiveMediaStrip(
            items = visualItems,
            mode = MediaStripMode.COMPACT,
            onClick = { tapped ->
                val idx = visualItems.indexOfFirst { it.id == tapped.id }
                if (idx >= 0) onPreviewMedia(visualItems, idx)
            },
            onRemove = onRemoveAttachment,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
    if (drawingItems.isNotEmpty()) {
        Text(
            text = stringResource(StringsR.string.editor_drawings_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        ExpressiveMediaStrip(
            items = drawingItems,
            mode = MediaStripMode.COMPACT,
            onClick = onEditDrawing,
            onRemove = onRemoveDrawing,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AudioAttachmentsStack(
    audioItems: List<MediaAttachment>,
    filesDir: File,
    onRemoveAttachment: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        audioItems.forEach { audio ->
            AudioAttachmentCard(
                filePath = resolveMediaPath(filesDir, audio.relativePath),
                durationMs = audio.durationMs,
                onRemove = { onRemoveAttachment(audio.id) },
            )
        }
    }
}

@Composable
private fun SelectedTagsStrip(
    tags: List<Tag>,
    onRemoveTag: (String) -> Unit,
) {
    if (tags.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            ExpressiveTagChip(
                label = "#${tag.name}",
                selected = true,
                onRemove = { onRemoveTag(tag.name) },
            )
        }
    }
}

private fun MediaAttachment.toMediaItemUi(filesDir: File): MediaItemUi = MediaItemUi(
    id = id,
    path = resolveMediaPath(filesDir, relativePath),
    thumbnailPath = thumbnailPath?.let { resolveMediaPath(filesDir, it) },
    isVideo = type == MediaType.VIDEO,
)

private fun InkDrawing.toMediaItemUi(filesDir: File): MediaItemUi = MediaItemUi(
    id = id,
    path = resolveMediaPath(filesDir, previewPath),
    thumbnailPath = resolveMediaPath(filesDir, previewPath),
    isVideo = false,
)

private fun SongReference.toSongReferenceUi(filesDir: File): SongReferenceUi = SongReferenceUi(
    id = id,
    title = title,
    artist = artist,
    album = album,
    providerLabel = provider.shortLabel,
    isSpotify = provider == MusicProvider.SPOTIFY,
    launchUrl = resolveLaunchUrl(),
    artworkFilePath = artworkRelativePath?.takeIf { it.isNotBlank() }?.let {
        resolveMediaPath(filesDir, it)
    },
)

private fun resolveMediaPath(filesDir: File, path: String): String {
    val file = File(path)
    return if (file.isAbsolute) path else File(filesDir, "media/$path").absolutePath
}
