package com.chjulian.journal.feature.editor.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditorTopBar(
    isFavorite: Boolean,
    isDraftSaved: Boolean,
    isSaving: Boolean,
    isPersonalizationOpen: Boolean,
    hasCustomStyle: Boolean,
    onCloseClick: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenPersonalization: () -> Unit,
    onOpenAddElement: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val subtleButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = colorScheme.surfaceContainerHigh,
        contentColor = colorScheme.onSurface,
    )
    val styleHighlighted = isPersonalizationOpen || hasCustomStyle
    val styleButtonColors = if (styleHighlighted) {
        IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = colorScheme.secondaryContainer,
            contentColor = colorScheme.onSecondaryContainer,
        )
    } else {
        subtleButtonColors
    }
    val addButtonColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
    )

    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
        navigationIcon = {
            FilledTonalIconButton(
                onClick = onCloseClick,
                shapes = IconButtonDefaults.shapes(),
                colors = subtleButtonColors,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(StringsR.string.editor_topbar_close_cd),
                )
            }
        },
        title = {},
        actions = {
            FilledTonalIconButton(
                onClick = onOpenAi,
                shapes = IconButtonDefaults.shapes(),
                colors = subtleButtonColors,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(StringsR.string.editor_topbar_ai_cd),
                )
            }
            FilledTonalIconButton(
                onClick = onOpenPersonalization,
                shapes = IconButtonDefaults.shapes(),
                colors = styleButtonColors,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatPaint,
                    contentDescription = stringResource(StringsR.string.editor_topbar_personalization_cd),
                )
            }
            FilledTonalIconButton(
                onClick = onOpenAddElement,
                shapes = IconButtonDefaults.shapes(),
                colors = addButtonColors,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(StringsR.string.editor_add_element_title),
                )
            }
            Button(
                onClick = onSaveClick,
                enabled = !isSaving,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(start = 14.dp, top = 0.dp, end = 14.dp, bottom = 0.dp),
                modifier = Modifier.padding(start = 4.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(14.dp),
                    )
                }
                Text(
                    text = if (isSaving) {
                        stringResource(StringsR.string.editor_topbar_saving)
                    } else {
                        stringResource(StringsR.string.common_save)
                    },
                    maxLines = 1,
                )
            }
            EditorOverflowMenu(
                isFavorite = isFavorite,
                isDraftSaved = isDraftSaved,
                onToggleFavorite = onToggleFavorite,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditorOverflowMenu(
    isFavorite: Boolean,
    isDraftSaved: Boolean,
    onToggleFavorite: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.padding(end = 4.dp)) {
        FilledTonalIconButton(
            onClick = { expanded = true },
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(StringsR.string.editor_topbar_more_cd),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isFavorite) {
                            stringResource(StringsR.string.editor_topbar_unfavorite)
                        } else {
                            stringResource(StringsR.string.editor_topbar_favorite)
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isFavorite) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = null,
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                onClick = {
                    expanded = false
                    onToggleFavorite()
                },
            )
            if (isDraftSaved) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(StringsR.string.editor_topbar_draft_saved),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    enabled = false,
                    onClick = {},
                )
            }
        }
    }
}
