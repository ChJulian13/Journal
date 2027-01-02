package com.chjulian.journal.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.chjulian.journal.resources.R as StringsR
import kotlin.math.roundToInt
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.chjulian.journal.PendingEditorLaunch
import com.chjulian.journal.feature.ai.ui.AiReflectionSheet
import com.chjulian.journal.feature.editor.navigation.EditorQuickStartAction
import com.chjulian.journal.feature.editor.navigation.EditorRoute
import com.chjulian.journal.feature.editor.ui.EditorScreen
import com.chjulian.journal.feature.entries.detail.EntryDetailPlaceholder
import com.chjulian.journal.feature.entries.detail.EntryDetailScreen
import com.chjulian.journal.feature.entries.list.ENTRIES_FAB_MENU_SCRIM_ALPHA
import com.chjulian.journal.feature.entries.list.EntriesScreen
import com.chjulian.journal.feature.entries.list.EntryQuickAction
import com.chjulian.journal.feature.entries.list.SearchScreen
import com.chjulian.journal.feature.entries.navigation.EntriesRoute
import com.chjulian.journal.feature.entries.navigation.EntryDetailRoute
import com.chjulian.journal.feature.entries.navigation.SearchRoute
import com.chjulian.journal.feature.entries.navigation.TrashRoute
import com.chjulian.journal.feature.entries.trash.TrashScreen
import com.chjulian.journal.feature.habits.navigation.HabitDetailRoute
import com.chjulian.journal.feature.habits.navigation.HabitEditorRoute
import com.chjulian.journal.feature.habits.navigation.HabitsRoute
import com.chjulian.journal.feature.habits.ui.HabitDetailScreen
import com.chjulian.journal.feature.habits.ui.HabitEditorScreen
import com.chjulian.journal.feature.habits.ui.HabitsScreen
import com.chjulian.journal.feature.ink.ui.InkEditorDialog
import com.chjulian.journal.feature.progress.navigation.ProgressRoute
import com.chjulian.journal.feature.progress.ui.ProgressScreen
import com.chjulian.journal.feature.memories.navigation.MemoriesRoute
import com.chjulian.journal.feature.memories.ui.MemoriesScreen
import com.chjulian.journal.feature.profile.navigation.ProfileRoute
import com.chjulian.journal.feature.profile.ui.ProfileScreen
import com.chjulian.journal.feature.settings.navigation.SettingsCategory
import com.chjulian.journal.feature.settings.navigation.SettingsDetailRoute
import com.chjulian.journal.feature.settings.navigation.SettingsRoute
import com.chjulian.journal.feature.settings.ui.SettingsDetailPlaceholder
import com.chjulian.journal.feature.settings.ui.SettingsDetailScreen
import com.chjulian.journal.feature.settings.ui.SettingsScreen

private const val MEMORIES_CAPSULES_TAB_INDEX = 3

private enum class TopLevelTab(
    val route: NavKey,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ENTRIES(
        route = EntriesRoute,
        labelRes = StringsR.string.nav_tab_entries,
        selectedIcon = Icons.Rounded.Book,
        unselectedIcon = Icons.Outlined.Book,
    ),
    MEMORIES(
        route = MemoriesRoute,
        labelRes = StringsR.string.nav_tab_memories,
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
    ),
    HABITS(
        route = HabitsRoute,
        labelRes = StringsR.string.nav_tab_habits,
        selectedIcon = Icons.Rounded.TaskAlt,
        unselectedIcon = Icons.Outlined.TaskAlt,
    ),
    PROGRESS(
        route = ProgressRoute,
        labelRes = StringsR.string.nav_tab_progress,
        selectedIcon = Icons.Rounded.Insights,
        unselectedIcon = Icons.Outlined.Insights,
    ),
}

private class JournalTopLevelBackStack(startKey: NavKey) {
    private val topLevelStacks: LinkedHashMap<NavKey, SnapshotStateList<NavKey>> = linkedMapOf(
        startKey to mutableStateListOf(startKey),
    )

    var topLevelKey: NavKey by mutableStateOf(startKey)
        private set

