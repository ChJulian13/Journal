package com.chjulian.journal.feature.entries.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState

@Composable
fun EntryDetailPlaceholder(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            ExpressiveEmptyState(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "Selecciona una entrada",
                body = "Elige un recuerdo de la lista para leerlo completo o edítalo cuando lo necesites.",
            )
        }
    }
}
