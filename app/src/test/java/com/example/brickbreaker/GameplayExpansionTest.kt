package com.example.brickbreaker

import com.example.brickbreaker.game.GameLoop
import com.example.brickbreaker.game.GameState
import com.example.brickbreaker.levels.Difficulty
import com.example.brickbreaker.levels.LevelManager
import com.example.brickbreaker.objects.Ball
import com.example.brickbreaker.objects.Brick
import com.example.brickbreaker.objects.Paddle
import com.example.brickbreaker.physics.PhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class GameplayExpansionTest {

    private val screenWidth = 1000f
    private val screenHeight = 2000f

    @Test
    fun movingBricksOscillateWithinBoundsAndAvoidOverlappingNeighbors() {
        val moving = Brick(
            left = 200f,
            bottom = 1000f,
            right = 300f,
            top = 1050f,
            color = floatArrayOf(1f, 1f, 1f, 1f),
            velocityX = 200f,
            minX = 50f,
            maxX = 600f
        )
        val blocker = Brick(
            left = 340f,
            bottom = 1000f,
            right = 440f,
            top = 1050f,
            color = floatArrayOf(1f, 1f, 1f, 1f)
        )
        val bricks = mutableListOf(moving, blocker)
        val balls = mutableListOf(Ball(500f, 500f, 20f).apply {
            isLaunched = true
            setVelocity(0f, 1f, 400f)
        })
        val paddle = Paddle(500f, 160f, 160f, 50f, screenWidth)
        val physics = PhysicsEngine(screenWidth, screenHeight, balls, paddle, bricks)

        // Move enough for moving brick to reach blocker and bounce back
        physics.update(0.3f, 400f)

        assertTrue(moving.right <= blocker.left + 0.01f)
        assertTrue(moving.velocityX < 0f)
    }

    @Test
    fun randomLevelsRespectDifficultyParametersGridSizeAndStayPlayable() {
        val levelManager = LevelManager(screenWidth, screenHeight)

        val easyBricks = levelManager.generateRandomLevel(1, Difficulty.EASY, Random(123))
        val normalBricks = levelManager.generateRandomLevel(1, Difficulty.NORMAL, Random(123))
        val hardBricks = levelManager.generateRandomLevel(1, Difficulty.HARD, Random(123))

        assertTrue(easyBricks.size >= Difficulty.EASY.columns)
        assertTrue(normalBricks.size >= Difficulty.NORMAL.columns)
        assertTrue(hardBricks.size >= Difficulty.HARD.columns)
        assertTrue(hardBricks.size > easyBricks.size)
        assertTrue(easyBricks.all { it.maxHealth <= Difficulty.EASY.maxHealthCap })
        assertTrue(hardBricks.any { it.maxHealth == 3 })
        assertTrue(easyBricks.all { it.left >= 0f && it.right <= screenWidth })
    }

    @Test
    fun levelFiveBalancesResistancesAndSpeedIsCappedAtHighLevels() {
        val levelManager = LevelManager(screenWidth, screenHeight)
        val level5Bricks = levelManager.generateLevel(5)

        // Level 5 should mix resistances rather than making 100% of bricks health 3
        val healthValues = level5Bricks.map { it.maxHealth }.toSet()
        assertTrue(healthValues.size >= 2)
        assertTrue(healthValues.contains(3))

        val game = GameLoop(screenWidth, screenHeight)
        // Advance to level 10
        repeat(9) {
            game.launchBall()
            game.bricks.forEach { it.destroy() }
            game.update(0.016f)
            game.advanceLevel()
        }
        assertEquals(10, game.level)
        game.launchBall()
        val speed = hypot(game.ball.velocityX, game.ball.velocityY)
        val maxExpectedSpeed = screenHeight * 0.65f * 1.90f
        assertEquals(maxExpectedSpeed, speed, 15.0f)
    }

    @Test
    fun onGameFinishedFiresOncePerGameOverSession() {
        var recordedCalls = 0
        var lastScore = 0
        val game = GameLoop(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            onGameFinished = { score ->
                recordedCalls++
                lastScore = score
            }
        )

        // Score points by hitting a brick during update
        game.launchBall()
        val brick = game.bricks.first { it.isActive }
        game.ball.apply {
            x = (brick.left + brick.right) / 2f
            y = brick.bottom - radius + 2f
            velocityX = 0f
            velocityY = 500f
        }
        game.update(0.016f)
        val expectedPoints = game.score
        assertTrue(expectedPoints > 0)

        // Lose all 3 lives
        repeat(3) {
            if (game.state == GameState.READY) game.launchBall()
            game.balls.forEach {
                it.y = -100f
                it.velocityY = -500f
            }
            game.update(0.016f)
        }

        assertEquals(GameState.GAME_OVER, game.state)
        // Calling update again should not trigger duplicate recording
        game.update(0.016f)
        game.update(0.016f)

        assertEquals(1, recordedCalls)
        assertEquals(expectedPoints, lastScore)
    }
}
