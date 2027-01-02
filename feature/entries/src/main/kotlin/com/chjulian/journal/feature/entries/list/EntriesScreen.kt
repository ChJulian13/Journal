package com.chjulian.journal.feature.entries.list

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.chjulian.journal.designsystem.component.ExpressiveAvatar
import com.chjulian.journal.designsystem.component.ExpressiveAvatarKind
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.expressiveAvatarIconForKey
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.i18n.AppErrorMessageResolver
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.feature.entries.ui.resolveMediaFilePath
import com.chjulian.journal.resources.R as StringsR

const val ENTRIES_FAB_MENU_SCRIM_ALPHA = 0.32f

enum class EntryQuickAction {
    TEXT,
    AUDIO,
    CHECKLIST,
    PHOTO,
    DRAWING,
}

private data class QuickFabMenuItemSpec(
    val action: EntryQuickAction,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val QUICK_FAB_ITEMS = listOf(
    QuickFabMenuItemSpec(EntryQuickAction.DRAWING, StringsR.string.entries_quick_drawing, Icons.Rounded.Draw),
    QuickFabMenuItemSpec(EntryQuickAction.PHOTO, StringsR.string.entries_quick_photo, Icons.Rounded.PhotoCamera),
    QuickFabMenuItemSpec(EntryQuickAction.CHECKLIST, StringsR.string.entries_quick_checklist, Icons.Rounded.CheckBox),
    QuickFabMenuItemSpec(EntryQuickAction.AUDIO, StringsR.string.entries_quick_audio, Icons.Rounded.Mic),
    QuickFabMenuItemSpec(EntryQuickAction.TEXT, StringsR.string.entries_quick_text, Icons.Rounded.EditNote),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntriesScreen(
    onEntryClick: (String) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateEntryWithAction: (EntryQuickAction) -> Unit = { onCreateEntry() },
    selectedEntryId: String? = null,
    onEditEntry: (String) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    initialEpochDayFilter: Long? = null,
    onEpochDayFilterConsumed: () -> Unit = {},
    initialFavoritesFilter: Boolean = false,
    initialDraftsFilter: Boolean = false,
    onQuickFilterConsumed: () -> Unit = {},
    onOpenTrash: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    fabMenuExpanded: Boolean? = null,
    onFabMenuExpandedChange: ((Boolean) -> Unit)? = null,
    onScrimBoundsInRootChanged: ((IntRect) -> Unit)? = null,
    onExternalOverlayActiveChange: ((Boolean) -> Unit)? = null,
    externalOverlayDismissToken: Int = 0,
    viewModel: EntriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val staggeredGridState = rememberLazyStaggeredGridState()
    val context = LocalContext.current
    val density = LocalDensity.current
    val filesDirPath = remember(context) { context.filesDir.absolutePath }
    var internalFabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var activeRadialTarget by remember { mutableStateOf<Pair<JournalEntry, IntRect>?>(null) }
    var rootOriginInWindow by remember { mutableStateOf(IntOffset.Zero) }
    val isFabMenuExpanded = fabMenuExpanded ?: internalFabMenuExpanded
    val setFabMenuExpanded: (Boolean) -> Unit = { expanded ->
        if (expanded) {
            activeRadialTarget = null
        }
        if (onFabMenuExpandedChange != null) {
            onFabMenuExpandedChange(expanded)
        } else {
            internalFabMenuExpanded = expanded
        }
    }

    LaunchedEffect(uiState.entriesLayoutMode) {
        if (uiState.entriesLayoutMode != EntriesLayoutMode.MASONRY) {
            activeRadialTarget = null
        }
    }

    LaunchedEffect(staggeredGridState.isScrollInProgress) {
        if (staggeredGridState.isScrollInProgress && activeRadialTarget != null) {
            activeRadialTarget = null
        }
    }

    LaunchedEffect(externalOverlayDismissToken) {
        if (externalOverlayDismissToken > 0) {
            activeRadialTarget = null
        }
    }

    LaunchedEffect(activeRadialTarget != null) {
        onExternalOverlayActiveChange?.invoke(activeRadialTarget != null)
    }

    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = isFabMenuExpanded || activeRadialTarget != null,
        onBackCompleted = {
            if (activeRadialTarget != null) {
                activeRadialTarget = null
            } else {
                setFabMenuExpanded(false)
            }
        },
    )

    LaunchedEffect(initialEpochDayFilter) {
        if (initialEpochDayFilter != null) {
            viewModel.filterByEpochDay(initialEpochDayFilter)
            onEpochDayFilterConsumed()
        }
    }

    LaunchedEffect(initialFavoritesFilter, initialDraftsFilter) {
        if (initialFavoritesFilter || initialDraftsFilter) {
            viewModel.applyQuickFilter(
                favoritesOnly = initialFavoritesFilter,
                draftsOnly = initialDraftsFilter,
            )
            onQuickFilterConsumed()
        }
    }

    LaunchedEffect(viewModel, snackbarHostState, context) {
        viewModel.events.collect { event ->
            when (event) {
                is EntriesEvent.ShowUndoTrash -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(event.messageRes),
                        actionLabel = context.getString(StringsR.string.entries_action_undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoTrash(event.entryId)
                    }
                }

                is EntriesEvent.ShowError -> {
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

    val motionScheme = MaterialTheme.motionScheme
    val topScrollProgressProvider: () -> Float = {
        if (uiState.entriesLayoutMode == EntriesLayoutMode.MASONRY) {
            staggeredGridState.topScrollProgress()
        } else {
            listState.topScrollProgress()
        }
    }
    val safeTopPx = with(density) {
        WindowInsets.safeDrawing.getTop(density)
    }
    val safeBottomPx = with(density) {
        WindowInsets.safeDrawing.getBottom(density)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                val rect = IntRect(
                    left = bounds.left.roundToInt(),
                    top = bounds.top.roundToInt(),
                    right = bounds.right.roundToInt(),
                    bottom = bounds.bottom.roundToInt(),
                )
                val origin = IntOffset(rect.left, rect.top)
                if (rootOriginInWindow != origin) {
                    rootOriginInWindow = origin
                }
                onScrimBoundsInRootChanged?.invoke(rect)
            },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(StringsR.string.entries_search_cd),
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "Journal",
                            style = LocalJournalFonts.current.topBarBrand,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    actions = {
                        ProfileAvatarButton(
                            userProfile = uiState.userProfile,
                            filesDirPath = filesDirPath,
                            onClick = onOpenProfile,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                )
            },
        ) { innerPadding ->
            val topBlurZone = innerPadding.calculateTopPadding()
            Box(modifier = Modifier.fillMaxSize()) {
                EntriesFeedList(
                    uiState = uiState,
                    filesDirPath = filesDirPath,
                    listState = listState,
                    staggeredGridState = staggeredGridState,
                    contentPadding = innerPadding,
                    selectedEntryId = selectedEntryId,
                    activeRadialEntryId = activeRadialTarget?.first?.id,
                    onToggleFavorites = viewModel::toggleFavoritesOnly,
                    onToggleWithAttachments = viewModel::toggleWithAttachmentsOnly,
                    onToggleDrafts = viewModel::toggleDraftsOnly,
                    onToggleMood = viewModel::toggleMood,
                    onToggleTag = viewModel::toggleTag,
                    onClearDayFilter = viewModel::clearDayFilter,
                    onClearFilters = viewModel::clearFilters,
                    onEntryClick = onEntryClick,
                    onEditEntry = onEditEntry,
                    onDeleteEntry = viewModel::moveToTrash,
                    onToggleEntryFavorite = viewModel::toggleFavorite,
                    onCreateEntry = onCreateEntry,
                    onMasonryCardLongPress = { entry, bounds ->
                        if (isFabMenuExpanded) {
                            setFabMenuExpanded(false)
                        }
                        activeRadialTarget = entry to bounds
                    },
                    modifier = Modifier.progressiveTopBlur(
                        blurZoneHeight = topBlurZone,
                        scrollProgress = topScrollProgressProvider,
                    ),
                )
                ProgressiveTopBarScrim(
                    scrimHeight = topBlurZone,
                    scrollProgress = topScrollProgressProvider,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }

        val closeCreateMenuLabel = stringResource(StringsR.string.entries_close_create_menu)
        val createEntryLabel = stringResource(StringsR.string.entries_create_entry_cd)
        AnimatedVisibility(
            visible = isFabMenuExpanded,
            enter = fadeIn(motionScheme.defaultEffectsSpec()),
            exit = fadeOut(motionScheme.defaultEffectsSpec()),
            modifier = Modifier.fillMaxSize(),
        ) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = ENTRIES_FAB_MENU_SCRIM_ALPHA))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClickLabel = closeCreateMenuLabel,
                        onClick = { setFabMenuExpanded(false) },
                    ),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            horizontalAlignment = Alignment.End,
        ) {
            FloatingActionButtonMenu(
                expanded = isFabMenuExpanded,
                button = {
                    ToggleFloatingActionButton(
                        checked = isFabMenuExpanded,
                        onCheckedChange = { setFabMenuExpanded(it) },
                        containerSize = ToggleFloatingActionButtonDefaults.containerSize(
                            initialSize = 80.dp,
                            finalSize = 80.dp,
                        ),
                        containerCornerRadius = ToggleFloatingActionButtonDefaults.containerCornerRadius(
                            initialSize = 20.dp,
                            finalSize = 40.dp,
                        ),
                        containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                            initialColor = MaterialTheme.colorScheme.primaryContainer,
                            finalColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.semantics {
                            contentDescription = if (isFabMenuExpanded) {
                                closeCreateMenuLabel
                            } else {
                                createEntryLabel
                            }
                        },
                    ) {
                        val imageVector by remember {
                            derivedStateOf {
                                if (checkedProgress > 0.5f) Icons.Rounded.Close else Icons.Rounded.Add
                            }
                        }
                        Icon(
                            imageVector = imageVector,
                            contentDescription = null,
                            modifier = Modifier.animateIcon(
                                checkedProgress = { checkedProgress },
                                color = ToggleFloatingActionButtonDefaults.iconColor(
                                    initialColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    finalColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                size = ToggleFloatingActionButtonDefaults.iconSize(
                                    initialSize = 28.dp,
                                    finalSize = 28.dp,
                                ),
                            ),
                        )
                    }
                },
            ) {
                QUICK_FAB_ITEMS.forEach { item ->
                    FloatingActionButtonMenuItem(
                        onClick = {
                            setFabMenuExpanded(false)
                            onCreateEntryWithAction(item.action)
                        },
                        text = { Text(text = stringResource(item.labelRes)) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
            ) {
                SnackbarHost(hostState = snackbarHostState)
            }
        }

        val radialTarget = activeRadialTarget
        if (radialTarget != null) {
            val (targetEntry, targetBounds) = radialTarget
            MasonryRadialActionsOverlay(
                entry = targetEntry,
                cardBoundsInRoot = targetBounds,
                containerOriginInRoot = rootOriginInWindow,
                topSafePaddingPx = safeTopPx,
                bottomSafePaddingPx = safeBottomPx,
                onEdit = { onEditEntry(targetEntry.id) },
                onToggleFavorite = { viewModel.toggleFavorite(targetEntry.id, targetEntry.isFavorite) },
                onDelete = { viewModel.moveToTrash(targetEntry.id) },
                onDismiss = { activeRadialTarget = null },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ProfileAvatarButton(
    userProfile: UserProfile,
    filesDirPath: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resolvedPhotoPath = remember(filesDirPath, userProfile.avatarPhotoRelativePath) {
        userProfile.avatarPhotoRelativePath
            ?.takeIf { it.isNotBlank() }
            ?.let { resolveMediaFilePath(filesDirPath, it) }
    }
    val avatarKind = when (userProfile.avatarMode) {
        AvatarMode.INITIALS -> ExpressiveAvatarKind.INITIALS
        AvatarMode.ICON -> ExpressiveAvatarKind.ICON
        AvatarMode.PHOTO -> ExpressiveAvatarKind.PHOTO
    }
    val shapeToken = when (userProfile.avatarShape) {
        ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
        ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
        ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
        ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
        ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
        ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
        ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
        ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
    }
    val profileDescription = stringResource(StringsR.string.entries_profile_cd)
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = profileDescription },
    ) {
        ExpressiveAvatar(
            kind = avatarKind,
            displayName = userProfile.displayName,
            avatarIcon = expressiveAvatarIconForKey(userProfile.avatarIconKey.name),
            photoPath = resolvedPhotoPath,
            shapeToken = shapeToken,
            size = 36.dp,
        )
    }
}
