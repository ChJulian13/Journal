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
import androidx.compose.ui.res.stringResource
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.resources.R as StringsR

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
                title = stringResource(StringsR.string.entries_detail_placeholder_title),
                body = stringResource(StringsR.string.entries_detail_placeholder_body),
            )
        }
    }
}
