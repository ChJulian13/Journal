package com.chjulian.journal.feature.entries.trash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.i18n.AppErrorMessageResolver
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.feature.entries.ui.formatRemainingDaysLabel
import com.chjulian.journal.feature.entries.ui.stripMarkdown
import com.chjulian.journal.resources.R as StringsR

private val TrashCardShape = RoundedCornerShape(28.dp)
private val TrashBannerShape = RoundedCornerShape(20.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TrashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var pendingDeleteEntryId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel, snackbarHostState, context) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is TrashEvent.ShowMessage -> context.getString(event.messageRes)
                is TrashEvent.ShowError -> event.error?.let {
                    AppErrorMessageResolver.resolve(context, it)
                } ?: event.message
            }
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    pendingDeleteEntryId?.let { entryId ->
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.entries_trash_delete_dialog_title),
            message = stringResource(StringsR.string.entries_trash_delete_dialog_message),
            confirmLabel = stringResource(StringsR.string.entries_trash_delete_dialog_confirm),
            isDestructive = true,
            onConfirm = {
                pendingDeleteEntryId = null
                viewModel.deletePermanently(entryId)
            },
            onDismiss = { pendingDeleteEntryId = null },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TrashTopBar(onBack = onBack)
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        TrashContentList(
            uiState = uiState,
            contentPadding = innerPadding,
            onRestore = viewModel::restore,
            onRequestDelete = { entryId -> pendingDeleteEntryId = entryId },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrashTopBar(
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(StringsR.string.entries_trash_title),
                style = LocalJournalFonts.current.topBarBrand,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        navigationIcon = {
            ExpressiveTopBarBackButton(onClick = onBack)
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun TrashContentList(
    uiState: TrashUiState,
    contentPadding: PaddingValues,
    onRestore: (String) -> Unit,
    onRequestDelete: (String) -> Unit,
) {
    val journalFonts = LocalJournalFonts.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()
    val topBlurZone = contentPadding.calculateTopPadding()
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = topBlurZone + 8.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 24.dp,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlur(
                    blurZoneHeight = topBlurZone,
                    scrollProgress = { listState.topScrollProgress() },
                )
                .consumeWindowInsets(contentPadding),
            contentPadding = resolvedPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "trash_info_banner", contentType = "info_banner") {
                TrashRetentionBanner()
            }

            when {
                uiState.isLoading -> {
                    item(key = "trash_loading", contentType = "loading_state") {
                        ExpressiveLoadingState(
                            message = stringResource(StringsR.string.entries_trash_loading),
                            contained = true,
                            modifier = Modifier.padding(top = 40.dp),
                        )
                    }
                }

                uiState.items.isEmpty() -> {
                    item(key = "trash_empty", contentType = "empty_state") {
                        ExpressiveEmptyState(
                            icon = Icons.Rounded.DeleteSweep,
                            title = stringResource(StringsR.string.entries_trash_empty_title),
                            body = stringResource(StringsR.string.entries_trash_empty_body),
                            modifier = Modifier.padding(top = 32.dp),
                        )
                    }
                }

                else -> {
                    items(
                        items = uiState.items,
                        key = { it.entry.id },
                        contentType = { "trash_card" },
                    ) { item ->
                        TrashEntryCard(
                            item = item,
                            journalFonts = journalFonts,
                            onRestore = { onRestore(item.entry.id) },
                            onDeletePermanently = { onRequestDelete(item.entry.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        ProgressiveTopBarScrim(
            scrimHeight = topBlurZone,
            scrollProgress = { listState.topScrollProgress() },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun TrashRetentionBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TrashBannerShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(StringsR.string.entries_trash_retention_banner),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrashEntryCard(
    item: TrashEntryUi,
    journalFonts: JournalFonts,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = item.entry
    val excerpt = remember(entry.bodyMarkdown) { stripMarkdown(entry.bodyMarkdown) }
    val displayTitle = entry.title.ifBlank { stringResource(StringsR.string.entries_trash_untitled) }
    val isUrgent = item.remainingDays <= 3

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = TrashCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val badgeContentColor = if (isUrgent) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            AssistChip(
                onClick = {},
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = formatRemainingDaysLabel(item.remainingDays),
                        style = journalFonts.chipLabel,
                        maxLines = 1,
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (isUrgent) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    labelColor = badgeContentColor,
                    leadingIconContentColor = badgeContentColor,
                ),
                border = null,
            )

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (excerpt.isNotBlank()) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDeletePermanently,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(StringsR.string.common_delete))
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onRestore,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestoreFromTrash,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(StringsR.string.entries_trash_action_restore))
                }
            }
        }
    }
}
