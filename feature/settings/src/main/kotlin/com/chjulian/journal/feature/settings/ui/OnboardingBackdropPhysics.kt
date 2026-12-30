package com.chjulian.journal.feature.settings.ui

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

internal enum class BackdropShapeKind {
    COOKIE_12,
    CIRCLE,
    CLOVER_4,
}

internal class BackdropBody(
    val kind: BackdropShapeKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var mass: Float,
    var rotationDeg: Float,
    var angularVelocityDegPerSec: Float,
)

/**
 * Pure Kotlin 2D collision engine driving the animated geometric outlines
 * behind the onboarding flow. Bodies drift smoothly, collide elastically with each other and
 * bounce off viewport walls (with slight edge bleed for an oversized editorial feel).
 */
internal class OnboardingBackdropPhysics(
    private val density: Float,
) {
    val bodies: MutableList<BackdropBody> = mutableListOf()

    private var viewportWidth: Float = 0f
    private var viewportHeight: Float = 0f
    private var initialized: Boolean = false

    val minSpeedPxPerSec: Float = MIN_SPEED_DP * density
    val maxSpeedPxPerSec: Float = MAX_SPEED_DP * density

    fun ensureInitialized(width: Float, height: Float) {
        if (width <= 1f || height <= 1f) return
        if (!initialized) {
            viewportWidth = width
            viewportHeight = height
            val minDim = min(width, height)

            val cookieR = minDim * COOKIE_RADIUS_FRACTION
            val circleR = minDim * CIRCLE_RADIUS_FRACTION
            val cloverR = minDim * CLOVER_RADIUS_FRACTION

            bodies.clear()
            bodies.add(
                BackdropBody(
                    kind = BackdropShapeKind.COOKIE_12,
                    x = width * 0.84f,
                    y = height * 0.16f,
                    vx = -38f * density,
                    vy = 32f * density,
                    radius = cookieR,
                    mass = cookieR * cookieR,
                    rotationDeg = 12f,
                    angularVelocityDegPerSec = 11f,
                ),
            )
            bodies.add(
                BackdropBody(
                    kind = BackdropShapeKind.CIRCLE,
                    x = width * 0.18f,
                    y = height * 0.54f,
                    vx = 34f * density,
                    vy = -26f * density,
                    radius = circleR,
                    mass = circleR * circleR,
                    rotationDeg = 0f,
                    angularVelocityDegPerSec = 0f,
                ),
            )
            bodies.add(
                BackdropBody(
                    kind = BackdropShapeKind.CLOVER_4,
                    x = width * 0.24f,
                    y = height * 0.88f,
                    vx = 42f * density,
                    vy = -30f * density,
                    radius = cloverR,
                    mass = cloverR * cloverR,
                    rotationDeg = -18f,
                    angularVelocityDegPerSec = -14f,
                ),
            )
            resolveOverlapsOnly()
            initialized = true
            return
        }

        if (width != viewportWidth || height != viewportHeight) {
            val scaleX = width / viewportWidth
            val scaleY = height / viewportHeight
            val minDim = min(width, height)
            viewportWidth = width
            viewportHeight = height
            for (body in bodies) {
                body.radius = when (body.kind) {
                    BackdropShapeKind.COOKIE_12 -> minDim * COOKIE_RADIUS_FRACTION
                    BackdropShapeKind.CIRCLE -> minDim * CIRCLE_RADIUS_FRACTION
                    BackdropShapeKind.CLOVER_4 -> minDim * CLOVER_RADIUS_FRACTION
                }
                body.mass = max(1f, body.radius * body.radius)
                body.x *= scaleX
                body.y *= scaleY
                clampBodyToWalls(body)
            }
        }
    }

    fun applyStepImpulse(direction: Int) {
        if (!initialized) return
        val sign = if (direction >= 0) 1f else -1f
        val impulseX = STEP_IMPULSE_DP * density * sign
        for (index in bodies.indices) {
            val body = bodies[index]
            body.vx += impulseX * (0.85f + (index * 0.15f))
            body.vy += (if (index % 2 == 0) -1f else 1f) * 6f * density
            if (body.kind != BackdropShapeKind.CIRCLE) {
                body.angularVelocityDegPerSec =
                    (body.angularVelocityDegPerSec + sign * (7f + index * 2f))
                        .coerceIn(-MAX_ANGULAR_SPEED_DEG, MAX_ANGULAR_SPEED_DEG)
            }
            regulateSpeed(body)
        }
    }

    fun step(dtSeconds: Float) {
        if (!initialized || bodies.isEmpty()) return
        val dt = dtSeconds.coerceIn(0f, MAX_DT_SECONDS)
        if (dt <= 0f) return

        // Integrate positions and rotations.
        for (body in bodies) {
            body.x += body.vx * dt
            body.y += body.vy * dt
            if (body.kind != BackdropShapeKind.CIRCLE) {
                body.rotationDeg = (body.rotationDeg + body.angularVelocityDegPerSec * dt) % 360f
            }

            handleWallBounce(body)
        }

        // Pairwise elastic collisions.
        for (i in 0 until bodies.size) {
            for (j in i + 1 until bodies.size) {
                resolvePairCollision(bodies[i], bodies[j])
            }
        }

        // Keep motion steady and hypnotic.
        for (body in bodies) {
            regulateSpeed(body)
            if (body.kind != BackdropShapeKind.CIRCLE) {
                body.angularVelocityDegPerSec =
                    body.angularVelocityDegPerSec.coerceIn(-MAX_ANGULAR_SPEED_DEG, MAX_ANGULAR_SPEED_DEG)
            }
        }
    }

    private fun handleWallBounce(body: BackdropBody) {
        val bleed = body.radius * WALL_BLEED_FRACTION
        val minX = -bleed + body.radius
        val maxX = viewportWidth + bleed - body.radius
        val minY = -bleed + body.radius
        val maxY = viewportHeight + bleed - body.radius

        var hitWall = false
        if (minX < maxX) {
            if (body.x < minX) {
                body.x = minX
                if (body.vx < 0f) {
                    body.vx = -body.vx * RESTITUTION
                    hitWall = true
                }
            } else if (body.x > maxX) {
                body.x = maxX
                if (body.vx > 0f) {
                    body.vx = -body.vx * RESTITUTION
                    hitWall = true
                }
            }
        }

        if (minY < maxY) {
            if (body.y < minY) {
                body.y = minY
                if (body.vy < 0f) {
                    body.vy = -body.vy * RESTITUTION
                    hitWall = true
                }
            } else if (body.y > maxY) {
                body.y = maxY
                if (body.vy > 0f) {
                    body.vy = -body.vy * RESTITUTION
                    hitWall = true
                }
            }
        }

        if (hitWall) {
            if (body.kind != BackdropShapeKind.CIRCLE) {
                body.angularVelocityDegPerSec += if (body.vx >= 0f) 4f else -4f
            }
        }
    }

    private fun clampBodyToWalls(body: BackdropBody) {
        val bleed = body.radius * WALL_BLEED_FRACTION
        val minX = -bleed + body.radius
        val maxX = viewportWidth + bleed - body.radius
        val minY = -bleed + body.radius
        val maxY = viewportHeight + bleed - body.radius
        if (minX < maxX) body.x = body.x.coerceIn(minX, maxX)
        if (minY < maxY) body.y = body.y.coerceIn(minY, maxY)
    }

    private fun resolvePairCollision(a: BackdropBody, b: BackdropBody) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val dist = hypot(dx, dy)
        val minDist = a.radius + b.radius
        if (dist >= minDist) return

        val nx: Float
        val ny: Float
        if (dist < 0.001f) {
            nx = 1f
            ny = 0f
        } else {
            nx = dx / dist
            ny = dy / dist
        }

        val overlap = minDist - dist
        val invMassA = 1f / a.mass
        val invMassB = 1f / b.mass
        val invMassSum = invMassA + invMassB

        // Separate bodies inversely proportional to mass.
        val sepA = overlap * (invMassA / invMassSum)
        val sepB = overlap * (invMassB / invMassSum)
        a.x -= nx * sepA
        a.y -= ny * sepA
        b.x += nx * sepB
        b.y += ny * sepB

        // Relative velocity along the collision normal.
        val rvx = b.vx - a.vx
        val rvy = b.vy - a.vy
        val velAlongNormal = rvx * nx + rvy * ny
        if (velAlongNormal > 0f) return

        val impulse = -(1f + RESTITUTION) * velAlongNormal / invMassSum
        val ix = impulse * nx
        val iy = impulse * ny
        a.vx -= ix * invMassA
        a.vy -= iy * invMassA
        b.vx += ix * invMassB
        b.vy += iy * invMassB

        // Tangential velocity gives a lively, organic spin kick on contact.
        val tangentVel = rvx * (-ny) + rvy * nx
        val spinKick = (tangentVel / max(density, 1f)) * 0.14f
        if (a.kind != BackdropShapeKind.CIRCLE) a.angularVelocityDegPerSec += spinKick
        if (b.kind != BackdropShapeKind.CIRCLE) b.angularVelocityDegPerSec -= spinKick
    }

    private fun resolveOverlapsOnly() {
        for (pass in 0 until 3) {
            for (i in 0 until bodies.size) {
                for (j in i + 1 until bodies.size) {
                    val a = bodies[i]
                    val b = bodies[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius + (8f * density)
                    if (dist < minDist) {
                        val nx = if (dist < 0.001f) 1f else dx / dist
                        val ny = if (dist < 0.001f) 0f else dy / dist
                        val half = (minDist - dist) / 2f
                        a.x -= nx * half
                        a.y -= ny * half
                        b.x += nx * half
                        b.y += ny * half
                    }
                }
            }
            bodies.forEach(::clampBodyToWalls)
        }
    }

    private fun regulateSpeed(body: BackdropBody) {
        val speed = hypot(body.vx, body.vy)
        when {
            speed < 0.001f -> {
                body.vx = minSpeedPxPerSec
                body.vy = 0f
            }

            speed < minSpeedPxPerSec -> {
                val factor = minSpeedPxPerSec / speed
                body.vx *= factor
                body.vy *= factor
            }

            speed > maxSpeedPxPerSec -> {
                val factor = maxSpeedPxPerSec / speed
                body.vx *= factor
                body.vy *= factor
            }
        }
    }

    companion object {
        private const val COOKIE_RADIUS_FRACTION = 0.33f
        private const val CIRCLE_RADIUS_FRACTION = 0.36f
        private const val CLOVER_RADIUS_FRACTION = 0.24f
        private const val WALL_BLEED_FRACTION = 0.28f
        private const val RESTITUTION = 0.96f
        private const val MAX_DT_SECONDS = 0.05f
        private const val MIN_SPEED_DP = 24f
        private const val MAX_SPEED_DP = 74f
        private const val STEP_IMPULSE_DP = 18f
        private const val MAX_ANGULAR_SPEED_DEG = 32f
    }
}
