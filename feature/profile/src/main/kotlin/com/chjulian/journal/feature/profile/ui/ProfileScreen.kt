package com.chjulian.journal.feature.profile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.SegmentedList
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.feature.profile.ProfileStatusMessage
import com.chjulian.journal.feature.profile.ProfileUiState
import com.chjulian.journal.feature.profile.ProfileViewModel
import com.chjulian.journal.resources.R as StringsR

private data class ProfileActionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeCount: Int? = null,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDataExport: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val filesDir = context.filesDir
    val avatarPhotoPath = remember(filesDir, state.overview.profile.avatarPhotoRelativePath) {
        resolveAvatarPhotoPath(filesDir, state.overview.profile.avatarPhotoRelativePath)
    }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        val resolved = when (message) {
            is ProfileStatusMessage.Resource -> context.getString(message.resId)
            is ProfileStatusMessage.Text -> message.value
        }
        snackbarHostState.showSnackbar(resolved)
        viewModel.clearStatusMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ProfileTopBar(
                onBack = onBack,
                onOpenSettings = onOpenSettings,
            )
        },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            ProfileContent(
                state = state,
                avatarPhotoPath = avatarPhotoPath,
                listState = listState,
                contentPadding = innerPadding,
                onEditIdentity = viewModel::openEditIdentity,
                onWeeklyGoalDaysChange = viewModel::setWeeklyGoalDays,
                onToggleGoal = viewModel::toggleGoal,
                onOpenStorageSheet = viewModel::openStorageSheet,
                onOpenFavorites = onOpenFavorites,
                onOpenDrafts = onOpenDrafts,
                onOpenTrash = onOpenTrash,
                modifier = Modifier.progressiveTopBlur(
                    blurZoneHeight = topBlurZone,
                    scrollProgress = { listState.topScrollProgress() },
                ),
            )

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { listState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    if (state.showEditIdentitySheet) {
        EditProfileIdentitySheet(
            profile = state.overview.profile,
            avatarPhotoPath = avatarPhotoPath,
            isImportingAvatar = state.isImportingAvatar,
            onSave = viewModel::saveIdentity,
            onImportPhoto = viewModel::importAvatarPhoto,
            onClearPhoto = viewModel::clearAvatarPhoto,
            onDismiss = viewModel::dismissEditIdentity,
        )
    }

    if (state.showStorageSheet) {
        StorageBreakdownSheet(
            storage = state.storageBreakdown,
            onOpenTrash = onOpenTrash,
            onOpenDataExport = onOpenDataExport,
            onDismiss = viewModel::dismissStorageSheet,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileTopBar(
    onBack: () -> Unit,
    onOpenSettings: (() -> Unit)?,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(StringsR.string.profile_title),
                style = LocalJournalFonts.current.topBarBrand,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        navigationIcon = {
            ExpressiveTopBarBackButton(onClick = onBack)
        },
        actions = {
            if (onOpenSettings != null) {
                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(StringsR.string.profile_settings_cd),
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
private fun ProfileContent(
    state: ProfileUiState,
    avatarPhotoPath: String?,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onEditIdentity: () -> Unit,
    onWeeklyGoalDaysChange: (Int) -> Unit,
    onToggleGoal: (UserGoal) -> Unit,
    onOpenStorageSheet: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 8.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 96.dp,
    )

    val favoritesTitle = stringResource(StringsR.string.profile_favorites_title)
    val favoritesSubtitle = stringResource(StringsR.string.profile_favorites_subtitle)
    val draftsTitle = stringResource(StringsR.string.profile_drafts_title)
    val draftsSubtitle = stringResource(StringsR.string.profile_drafts_subtitle)
    val storageTitle = stringResource(StringsR.string.profile_storage_title)
    val storageSubtitle = stringResource(
        StringsR.string.profile_storage_subtitle,
        formatBytes(state.storageBreakdown.totalBytes),
    )
    val trashTitle = stringResource(StringsR.string.profile_trash_title)
    val trashSubtitle = if (state.overview.trashCount == 0) {
        stringResource(StringsR.string.profile_trash_empty)
    } else {
        pluralStringResource(
            StringsR.plurals.profile_trash_count,
            state.overview.trashCount,
            state.overview.trashCount,
        )
    }

    val quickAccessItems = remember(
        state.overview.favoritesCount,
        state.overview.draftsCount,
        favoritesTitle,
        favoritesSubtitle,
        draftsTitle,
        draftsSubtitle,
    ) {
        listOf(
            ProfileActionItem(
                id = "favorites",
                title = favoritesTitle,
                subtitle = favoritesSubtitle,
                icon = Icons.Rounded.Favorite,
                badgeCount = state.overview.favoritesCount,
                onClick = onOpenFavorites,
            ),
            ProfileActionItem(
                id = "drafts",
                title = draftsTitle,
                subtitle = draftsSubtitle,
                icon = Icons.Rounded.EditNote,
                badgeCount = state.overview.draftsCount,
                onClick = onOpenDrafts,
            ),
        )
    }

    val statusItems = remember(
        storageTitle,
        storageSubtitle,
        trashTitle,
        trashSubtitle,
        state.overview.trashCount,
    ) {
        listOf(
            ProfileActionItem(
                id = "storage",
                title = storageTitle,
                subtitle = storageSubtitle,
                icon = Icons.Rounded.Storage,
                onClick = onOpenStorageSheet,
            ),
            ProfileActionItem(
                id = "trash",
                title = trashTitle,
                subtitle = trashSubtitle,
                icon = Icons.Rounded.DeleteOutline,
                badgeCount = state.overview.trashCount.takeIf { it > 0 },
                onClick = onOpenTrash,
            ),
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding),
        contentPadding = resolvedPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.isLoading) {
            item(key = "profile_loading", contentType = "loading_state") {
                ExpressiveLoadingState(
                    message = stringResource(StringsR.string.profile_loading),
                    contained = true,
                    modifier = Modifier.padding(top = 64.dp),
                )
            }
        } else {
            item(key = "identity_hero", contentType = "identity_hero") {
                ProfileIdentityHeroCard(
                    profile = state.overview.profile,
                    avatarPhotoPath = avatarPhotoPath,
                    memberSinceEpochMs = state.overview.memberSinceEpochMs,
                    onEditClick = onEditIdentity,
                )
            }

            item(key = "quick_metrics", contentType = "quick_metrics") {
                ProfileQuickMetricsRow(
                    totalEntries = state.overview.totalEntries,
                    currentStreakDays = state.overview.currentStreakDays,
                    mediaMemoriesCount = state.overview.mediaMemoriesCount,
                )
            }

            item(key = "weekly_goal", contentType = "weekly_goal") {
                WeeklyGoalCard(
                    daysWrittenThisWeek = state.overview.daysWrittenThisWeek,
                    weeklyGoalDays = state.overview.profile.weeklyGoalDays,
                    writtenWeekdays = state.overview.writtenWeekdays,
                    weeklyHistory = state.overview.weeklyHistory,
                    onWeeklyGoalDaysChange = onWeeklyGoalDaysChange,
                )
            }

            item(key = "writing_goals", contentType = "writing_goals") {
                WritingGoalsCard(
                    selectedGoals = state.overview.selectedGoals,
                    onToggleGoal = onToggleGoal,
                )
            }

            item(key = "milestones_strip", contentType = "milestones_strip") {
                ProfileMilestonesStrip(milestones = state.overview.milestones)
            }

            item(key = "quick_access_section", contentType = "segmented_section") {
                SegmentedList(
                    items = quickAccessItems,
                    title = stringResource(StringsR.string.profile_section_quick_access),
                ) { index, count, item ->
                    ProfileActionRow(
                        index = index,
                        count = count,
                        item = item,
                    )
                }
            }

            item(key = "status_storage_section", contentType = "segmented_section") {
                SegmentedList(
                    items = statusItems,
                    title = stringResource(StringsR.string.profile_section_status_storage),
                ) { index, count, item ->
                    ProfileActionRow(
                        index = index,
                        count = count,
                        item = item,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileActionRow(
    index: Int,
    count: Int,
    item: ProfileActionItem,
) {
    SegmentedListRow(
        index = index,
        count = count,
        title = item.title,
        subtitle = item.subtitle,
        leadingIcon = item.icon,
        trailingContent = {
            if (item.badgeCount != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = item.badgeCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                )
            }
        },
        onClick = item.onClick,
    )
}
