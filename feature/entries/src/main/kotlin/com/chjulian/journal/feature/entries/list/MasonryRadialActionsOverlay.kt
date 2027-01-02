package com.chjulian.journal.feature.entries.list

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class RadialButtonPosition(
    val centerX: Int,
    val centerY: Int,
)

/**
 * Computes radial arc positions around [cardBounds] biased away from screen edges
 * and clamped strictly inside the safe margins of the container.
 */
internal fun computeRadialActionPositions(
    cardBounds: IntRect,
    containerWidth: Int,
    containerHeight: Int,
    radiusPx: Float,
    buttonHalfWidthPx: Int,
    buttonHalfHeightPx: Int,
    topSafeMarginPx: Int,
    bottomSafeMarginPx: Int,
    sideSafeMarginPx: Int,
    actionCount: Int = 3,
): List<RadialButtonPosition> {
    if (actionCount <= 0 || containerWidth <= 0 || containerHeight <= 0) return emptyList()

    val minX = (sideSafeMarginPx + buttonHalfWidthPx).coerceAtMost(containerWidth / 2)
    val maxX = (containerWidth - sideSafeMarginPx - buttonHalfWidthPx).coerceAtLeast(minX)
    val minY = (topSafeMarginPx + buttonHalfHeightPx).coerceAtMost(containerHeight / 2)
    val maxY = (containerHeight - bottomSafeMarginPx - buttonHalfHeightPx).coerceAtLeast(minY)

    val anchorX = ((cardBounds.left + cardBounds.right) / 2f).coerceIn(0f, containerWidth.toFloat())
    val anchorY = ((cardBounds.top + cardBounds.bottom) / 2f).coerceIn(0f, containerHeight.toFloat())

    val openDownward = (anchorY - radiusPx - buttonHalfHeightPx) < topSafeMarginPx
    val isLeftHalf = anchorX < (containerWidth / 2f)

    val baseAngleDeg = when {
        !openDownward && isLeftHalf -> -62.0
        !openDownward && !isLeftHalf -> -118.0
        openDownward && isLeftHalf -> 62.0
        else -> 118.0
    }

    val stepDeg = 52.0
    val startOffset = -((actionCount - 1) * stepDeg) / 2.0

    return List(actionCount) { index ->
        val angleRad = (baseAngleDeg + startOffset + index * stepDeg) * (PI / 180.0)
        val rawX = anchorX + (cos(angleRad) * radiusPx).toFloat()
        val rawY = anchorY + (sin(angleRad) * radiusPx).toFloat()
        RadialButtonPosition(
            centerX = rawX.roundToInt().coerceIn(minX, maxX),
            centerY = rawY.roundToInt().coerceIn(minY, maxY),
        )
    }
}

