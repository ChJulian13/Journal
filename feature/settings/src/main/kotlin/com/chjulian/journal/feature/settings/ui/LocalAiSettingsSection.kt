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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus

private val LOCAL_MODEL_MIME_TYPES = arrayOf("application/octet-stream", "*/*")

@Composable
fun LocalAiSettingsSection(
    status: LocalAiModelStatus,
    onDownloadModel: (LocalAiModelOption) -> Unit,
    onCancelDownload: () -> Unit,
    onImportLocalModel: (String) -> Unit,
    onDeleteModel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedOption by remember { mutableStateOf(LocalAiModelOption.QWEN_0_6B) }
    var pendingDownload by remember { mutableStateOf<LocalAiModelOption?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val importModelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) onImportLocalModel(uri.toString())
    }

    pendingDownload?.let { option ->
        ExpressiveConfirmDialog(
            title = "Descargar ${option.displayName}",
            message = "Se descargarán ${option.approxSizeLabel} para ofrecer reflexiones y mejoras de texto sin conexión. Se recomienda usar Wi-Fi.",
            confirmLabel = "Descargar",
            onConfirm = {
                pendingDownload = null
                onDownloadModel(option)
            },
            onDismiss = { pendingDownload = null },
        )
    }

    if (showDeleteConfirm) {
        ExpressiveConfirmDialog(
            title = "Eliminar asistente",
            message = "Se liberará el espacio ocupado en tu teléfono. Podrás volver a descargarlo cuando quieras.",
            confirmLabel = "Eliminar",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteModel()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSectionDescription(
            text = "Las sugerencias y mejoras de texto funcionan directamente en tu teléfono, sin enviar tus escritos a internet.",
        )

        when (status) {
            is LocalAiModelStatus.NotInstalled -> AiModelSelectorContent(
                selectedOption = selectedOption,
                errorMessage = null,
                onSelectOption = { selectedOption = it },
                onRequestDownload = { pendingDownload = selectedOption },
                onRequestImport = { importModelLauncher.launch(LOCAL_MODEL_MIME_TYPES) },
            )
            is LocalAiModelStatus.Error -> AiModelSelectorContent(
                selectedOption = selectedOption,
                errorMessage = status.message,
                onSelectOption = { selectedOption = it },
                onRequestDownload = { pendingDownload = selectedOption },
                onRequestImport = { importModelLauncher.launch(LOCAL_MODEL_MIME_TYPES) },
            )
            is LocalAiModelStatus.Downloading -> AiModelDownloadingContent(
                status = status,
                onCancel = onCancelDownload,
            )
            is LocalAiModelStatus.Ready -> AiModelReadyContent(
                status = status,
                onRequestDelete = { showDeleteConfirm = true },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiModelSelectorContent(
    selectedOption: LocalAiModelOption,
    errorMessage: String?,
    onSelectOption: (LocalAiModelOption) -> Unit,
    onRequestDownload: () -> Unit,
    onRequestImport: () -> Unit,
) {
    if (errorMessage != null) {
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
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }

    val options = LocalAiModelOption.entries
    Column {
        SegmentedListSectionHeader(title = "Versión del asistente")
        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
            options.forEachIndexed { index, option ->
                val selected = option == selectedOption
                SegmentedListItem(
                    selected = selected,
                    onClick = { onSelectOption(option) },
                    shapes = SegmentedListDefaults.itemShapes(index = index, count = options.size),
                    colors = SegmentedListDefaults.itemColors(),
                    leadingContent = {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectOption(option) },
                        )
                    },
                    supportingContent = {
                        Text(
                            text = option.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                ) {
                    Text(
                        text = "${option.displayName} · ${option.approxSizeLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onRequestDownload,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = "Descargar ${selectedOption.displayName}")
        }

        OutlinedButton(
            onClick = onRequestImport,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = "Importar archivo local")
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiModelDownloadingContent(
    status: LocalAiModelStatus.Downloading,
    onCancel: () -> Unit,
) {
    Surface(
        shape = SegmentedListDefaults.CardShape,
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
                    text = "Descargando ${status.option.displayName}...",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(onClick = onCancel) {
                    Text(text = "Cancelar")
                }
            }
            LinearWavyProgressIndicator(
                progress = { status.fraction },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "${formatBytes(status.bytesDownloaded)} / ${formatBytes(status.totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiModelReadyContent(
    status: LocalAiModelStatus.Ready,
    onRequestDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = SegmentedListDefaults.CardShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = status.modelLabel,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Listo para usar sin internet · ${formatBytes(status.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onRequestDelete,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = "Eliminar asistente")
        }
    }
}
