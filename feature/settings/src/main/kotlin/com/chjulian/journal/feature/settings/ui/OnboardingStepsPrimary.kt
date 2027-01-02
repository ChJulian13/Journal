package com.chjulian.journal.feature.settings.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveAvatar
import com.chjulian.journal.designsystem.component.ExpressiveAvatarKind
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WelcomeIntroStep(
    cloudBackupEnabled: Boolean,
    onOpenRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(68.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(StringsR.string.onboarding_welcome_title),
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(StringsR.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            WelcomeFeatureRow(
                icon = Icons.Rounded.Lock,
                title = stringResource(StringsR.string.onboarding_welcome_feature_privacy_title),
                subtitle = stringResource(StringsR.string.onboarding_welcome_feature_privacy_subtitle),
            )
            WelcomeFeatureRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(StringsR.string.onboarding_welcome_feature_media_title),
                subtitle = stringResource(StringsR.string.onboarding_welcome_feature_media_subtitle),
            )
            WelcomeFeatureRow(
                icon = Icons.Rounded.Insights,
                title = stringResource(StringsR.string.onboarding_welcome_feature_progress_title),
                subtitle = stringResource(StringsR.string.onboarding_welcome_feature_progress_subtitle),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        FilledTonalButton(
            onClick = onOpenRestoreBackup,
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = if (cloudBackupEnabled) {
                    Icons.Rounded.CloudDownload
                } else {
                    Icons.Rounded.FileOpen
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(StringsR.string.onboarding_welcome_restore_cta),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IdentityProfileStep(
    displayName: String,
    avatarMode: AvatarMode,
    avatarShape: ProfileAvatarShape,
    avatarPhotoPath: String?,
    isImportingAvatar: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onSelectShape: (ProfileAvatarShape) -> Unit,
    onImportPhoto: (String) -> Unit,
    onClearPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onImportPhoto(uri.toString())
    }
    val hasPhoto = avatarMode == AvatarMode.PHOTO && !avatarPhotoPath.isNullOrBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        OnboardingStepEyebrow(
            icon = Icons.Rounded.Face,
            label = stringResource(StringsR.string.onboarding_profile_eyebrow),
            shapeToken = ExpressiveShapeToken.COOKIE_9,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_profile_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(StringsR.string.onboarding_profile_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                ExpressiveAvatar(
                    kind = if (hasPhoto) ExpressiveAvatarKind.PHOTO else ExpressiveAvatarKind.INITIALS,
                    displayName = displayName,
                    photoPath = avatarPhotoPath,
                    shapeToken = avatarShape.toExpressiveShapeToken(),
                    size = 112.dp,
                    modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                )
                if (isImportingAvatar) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            LoadingIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !isImportingAvatar,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(
                            if (hasPhoto) {
                                StringsR.string.onboarding_profile_change_photo
                            } else {
                                StringsR.string.onboarding_profile_choose_photo
                            },
                        ),
                    )
                }
                if (hasPhoto) {
                    TextButton(
                        onClick = onClearPhoto,
                        enabled = !isImportingAvatar,
                    ) {
                        Text(text = stringResource(StringsR.string.onboarding_profile_remove_photo))
                    }
                }
            }
        }

        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            label = { Text(text = stringResource(StringsR.string.onboarding_profile_name_label)) },
            placeholder = { Text(text = stringResource(StringsR.string.onboarding_profile_name_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_profile_avatar_shape_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(
                    items = ProfileAvatarShape.entries,
                    key = { it.name },
                ) { shapeOption ->
                    val selected = shapeOption == avatarShape
                    val shapeLabel = shapeOption.localizedLabel()
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "avatar_shape_color",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "avatar_shape_content",
                    )
                    val materialShape = shapeOption.toExpressiveShapeToken().toMaterialShape()
                    Surface(
                        shape = materialShape,
                        color = containerColor,
                        contentColor = contentColor,
                        border = if (selected) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(materialShape)
                            .clickable(role = Role.RadioButton) { onSelectShape(shapeOption) }
                            .semantics { contentDescription = shapeLabel },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearanceThemeStep(
    displayName: String,
    themeMode: AppThemeMode,
    colorScheme: AppColorScheme,
    pureBlackDark: Boolean,
    entriesLayoutMode: EntriesLayoutMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorSchemeChange: (AppColorScheme) -> Unit,
    onPureBlackDarkChange: (Boolean) -> Unit,
    onEntriesLayoutModeChange: (EntriesLayoutMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        OnboardingStepEyebrow(
            icon = Icons.Rounded.Palette,
            label = stringResource(StringsR.string.onboarding_appearance_eyebrow),
            shapeToken = ExpressiveShapeToken.SUNNY,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(StringsR.string.onboarding_appearance_title),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(StringsR.string.onboarding_appearance_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OnboardingLiveEntryPreview(
            displayName = displayName,
            entriesLayoutMode = entriesLayoutMode,
        )

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            OnboardingThemeModeCard(
                index = 0,
                count = 4,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
            )
            OnboardingColorSwatchesCard(
                index = 1,
                count = 4,
                selectedScheme = colorScheme,
                supportsDynamicColor = supportsDynamicColor,
                previewDark = previewDark,
                onSchemeSelected = onColorSchemeChange,
            )
            SettingsSegmentedSwitchRow(
                index = 2,
                count = 4,
                leadingIcon = Icons.Rounded.Contrast,
                title = stringResource(StringsR.string.settings_pure_black_title),
                subtitle = stringResource(StringsR.string.settings_pure_black_short_subtitle),
                checked = pureBlackDark,
                onCheckedChange = onPureBlackDarkChange,
            )
            OnboardingEntriesLayoutCard(
                index = 3,
                count = 4,
                entriesLayoutMode = entriesLayoutMode,
                onEntriesLayoutModeChange = onEntriesLayoutModeChange,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingLiveEntryPreview(
    displayName: String,
    entriesLayoutMode: EntriesLayoutMode,
) {
    val greeting = if (displayName.isNotBlank()) {
        stringResource(StringsR.string.onboarding_preview_greeting, displayName.trim())
    } else {
        stringResource(StringsR.string.onboarding_preview_default_title)
    }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    AnimatedContent(
        targetState = entriesLayoutMode,
        transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
        label = "onboarding_layout_preview",
        modifier = Modifier.fillMaxWidth(),
    ) { mode ->
        when (mode) {
            EntriesLayoutMode.CARDS -> OnboardingCardsPreview(greeting = greeting)
            EntriesLayoutMode.LIST -> OnboardingListPreview(greeting = greeting)
            EntriesLayoutMode.MASONRY -> OnboardingMasonryPreview(greeting = greeting)
        }
    }
}

@Composable
private fun OnboardingCardsPreview(greeting: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(StringsR.string.onboarding_preview_today),
                    style = LocalJournalFonts.current.editorialDate,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = stringResource(StringsR.string.onboarding_preview_mood_chip),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingListPreview(greeting: String) {
    Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
        listOf(
            Triple("29", greeting, true),
            Triple("28", stringResource(StringsR.string.onboarding_preview_list_second), false),
        ).forEachIndexed { index, (day, title, showThumb) ->
            Surface(
                shape = SegmentedListDefaults.itemShapes(index = index, count = 2).shape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = day,
                        style = LocalJournalFonts.current.editorialDate,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (showThumb) 0.78f else 0.56f)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        )
                    }
                    if (showThumb) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingMasonryPreview(greeting: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.weight(1f),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                )
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.35f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.22f)),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    repeat(2) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingEntriesLayoutCard(
    index: Int,
    count: Int,
    entriesLayoutMode: EntriesLayoutMode,
    onEntriesLayoutModeChange: (EntriesLayoutMode) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val modes = EntriesLayoutMode.entries
    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = when (entriesLayoutMode) {
                        EntriesLayoutMode.CARDS -> Icons.Rounded.ViewAgenda
                        EntriesLayoutMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                        EntriesLayoutMode.MASONRY -> Icons.Rounded.Dashboard
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(StringsR.string.settings_entries_layout_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                modes.forEachIndexed { modeIndex, mode ->
                    val shapes = when (modeIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = entriesLayoutMode == mode,
                        onCheckedChange = { if (it) onEntriesLayoutModeChange(mode) },
                        shapes = shapes,
                        colors = buttonColors,
                        contentPadding = PaddingValues(start = 8.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = mode.localizedLabel(),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingThemeModeCard(
    index: Int,
    count: Int,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val modes = AppThemeMode.entries
    val buttonColors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = when (themeMode) {
                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(StringsR.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                modes.forEachIndexed { modeIndex, mode ->
                    val shapes = when (modeIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = themeMode == mode,
                        onCheckedChange = { if (it) onThemeModeChange(mode) },
                        shapes = shapes,
                        colors = buttonColors,
                        contentPadding = PaddingValues(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = mode.localizedLabel(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingColorSwatchesCard(
    index: Int,
    count: Int,
    selectedScheme: AppColorScheme,
    supportsDynamicColor: Boolean,
    previewDark: Boolean,
    onSchemeSelected: (AppColorScheme) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape
    val swatches = remember { AppColorScheme.entries.filter { it != AppColorScheme.DYNAMIC } }
    val totalItems = (if (supportsDynamicColor) 1 else 0) + swatches.size

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(StringsR.string.settings_color_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (supportsDynamicColor) {
                    item(key = AppColorScheme.DYNAMIC.name) {
                        val isSelected = selectedScheme == AppColorScheme.DYNAMIC
                        val dynamicColors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { if (it) onSchemeSelected(AppColorScheme.DYNAMIC) },
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            colors = dynamicColors,
                            contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.FormatColorFill,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = AppColorScheme.DYNAMIC.localizedLabel(),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = swatches,
                    key = { _, scheme -> scheme.name },
                ) { swatchIndex, scheme ->
                    val itemIndex = (if (supportsDynamicColor) 1 else 0) + swatchIndex
                    val shapes = when (itemIndex) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        totalItems - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    val seedArgb = scheme.seedColorArgb ?: return@itemsIndexed
                    val seedColor = Color(seedArgb)
                    val swatchScheme = remember(scheme, previewDark) {
                        buildSeededColorScheme(seedColor = seedColor, darkTheme = previewDark)
                    }
                    val isSelected = selectedScheme == scheme
                    val swatchColors = ToggleButtonDefaults.colors(
                        containerColor = if (previewDark) swatchScheme.primaryContainer else seedColor,
                        contentColor = swatchScheme.onPrimaryContainer,
                        checkedContainerColor = swatchScheme.primary,
                        checkedContentColor = swatchScheme.onPrimary,
                    )

                    val schemeLabel = scheme.localizedLabel()
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { if (it) onSchemeSelected(scheme) },
                        shapes = shapes,
                        colors = swatchColors,
                        contentPadding = if (isSelected) {
                            PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 10.dp)
                        } else {
                            PaddingValues(0.dp)
                        },
                        modifier = Modifier
                            .height(44.dp)
                            .widthIn(min = 44.dp)
                            .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                            .semantics { contentDescription = schemeLabel },
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = schemeLabel,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
                            Box(modifier = Modifier.size(1.dp))
                        }
                    }
                }
            }
        }
    }
}

internal fun ProfileAvatarShape.toExpressiveShapeToken(): ExpressiveShapeToken = when (this) {
    ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
    ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
    ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
    ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
    ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
    ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
    ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
    ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
}