private data class RadialActionSpec(
    val label: String,
    val contentDescription: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MasonryRadialActionsOverlay(
    entry: JournalEntry,
    cardBoundsInRoot: IntRect,
    containerOriginInRoot: IntOffset,
    topSafePaddingPx: Int,
    bottomSafePaddingPx: Int,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.fastSpatialSpec<Float>()
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    val radiusPx = with(density) { 94.dp.toPx() }
    val buttonSize = 52.dp
    val buttonHalfWidthPx = with(density) { 36.dp.roundToPx() }
    val buttonHalfHeightPx = with(density) { 40.dp.roundToPx() }
    val sideSafeMarginPx = with(density) { 16.dp.roundToPx() }
    val verticalExtraMarginPx = with(density) { 12.dp.roundToPx() }

    val localBounds = remember(cardBoundsInRoot, containerOriginInRoot) {
        IntRect(
            left = cardBoundsInRoot.left - containerOriginInRoot.x,
            top = cardBoundsInRoot.top - containerOriginInRoot.y,
            right = cardBoundsInRoot.right - containerOriginInRoot.x,
            bottom = cardBoundsInRoot.bottom - containerOriginInRoot.y,
        )
    }

    val scrimAlpha = remember { Animatable(0f) }
    val itemProgress = remember(entry.id) { List(3) { Animatable(0f) } }

    LaunchedEffect(entry.id) {
        launch { scrimAlpha.animateTo(1f, effectsSpec) }
        itemProgress.forEachIndexed { index, anim ->
            launch {
                delay(index * 35L)
                anim.animateTo(1f, spatialSpec)
            }
        }
    }

    val actions = listOf(
        RadialActionSpec(
            label = stringResource(StringsR.string.entries_action_edit),
            contentDescription = stringResource(StringsR.string.entries_action_edit_entry),
            icon = Icons.Rounded.Edit,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = {
                onDismiss()
                onEdit()
            },
        ),
        RadialActionSpec(
            label = stringResource(
                if (entry.isFavorite) {
                    StringsR.string.entries_radial_unfavorite_short
                } else {
                    StringsR.string.entries_radial_favorite_short
                },
            ),
            contentDescription = stringResource(
                if (entry.isFavorite) {
                    StringsR.string.entries_action_unfavorite
                } else {
                    StringsR.string.entries_action_favorite
                },
            ),
            icon = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            containerColor = if (entry.isFavorite) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (entry.isFavorite) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            onClick = {
                onDismiss()
                onToggleFavorite()
            },
        ),
        RadialActionSpec(
            label = stringResource(StringsR.string.common_delete),
            contentDescription = stringResource(StringsR.string.entries_radial_delete_cd),
            icon = Icons.Rounded.DeleteOutline,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            onClick = {
                onDismiss()
                onDelete()
            },
        ),
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidthPx = constraints.maxWidth
        val containerHeightPx = constraints.maxHeight
        val dismissInteraction = remember { MutableInteractionSource() }
        val dismissLabel = stringResource(StringsR.string.entries_radial_dismiss_label)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrimAlpha.value }
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = ENTRIES_FAB_MENU_SCRIM_ALPHA))
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                    onClickLabel = dismissLabel,
                    onClick = onDismiss,
                ),
        )

        if (localBounds.width > 0 && localBounds.height > 0) {
            val widthDp = with(density) { localBounds.width.toDp() }
            val heightDp = with(density) { localBounds.height.toDp() }
            Surface(
                modifier = Modifier
                    .offset { IntOffset(localBounds.left, localBounds.top) }
                    .size(width = widthDp, height = heightDp)
                    .graphicsLayer { alpha = scrimAlpha.value },
                shape = EntryMasonryCardShape,
                color = Color.Transparent,
                border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
            ) {}
        }

        val anchorX = ((localBounds.left + localBounds.right) / 2f).roundToInt()
        val anchorY = ((localBounds.top + localBounds.bottom) / 2f).roundToInt()

        val targetPositions = remember(
            localBounds,
            containerWidthPx,
            containerHeightPx,
            radiusPx,
            topSafePaddingPx,
            bottomSafePaddingPx,
        ) {
            computeRadialActionPositions(
                cardBounds = localBounds,
                containerWidth = containerWidthPx,
                containerHeight = containerHeightPx,
                radiusPx = radiusPx,
                buttonHalfWidthPx = buttonHalfWidthPx,
                buttonHalfHeightPx = buttonHalfHeightPx,
                topSafeMarginPx = topSafePaddingPx + verticalExtraMarginPx,
                bottomSafeMarginPx = bottomSafePaddingPx + verticalExtraMarginPx,
                sideSafeMarginPx = sideSafeMarginPx,
                actionCount = actions.size,
            )
        }

        actions.forEachIndexed { index, spec ->
            val target = targetPositions.getOrNull(index) ?: return@forEachIndexed
            val progress = itemProgress[index].value
            val currentCenterX = (anchorX + (target.centerX - anchorX) * progress).roundToInt()
            val currentCenterY = (anchorY + (target.centerY - anchorY) * progress).roundToInt()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = currentCenterX - buttonHalfWidthPx,
                            y = currentCenterY - buttonHalfHeightPx,
                        )
                    }
                    .size(
                        width = with(density) { (buttonHalfWidthPx * 2).toDp() },
                        height = with(density) { (buttonHalfHeightPx * 2).toDp() },
                    )
                    .graphicsLayer {
                        val s = 0.4f + 0.6f * progress
                        scaleX = s
                        scaleY = s
                        alpha = progress.coerceIn(0f, 1f)
                    },
            ) {
                Surface(
                    onClick = spec.onClick,
                    shape = CircleShape,
                    color = spec.containerColor,
                    contentColor = spec.contentColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(buttonSize)
                        .semantics { contentDescription = spec.contentDescription },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 2.dp,
                ) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
