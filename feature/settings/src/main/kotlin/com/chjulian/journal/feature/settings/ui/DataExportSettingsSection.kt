package com.chjulian.journal.feature.settings.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.model.ExportSummary
import com.chjulian.journal.resources.R as StringsR
import java.util.Locale

private const val DEFAULT_EXPORT_FILE_NAME = "journal_export.zip"
private const val ZIP_MIME_TYPE = "application/zip"
private val IMPORT_ZIP_MIME_TYPES = arrayOf("application/zip", "application/octet-stream")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DataExportSettingsSection(
    saveCapturedPhotosToGallery: Boolean,
    onSaveCapturedPhotosToGalleryChange: (Boolean) -> Unit,
    includeMedia: Boolean,
    includeTrash: Boolean,
    exportProgress: ExportProgress?,
    isImportingZip: Boolean,
    onIncludeMediaChange: (Boolean) -> Unit,
    onIncludeTrashChange: (Boolean) -> Unit,
    onStartExport: (String) -> Unit,
    onCancelExport: () -> Unit,
    onImportZip: (String) -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ZIP_MIME_TYPE),
    ) { uri: Uri? ->
        if (uri != null) {
            onStartExport(uri.toString())
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            onImportZip(uri.toString())
        }
    }
    val isExporting = exportProgress is ExportProgress.Preparing || exportProgress is ExportProgress.InProgress

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionDescription(
            text = stringResource(StringsR.string.settings_data_description),
        )

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            SegmentedListSectionHeader(title = stringResource(StringsR.string.settings_camera_section_title))
            SettingsSegmentedSwitchRow(
                index = 0,
                count = 1,
                leadingIcon = Icons.Rounded.PhotoCamera,
                title = stringResource(StringsR.string.settings_save_photos_title),
                subtitle = stringResource(StringsR.string.settings_save_photos_subtitle),
                checked = saveCapturedPhotosToGallery,
                onCheckedChange = onSaveCapturedPhotosToGalleryChange,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            SegmentedListSectionHeader(title = stringResource(StringsR.string.settings_local_backup_section_title))
            SettingsSegmentedSwitchRow(
                index = 0,
                count = 2,
                leadingIcon = Icons.Rounded.PermMedia,
                title = stringResource(StringsR.string.settings_include_media_title),
                subtitle = stringResource(StringsR.string.settings_include_media_subtitle),
                checked = includeMedia,
                onCheckedChange = onIncludeMediaChange,
            )
            SettingsSegmentedSwitchRow(
                index = 1,
                count = 2,
                leadingIcon = Icons.Rounded.DeleteOutline,
                title = stringResource(StringsR.string.settings_include_trash_title),
                subtitle = stringResource(StringsR.string.settings_include_trash_subtitle),
                checked = includeTrash,
                onCheckedChange = onIncludeTrashChange,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isExporting) {
                ExportProgressPanel(
                    progress = exportProgress,
                    onCancel = onCancelExport,
                )
            } else {
                Button(
                    onClick = { exportLauncher.launch(DEFAULT_EXPORT_FILE_NAME) },
                    enabled = !isImportingZip,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(StringsR.string.settings_export_button))
                }
            }

            if (isImportingZip) {
                ImportProgressPanel()
            } else {
                OutlinedButton(
                    onClick = { importLauncher.launch(IMPORT_ZIP_MIME_TYPES) },
                    enabled = !isExporting,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(StringsR.string.settings_import_button))
                }
            }

            when (exportProgress) {
                is ExportProgress.Completed -> ExportCompletedBanner(summary = exportProgress.summary)
                is ExportProgress.Failed -> ExportFailedBanner(
                    message = exportProgress.message.ifBlank { stringResource(StringsR.string.error_export) },
                )
                else -> Unit
            }
        }

        SegmentedListRow(
            index = 0,
            count = 1,
            title = stringResource(StringsR.string.settings_trash_title),
            subtitle = stringResource(StringsR.string.settings_trash_subtitle),
            leadingIcon = Icons.Rounded.DeleteOutline,
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                )
            },
            onClick = onOpenTrash,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportProgressPanel() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SegmentedListDefaults.CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(StringsR.string.settings_import_in_progress),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExportProgressPanel(
    progress: ExportProgress,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SegmentedListDefaults.CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val label = when (progress) {
            ExportProgress.Preparing -> stringResource(StringsR.string.settings_export_preparing)
            is ExportProgress.InProgress -> progress.message
            else -> ""
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) {
                Text(text = stringResource(StringsR.string.common_cancel))
            }
        }
        if (progress is ExportProgress.InProgress && progress.total > 0) {
            LinearWavyProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "${progress.processed} / ${progress.total}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ExportCompletedBanner(summary: ExportSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(StringsR.string.settings_export_completed_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(
                    StringsR.string.settings_export_completed_summary,
                    pluralStringResource(StringsR.plurals.settings_count_entries, summary.entryCount, summary.entryCount),
                    pluralStringResource(StringsR.plurals.settings_count_media, summary.mediaCount, summary.mediaCount),
                    formatBytes(summary.totalBytes),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ExportFailedBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val locale = Locale.getDefault()
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(locale, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(locale, "%.1f MB", mb)
}
