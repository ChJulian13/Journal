package com.chjulian.journal.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.navigation3.ui.NavDisplay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun topLevelFadeTransition(motionScheme: MotionScheme): ContentTransform =
    fadeIn(motionScheme.defaultEffectsSpec()) togetherWith
        fadeOut(motionScheme.defaultEffectsSpec())

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun drillDownForwardTransition(
    motionScheme: MotionScheme,
    directionMultiplier: Int,
): ContentTransform =
    slideInHorizontally(
        animationSpec = motionScheme.defaultSpatialSpec(),
        initialOffsetX = { fullWidth -> directionMultiplier * fullWidth },
    ) togetherWith (
        slideOutHorizontally(
            animationSpec = motionScheme.defaultSpatialSpec(),
            targetOffsetX = { fullWidth -> directionMultiplier * -fullWidth / 4 },
        ) + fadeOut(motionScheme.defaultEffectsSpec())
        )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun drillDownPopTransition(
    motionScheme: MotionScheme,
    directionMultiplier: Int,
): ContentTransform =
    (
        slideInHorizontally(
            animationSpec = motionScheme.defaultSpatialSpec(),
            initialOffsetX = { fullWidth -> directionMultiplier * -fullWidth / 4 },
        ) + fadeIn(motionScheme.defaultEffectsSpec())
        ) togetherWith slideOutHorizontally(
        animationSpec = motionScheme.defaultSpatialSpec(),
        targetOffsetX = { fullWidth -> directionMultiplier * fullWidth },
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun drillDownTransitionMetadata(
    motionScheme: MotionScheme,
    directionMultiplier: Int,
): Map<String, Any> =
    NavDisplay.transitionSpec {
        drillDownForwardTransition(motionScheme, directionMultiplier)
    } + NavDisplay.popTransitionSpec {
        drillDownPopTransition(motionScheme, directionMultiplier)
    } + NavDisplay.predictivePopTransitionSpec { _ ->
        drillDownPopTransition(motionScheme, directionMultiplier)
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun modalSlideUpTransitionMetadata(
    motionScheme: MotionScheme,
): Map<String, Any> =
    NavDisplay.transitionSpec {
        (
            slideInVertically(
                animationSpec = motionScheme.defaultSpatialSpec(),
                initialOffsetY = { fullHeight -> fullHeight },
            ) + fadeIn(motionScheme.fastEffectsSpec())
            ) togetherWith ExitTransition.KeepUntilTransitionsFinished
    } + NavDisplay.popTransitionSpec {
        EnterTransition.None togetherWith (
            slideOutVertically(
                animationSpec = motionScheme.defaultSpatialSpec(),
                targetOffsetY = { fullHeight -> fullHeight },
            ) + fadeOut(motionScheme.fastEffectsSpec())
            )
    } + NavDisplay.predictivePopTransitionSpec { _ ->
        EnterTransition.None togetherWith (
            slideOutVertically(
                animationSpec = motionScheme.defaultSpatialSpec(),
                targetOffsetY = { fullHeight -> fullHeight },
            ) + fadeOut(motionScheme.fastEffectsSpec())
            )
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun searchRevealTransitionMetadata(
    motionScheme: MotionScheme,
): Map<String, Any> =
    NavDisplay.transitionSpec {
        (
            fadeIn(motionScheme.defaultEffectsSpec()) +
                slideInVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    initialOffsetY = { fullHeight -> -fullHeight / 16 },
                )
            ) togetherWith fadeOut(motionScheme.fastEffectsSpec())
    } + NavDisplay.popTransitionSpec {
        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith (
            fadeOut(motionScheme.fastEffectsSpec()) +
                slideOutVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    targetOffsetY = { fullHeight -> -fullHeight / 16 },
                )
            )
    } + NavDisplay.predictivePopTransitionSpec { _ ->
        fadeIn(motionScheme.defaultEffectsSpec()) togetherWith (
            fadeOut(motionScheme.fastEffectsSpec()) +
                slideOutVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    targetOffsetY = { fullHeight -> -fullHeight / 16 },
                )
            )
    }