    val backStack: SnapshotStateList<NavKey> = mutableStateListOf(startKey)

    private fun syncBackStack() {
        backStack.clear()
        backStack.addAll(topLevelStacks.values.flatten())
    }

    fun switchTab(route: NavKey) {
        val existing = topLevelStacks.remove(route)
        if (existing != null) {
            topLevelStacks[route] = existing
        } else {
            topLevelStacks[route] = mutableStateListOf(route)
        }
        topLevelKey = route
        syncBackStack()
    }

    fun popToRoot(route: NavKey) {
        val existing = topLevelStacks.remove(route)
        if (existing != null) {
            existing.clear()
            existing.add(route)
            topLevelStacks[route] = existing
        } else {
            topLevelStacks[route] = mutableStateListOf(route)
        }
        topLevelKey = route
        syncBackStack()
    }

    fun navigate(route: NavKey) {
        val current = topLevelStacks[topLevelKey] ?: mutableStateListOf(topLevelKey).also {
            topLevelStacks[topLevelKey] = it
        }
        if (route is EntryDetailRoute && current.lastOrNull() is EntryDetailRoute) {
            current[current.lastIndex] = route
        } else if (route is SettingsDetailRoute && current.lastOrNull() is SettingsDetailRoute) {
            current[current.lastIndex] = route
        } else if (route is SettingsRoute && current.lastOrNull() is SettingsRoute) {
            // Already displaying SettingsRoute.
        } else if (route is EditorRoute && current.lastOrNull() is EditorRoute) {
            current[current.lastIndex] = route
        } else {
            current.add(route)
        }
        syncBackStack()
    }

