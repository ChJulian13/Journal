package com.chjulian.journal.feature.entries

import androidx.compose.ui.unit.IntRect
import com.chjulian.journal.feature.entries.list.computeRadialActionPositions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MasonryRadialLayoutTest {

    private val width = 1080
    private val height = 2400
    private val radius = 260f
    private val halfW = 90
    private val halfH = 100
    private val topSafe = 140
    private val bottomSafe = 240
    private val sideSafe = 40

    private val testCases = listOf(
        "top_left" to IntRect(left = 40, top = 120, right = 520, bottom = 520),
        "top_right" to IntRect(left = 560, top = 120, right = 1040, bottom = 520),
        "center" to IntRect(left = 300, top = 980, right = 780, bottom = 1420),
        "bottom_left" to IntRect(left = 40, top = 1880, right = 520, bottom = 2280),
        "bottom_right" to IntRect(left = 560, top = 1880, right = 1040, bottom = 2280),
    )

    @Test
    fun `radial action positions always stay strictly within safe screen bounds`() {
        val minAllowedX = sideSafe + halfW
        val maxAllowedX = width - sideSafe - halfW
        val minAllowedY = topSafe + halfH
        val maxAllowedY = height - bottomSafe - halfH

        testCases.forEach { (label, cardBounds) ->
            val positions = computeRadialActionPositions(
                cardBounds = cardBounds,
                containerWidth = width,
                containerHeight = height,
                radiusPx = radius,
                buttonHalfWidthPx = halfW,
                buttonHalfHeightPx = halfH,
                topSafeMarginPx = topSafe,
                bottomSafeMarginPx = bottomSafe,
                sideSafeMarginPx = sideSafe,
                actionCount = 3,
            )

            assertEquals("Expected 3 actions for $label", 3, positions.size)
            positions.forEachIndexed { index, pos ->
                assertTrue(
                    "$label[$index].centerX=${pos.centerX} outside [$minAllowedX, $maxAllowedX]",
                    pos.centerX in minAllowedX..maxAllowedX,
                )
                assertTrue(
                    "$label[$index].centerY=${pos.centerY} outside [$minAllowedY, $maxAllowedY]",
                    pos.centerY in minAllowedY..maxAllowedY,
                )
            }
        }
    }

    @Test
    fun `top edge card opens radial arc downward while bottom edge card opens upward`() {
        val topCard = IntRect(left = 40, top = 120, right = 520, bottom = 400)
        val bottomCard = IntRect(left = 40, top = 1800, right = 520, bottom = 2160)

        val topPositions = computeRadialActionPositions(
            cardBounds = topCard,
            containerWidth = width,
            containerHeight = height,
            radiusPx = radius,
            buttonHalfWidthPx = halfW,
            buttonHalfHeightPx = halfH,
            topSafeMarginPx = topSafe,
            bottomSafeMarginPx = bottomSafe,
            sideSafeMarginPx = sideSafe,
        )
        val bottomPositions = computeRadialActionPositions(
            cardBounds = bottomCard,
            containerWidth = width,
            containerHeight = height,
            radiusPx = radius,
            buttonHalfWidthPx = halfW,
            buttonHalfHeightPx = halfH,
            topSafeMarginPx = topSafe,
            bottomSafeMarginPx = bottomSafe,
            sideSafeMarginPx = sideSafe,
        )

        val topAnchorY = (topCard.top + topCard.bottom) / 2
        val bottomAnchorY = (bottomCard.top + bottomCard.bottom) / 2
        assertTrue(topPositions.all { it.centerY > topAnchorY })
        assertTrue(bottomPositions.all { it.centerY < bottomAnchorY })
    }

    @Test
    fun `left and right cards bias their radial arcs toward screen center`() {
        val leftCard = IntRect(left = 40, top = 1000, right = 500, bottom = 1400)
        val rightCard = IntRect(left = 580, top = 1000, right = 1040, bottom = 1400)

        val leftAvgX = computeRadialActionPositions(
            cardBounds = leftCard,
            containerWidth = width,
            containerHeight = height,
            radiusPx = radius,
            buttonHalfWidthPx = halfW,
            buttonHalfHeightPx = halfH,
            topSafeMarginPx = topSafe,
            bottomSafeMarginPx = bottomSafe,
            sideSafeMarginPx = sideSafe,
        ).map { it.centerX }.average()

        val rightAvgX = computeRadialActionPositions(
            cardBounds = rightCard,
            containerWidth = width,
            containerHeight = height,
            radiusPx = radius,
            buttonHalfWidthPx = halfW,
            buttonHalfHeightPx = halfH,
            topSafeMarginPx = topSafe,
            bottomSafeMarginPx = bottomSafe,
            sideSafeMarginPx = sideSafe,
        ).map { it.centerX }.average()

        val leftAnchorX = (leftCard.left + leftCard.right) / 2.0
        val rightAnchorX = (rightCard.left + rightCard.right) / 2.0
        assertTrue("Expected left arc to bias right", leftAvgX > leftAnchorX)
        assertTrue("Expected right arc to bias left", rightAvgX < rightAnchorX)
    }
}
