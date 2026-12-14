
package com.example.brickbreaker.physics

import com.example.brickbreaker.objects.Ball
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object CollisionDetector {

    // Comprobar intersección entre dos rectángulos (AABB)
    fun intersectsRectRect(
        leftA: Float,
        bottomA: Float,
        rightA: Float,
        topA: Float,
        leftB: Float,
        bottomB: Float,
        rightB: Float,
        topB: Float
    ): Boolean {
        return leftA < rightB &&
            rightA > leftB &&
            bottomA < topB &&
            topA > bottomB
    }

    // Comprobar intersección entre círculo y rectángulo
    fun intersectsCircleRect(
        ball: Ball,
        left: Float,
        bottom: Float,
        right: Float,
        top: Float
    ): Boolean {

        val closestX = max(left, min(ball.x, right))
        val closestY = max(bottom, min(ball.y, top))

        val dx = ball.x - closestX
        val dy = ball.y - closestY

        val distanceSquared = dx * dx + dy * dy

        return distanceSquared < ball.radius * ball.radius
    }

    // Resolver colisión y cambiar dirección de la pelota
    fun resolveBallRect(
        ball: Ball,
        left: Float,
        bottom: Float,
        right: Float,
        top: Float
    ): Boolean {

        if (!intersectsCircleRect(
                ball, left, bottom, right, top
            )
        ) {
            return false
        }

        val closestX = max(left, min(ball.x, right))
        val closestY = max(bottom, min(ball.y, top))

        val dx = ball.x - closestX
        val dy = ball.y - closestY

        val overlapX = ball.radius - abs(dx)
        val overlapY = ball.radius - abs(dy)

        if (overlapX < overlapY) {

            val direction = when {
                dx > 0f -> 1f
                dx < 0f -> -1f
                ball.x >= (left + right) / 2f -> 1f
                else -> -1f
            }

            ball.x += direction * overlapX
            ball.velocityX = -ball.velocityX

        } else {

            val direction = when {
                dy > 0f -> 1f
                dy < 0f -> -1f
                ball.y >= (bottom + top) / 2f -> 1f
                else -> -1f
            }

            ball.y += direction * overlapY
            ball.velocityY = -ball.velocityY
        }

        return true
    }
}
