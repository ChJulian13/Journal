package com.chjulian.journal.feature.settings.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.resources.R as StringsR
import kotlinx.coroutines.isActive

private class CachedOutline {
    var diameterPx: Float = -1f
    var outline: Outline? = null
}

/**
 * Geometric line-art backdrop where oversized Material 3 Expressive shapes
 * drift smoothly and bounce elastically off each other and the screen edges.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingGeometricBackdrop(
    step: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val cookieShape = MaterialShapes.Cookie12Sided.toShape()
    val cloverShape = MaterialShapes.Clover4Leaf.toShape()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val physics = remember(density.density) { OnboardingBackdropPhysics(density.density) }
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }

    val cookieOutlineCache = remember { CachedOutline() }
    val cloverOutlineCache = remember { CachedOutline() }

    // Read ONLY inside Canvas draw lambda to avoid recomposing on every frame.
    var frameTick by remember { mutableLongStateOf(0L) }
    var previousStep by remember { mutableIntStateOf(step) }

    LaunchedEffect(step) {
        if (step != previousStep) {
            val direction = if (step >= previousStep) 1 else -1
            previousStep = step
            physics.applyStepImpulse(direction)
        }
    }

    LaunchedEffect(physics, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dtSeconds = (frameNanos - lastFrameNanos) / 1_000_000_000f
                    physics.step(dtSeconds)
                }
                lastFrameNanos = frameNanos
                frameTick = frameNanos
            }
        }
    }

    val cookieAlpha by animateFloatAsState(
        targetValue = if (step == 0) 0.42f else 0.22f,
        animationSpec = effectsSpec,
        label = "onboarding_cookie_alpha",
    )
    val circleAlpha by animateFloatAsState(
        targetValue = if (step == 0) 0.58f else 0.30f,
        animationSpec = effectsSpec,
        label = "onboarding_circle_alpha",
    )
    val cloverAlpha by animateFloatAsState(
        targetValue = if (step == 0) 0.32f else 0.18f,
        animationSpec = effectsSpec,
        label = "onboarding_clover_alpha",
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (step == 0) 0.04f else 0.02f,
        animationSpec = effectsSpec,
        label = "onboarding_shape_fill_alpha",
    )

    val cookieStrokeColor = colorScheme.primary.copy(alpha = cookieAlpha)
    val cookieFillColor = colorScheme.primary.copy(alpha = fillAlpha)
    val circleStrokeColor = colorScheme.outlineVariant.copy(alpha = circleAlpha)
    val cloverStrokeColor = colorScheme.secondary.copy(alpha = cloverAlpha)
    val cloverFillColor = colorScheme.secondary.copy(alpha = fillAlpha)

    Canvas(modifier = modifier.clipToBounds()) {
        // Consume frameTick inside draw phase so Compose invalidates draw without recomposing.
        if (frameTick < 0L) return@Canvas

        physics.ensureInitialized(size.width, size.height)
        val outlineStroke = Stroke(width = 1.8.dp.toPx())
        val circleStroke = Stroke(width = 1.4.dp.toPx())

        for (body in physics.bodies) {
            val radius = body.radius
            val diameter = radius * 2f
            val pivot = Offset(radius, radius)

            when (body.kind) {
                BackdropShapeKind.COOKIE_12 -> {
                    val outline = if (cookieOutlineCache.diameterPx != diameter || cookieOutlineCache.outline == null) {
                        cookieShape.createOutline(
                            size = Size(diameter, diameter),
                            layoutDirection = layoutDirection,
                            density = this,
                        ).also {
                            cookieOutlineCache.diameterPx = diameter
                            cookieOutlineCache.outline = it
                        }
                    } else {
                        cookieOutlineCache.outline!!
                    }
                    withTransform({
                        translate(left = body.x - radius, top = body.y - radius)
                        rotate(degrees = body.rotationDeg, pivot = pivot)
                    }) {
                        drawOutline(outline = outline, color = cookieFillColor)
                        drawOutline(outline = outline, color = cookieStrokeColor, style = outlineStroke)
                    }
                }

                BackdropShapeKind.CIRCLE -> {
                    drawCircle(
                        color = circleStrokeColor,
                        radius = radius,
                        center = Offset(body.x, body.y),
                        style = circleStroke,
                    )
                }

                BackdropShapeKind.CLOVER_4 -> {
                    val outline = if (cloverOutlineCache.diameterPx != diameter || cloverOutlineCache.outline == null) {
                        cloverShape.createOutline(
                            size = Size(diameter, diameter),
                            layoutDirection = layoutDirection,
                            density = this,
                        ).also {
                            cloverOutlineCache.diameterPx = diameter
                            cloverOutlineCache.outline = it
                        }
                    } else {
                        cloverOutlineCache.outline!!
                    }
                    withTransform({
                        translate(left = body.x - radius, top = body.y - radius)
                        rotate(degrees = body.rotationDeg, pivot = pivot)
                    }) {
                        drawOutline(outline = outline, color = cloverFillColor)
                        drawOutline(outline = outline, color = cloverStrokeColor, style = outlineStroke)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingStepProgressBar(
    currentStep: Int,
    totalSteps: Int,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (index in 0 until totalSteps) {
                val isActive = index == currentStep
                val isCompleted = index < currentStep
                val pillWidth by animateDpAsState(
                    targetValue = if (isActive) 28.dp else 8.dp,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "step_pill_width_$index",
                )
                val pillColor by animateColorAsState(
                    targetValue = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "step_pill_color_$index",
                )
                Surface(
                    shape = CircleShape,
                    color = pillColor,
                    modifier = Modifier
                        .width(pillWidth)
                        .height(6.dp),
                ) {}
            }
        }

        TextButton(onClick = onSkip) {
            Text(text = stringResource(StringsR.string.onboarding_skip))
        }
    }
}

@Composable
internal fun OnboardingStepEyebrow(
    icon: ImageVector,
    label: String,
    shapeToken: ExpressiveShapeToken,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = shapeToken.toMaterialShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
