package com.chjulian.journal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppUpdateStatus
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.feature.settings.SettingsUiState
import com.chjulian.journal.feature.settings.SettingsViewModel
import com.chjulian.journal.feature.settings.navigation.SettingsCategory
import com.chjulian.journal.resources.R as StringsR

private data class SettingsMenuItem(
    val category: SettingsCategory,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier,
    selectedCategory: SettingsCategory? = null,
    showTrailingChevron: Boolean = true,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val personalizationItems = buildPersonalizationItems(state)
    val dataAndAiItems = buildDataAndAiItems(state)
    val appItems = buildAppItems(state)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(StringsR.string.settings_title),
                        style = LocalJournalFonts.current.topBarBrand,
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        ExpressiveTopBarBackButton(onClick = onNavigateBack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val topBlurZone = innerPadding.calculateTopPadding()
        val personalizationSectionTitle = stringResource(StringsR.string.settings_section_personalization_privacy)
        val backupsSectionTitle = stringResource(StringsR.string.settings_section_backups_assistant)
        val appSectionTitle = stringResource(StringsR.string.settings_section_app)

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .progressiveTopBlur(
                        blurZoneHeight = topBlurZone,
                        scrollProgress = { listState.topScrollProgress() },
                    ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
            ) {
                segmentedListItems(
                    items = personalizationItems,
                    key = { _, item -> item.category.name },
                    contentType = { _, _ -> "settings_menu_item" },
                    sectionTitle = personalizationSectionTitle,
                    sectionKey = "header_personalization",
                ) { index, count, item ->
                    SettingsHubRow(
                        index = index,
                        count = count,
                        item = item,
                        selected = selectedCategory == item.category,
                        showTrailingChevron = showTrailingChevron,
                        onClick = { onOpenCategory(item.category) },
                    )
                }

                item(key = "section_spacer", contentType = "settings_section_spacer") {
                    Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))
                }

                segmentedListItems(
                    items = dataAndAiItems,
                    key = { _, item -> item.category.name },
                    contentType = { _, _ -> "settings_menu_item" },
                    sectionTitle = backupsSectionTitle,
                    sectionKey = "header_data_ai",
                ) { index, count, item ->
                    SettingsHubRow(
                        index = index,
                        count = count,
                        item = item,
                        selected = selectedCategory == item.category,
                        showTrailingChevron = showTrailingChevron,
                        onClick = { onOpenCategory(item.category) },
                    )
                }

                item(key = "section_spacer_app", contentType = "settings_section_spacer") {
                    Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))
                }

                segmentedListItems(
                    items = appItems,
                    key = { _, item -> item.category.name },
                    contentType = { _, _ -> "settings_menu_item" },
                    sectionTitle = appSectionTitle,
                    sectionKey = "header_app",
                ) { index, count, item ->
                    SettingsHubRow(
                        index = index,
                        count = count,
                        item = item,
                        selected = selectedCategory == item.category,
                        showTrailingChevron = showTrailingChevron,
                        onClick = { onOpenCategory(item.category) },
                    )
                }
            }

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { listState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun SettingsHubRow(
    index: Int,
    count: Int,
    item: SettingsMenuItem,
    selected: Boolean,
    showTrailingChevron: Boolean,
    onClick: () -> Unit,
) {
    SegmentedListRow(
        index = index,
        count = count,
        title = item.title,
        subtitle = item.subtitle,
        leadingIcon = item.icon,
        selected = selected,
        trailingContent = if (showTrailingChevron) {
            {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                )
            }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun buildPersonalizationItems(state: SettingsUiState): List<SettingsMenuItem> = listOf(
    SettingsMenuItem(
        category = SettingsCategory.APPEARANCE,
        title = stringResource(StringsR.string.settings_category_appearance),
        subtitle = appearanceSubtitle(state.preferences),
        icon = Icons.Rounded.Palette,
    ),
    SettingsMenuItem(
        category = SettingsCategory.REMINDERS,
        title = stringResource(StringsR.string.settings_category_reminders),
        subtitle = remindersSubtitle(state.reminderConfig),
        icon = Icons.Rounded.NotificationsActive,
    ),
    SettingsMenuItem(
        category = SettingsCategory.PRIVACY_SECURITY,
        title = stringResource(StringsR.string.settings_category_privacy_security),
        subtitle = securitySubtitle(state.securityConfig),
        icon = Icons.Rounded.Lock,
    ),
)

@Composable
private fun buildDataAndAiItems(state: SettingsUiState): List<SettingsMenuItem> {
    val cloudSubtitle = if (state.cloudBackupEnabled) cloudBackupSubtitle(state.cloudBackupConfig) else null
    val dataSubtitle = stringResource(StringsR.string.settings_hub_data_export_subtitle)
    val aiSubtitle = localAiSubtitle(state.localAiStatus)
    val cloudTitle = stringResource(StringsR.string.settings_category_cloud_backup)
    val dataTitle = stringResource(StringsR.string.settings_category_data_export)
    val aiTitle = stringResource(StringsR.string.settings_category_local_ai)
    return buildList {
        if (state.cloudBackupEnabled && cloudSubtitle != null) {
            add(
                SettingsMenuItem(
                    category = SettingsCategory.CLOUD_BACKUP,
                    title = cloudTitle,
                    subtitle = cloudSubtitle,
                    icon = Icons.Rounded.CloudDone,
                ),
            )
        }
        add(
            SettingsMenuItem(
                category = SettingsCategory.DATA_EXPORT,
                title = dataTitle,
                subtitle = dataSubtitle,
                icon = Icons.Rounded.Archive,
            ),
        )
        add(
            SettingsMenuItem(
                category = SettingsCategory.LOCAL_AI,
                title = aiTitle,
                subtitle = aiSubtitle,
                icon = Icons.Rounded.Psychology,
            ),
        )
    }
}

@Composable
private fun buildAppItems(state: SettingsUiState): List<SettingsMenuItem> = listOf(
    SettingsMenuItem(
        category = SettingsCategory.APP_UPDATES,
        title = stringResource(StringsR.string.settings_category_app_updates),
        subtitle = appUpdatesSubtitle(state.appVersionName, state.appUpdateStatus),
        icon = Icons.Rounded.SystemUpdate,
    ),
)

@Composable
private fun appUpdatesSubtitle(currentVersionName: String, status: AppUpdateStatus): String = when (status) {
    is AppUpdateStatus.UpdateAvailable -> stringResource(
        StringsR.string.settings_hub_updates_available,
        status.release.versionName,
    )
    is AppUpdateStatus.ReadyToInstall -> stringResource(
        StringsR.string.settings_hub_updates_ready,
        status.release.versionName,
    )
    is AppUpdateStatus.Downloading -> stringResource(
        StringsR.string.settings_hub_updates_downloading,
        status.release.versionName,
    )
    AppUpdateStatus.Checking -> stringResource(StringsR.string.settings_hub_updates_checking)
    else -> stringResource(StringsR.string.settings_hub_version, currentVersionName)
}

@Composable
private fun appearanceSubtitle(preferences: UserPreferences): String {
    val parts = mutableListOf(
        preferences.themeMode.localizedLabel(),
        preferences.colorScheme.localizedLabel(),
    )
    if (preferences.appFontFamily != AppFontFamily.GOOGLE_SANS_FLEX) {
        parts += preferences.appFontFamily.localizedLabel()
    }
    if (preferences.entriesLayoutMode != EntriesLayoutMode.CARDS) {
        parts += preferences.entriesLayoutMode.localizedLabel()
    }
    return parts.joinToString(" · ")
}

@Composable
private fun remindersSubtitle(config: ReminderConfig): String {
    val activeCount = config.slots.count { it.enabled }
    return if (activeCount == 0) {
        stringResource(StringsR.string.reminder_off)
    } else {
        pluralStringResource(StringsR.plurals.reminder_active_count, activeCount, activeCount)
    }
}

@Composable
private fun securitySubtitle(config: SecurityConfig): String = when {
    config.appLockEnabled && config.biometricEnabled -> stringResource(StringsR.string.settings_hub_security_pin_biometric)
    config.appLockEnabled -> stringResource(StringsR.string.settings_hub_security_pin)
    else -> stringResource(StringsR.string.settings_hub_security_none)
}

@Composable
private fun cloudBackupSubtitle(config: CloudBackupConfig): String = when {
    config.connected && config.frequency.isAutomatic -> stringResource(
        StringsR.string.settings_hub_cloud_connected_auto,
        config.frequency.localizedLabel(),
        if (config.wifiOnly) {
            stringResource(StringsR.string.settings_hub_cloud_wifi_only)
        } else {
            stringResource(StringsR.string.settings_hub_cloud_wifi_and_data)
        },
    )
    config.connected -> stringResource(StringsR.string.settings_hub_cloud_connected)
    else -> stringResource(StringsR.string.settings_hub_cloud_disconnected)
}

@Composable
private fun localAiSubtitle(status: LocalAiModelStatus): String = when (status) {
    is LocalAiModelStatus.Ready -> stringResource(StringsR.string.settings_hub_ai_ready, status.modelLabel)
    is LocalAiModelStatus.Downloading -> stringResource(StringsR.string.settings_hub_ai_downloading)
    is LocalAiModelStatus.Error -> stringResource(StringsR.string.settings_hub_ai_error)
    LocalAiModelStatus.NotInstalled -> stringResource(StringsR.string.settings_hub_ai_not_installed)
}
