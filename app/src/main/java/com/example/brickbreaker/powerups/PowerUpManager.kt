package com.example.brickbreaker.powerups

import com.example.brickbreaker.objects.Ball
import com.example.brickbreaker.objects.Brick
import com.example.brickbreaker.objects.Paddle
import com.example.brickbreaker.objects.PowerUp
import com.example.brickbreaker.physics.CollisionDetector
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class PowerUpManager(
    private val screenWidth: Float,
    private val screenHeight: Float,
    var spawnProbability: Float = 0.25f,
    private val fallSpeed: Float = screenHeight * 0.28f,
    private val powerUpWidth: Float = screenHeight * 0.048f,
    private val powerUpHeight: Float = screenHeight * 0.048f,
    private val paddleExtendMultiplier: Float = 1.5f,
    private val slowBallMultiplier: Float = 0.65f,
    private val maxBalls: Int = 6,
    private val durations: Map<PowerUpType, Float> = emptyMap(),
    private val random: Random = Random.Default
) {

    val fallingPowerUps = mutableListOf<PowerUp>()

    private val activeEffects = mutableMapOf<PowerUpType, ActivePowerUp>()

    fun isEffectActive(type: PowerUpType): Boolean = activeEffects.containsKey(type)

    fun getActiveEffects(): Map<PowerUpType, ActivePowerUp> = activeEffects.toMap()

    fun getEffectiveBallSpeed(baseLevelSpeed: Float): Float {
        return if (isEffectActive(PowerUpType.SLOW_BALL)) {
            baseLevelSpeed * slowBallMultiplier
        } else {
            baseLevelSpeed
        }
    }

    fun getEffectivePaddleWidth(basePaddleWidth: Float): Float {
        return if (isEffectActive(PowerUpType.PADDLE_EXTEND)) {
            (basePaddleWidth * paddleExtendMultiplier).coerceAtMost(screenWidth)
        } else {
            basePaddleWidth
        }
    }

    /** Attempts to spawn a random power-up centered on a destroyed brick. */
    fun maybeSpawnFromBrick(brick: Brick): PowerUp? {
        if (spawnProbability <= 0f) return null
        if (random.nextFloat() >= spawnProbability) return null

        val types = PowerUpType.entries
        val chosenType = types[random.nextInt(types.size)]

        val centerX = (brick.left + brick.right) / 2f
        val centerY = (brick.bottom + brick.top) / 2f

        return spawnSpecificPowerUp(centerX, centerY, chosenType)
    }

    /** Spawns a power-up of a specific type at the given coordinates. */
    fun spawnSpecificPowerUp(x: Float, y: Float, type: PowerUpType): PowerUp {
        val powerUp = PowerUp(
            x = x,
            y = y,
            width = powerUpWidth,
            height = powerUpHeight,
            type = type,
            fallSpeed = fallSpeed
        )
        fallingPowerUps.add(powerUp)
        return powerUp
    }

    /** Updates active effect timers, falling power-ups, and handles paddle collection. */
    fun update(
        deltaTime: Float,
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float,
        onPowerUpActivated: ((PowerUpType) -> Unit)? = null
    ) {
        updateActiveEffects(deltaTime, paddle, balls, basePaddleWidth, baseLevelSpeed)
        updateFallingPowerUps(
            deltaTime,
            paddle,
            balls,
            basePaddleWidth,
            baseLevelSpeed,
            onPowerUpActivated
        )
    }

    private fun updateActiveEffects(
        deltaTime: Float,
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float
    ) {
        val iterator = activeEffects.entries.iterator()
        while (iterator.hasNext()) {
            val (type, effect) = iterator.next()
            if (!effect.update(deltaTime)) {
                iterator.remove()
                onEffectExpired(type, paddle, balls, basePaddleWidth, baseLevelSpeed)
            }
        }
    }

    private fun onEffectExpired(
        type: PowerUpType,
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float
    ) {
        when (type) {
            PowerUpType.PADDLE_EXTEND -> {
                paddle.setWidth(basePaddleWidth)
            }

            PowerUpType.SLOW_BALL -> {
                val targetSpeed = getEffectiveBallSpeed(baseLevelSpeed)
                for (ball in balls) {
                    if (ball.isLaunched) {
                        ball.setVelocity(ball.velocityX, ball.velocityY, targetSpeed)
                    }
                }
            }

            PowerUpType.FIREBALL -> {
                for (ball in balls) {
                    ball.isFireball = false
                }
            }

            PowerUpType.MULTIBALL -> Unit
        }
    }

    private fun updateFallingPowerUps(
        deltaTime: Float,
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float,
        onPowerUpActivated: ((PowerUpType) -> Unit)? = null
    ) {
        for (powerUp in fallingPowerUps) {
            if (!powerUp.isActive) continue

            powerUp.update(deltaTime)

            if (!powerUp.isActive) continue

            val collected = CollisionDetector.intersectsRectRect(
                powerUp.left,
                powerUp.bottom,
                powerUp.right,
                powerUp.top,
                paddle.left,
                paddle.bottom,
                paddle.right,
                paddle.top
            )

            if (collected) {
                powerUp.isActive = false
                activatePowerUp(
                    powerUp.type,
                    paddle,
                    balls,
                    basePaddleWidth,
                    baseLevelSpeed,
                    onPowerUpActivated
                )
            }
        }

        fallingPowerUps.removeAll { !it.isActive }
    }

    /** Activates or refreshes a power-up effect. */
    fun activatePowerUp(
        type: PowerUpType,
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float,
        onPowerUpActivated: ((PowerUpType) -> Unit)? = null
    ) {
        when (type) {
            PowerUpType.MULTIBALL -> activateMultiball(balls, baseLevelSpeed)
            PowerUpType.PADDLE_EXTEND -> activatePaddleExtend(paddle, basePaddleWidth)
            PowerUpType.SLOW_BALL -> activateSlowBall(balls, baseLevelSpeed)
            PowerUpType.FIREBALL -> activateFireball(balls)
        }
        onPowerUpActivated?.invoke(type)
    }

    private fun activateMultiball(balls: MutableList<Ball>, baseLevelSpeed: Float) {
        val referenceBall = balls.firstOrNull { it.isLaunched } ?: balls.firstOrNull() ?: return
        val speed = getEffectiveBallSpeed(baseLevelSpeed)
        val baseAngle = atan2(referenceBall.velocityY.toDouble(), referenceBall.velocityX.toDouble())

        val angleOffsets = listOf(-0.35, 0.35)
        for (offset in angleOffsets) {
            if (balls.size >= maxBalls) break

            var angle = baseAngle + offset
            var vx = cos(angle).toFloat()
            var vy = sin(angle).toFloat()

            // Avoid near-horizontal trajectories that stall between side walls
            if (abs(vy) < 0.25f) {
                vy = if (vy >= 0f) 0.25f else -0.25f
            }

            val newBall = Ball(
                x = referenceBall.x,
                y = referenceBall.y,
                radius = referenceBall.radius
            ).apply {
                isLaunched = true
                isFireball = isEffectActive(PowerUpType.FIREBALL)
                setVelocity(vx, vy, speed)
            }
            balls.add(newBall)
        }
    }

    private fun activatePaddleExtend(paddle: Paddle, basePaddleWidth: Float) {
        val duration = durations[PowerUpType.PADDLE_EXTEND] ?: PowerUpType.PADDLE_EXTEND.defaultDuration
        val existing = activeEffects[PowerUpType.PADDLE_EXTEND]
        if (existing != null) {
            existing.refresh(duration)
        } else {
            activeEffects[PowerUpType.PADDLE_EXTEND] = ActivePowerUp(
                type = PowerUpType.PADDLE_EXTEND,
                remainingTime = duration,
                duration = duration
            )
        }
        paddle.setWidth(getEffectivePaddleWidth(basePaddleWidth))
    }

    private fun activateSlowBall(balls: MutableList<Ball>, baseLevelSpeed: Float) {
        val duration = durations[PowerUpType.SLOW_BALL] ?: PowerUpType.SLOW_BALL.defaultDuration
        val wasActive = isEffectActive(PowerUpType.SLOW_BALL)
        val existing = activeEffects[PowerUpType.SLOW_BALL]
        if (existing != null) {
            existing.refresh(duration)
        } else {
            activeEffects[PowerUpType.SLOW_BALL] = ActivePowerUp(
                type = PowerUpType.SLOW_BALL,
                remainingTime = duration,
                duration = duration
            )
        }

        if (!wasActive) {
            val targetSpeed = getEffectiveBallSpeed(baseLevelSpeed)
            for (ball in balls) {
                if (ball.isLaunched) {
                    ball.setVelocity(ball.velocityX, ball.velocityY, targetSpeed)
                }
            }
        }
    }

    private fun activateFireball(balls: MutableList<Ball>) {
        val duration = durations[PowerUpType.FIREBALL] ?: PowerUpType.FIREBALL.defaultDuration
        val existing = activeEffects[PowerUpType.FIREBALL]
        if (existing != null) {
            existing.refresh(duration)
        } else {
            activeEffects[PowerUpType.FIREBALL] = ActivePowerUp(
                type = PowerUpType.FIREBALL,
                remainingTime = duration,
                duration = duration
            )
        }
        for (ball in balls) {
            ball.isFireball = true
        }
    }

    /** Clears all falling power-ups and active effects, restoring base state. */
    fun clearAll(
        paddle: Paddle,
        balls: MutableList<Ball>,
        basePaddleWidth: Float,
        baseLevelSpeed: Float
    ) {
        fallingPowerUps.clear()
        activeEffects.clear()
        paddle.setWidth(basePaddleWidth)
        for (ball in balls) {
            ball.isFireball = false
            if (ball.isLaunched) {
                ball.setVelocity(ball.velocityX, ball.velocityY, baseLevelSpeed)
            }
        }
    }
}
