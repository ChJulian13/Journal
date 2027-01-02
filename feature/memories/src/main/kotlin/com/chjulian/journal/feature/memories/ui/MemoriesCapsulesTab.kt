package com.chjulian.journal.feature.memories.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.resources.R as StringsR

private val CapsuleCardShape = RoundedCornerShape(24.dp)

@Composable
internal fun MemoriesCapsulesTab(
    tabBar: @Composable () -> Unit,
    capsules: List<TimeCapsule>,
    nowEpochMs: Long,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onSealNewCapsule: () -> Unit,
    onOpenCapsule: (String) -> Unit,
    onConvertCapsuleToEntry: (String) -> Unit,
    onOpenConvertedEntry: (String) -> Unit,
    onDeleteCapsule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDeleteCapsule by remember { mutableStateOf<TimeCapsule?>(null) }

    val readyCapsules = remember(capsules, nowEpochMs) {
        capsules.filter { !it.isOpened && it.isUnlocked(nowEpochMs) }
    }
    val sealedCapsules = remember(capsules, nowEpochMs) {
        capsules.filter { it.isSealed(nowEpochMs) }
    }
    val openedCapsules = remember(capsules) {
        capsules.filter { it.isOpened }
            .sortedByDescending { it.openedAtEpochMs ?: it.unlockAtEpochMs }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(
            key = "memories_tab_bar",
            contentType = "memories_tab_bar",
        ) {
            tabBar()
        }
        if (capsules.isEmpty()) {
            item(
                key = "capsules_empty_state",
                contentType = "capsules_empty_state",
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.HourglassTop,
                    title = stringResource(StringsR.string.memories_capsules_empty_title),
                    body = stringResource(StringsR.string.memories_capsules_empty_body),
                    actionLabel = stringResource(StringsR.string.memories_capsules_empty_action),
                    onAction = onSealNewCapsule,
                )
            }
        } else {
            if (readyCapsules.isNotEmpty()) {
                item(
                    key = "header_ready_capsules",
                    contentType = "capsule_section_header",
                ) {
                    SegmentedListSectionHeader(
                        title = stringResource(StringsR.string.memories_capsules_section_ready),
                    )
                }
                items(
                    items = readyCapsules,
                    key = { capsule -> "ready_${capsule.id}" },
                    contentType = { "capsule_ready_card" },
                ) { capsule ->
                    ReadyCapsuleCard(
                        capsule = capsule,
                        onOpen = { onOpenCapsule(capsule.id) },
                        onRequestDelete = { pendingDeleteCapsule = capsule },
                    )
                }
            }

            if (sealedCapsules.isNotEmpty()) {
                item(
                    key = "header_sealed_capsules",
                    contentType = "capsule_section_header",
                ) {
                    SegmentedListSectionHeader(
                        title = stringResource(StringsR.string.memories_capsules_section_sealed),
                        modifier = Modifier.padding(top = if (readyCapsules.isNotEmpty()) 6.dp else 0.dp),
                    )
                }
                items(
                    items = sealedCapsules,
                    key = { capsule -> "sealed_${capsule.id}" },
                    contentType = { "capsule_sealed_card" },
                ) { capsule ->
                    SealedCapsuleCard(
                        capsule = capsule,
                        nowEpochMs = nowEpochMs,
                        onRequestDelete = { pendingDeleteCapsule = capsule },
                    )
                }
            }

            if (openedCapsules.isNotEmpty()) {
                item(
                    key = "header_opened_capsules",
                    contentType = "capsule_section_header",
                ) {
                    SegmentedListSectionHeader(
                        title = stringResource(StringsR.string.memories_capsules_section_opened),
                        modifier = Modifier.padding(
                            top = if (readyCapsules.isNotEmpty() || sealedCapsules.isNotEmpty()) 6.dp else 0.dp,
                        ),
                    )
                }
                items(
                    items = openedCapsules,
                    key = { capsule -> "opened_${capsule.id}" },
                    contentType = { "capsule_opened_card" },
                ) { capsule ->
                    OpenedCapsuleCard(
                        capsule = capsule,
                        onRead = { onOpenCapsule(capsule.id) },
                        onConvert = { onConvertCapsuleToEntry(capsule.id) },
                        onOpenEntry = { entryId -> onOpenConvertedEntry(entryId) },
                        onRequestDelete = { pendingDeleteCapsule = capsule },
                    )
                }
            }
        }
    }

    pendingDeleteCapsule?.let { capsule ->
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.memories_capsule_delete_title),
            message = stringResource(StringsR.string.memories_capsule_delete_message, capsule.title),
            confirmLabel = stringResource(StringsR.string.common_delete),
            isDestructive = true,
            onConfirm = {
                pendingDeleteCapsule = null
                onDeleteCapsule(capsule.id)
            },
            onDismiss = { pendingDeleteCapsule = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReadyCapsuleCard(
    capsule: TimeCapsule,
    onOpen: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Surface(
        shape = CapsuleCardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialShapes.SoftBurst.toShape(),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = stringResource(StringsR.string.memories_capsule_ready_cd),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = capsule.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            StringsR.string.memories_capsule_ready_subtitle,
                            formatShortDate(capsule.createdAtEpochMs),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }

                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(StringsR.string.memories_capsule_delete_title),
                    )
                }
            }

            Button(
                onClick = onOpen,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Drafts,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(18.dp),
                )
                Text(stringResource(StringsR.string.memories_capsule_open_button))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SealedCapsuleCard(
    capsule: TimeCapsule,
    nowEpochMs: Long,
    onRequestDelete: () -> Unit,
) {
    Surface(
        shape = CapsuleCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = MaterialShapes.SoftBurst.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(StringsR.string.memories_capsule_sealed_cd),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = capsule.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatCapsuleCountdownText(
                        unlockAtEpochMs = capsule.unlockAtEpochMs,
                        nowEpochMs = nowEpochMs,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(
                            StringsR.string.memories_capsule_unlock_short,
                            formatShortDate(capsule.unlockAtEpochMs),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(onClick = onRequestDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(StringsR.string.memories_capsule_delete_sealed_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OpenedCapsuleCard(
    capsule: TimeCapsule,
    onRead: () -> Unit,
    onConvert: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onRequestDelete: () -> Unit,
) {
    Surface(
        shape = CapsuleCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = stringResource(StringsR.string.memories_capsule_opened_cd),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = capsule.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val openedDate = capsule.openedAtEpochMs ?: capsule.unlockAtEpochMs
                    Text(
                        text = stringResource(
                            StringsR.string.memories_capsule_opened_on,
                            formatShortDate(openedDate),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(StringsR.string.memories_capsule_delete_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onRead,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(StringsR.string.memories_capsule_read_letter), maxLines = 1)
                }

                val convertedEntryId = capsule.convertedEntryId
                if (convertedEntryId != null) {
                    TextButton(
                        onClick = { onOpenEntry(convertedEntryId) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(StringsR.string.memories_view_entry), maxLines = 1)
                    }
                } else {
                    TextButton(
                        onClick = onConvert,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(StringsR.string.memories_capsule_convert_short),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
