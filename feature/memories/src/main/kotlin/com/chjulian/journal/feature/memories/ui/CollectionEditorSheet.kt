package com.chjulian.journal.feature.memories.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.usecase.SaveCollectionUseCase
import com.chjulian.journal.resources.R as StringsR

private val IconTileShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CollectionEditorSheet(
    editingCollection: JournalCollection?,
    onSave: (
        name: String,
        description: String,
        shapeToken: ProfileAvatarShape,
        colorSeedArgb: Long,
        iconKey: CollectionIconKey,
    ) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingCollection) { mutableStateOf(editingCollection?.name.orEmpty()) }
    var description by remember(editingCollection) { mutableStateOf(editingCollection?.description.orEmpty()) }
    var selectedIcon by remember(editingCollection) {
        mutableStateOf(editingCollection?.iconKey ?: CollectionIconKey.BOOK)
    }
    var selectedShape by remember(editingCollection) {
        mutableStateOf(editingCollection?.shapeToken ?: ProfileAvatarShape.COOKIE_9)
    }
    var selectedColorArgb by remember(editingCollection) {
        mutableLongStateOf(editingCollection?.colorSeedArgb ?: CuratedCollectionColors.first())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val previewColor = remember(selectedColorArgb) { Color(selectedColorArgb) }
    val previewIconColor = remember(previewColor) { collectionContentColor(previewColor) }
    val canSave = name.trim().isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = 4.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (editingCollection == null) {
                            StringsR.string.memories_collection_new
                        } else {
                            StringsR.string.memories_collection_edit
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = selectedShape.toExpressiveShapeToken().toMaterialShape(),
                    color = previewColor,
                    contentColor = previewIconColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = selectedIcon.toImageVector(),
                            contentDescription = stringResource(selectedIcon.labelRes()),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(SaveCollectionUseCase.MAX_NAME_LENGTH) },
                label = { Text(stringResource(StringsR.string.memories_collection_name_label)) },
                placeholder = { Text(stringResource(StringsR.string.memories_collection_name_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(SaveCollectionUseCase.MAX_DESCRIPTION_LENGTH) },
                label = { Text(stringResource(StringsR.string.memories_collection_description_label)) },
                placeholder = { Text(stringResource(StringsR.string.memories_collection_description_placeholder)) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            CollectionIconGrid(
                selectedIcon = selectedIcon,
                onSelectIcon = { selectedIcon = it },
            )

            CollectionShapeRow(
                selectedShape = selectedShape,
                accentColor = previewColor,
                iconTint = previewIconColor,
                onSelectShape = { selectedShape = it },
            )

            CollectionColorRow(
                selectedColorArgb = selectedColorArgb,
                onSelectColor = { selectedColorArgb = it },
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onSave(
                            name,
                            description,
                            selectedShape,
                            selectedColorArgb,
                            selectedIcon,
                        )
                    },
                    enabled = canSave,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            if (editingCollection == null) {
                                StringsR.string.memories_collection_create
                            } else {
                                StringsR.string.memories_collection_save_changes
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (editingCollection != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(18.dp),
                        )
                        Text(stringResource(StringsR.string.memories_collection_delete))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && editingCollection != null) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.memories_collection_delete),
            message = stringResource(StringsR.string.memories_collection_delete_message, editingCollection.name),
            confirmLabel = stringResource(StringsR.string.common_delete),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(editingCollection.id)
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun CollectionIconGrid(
    selectedIcon: CollectionIconKey,
    onSelectIcon: (CollectionIconKey) -> Unit,
) {
    val rows = remember { CollectionIconKey.entries.chunked(4) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.memories_collection_icon_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { iconKey ->
                    val isSelected = selectedIcon == iconKey
                    Surface(
                        onClick = { onSelectIcon(iconKey) },
                        shape = IconTileShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        val iconLabel = stringResource(iconKey.labelRes())
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = iconKey.toImageVector(),
                                contentDescription = iconLabel,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = iconLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionShapeRow(
    selectedShape: ProfileAvatarShape,
    accentColor: Color,
    iconTint: Color,
    onSelectShape: (ProfileAvatarShape) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.memories_collection_shape_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProfileAvatarShape.entries.forEach { shapeOption ->
                val isSelected = selectedShape == shapeOption
                Surface(
                    onClick = { onSelectShape(shapeOption) },
                    shape = shapeOption.toExpressiveShapeToken().toMaterialShape(),
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (isSelected) iconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(shapeOption.labelRes()),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionColorRow(
    selectedColorArgb: Long,
    onSelectColor: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.memories_collection_color_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CuratedCollectionColors.forEach { colorArgb ->
                val isSelected = selectedColorArgb == colorArgb
                val swatchColor = remember(colorArgb) { Color(colorArgb) }
                Surface(
                    onClick = { onSelectColor(colorArgb) },
                    shape = CircleShape,
                    color = swatchColor,
                    border = if (isSelected) {
                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                    } else {
                        null
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(StringsR.string.memories_collection_color_selected_cd),
                                tint = collectionContentColor(swatchColor),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
