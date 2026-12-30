package com.chjulian.journal.feature.settings

import com.chjulian.journal.feature.settings.ui.OnboardingBackdropPhysics
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingBackdropPhysicsTest {

    @Test
    fun ensureInitialized_spawnsThreeNonOverlappingBodiesWithPositiveSpeeds() {
        val physics = OnboardingBackdropPhysics(density = 1f)
        physics.ensureInitialized(width = 400f, height = 800f)

        assertEquals(3, physics.bodies.size)
        for (body in physics.bodies) {
            assertTrue(body.radius > 0f)
            assertTrue(hypot(body.vx, body.vy) > 0f)
        }
        for (i in 0 until physics.bodies.size) {
            for (j in i + 1 until physics.bodies.size) {
                val a = physics.bodies[i]
                val b = physics.bodies[j]
                val dist = hypot(b.x - a.x, b.y - a.y)
                assertTrue(
                    "Bodies $i and $j overlapped at init: dist=$dist, min=${a.radius + b.radius}",
                    dist >= a.radius + b.radius - 0.5f,
                )
            }
        }
    }

    @Test
    fun collidingBodies_separateAndReverseVelocities() {
        val physics = OnboardingBackdropPhysics(density = 1f)
        physics.ensureInitialized(width = 1000f, height = 1000f)

        val a = physics.bodies[0]
        val b = physics.bodies[1]
        val c = physics.bodies[2]

        // Park body c far away so only a and b collide.
        c.x = 900f
        c.y = 900f
        c.vx = 25f
        c.vy = 0f

        a.radius = 50f
        a.mass = 2500f
        a.x = 460f
        a.y = 500f
        a.vx = 50f
        a.vy = 0f

        b.radius = 50f
        b.mass = 2500f
        b.x = 540f
        b.y = 500f
        b.vx = -50f
        b.vy = 0f

        physics.step(0.016f)

        val distAfter = hypot(b.x - a.x, b.y - a.y)
        assertTrue("Bodies should separate after collision", distAfter >= a.radius + b.radius - 0.1f)
        assertTrue("Body a should reverse left", a.vx < 0f)
        assertTrue("Body b should reverse right", b.vx > 0f)
    }

    @Test
    fun bodyHittingViewportWall_bouncesInsideBoundsWithReflectedVelocity() {
        val physics = OnboardingBackdropPhysics(density = 1f)
        physics.ensureInitialized(width = 400f, height = 800f)

        // Isolate body 0 from the other two bodies.
        physics.bodies[1].apply {
            radius = 20f
            x = 340f
            y = 120f
        }
        physics.bodies[2].apply {
            radius = 20f
            x = 340f
            y = 680f
        }

        val body = physics.bodies[0]
        body.radius = 80f
        body.x = -50f // Past left wall even with 0.28 bleed (minX = -22.4 + 80 = 57.6)
        body.y = 400f
        body.vx = -60f
        body.vy = 0f

        physics.step(0.016f)

        assertTrue("Body x should clamp back to minX", body.x >= 57.5f)
        assertTrue("Body vx should reflect right", body.vx > 0f)
    }

    @Test
    fun stepImpulseAndRepeatedSteps_keepSpeedsBounded() {
        val physics = OnboardingBackdropPhysics(density = 2f)
        physics.ensureInitialized(width = 800f, height = 1600f)

        physics.applyStepImpulse(direction = 1)

        repeat(120) {
            physics.step(0.016f)
        }

        for (body in physics.bodies) {
            val speed = hypot(body.vx, body.vy)
            assertTrue("Speed $speed below min ${physics.minSpeedPxPerSec}", speed >= physics.minSpeedPxPerSec - 0.1f)
            assertTrue("Speed $speed above max ${physics.maxSpeedPxPerSec}", speed <= physics.maxSpeedPxPerSec + 0.1f)
        }
    }
}
