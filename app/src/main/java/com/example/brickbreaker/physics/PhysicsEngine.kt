package com.example.brickbreaker.physics

import com.example.brickbreaker.objects.Ball
import com.example.brickbreaker.objects.Brick
import com.example.brickbreaker.objects.Paddle
import kotlin.math.abs
import kotlin.math.sqrt

class PhysicsEngine(
    private val screenWidth: Float,
    private val screenHeight: Float,
    private val balls: MutableList<Ball>,
    private val paddle: Paddle,
    private val bricks: MutableList<Brick>
) {

    fun update(
        deltaTime: Float,
        ballSpeed: Float,
        onBallBounce: (() -> Unit)? = null,
        onBrickHit: (() -> Unit)? = null,
        onBrickDestroyed: ((Brick) -> Unit)? = null
    ): Boolean {
        updateMovingBricks(deltaTime)

        val iterator = balls.iterator()

        while (iterator.hasNext()) {
            val ball = iterator.next()
            ball.update(deltaTime)

            // 1. Colisión con la pared izquierda
            if (ball.x - ball.radius < 0f) {
                ball.x = ball.radius
                ball.velocityX = abs(ball.velocityX)
                onBallBounce?.invoke()
            }

            // 2. Colisión con la pared derecha
            if (ball.x + ball.radius > screenWidth) {
                ball.x = screenWidth - ball.radius
                ball.velocityX = -abs(ball.velocityX)
                onBallBounce?.invoke()
            }

            // 3. Colisión con la pared superior
            if (ball.y + ball.radius > screenHeight) {
                ball.y = screenHeight - ball.radius
                ball.velocityY = -abs(ball.velocityY)
                onBallBounce?.invoke()
            }

            // 4. Comprobar si esta pelota cayó
            if (ball.y + ball.radius < 0f) {
                iterator.remove()
                continue
            }

            // 5. Colisión con la paleta
            if (
                ball.velocityY < 0f &&
                CollisionDetector.intersectsCircleRect(
                    ball,
                    paddle.left,
                    paddle.bottom,
                    paddle.right,
                    paddle.top
                )
            ) {
                ball.y = paddle.top + ball.radius

                val hitPosition =
                    ((ball.x - paddle.centerX) / (paddle.width / 2f))
                        .coerceIn(-1f, 1f)

                val horizontalVelocity = hitPosition * 0.75f
                val verticalVelocity = sqrt(
                    1f - horizontalVelocity * horizontalVelocity
                )

                ball.setVelocity(
                    horizontalVelocity,
                    verticalVelocity,
                    ballSpeed
                )
                onBallBounce?.invoke()
            }

            // 6. Colisión con los ladrillos
            for (brick in bricks) {
                if (!brick.isActive) continue

                if (ball.isFireball) {
                    val collided = CollisionDetector.intersectsCircleRect(
                        ball,
                        brick.left,
                        brick.bottom,
                        brick.right,
                        brick.top
                    )
                    if (collided) {
                        brick.destroy()
                        onBrickDestroyed?.invoke(brick)
                    }
                } else {
                    val collided = CollisionDetector.resolveBallRect(
                        ball,
                        brick.left,
                        brick.bottom,
                        brick.right,
                        brick.top
                    )
                    if (collided) {
                        brick.hit()
                        if (!brick.isActive) {
                            onBrickDestroyed?.invoke(brick)
                        } else {
                            onBrickHit?.invoke()
                        }
                        break
                    }
                }
            }
        }

        return balls.isNotEmpty()
    }

    private fun updateMovingBricks(deltaTime: Float) {
        for (brick in bricks) {
            brick.update(deltaTime)
        }

        for (i in bricks.indices) {
            val a = bricks[i]
            if (!a.isActive || a.velocityX == 0f) continue

            for (j in bricks.indices) {
                if (i == j) continue
                val b = bricks[j]
                if (!b.isActive) continue

                val sameRow = a.bottom < b.top && a.top > b.bottom
                if (!sameRow) continue

                if (a.left < b.right && a.right > b.left) {
                    val widthA = a.right - a.left
                    if (a.velocityX > 0f) {
                        a.right = b.left
                        a.left = a.right - widthA
                    } else {
                        a.left = b.right
                        a.right = a.left + widthA
                    }
                    a.velocityX = -a.velocityX
                    if (b.velocityX != 0f) {
                        b.velocityX = -b.velocityX
                    }
                }
            }
        }
    }
}
