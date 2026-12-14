package com.example.brickbreaker

import com.example.brickbreaker.game.GameLoop
import com.example.brickbreaker.game.GameState
import com.example.brickbreaker.powerups.PowerUpType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PauseSystemTest {

    private val screenWidth = 1000f
    private val screenHeight = 2000f

    @Test
    fun pauseFreezesBallsPowerUpsTimersAndCollisions() {
        val game = GameLoop(screenWidth, screenHeight)
        game.launchBall()
        assertEquals(GameState.PLAYING, game.state)

        // Activate multiball, timed effect, and spawn a falling power-up
        val baseWidth = game.paddle.width
        val baseSpeed = screenHeight * 0.65f
        game.powerUpManager.activatePowerUp(
            PowerUpType.MULTIBALL,
            game.paddle,
            game.balls,
            baseWidth,
            baseSpeed
        )
        game.powerUpManager.activatePowerUp(
            PowerUpType.PADDLE_EXTEND,
            game.paddle,
            game.balls,
            baseWidth,
            baseSpeed
        )
        val fallingPowerUp = game.powerUpManager.spawnSpecificPowerUp(
            500f,
            900f,
            PowerUpType.SLOW_BALL
        )

        // Advance one frame to move objects into mid-flight
        game.update(0.016f)

        val ballPositionsBefore = game.balls.map { it.x to it.y }
        val powerUpYBefore = fallingPowerUp.y
        val paddleXBefore = game.paddle.centerX
        val scoreBefore = game.score
        val livesBefore = game.lives
        val levelBefore = game.level
        val activeBricksBefore = game.bricks.count { it.isActive }
        val remainingEffectBefore =
            game.powerUpManager.getActiveEffects()[PowerUpType.PADDLE_EXTEND]!!.remainingTime

        // Pause the game
        game.pause()
        assertEquals(GameState.PAUSED, game.state)

        // Simulate elapsed frames and accidental touches while paused
        for (i in 0 until 60) {
            game.update(0.05f)
        }
        game.movePaddle(100f)
        game.handleTap(850f)
        game.launchBall()

        assertEquals(GameState.PAUSED, game.state)
        assertEquals(ballPositionsBefore, game.balls.map { it.x to it.y })
        assertEquals(powerUpYBefore, fallingPowerUp.y, 0.001f)
        assertEquals(paddleXBefore, game.paddle.centerX, 0.001f)
        assertEquals(scoreBefore, game.score)
        assertEquals(livesBefore, game.lives)
        assertEquals(levelBefore, game.level)
        assertEquals(activeBricksBefore, game.bricks.count { it.isActive })
        assertEquals(
            remainingEffectBefore,
            game.powerUpManager.getActiveEffects()[PowerUpType.PADDLE_EXTEND]!!.remainingTime,
            0.001f
        )

        // Resume and verify state is restored without altering positions
        game.resume()
        assertEquals(GameState.PLAYING, game.state)
        assertEquals(ballPositionsBefore, game.balls.map { it.x to it.y })
        assertEquals(powerUpYBefore, fallingPowerUp.y, 0.001f)
        assertEquals(paddleXBefore, game.paddle.centerX, 0.001f)

        // Advancing a frame after resume moves balls and power-ups again
        game.update(0.016f)
        assertTrue(fallingPowerUp.y < powerUpYBefore)
        assertTrue(
            game.powerUpManager.getActiveEffects()[PowerUpType.PADDLE_EXTEND]!!.remainingTime <
                remainingEffectBefore
        )
    }

    @Test
    fun pauseDoesNotAffectReadyLevelCompleteOrGameOver() {
        val game = GameLoop(screenWidth, screenHeight)
        assertEquals(GameState.READY, game.state)

        // READY should not transition to PAUSED
        game.pause()
        assertEquals(GameState.READY, game.state)

        // LEVEL_COMPLETE should not transition to PAUSED
        game.launchBall()
        game.bricks.forEach { it.destroy() }
        game.update(0.016f)
        assertEquals(GameState.LEVEL_COMPLETE, game.state)
        game.pause()
        assertEquals(GameState.LEVEL_COMPLETE, game.state)

        // GAME_OVER should not transition to PAUSED
        game.restart()
        repeat(3) {
            game.launchBall()
            game.balls.forEach {
                it.y = -100f
                it.velocityY = -500f
            }
            game.update(0.016f)
        }
        assertEquals(GameState.GAME_OVER, game.state)
        game.pause()
        assertEquals(GameState.GAME_OVER, game.state)
    }
}
