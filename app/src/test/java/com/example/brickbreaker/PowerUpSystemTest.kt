package com.example.brickbreaker

import com.example.brickbreaker.game.GameLoop
import com.example.brickbreaker.game.GameState
import com.example.brickbreaker.objects.Ball
import com.example.brickbreaker.objects.Brick
import com.example.brickbreaker.objects.Paddle
import com.example.brickbreaker.physics.PhysicsEngine
import com.example.brickbreaker.powerups.PowerUpManager
import com.example.brickbreaker.powerups.PowerUpType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class PowerUpSystemTest {

    private val screenWidth = 1000f
    private val screenHeight = 2000f

    @Test
    fun spawnRespectsProbabilityAndBrickCenter() {
        val neverManager = PowerUpManager(screenWidth, screenHeight, spawnProbability = 0f)
        val brick = Brick(100f, 500f, 200f, 560f, floatArrayOf(1f, 1f, 1f, 1f), maxHealth = 1)

        assertNull(neverManager.maybeSpawnFromBrick(brick))
        assertTrue(neverManager.fallingPowerUps.isEmpty())

        val alwaysManager = PowerUpManager(
            screenWidth,
            screenHeight,
            spawnProbability = 1f,
            random = Random(42)
        )
        val spawned = alwaysManager.maybeSpawnFromBrick(brick)
        assertNotNull(spawned)
        assertEquals(150f, spawned!!.x, 0.01f)
        assertEquals(530f, spawned.y, 0.01f)
        assertEquals(1, alwaysManager.fallingPowerUps.size)
    }

    @Test
    fun powerUpFallsDownAndDeactivatesOffScreen() {
        val manager = PowerUpManager(screenWidth, screenHeight, fallSpeed = 500f)
        val powerUp = manager.spawnSpecificPowerUp(500f, 100f, PowerUpType.PADDLE_EXTEND)

        powerUp.update(0.1f)
        assertEquals(50f, powerUp.y, 0.01f)
        assertTrue(powerUp.isActive)

        powerUp.update(0.5f)
        assertFalse(powerUp.isActive)
    }

    @Test
    fun powerUpCollectedOnlyOnPaddleOverlap() {
        val manager = PowerUpManager(screenWidth, screenHeight, fallSpeed = 100f)
        val paddle = Paddle(500f, 160f, 160f, 50f, screenWidth)
        val balls = mutableListOf(Ball(500f, 300f, 20f))

        // Near paddle horizontally, but outside [420, 580]
        manager.spawnSpecificPowerUp(300f, 190f, PowerUpType.PADDLE_EXTEND)
        manager.update(0.1f, paddle, balls, 160f, 1000f)
        assertFalse(manager.isEffectActive(PowerUpType.PADDLE_EXTEND))

        // Directly above paddle
        manager.spawnSpecificPowerUp(500f, 190f, PowerUpType.PADDLE_EXTEND)
        manager.update(0.1f, paddle, balls, 160f, 1000f)
        assertTrue(manager.isEffectActive(PowerUpType.PADDLE_EXTEND))
    }

    @Test
    fun multiballSplitsIntoThreeAndLosingOneDoesNotLoseLife() {
        val game = GameLoop(screenWidth, screenHeight)
        game.launchBall()
        assertEquals(GameState.PLAYING, game.state)
        assertEquals(1, game.balls.size)

        game.powerUpManager.activatePowerUp(
            PowerUpType.MULTIBALL,
            game.paddle,
            game.balls,
            screenWidth * 0.16f,
            screenHeight * 0.65f
        )

        assertEquals(3, game.balls.size)
        assertTrue(game.balls.all { it.isLaunched })

        // Force one ball below screen, keep the other two alive
        game.balls[0].y = -100f
        game.balls[0].velocityY = -500f
        val livesBefore = game.lives

        game.update(0.016f)

        assertEquals(livesBefore, game.lives)
        assertEquals(2, game.balls.size)
        assertEquals(GameState.PLAYING, game.state)

        // Force remaining balls below screen
        game.balls.forEach {
            it.y = -100f
            it.velocityY = -500f
        }
        game.update(0.016f)

        assertEquals(livesBefore - 1, game.lives)
        assertEquals(GameState.READY, game.state)
        assertEquals(1, game.balls.size)
    }

    @Test
    fun paddleExtendIncreasesRestoresAndClampsToScreen() {
        val baseWidth = 160f
        val manager = PowerUpManager(
            screenWidth,
            screenHeight,
            paddleExtendMultiplier = 1.5f,
            durations = mapOf(PowerUpType.PADDLE_EXTEND to 5f)
        )
        val paddle = Paddle(screenWidth - 80f, 160f, baseWidth, 50f, screenWidth)
        val balls = mutableListOf(Ball(500f, 300f, 20f))

        manager.activatePowerUp(PowerUpType.PADDLE_EXTEND, paddle, balls, baseWidth, 1000f)
        assertEquals(240f, paddle.width, 0.01f)
        assertTrue(paddle.right <= screenWidth + 0.01f)

        // Re-collecting should NOT compound width (still 240f)
        manager.update(3f, paddle, balls, baseWidth, 1000f)
        manager.activatePowerUp(PowerUpType.PADDLE_EXTEND, paddle, balls, baseWidth, 1000f)
        assertEquals(240f, paddle.width, 0.01f)

        // After 3s it was refreshed to 5s, so after 4s more it is still active; after 2s more it expires
        manager.update(4f, paddle, balls, baseWidth, 1000f)
        assertTrue(manager.isEffectActive(PowerUpType.PADDLE_EXTEND))
        manager.update(2f, paddle, balls, baseWidth, 1000f)
        assertFalse(manager.isEffectActive(PowerUpType.PADDLE_EXTEND))
        assertEquals(baseWidth, paddle.width, 0.01f)
    }

    @Test
    fun slowBallReducesWithoutStackingAndRestoresLevelSpeed() {
        val baseSpeed = 1000f
        val manager = PowerUpManager(
            screenWidth,
            screenHeight,
            slowBallMultiplier = 0.6f,
            durations = mapOf(PowerUpType.SLOW_BALL to 4f)
        )
        val paddle = Paddle(500f, 160f, 160f, 50f, screenWidth)
        val ball = Ball(500f, 500f, 20f).apply {
            isLaunched = true
            setVelocity(3f, 4f, baseSpeed)
        }
        val balls = mutableListOf(ball)

        manager.activatePowerUp(PowerUpType.SLOW_BALL, paddle, balls, 160f, baseSpeed)
        val slowedSpeed = hypot(ball.velocityX, ball.velocityY)
        assertEquals(600f, slowedSpeed, 0.5f)
        // Direction preserved (3:4 ratio)
        assertEquals(0.75f, ball.velocityX / ball.velocityY, 0.01f)

        // Re-collecting does not stack reduction
        manager.activatePowerUp(PowerUpType.SLOW_BALL, paddle, balls, 160f, baseSpeed)
        assertEquals(600f, hypot(ball.velocityX, ball.velocityY), 0.5f)

        // Expires and restores baseSpeed
        manager.update(5f, paddle, balls, 160f, baseSpeed)
        assertFalse(manager.isEffectActive(PowerUpType.SLOW_BALL))
        assertEquals(baseSpeed, hypot(ball.velocityX, ball.velocityY), 0.5f)
    }

    @Test
    fun fireballDestroysMultiHealthBricksWithoutBouncingAndReverts() {
        val paddle = Paddle(500f, 160f, 160f, 50f, screenWidth)
        val brick = Brick(450f, 700f, 550f, 760f, floatArrayOf(1f, 0f, 0f, 1f), maxHealth = 3)
        val bricks = mutableListOf(brick)
        val ball = Ball(500f, 700f, 20f).apply {
            isLaunched = true
            isFireball = true
            setVelocity(0f, 1f, 1000f)
        }
        val balls = mutableListOf(ball)
        val physics = PhysicsEngine(screenWidth, screenHeight, balls, paddle, bricks)

        var destroyedCount = 0
        physics.update(0.016f, 1000f) { destroyedCount++ }

        assertFalse(brick.isActive)
        assertEquals(0, brick.health)
        assertEquals(1, destroyedCount)
        // Fireball did not bounce (velocityY remains positive upward)
        assertTrue(ball.velocityY > 0f)
        assertEquals(1000f, hypot(ball.velocityX, ball.velocityY), 0.5f)
    }

    @Test
    fun effectsCoexistAndRestartClearsAll() {
        val game = GameLoop(screenWidth, screenHeight)
        game.launchBall()

        val baseWidth = game.paddle.width
        val baseSpeed = screenHeight * 0.65f

        game.powerUpManager.activatePowerUp(PowerUpType.PADDLE_EXTEND, game.paddle, game.balls, baseWidth, baseSpeed)
        game.powerUpManager.activatePowerUp(PowerUpType.SLOW_BALL, game.paddle, game.balls, baseWidth, baseSpeed)
        game.powerUpManager.activatePowerUp(PowerUpType.FIREBALL, game.paddle, game.balls, baseWidth, baseSpeed)
        game.powerUpManager.activatePowerUp(PowerUpType.MULTIBALL, game.paddle, game.balls, baseWidth, baseSpeed)
        game.powerUpManager.spawnSpecificPowerUp(500f, 800f, PowerUpType.MULTIBALL)

        assertTrue(game.powerUpManager.isEffectActive(PowerUpType.PADDLE_EXTEND))
        assertTrue(game.powerUpManager.isEffectActive(PowerUpType.SLOW_BALL))
        assertTrue(game.powerUpManager.isEffectActive(PowerUpType.FIREBALL))
        assertEquals(3, game.balls.size)
        assertTrue(game.balls.all { it.isFireball })
        assertTrue(game.paddle.width > baseWidth)

        // Advance time so SLOW_BALL and FIREBALL (8s) expire, while PADDLE_EXTEND (10s) remains
        game.powerUpManager.update(8.5f, game.paddle, game.balls, baseWidth, baseSpeed)
        assertFalse(game.powerUpManager.isEffectActive(PowerUpType.SLOW_BALL))
        assertFalse(game.powerUpManager.isEffectActive(PowerUpType.FIREBALL))
        assertTrue(game.powerUpManager.isEffectActive(PowerUpType.PADDLE_EXTEND))
        assertTrue(game.paddle.width > baseWidth)

        // Restart clears everything
        game.restart()
        assertEquals(GameState.READY, game.state)
        assertEquals(1, game.balls.size)
        assertFalse(game.balls.first().isFireball)
        assertFalse(game.powerUpManager.isEffectActive(PowerUpType.PADDLE_EXTEND))
        assertTrue(game.powerUpManager.fallingPowerUps.isEmpty())
        assertEquals(baseWidth, game.paddle.width, 0.01f)
    }
}
