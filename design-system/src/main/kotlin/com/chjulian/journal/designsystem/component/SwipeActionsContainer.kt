package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SwipeActionAnchor {
    StartRevealed,
    Settled,
    EndRevealed,
}

data class SwipeActionSpec(
    val label: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit,
)

/**
 * Bidirectional horizontal swipe container revealing full-height expressive action buttons
 * on either edge of [content]. Offset and alpha/scale updates stay in layout/draw phases.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwipeActionsContainer(
    startAction: SwipeActionSpec,
    endAction: SwipeActionSpec,
    isRevealed: Boolean,
    onRevealStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    actionWidth: Dp = 84.dp,
    actionGap: Dp = 8.dp,
    actionShape: Shape = RoundedCornerShape(28.dp),
    content: @Composable (isRevealed: Boolean, closeSwipe: () -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val revealDistancePx = with(density) { (actionWidth + actionGap).toPx() }
    val anchors = remember(revealDistancePx) {
        DraggableAnchors {
            SwipeActionAnchor.StartRevealed at revealDistancePx
            SwipeActionAnchor.Settled at 0f
            SwipeActionAnchor.EndRevealed at -revealDistancePx
        }
    }
    val state = remember {
        AnchoredDraggableState(
            initialValue = SwipeActionAnchor.Settled,
            anchors = anchors,
        )
    }

    SideEffect {
        state.updateAnchors(anchors)
    }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = state,
        positionalThreshold = { it * 0.4f },
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )

    LaunchedEffect(state.settledValue) {
        val settledOpen = state.settledValue != SwipeActionAnchor.Settled
        onRevealStateChange(settledOpen)
        if (settledOpen) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(isRevealed) {
        if (!isRevealed && state.currentValue != SwipeActionAnchor.Settled) {
            state.animateTo(SwipeActionAnchor.Settled)
        }
    }

    val closeSwipe: () -> Unit = {
        scope.launch { state.animateTo(SwipeActionAnchor.Settled) }
    }

    val closeAndRun: (() -> Unit) -> Unit = { action ->
        scope.launch {
            state.animateTo(SwipeActionAnchor.Settled)
            action()
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.matchParentSize()) {
            SwipeActionButton(
                spec = startAction,
                shape = actionShape,
                enabled = state.currentValue == SwipeActionAnchor.StartRevealed,
                onClick = { closeAndRun(startAction.onClick) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(actionWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val rawOffset = if (state.offset.isNaN()) 0f else state.offset
                        val progress = (rawOffset / revealDistancePx).coerceIn(0f, 1f)
                        alpha = progress
                        val scale = 0.85f + (0.15f * progress)
                        scaleX = scale
                        scaleY = scale
                    },
            )

            SwipeActionButton(
                spec = endAction,
                shape = actionShape,
                enabled = state.currentValue == SwipeActionAnchor.EndRevealed,
                onClick = { closeAndRun(endAction.onClick) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(actionWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val rawOffset = if (state.offset.isNaN()) 0f else state.offset
                        val progress = (-rawOffset / revealDistancePx).coerceIn(0f, 1f)
                        alpha = progress
                        val scale = 0.85f + (0.15f * progress)
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    val x = if (state.offset.isNaN()) 0 else state.offset.roundToInt()
                    IntOffset(x = x, y = 0)
                }
                .anchoredDraggable(
                    state = state,
                    orientation = Orientation.Horizontal,
                    flingBehavior = flingBehavior,
                ),
        ) {
            content(state.currentValue != SwipeActionAnchor.Settled, closeSwipe)
        }
    }
}

@Composable
private fun SwipeActionButton(
    spec: SwipeActionSpec,
    shape: Shape,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = spec.containerColor,
        contentColor = spec.contentColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.label,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = spec.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