    fun goBack() {
        val currentStack = topLevelStacks[topLevelKey] ?: return
        if (currentStack.size > 1) {
            currentStack.removeAt(currentStack.lastIndex)
            syncBackStack()
            return
        }
        if (topLevelStacks.size > 1) {
            topLevelStacks.remove(topLevelKey)
            topLevelKey = topLevelStacks.keys.last()
            syncBackStack()
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JournalNavShell(
    pendingEditorLaunch: PendingEditorLaunch? = null,
    onEditorLaunchConsumed: () -> Unit = {},
    pendingOpenCapsules: Boolean = false,
    onOpenCapsulesConsumed: () -> Unit = {},
    pendingOpenHabitId: String? = null,
    onOpenHabitConsumed: () -> Unit = {},
    pendingOpenHabitsTab: Boolean = false,
    onOpenHabitsTabConsumed: () -> Unit = {},
    pendingOpenNewHabit: Boolean = false,
    onOpenNewHabitConsumed: () -> Unit = {},
    startOnNewEntry: Boolean = false,
) {
    val navState = remember { JournalTopLevelBackStack(EntriesRoute) }
    var pendingEpochDayFilter by remember { mutableStateOf<Long?>(null) }
    var pendingQuickFilter by remember { mutableStateOf<Pair<Boolean, Boolean>?>(null) }
    var hasAppliedStartDestination by rememberSaveable { mutableStateOf(false) }
    var entriesFabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var entriesRadialMenuOpen by remember { mutableStateOf(false) }
    var entriesRadialDismissToken by remember { mutableIntStateOf(0) }
    var entriesScrimBoundsInRoot by remember { mutableStateOf<IntRect?>(null) }
    var shellOriginInRoot by remember { mutableStateOf(IntOffset.Zero) }

    val currentTopRoute = navState.backStack.lastOrNull()

    fun navigateToSettingsCategory(category: SettingsCategory) {
        if (currentTopRoute !is SettingsRoute && currentTopRoute !is SettingsDetailRoute) {
            navState.navigate(SettingsRoute)
        }
        navState.navigate(SettingsDetailRoute(category))
    }

    LaunchedEffect(
        startOnNewEntry,
        pendingEditorLaunch,
        pendingOpenCapsules,
        pendingOpenHabitId,
        pendingOpenHabitsTab,
        pendingOpenNewHabit,
    ) {
        if (!hasAppliedStartDestination) {
            hasAppliedStartDestination = true
            if (
                startOnNewEntry &&
                pendingEditorLaunch == null &&
                !pendingOpenCapsules &&
                pendingOpenHabitId == null &&
                !pendingOpenHabitsTab &&
                !pendingOpenNewHabit
            ) {
                navState.navigate(EditorRoute(launchNonce = System.nanoTime()))
            }
        }
    }

    LaunchedEffect(pendingEditorLaunch) {
        if (pendingEditorLaunch != null) {
            navState.switchTab(EntriesRoute)
            navState.navigate(
                EditorRoute(
                    openPrompts = pendingEditorLaunch.openPrompts,
                    initialMoodLevel = pendingEditorLaunch.initialMoodLevel,
                    quickStartAction = pendingEditorLaunch.quickStartAction,
                    launchNonce = pendingEditorLaunch.launchNonce,
                ),
            )
            onEditorLaunchConsumed()
        }
    }

    LaunchedEffect(pendingOpenCapsules) {
        if (pendingOpenCapsules) {
            navState.switchTab(MemoriesRoute)
        }
    }

    LaunchedEffect(pendingOpenHabitId) {
        if (!pendingOpenHabitId.isNullOrBlank()) {
            navState.switchTab(HabitsRoute)
            navState.navigate(HabitDetailRoute(pendingOpenHabitId))
            onOpenHabitConsumed()
        }
    }

    LaunchedEffect(pendingOpenHabitsTab) {
        if (pendingOpenHabitsTab) {
            navState.switchTab(HabitsRoute)
            onOpenHabitsTabConsumed()
        }
    }

    LaunchedEffect(pendingOpenNewHabit) {
        if (pendingOpenNewHabit) {
            navState.switchTab(HabitsRoute)
            navState.navigate(HabitEditorRoute())
            onOpenNewHabitConsumed()
        }
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
            .copy(horizontalPartitionSpacerSize = 0.dp)
    }
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val isSinglePane = directive.maxHorizontalPartitions <= 1

    LaunchedEffect(currentTopRoute, navState.topLevelKey, isSinglePane) {
        val entriesVisible = navState.topLevelKey == EntriesRoute &&
            (!isSinglePane || currentTopRoute == EntriesRoute)
        if (!entriesVisible) {
            if (entriesFabMenuExpanded) entriesFabMenuExpanded = false
            if (entriesRadialMenuOpen) {
                entriesRadialMenuOpen = false
                entriesRadialDismissToken++
            }
        }
    }

    val isFullScreenDestination = currentTopRoute is EditorRoute ||
        currentTopRoute is TrashRoute ||
        currentTopRoute is SearchRoute ||
        currentTopRoute is ProfileRoute ||
        currentTopRoute is HabitDetailRoute ||
        currentTopRoute is HabitEditorRoute ||
        (isSinglePane && currentTopRoute is SettingsRoute) ||
        (isSinglePane && currentTopRoute is EntryDetailRoute) ||
        (isSinglePane && currentTopRoute is SettingsDetailRoute)

    val motionScheme = MaterialTheme.motionScheme
    val directionMultiplier = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1

    val navDisplay: @Composable () -> Unit = {
        NavDisplay(
            backStack = navState.backStack,
            onBack = { navState.goBack() },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            sceneStrategies = listOf(listDetailStrategy),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            transitionSpec = {
                topLevelFadeTransition(motionScheme)
            },
            popTransitionSpec = {
                topLevelFadeTransition(motionScheme)
            },
            predictivePopTransitionSpec = { _ ->
                topLevelFadeTransition(motionScheme)
            },
            entryProvider = entryProvider {
                entry<EntriesRoute>(
                    metadata = ListDetailSceneStrategy.listPane(
                        detailPlaceholder = {
                            EntryDetailPlaceholder()
                        },
                    ),
                ) {
                    EntriesScreen(
                        selectedEntryId = if (!isSinglePane) {
                            (currentTopRoute as? EntryDetailRoute)?.entryId
                        } else {
                            null
                        },
                        onEntryClick = { entryId ->
                            navState.navigate(EntryDetailRoute(entryId))
                        },
                        onEditEntry = { entryId ->
                            navState.navigate(EditorRoute(entryId = entryId))
                        },
                        onCreateEntry = { navState.navigate(EditorRoute(launchNonce = System.nanoTime())) },
                        onCreateEntryWithAction = { action ->
                            val route = when (action) {
                                EntryQuickAction.TEXT -> EditorRoute(launchNonce = System.nanoTime())
                                EntryQuickAction.AUDIO -> EditorRoute(
                                    quickStartAction = EditorQuickStartAction.AUDIO,
                                    launchNonce = System.nanoTime(),
                                )
                                EntryQuickAction.CHECKLIST -> EditorRoute(
                                    quickStartAction = EditorQuickStartAction.CHECKLIST,
                                    launchNonce = System.nanoTime(),
                                )
                                EntryQuickAction.PHOTO -> EditorRoute(
                                    quickStartAction = EditorQuickStartAction.CAMERA,
                                    launchNonce = System.nanoTime(),
                                )
                                EntryQuickAction.DRAWING -> EditorRoute(
                                    quickStartAction = EditorQuickStartAction.DRAWING,
                                    launchNonce = System.nanoTime(),
                                )
                            }
                            navState.navigate(route)
                        },
                        onOpenSearch = { navState.navigate(SearchRoute) },
                        onOpenProfile = { navState.navigate(ProfileRoute) },
                        onOpenTrash = { navState.navigate(TrashRoute) },
                        onOpenSettings = { navState.navigate(SettingsRoute) },
                        initialEpochDayFilter = pendingEpochDayFilter,
                        onEpochDayFilterConsumed = { pendingEpochDayFilter = null },
                        initialFavoritesFilter = pendingQuickFilter?.first == true,
                        initialDraftsFilter = pendingQuickFilter?.second == true,
                        onQuickFilterConsumed = { pendingQuickFilter = null },
                        fabMenuExpanded = entriesFabMenuExpanded,
                        onFabMenuExpandedChange = { entriesFabMenuExpanded = it },
                        onScrimBoundsInRootChanged = { rect ->
                            if (entriesScrimBoundsInRoot != rect) {
                                entriesScrimBoundsInRoot = rect
                            }
                        },
                        onExternalOverlayActiveChange = { active ->
                            entriesRadialMenuOpen = active
                        },
                        externalOverlayDismissToken = entriesRadialDismissToken,
                    )
                }

                entry<SearchRoute>(
                    metadata = searchRevealTransitionMetadata(motionScheme),
                ) {
                    SearchScreen(
                        onBack = { navState.goBack() },
                        onEntryClick = { entryId ->
                            navState.navigate(EntryDetailRoute(entryId))
                        },
                        onEditEntry = { entryId ->
                            navState.navigate(EditorRoute(entryId = entryId))
                        },
                    )
                }

                entry<EntryDetailRoute>(
                    metadata = ListDetailSceneStrategy.detailPane() +
                        drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) { route ->
                    EntryDetailScreen(
                        entryId = route.entryId,
                        onBack = { navState.goBack() },
                        onEditEntry = { id -> navState.navigate(EditorRoute(entryId = id)) },
                        showBackButton = isSinglePane,
                    )
                }

                entry<MemoriesRoute> {
                    MemoriesScreen(
                        onOpenEntry = { entryId ->
                            navState.navigate(EntryDetailRoute(entryId))
                        },
                        onCreateEntry = {
                            navState.navigate(EditorRoute())
                        },
                        initialTabIndex = if (pendingOpenCapsules) MEMORIES_CAPSULES_TAB_INDEX else 0,
                        onInitialTabConsumed = onOpenCapsulesConsumed,
                    )
                }

                entry<HabitsRoute> {
                    HabitsScreen(
                        onOpenHabitDetail = { habitId ->
                            navState.navigate(HabitDetailRoute(habitId))
                        },
                        onCreateHabit = {
                            navState.navigate(HabitEditorRoute())
                        },
                        onEditHabit = { habitId ->
                            navState.navigate(HabitEditorRoute(habitId = habitId))
                        },
                        onCreateJournalSummary = { title, body ->
                            navState.navigate(
                                EditorRoute(
                                    initialTitle = title,
                                    initialBodyMarkdown = body,
                                ),
                            )
                        },
                    )
                }

                entry<HabitDetailRoute>(
                    metadata = drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) { route ->
                    HabitDetailScreen(
                        habitId = route.habitId,
                        onBack = { navState.goBack() },
                        onEditHabit = { habitId ->
                            navState.navigate(HabitEditorRoute(habitId = habitId))
                        },
                        onReflectInJournal = { title, body ->
                            navState.navigate(
                                EditorRoute(
                                    initialTitle = title,
                                    initialBodyMarkdown = body,
                                ),
                            )
                        },
                    )
                }

                entry<HabitEditorRoute>(
                    metadata = modalSlideUpTransitionMetadata(motionScheme),
                ) { route ->
                    HabitEditorScreen(
                        habitId = route.habitId,
                        onBack = { navState.goBack() },
                    )
                }

                entry<ProgressRoute> {
                    ProgressScreen(
                        onDaySelected = { epochDay ->
                            pendingEpochDayFilter = epochDay
                            navState.switchTab(EntriesRoute)
                        },
                        onCreateEntry = { navState.navigate(EditorRoute()) },
                    )
                }

                entry<EditorRoute>(
                    metadata = modalSlideUpTransitionMetadata(motionScheme),
                ) { route ->
                    EditorScreen(
                        entryId = route.entryId,
                        openPrompts = route.openPrompts,
                        initialMoodLevel = route.initialMoodLevel,
                        initialTitle = route.initialTitle,
                        initialBodyMarkdown = route.initialBodyMarkdown,
                        quickStartAction = route.quickStartAction,
                        onNavigateBack = { navState.goBack() },
                        inkDialogContent = { existing, entryId, onSaved, onDismiss ->
                            InkEditorDialog(
                                entryId = entryId,
                                existingDrawing = existing,
                                onSaved = onSaved,
                                onDismiss = onDismiss,
                            )
                        },
                        aiSheetContent = { entryText, onApplyFormatted, onInsertReflection, onDismiss ->
                            AiReflectionSheet(
                                entryText = entryText,
                                onApplyFormatted = onApplyFormatted,
                                onInsertReflection = onInsertReflection,
                                onOpenSettings = { navState.navigate(SettingsRoute) },
                                onDismissRequest = onDismiss,
                            )
                        },
                    )
                }

                entry<TrashRoute>(
                    metadata = drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) {
                    TrashScreen(
                        onBack = { navState.goBack() },
                    )
                }

                entry<ProfileRoute>(
                    metadata = drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) {
                    ProfileScreen(
                        onBack = { navState.goBack() },
                        onOpenFavorites = {
                            pendingQuickFilter = true to false
                            navState.popToRoot(EntriesRoute)
                        },
                        onOpenDrafts = {
                            pendingQuickFilter = false to true
                            navState.popToRoot(EntriesRoute)
                        },
                        onOpenTrash = { navState.navigate(TrashRoute) },
                        onOpenDataExport = { navigateToSettingsCategory(SettingsCategory.DATA_EXPORT) },
                        onOpenSettings = { navState.navigate(SettingsRoute) },
                    )
                }

                entry<SettingsRoute>(
                    metadata = ListDetailSceneStrategy.listPane(
                        detailPlaceholder = {
                            SettingsDetailPlaceholder()
                        },
                    ) + drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) {
                    SettingsScreen(
                        onOpenCategory = { category ->
                            navState.navigate(SettingsDetailRoute(category))
                        },
                        selectedCategory = (currentTopRoute as? SettingsDetailRoute)?.category,
                        showTrailingChevron = isSinglePane,
                        onNavigateBack = { navState.goBack() },
                    )
                }

                entry<SettingsDetailRoute>(
                    metadata = ListDetailSceneStrategy.detailPane() +
                        drillDownTransitionMetadata(motionScheme, directionMultiplier),
                ) { route ->
                    SettingsDetailScreen(
                        category = route.category,
                        onBack = { navState.goBack() },
                        onOpenTrash = { navState.navigate(TrashRoute) },
                        showBackButton = isSinglePane,
                    )
                }
            },
        )
    }

    val layoutType = if (isFullScreenDestination) {
        NavigationSuiteType.None
    } else {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(windowAdaptiveInfo)
    }

    val tabLabels = TopLevelTab.entries.associateWith { stringResource(it.labelRes) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val origin = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                if (shellOriginInRoot != origin) {
                    shellOriginInRoot = origin
                }
            },
    ) {
        NavigationSuiteScaffold(
            layoutType = layoutType,
            navigationSuiteItems = {
                TopLevelTab.entries.forEach { tab ->
                    val selected = navState.topLevelKey == tab.route
                    val label = tabLabels[tab].orEmpty()
                    item(
                        selected = selected,
                        onClick = { navState.switchTab(tab.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                            )
                        },
                        label = { Text(label) },
                    )
                }
            },
        ) {
            navDisplay()
        }

        AnimatedVisibility(
            visible = (entriesFabMenuExpanded || entriesRadialMenuOpen) && entriesScrimBoundsInRoot != null,
            enter = fadeIn(motionScheme.defaultEffectsSpec()),
            exit = fadeOut(motionScheme.defaultEffectsSpec()),
            modifier = Modifier.fillMaxSize(),
        ) {
            val excludedBounds = entriesScrimBoundsInRoot
            if (excludedBounds != null) {
                SurroundingScrimOverlay(
                    excludedBoundsInRoot = excludedBounds,
                    containerOriginInRoot = shellOriginInRoot,
                    scrimColor = MaterialTheme.colorScheme.scrim.copy(
                        alpha = ENTRIES_FAB_MENU_SCRIM_ALPHA,
                    ),
                    onDismiss = {
                        entriesFabMenuExpanded = false
                        if (entriesRadialMenuOpen) {
                            entriesRadialMenuOpen = false
                            entriesRadialDismissToken++
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SurroundingScrimOverlay(
    excludedBoundsInRoot: IntRect,
    containerOriginInRoot: IntOffset,
    scrimColor: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val closeMenuLabel = stringResource(StringsR.string.nav_close_create_menu)
    val stripModifier = Modifier
        .background(scrimColor)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClickLabel = closeMenuLabel,
            onClick = onDismiss,
        )

    Layout(
        modifier = modifier,
        content = {
            Box(modifier = stripModifier)
            Box(modifier = stripModifier)
            Box(modifier = stripModifier)
            Box(modifier = stripModifier)
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val left = (excludedBoundsInRoot.left - containerOriginInRoot.x).coerceIn(0, width)
        val top = (excludedBoundsInRoot.top - containerOriginInRoot.y).coerceIn(0, height)
        val right = (excludedBoundsInRoot.right - containerOriginInRoot.x).coerceIn(0, width)
        val bottom = (excludedBoundsInRoot.bottom - containerOriginInRoot.y).coerceIn(0, height)
        val middleHeight = (bottom - top).coerceAtLeast(0)

        val topStrip = measurables[0].measure(Constraints.fixed(width, top))
        val bottomStrip = measurables[1].measure(
            Constraints.fixed(width, (height - bottom).coerceAtLeast(0)),
        )
        val leftStrip = measurables[2].measure(Constraints.fixed(left, middleHeight))
        val rightStrip = measurables[3].measure(
            Constraints.fixed((width - right).coerceAtLeast(0), middleHeight),
        )

        layout(width, height) {
            if (top > 0) topStrip.place(0, 0)
            if (bottom < height) bottomStrip.place(0, bottom)
            if (left > 0 && middleHeight > 0) leftStrip.place(0, top)
            if (right < width && middleHeight > 0) rightStrip.place(right, top)
        }
    }
}
