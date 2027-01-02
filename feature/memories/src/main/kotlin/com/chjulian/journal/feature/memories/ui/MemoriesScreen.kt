package com.chjulian.journal.feature.memories.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.feature.memories.MemoriesStatusMessage
import com.chjulian.journal.feature.memories.MemoriesTab
import com.chjulian.journal.feature.memories.MemoriesViewModel
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MemoriesScreen(
    onOpenEntry: (String) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
    initialTabIndex: Int = 0,
    onInitialTabConsumed: () -> Unit = {},
    viewModel: MemoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val filesDir = context.filesDir
    val layoutDirection = LocalLayoutDirection.current

    val galleryListState = rememberLazyListState()
    val mapListState = rememberLazyListState()
    val collectionsListState = rememberLazyListState()
    val capsulesListState = rememberLazyListState()

    val activeListState = when (state.activeTab) {
        MemoriesTab.GALLERY -> galleryListState
        MemoriesTab.MAP -> mapListState
        MemoriesTab.COLLECTIONS -> collectionsListState
        MemoriesTab.CAPSULES -> capsulesListState
    }

    LaunchedEffect(initialTabIndex) {
        val target = MemoriesTab.entries.getOrNull(initialTabIndex)
        if (target != null && initialTabIndex > 0) {
            viewModel.selectTab(target)
            onInitialTabConsumed()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        val resolved = when (message) {
            is MemoriesStatusMessage.Resource -> context.getString(message.resId)
            is MemoriesStatusMessage.Text -> message.value
        }
        snackbarHostState.showSnackbar(resolved)
        viewModel.clearStatusMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { MemoriesTopBar() },
    ) { innerPadding ->
        val topPadding = innerPadding.calculateTopPadding()
        val bottomPadding = innerPadding.calculateBottomPadding()
        val startPadding = innerPadding.calculateStartPadding(layoutDirection)
        val endPadding = innerPadding.calculateEndPadding(layoutDirection)
        val hasContextualFab = state.activeTab == MemoriesTab.COLLECTIONS ||
            state.activeTab == MemoriesTab.CAPSULES
        val topBlurZone = topPadding

        val tabContentPadding = PaddingValues(
            start = startPadding + 16.dp,
            top = topPadding + 8.dp,
            end = endPadding + 16.dp,
            bottom = bottomPadding + if (hasContextualFab) 104.dp else 32.dp,
        )

        val tabBarHeader: @Composable () -> Unit = {
            MemoriesTabBar(
                activeTab = state.activeTab,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
        ) {
            if (state.isLoading) {
                ExpressiveLoadingState(
                    message = stringResource(StringsR.string.memories_loading),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding),
                )
            } else {
                val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                AnimatedContent(
                    targetState = state.activeTab,
                    transitionSpec = {
                        fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec)
                    },
                    label = "memories_tab_content",
                    modifier = Modifier
                        .fillMaxSize()
                        .progressiveTopBlur(
                            blurZoneHeight = topBlurZone,
                            scrollProgress = { activeListState.topScrollProgress() },
                        ),
                ) { tab ->
                    when (tab) {
                        MemoriesTab.GALLERY -> MemoriesGalleryTab(
                            tabBar = tabBarHeader,
                            items = state.overview.galleryItems,
                            activeFilter = state.galleryFilter,
                            filesDir = filesDir,
                            listState = galleryListState,
                            contentPadding = tabContentPadding,
                            onSelectFilter = viewModel::selectGalleryFilter,
                            onOpenEntry = onOpenEntry,
                            onCreateEntry = onCreateEntry,
                        )

                        MemoriesTab.MAP -> MemoriesMapTab(
                            tabBar = tabBarHeader,
                            pins = state.overview.mapPins,
                            selectedPinId = state.selectedMapPinId,
                            filesDir = filesDir,
                            listState = mapListState,
                            contentPadding = tabContentPadding,
                            onSelectPin = viewModel::selectMapPin,
                            onOpenEntry = onOpenEntry,
                            onCreateEntry = onCreateEntry,
                        )

                        MemoriesTab.COLLECTIONS -> MemoriesCollectionsTab(
                            tabBar = tabBarHeader,
                            collections = state.overview.collections,
                            filesDir = filesDir,
                            listState = collectionsListState,
                            contentPadding = tabContentPadding,
                            onOpenCollection = viewModel::openCollectionDetail,
                            onEditCollection = viewModel::openEditCollectionEditor,
                            onCreateCollection = viewModel::openNewCollectionEditor,
                        )

                        MemoriesTab.CAPSULES -> MemoriesCapsulesTab(
                            tabBar = tabBarHeader,
                            capsules = state.overview.capsules,
                            nowEpochMs = state.nowEpochMs,
                            listState = capsulesListState,
                            contentPadding = tabContentPadding,
                            onSealNewCapsule = viewModel::openSealCapsuleSheet,
                            onOpenCapsule = viewModel::openCapsule,
                            onConvertCapsuleToEntry = { capsuleId ->
                                viewModel.convertCapsuleToEntry(capsuleId, onOpenEntry)
                            },
                            onOpenConvertedEntry = onOpenEntry,
                            onDeleteCapsule = viewModel::deleteCapsule,
                        )
                    }
                }
            }

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { activeListState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = bottomPadding)
                    .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                horizontalAlignment = Alignment.End,
            ) {
                AnimatedVisibility(
                    visible = hasContextualFab,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec()),
                ) {
                    val isCollections = state.activeTab == MemoriesTab.COLLECTIONS
                    MediumFloatingActionButton(
                        onClick = {
                            if (isCollections) {
                                viewModel.openNewCollectionEditor()
                            } else {
                                viewModel.openSealCapsuleSheet()
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(end = endPadding + 16.dp, bottom = 16.dp),
                    ) {
                        Icon(
                            imageVector = if (isCollections) {
                                Icons.Rounded.CreateNewFolder
                            } else {
                                Icons.Rounded.Add
                            },
                            contentDescription = stringResource(
                                if (isCollections) {
                                    StringsR.string.memories_collection_new
                                } else {
                                    StringsR.string.memories_capsule_new_cd
                                },
                            ),
                            modifier = Modifier.size(FloatingActionButtonDefaults.MediumIconSize),
                        )
                    }
                }
                SnackbarHost(hostState = snackbarHostState)
            }
        }
    }

    if (state.showCollectionEditorSheet) {
        CollectionEditorSheet(
            editingCollection = state.editingCollection,
            onSave = viewModel::saveCollection,
            onDelete = viewModel::deleteCollection,
            onDismiss = viewModel::dismissCollectionEditor,
        )
    }

    state.selectedCollection?.let { selectedCollection ->
        CollectionDetailSheet(
            collection = selectedCollection,
            entriesInCollection = state.entriesInSelectedCollection,
            allPublishedEntries = state.allPublishedEntries,
            onToggleEntry = viewModel::toggleEntryInSelectedCollection,
            onOpenEntry = { entryId ->
                viewModel.dismissCollectionDetail()
                onOpenEntry(entryId)
            },
            onEditCollection = {
                viewModel.dismissCollectionDetail()
                viewModel.openEditCollectionEditor(selectedCollection)
            },
            onDismiss = viewModel::dismissCollectionDetail,
        )
    }

    if (state.showSealCapsuleSheet) {
        SealCapsuleSheet(
            nowEpochMs = state.nowEpochMs,
            onSeal = viewModel::sealCapsule,
            onDismiss = viewModel::dismissSealCapsuleSheet,
        )
    }

    state.openedCapsule?.let { openedCapsule ->
        OpenCapsuleDialog(
            capsule = openedCapsule,
            onConvertToEntry = {
                viewModel.convertCapsuleToEntry(openedCapsule.id, onOpenEntry)
            },
            onOpenEntry = { entryId ->
                viewModel.dismissOpenedCapsule()
                onOpenEntry(entryId)
            },
            onDismiss = viewModel::dismissOpenedCapsule,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemoriesTopBar() {
    TopAppBar(
        title = {
            Text(
                text = stringResource(StringsR.string.memories_title),
                style = LocalJournalFonts.current.topBarBrand,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MemoriesTabBar(
    activeTab: MemoriesTab,
    onSelectTab: (MemoriesTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = MemoriesTab.entries
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        tabs.forEachIndexed { index, tab ->
            val shapes = when {
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val weight = when (tab) {
                MemoriesTab.GALLERY -> 0.98f
                MemoriesTab.MAP -> 0.78f
                MemoriesTab.COLLECTIONS -> 1.28f
                MemoriesTab.CAPSULES -> 1.02f
            }
            ToggleButton(
                checked = activeTab == tab,
                onCheckedChange = { onSelectTab(tab) },
                shapes = shapes,
                colors = colors,
                contentPadding = PaddingValues(start = 4.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
                modifier = Modifier.weight(weight),
            ) {
                Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
