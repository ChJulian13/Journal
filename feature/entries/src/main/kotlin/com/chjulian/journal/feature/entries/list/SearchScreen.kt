package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.resources.R as StringsR

/**
 * Full-screen Material 3 Search View opened from the secondary search icon button.
 *
 * Uses a flat header bar (no floating pill container) with a divider separating query input
 * from suggestions and live results, matching Material 3 search guidelines for secondary actions.
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onEditEntry: (String) -> Unit = onEntryClick,
    viewModel: EntriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val textFieldState = rememberTextFieldState(initialText = uiState.filter.query)
    val latestQuery by rememberUpdatedState(uiState.filter.query)
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (textFieldState.text.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { query ->
            if (query != latestQuery) {
                viewModel.updateQuery(query)
            }
        }
    }

    LaunchedEffect(uiState.filter.query) {
        if (textFieldState.text.toString() != uiState.filter.query) {
            textFieldState.setTextAndPlaceCursorAtEnd(uiState.filter.query)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            SearchViewHeader(
                textFieldState = textFieldState,
                focusRequester = focusRequester,
                onBack = {
                    keyboardController?.hide()
                    onBack()
                },
                onSearchSubmit = { keyboardController?.hide() },
            )
        },
    ) { innerPadding ->
        EntriesExpandedSearchContent(
            uiState = uiState,
            onToggleFavorites = viewModel::toggleFavoritesOnly,
            onToggleWithAttachments = viewModel::toggleWithAttachmentsOnly,
            onToggleDrafts = viewModel::toggleDraftsOnly,
            onToggleMood = viewModel::toggleMood,
            onToggleTag = viewModel::toggleTag,
            onClearDayFilter = viewModel::clearDayFilter,
            onClearQuery = { viewModel.updateQuery("") },
            onClearFilters = viewModel::clearFilters,
            onEntryClick = { entryId ->
                keyboardController?.hide()
                viewModel.selectEntry(entryId)
                onEntryClick(entryId)
            },
            onEditEntry = { entryId ->
                keyboardController?.hide()
                onEditEntry(entryId)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        )
    }
}

@Composable
private fun SearchViewHeader(
    textFieldState: TextFieldState,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onSearchSubmit: () -> Unit,
) {
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface,
    )
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(StringsR.string.common_back),
                )
            }

            BasicTextField(
                state = textFieldState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .focusRequester(focusRequester),
                textStyle = textStyle,
                cursorBrush = cursorBrush,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = { onSearchSubmit() },
                decorator = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (textFieldState.text.isEmpty()) {
                            Text(
                                text = stringResource(StringsR.string.entries_search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = placeholderColor,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            if (textFieldState.text.isNotEmpty()) {
                IconButton(onClick = { textFieldState.clearText() }) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = stringResource(StringsR.string.entries_search_clear_cd),
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
