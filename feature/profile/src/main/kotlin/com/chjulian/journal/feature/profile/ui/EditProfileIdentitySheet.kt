package com.chjulian.journal.feature.profile.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveAvatar
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.usecase.UpdateProfileIdentityUseCase
import com.chjulian.journal.resources.R as StringsR

private val ShapeOptionCardShape = RoundedCornerShape(18.dp)
private val IconOptionCardShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EditProfileIdentitySheet(
    profile: UserProfile,
    avatarPhotoPath: String?,
    isImportingAvatar: Boolean,
    onSave: (
        displayName: String,
        motto: String,
        avatarMode: AvatarMode,
        avatarIconKey: ProfileAvatarIconKey,
        avatarShape: ProfileAvatarShape,
    ) -> Unit,
    onImportPhoto: (String) -> Unit,
    onClearPhoto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftName by remember { mutableStateOf(profile.displayName) }
    var draftMotto by remember { mutableStateOf(profile.motto) }
    var draftMode by remember { mutableStateOf(profile.avatarMode) }
    var draftIconKey by remember { mutableStateOf(profile.avatarIconKey) }
    var draftShape by remember { mutableStateOf(profile.avatarShape) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            draftMode = AvatarMode.PHOTO
            onImportPhoto(uri.toString())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.profile_edit_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            AvatarLivePreview(
                draftMode = draftMode,
                draftName = draftName,
                draftIconKey = draftIconKey,
                draftShape = draftShape,
                avatarPhotoPath = avatarPhotoPath,
                isImportingAvatar = isImportingAvatar,
            )

            AvatarModeSelector(
                selectedMode = draftMode,
                onSelectMode = { draftMode = it },
            )

            if (draftMode == AvatarMode.PHOTO) {
                AvatarPhotoControls(
                    hasPhoto = !profile.avatarPhotoRelativePath.isNullOrBlank(),
                    isImporting = isImportingAvatar,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onClearPhoto = {
                        onClearPhoto()
                        draftMode = AvatarMode.INITIALS
                    },
                )
            }

            if (draftMode == AvatarMode.ICON) {
                IconPickerRow(
                    selectedIconKey = draftIconKey,
                    onSelectIconKey = { draftIconKey = it },
                )
            }

            AvatarShapePickerRow(
                selectedShape = draftShape,
                onSelectShape = { draftShape = it },
            )

            IdentityTextFields(
                name = draftName,
                motto = draftMotto,
                onNameChange = {
                    draftName = it.take(UpdateProfileIdentityUseCase.MAX_DISPLAY_NAME_LENGTH)
                },
                onMottoChange = {
                    draftMotto = it.take(UpdateProfileIdentityUseCase.MAX_MOTTO_LENGTH)
                },
            )

            Button(
                onClick = {
                    onSave(draftName, draftMotto, draftMode, draftIconKey, draftShape)
                },
                enabled = !isImportingAvatar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringsR.string.common_save),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AvatarLivePreview(
    draftMode: AvatarMode,
    draftName: String,
    draftIconKey: ProfileAvatarIconKey,
    draftShape: ProfileAvatarShape,
    avatarPhotoPath: String?,
    isImportingAvatar: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            ExpressiveAvatar(
                kind = draftMode.toExpressiveKind(),
                displayName = draftName,
                avatarIcon = draftIconKey.toImageVector(),
                photoPath = avatarPhotoPath,
                shapeToken = draftShape.toExpressiveShapeToken(),
                size = 96.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (isImportingAvatar) {
                LoadingIndicator(modifier = Modifier.size(44.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AvatarModeSelector(
    selectedMode: AvatarMode,
    onSelectMode: (AvatarMode) -> Unit,
) {
    val options = remember {
        listOf(
            AvatarMode.INITIALS to StringsR.string.profile_avatar_mode_initials,
            AvatarMode.ICON to StringsR.string.profile_avatar_mode_icon,
            AvatarMode.PHOTO to StringsR.string.profile_avatar_mode_photo,
        )
    }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (mode, labelRes) ->
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selectedMode == mode,
                onCheckedChange = { checked -> if (checked) onSelectMode(mode) },
                shapes = shapes,
                colors = colors,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AvatarPhotoControls(
    hasPhoto: Boolean,
    isImporting: Boolean,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(
            onClick = onPickPhoto,
            enabled = !isImporting,
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (hasPhoto) {
                        StringsR.string.profile_avatar_change_photo
                    } else {
                        StringsR.string.profile_avatar_choose_photo
                    },
                ),
            )
        }

        if (hasPhoto) {
            TextButton(
                onClick = onClearPhoto,
                enabled = !isImporting,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = stringResource(StringsR.string.profile_avatar_remove_photo))
            }
        }
    }
}

@Composable
private fun IconPickerRow(
    selectedIconKey: ProfileAvatarIconKey,
    onSelectIconKey: (ProfileAvatarIconKey) -> Unit,
) {
    val options = remember { ProfileAvatarIconKey.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.profile_avatar_pick_icon),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = options,
                key = { it.name },
                contentType = { "avatar_icon_option" },
            ) { option ->
                val selected = selectedIconKey == option
                val optionLabel = stringResource(option.labelRes())
                Surface(
                    shape = IconOptionCardShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(IconOptionCardShape)
                        .clickable { onSelectIconKey(option) }
                        .semantics { contentDescription = optionLabel },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = option.toImageVector(),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarShapePickerRow(
    selectedShape: ProfileAvatarShape,
    onSelectShape: (ProfileAvatarShape) -> Unit,
) {
    val shapes = remember { ProfileAvatarShape.entries }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.profile_avatar_pick_shape),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(
                items = shapes,
                key = { it.name },
                contentType = { "avatar_shape_option" },
            ) { option ->
                val selected = selectedShape == option
                Surface(
                    shape = ShapeOptionCardShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (selected) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .width(74.dp)
                        .clip(ShapeOptionCardShape)
                        .clickable { onSelectShape(option) },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = option.toExpressiveShapeToken().toMaterialShape(),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                            },
                            modifier = Modifier.size(32.dp),
                        ) {}
                        Text(
                            text = stringResource(option.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IdentityTextFields(
    name: String,
    motto: String,
    onNameChange: (String) -> Unit,
    onMottoChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(StringsR.string.profile_name_label)) },
            placeholder = { Text(stringResource(StringsR.string.profile_name_placeholder)) },
            singleLine = true,
            supportingText = {
                Text(
                    stringResource(
                        StringsR.string.profile_counter,
                        name.length,
                        UpdateProfileIdentityUseCase.MAX_DISPLAY_NAME_LENGTH,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = motto,
            onValueChange = onMottoChange,
            label = { Text(stringResource(StringsR.string.profile_motto_label)) },
            placeholder = { Text(stringResource(StringsR.string.profile_motto_placeholder)) },
            maxLines = 3,
            supportingText = {
                Text(
                    stringResource(
                        StringsR.string.profile_counter,
                        motto.length,
                        UpdateProfileIdentityUseCase.MAX_MOTTO_LENGTH,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
