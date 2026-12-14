package com.example.brickbreaker

import com.example.brickbreaker.audio.GameAudioListener
import com.example.brickbreaker.game.GameLoop
import com.example.brickbreaker.powerups.PowerUpType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSystemTest {

    private class RecordingAudioListener : GameAudioListener {
        val events = mutableListOf<String>()

        override fun onBallBounce() { events.add("bounce") }
        override fun onBrickHit() { events.add("brick_hit") }
        override fun onBrickDestroyed() { events.add("brick_destroy") }
        override fun onLifeLost() { events.add("life_lost") }
        override fun onPowerUpActivated(type: PowerUpType) { events.add("powerup:${type.name}") }
        override fun onLevelComplete() { events.add("level_complete") }
        override fun onGameOver() { events.add("game_over") }
        override fun onGameStart() { events.add("game_start") }
        override fun startMusic() { events.add("music_start") }
        override fun pauseMusic() { events.add("music_pause") }
        override fun resumeMusic() { events.add("music_resume") }
        override fun stopMusic() { events.add("music_stop") }
    }

    private val screenWidth = 1000f
    private val screenHeight = 2000f

    @Test
    fun gameLifecycleTriggersMusicAndStateAudioEvents() {
        val audio = RecordingAudioListener()
        val game = GameLoop(screenWidth, screenHeight, audioListener = audio)

        game.launchBall()
        assertTrue(audio.events.contains("game_start"))
        assertTrue(audio.events.contains("music_start"))

        game.pause()
        assertTrue(audio.events.contains("music_pause"))

        game.resume()
        assertTrue(audio.events.contains("music_resume"))

        // Complete level
        game.bricks.forEach { it.destroy() }
        game.update(0.016f)
        assertTrue(audio.events.contains("music_stop"))
        assertTrue(audio.events.contains("level_complete"))

        // Restart and lose all 3 lives -> game over
        audio.events.clear()
        game.restart()
        assertTrue(audio.events.contains("music_stop"))

        repeat(3) {
            game.launchBall()
            game.balls.forEach {
                it.y = -100f
                it.velocityY = -500f
            }
            game.update(0.016f)
        }
        assertEquals(3, audio.events.count { it == "life_lost" })
        assertTrue(audio.events.contains("game_over"))
        assertTrue(audio.events.contains("music_stop"))
    }

    @Test
    fun collisionsAndPowerUpCollectionTriggerSfxEvents() {
        val audio = RecordingAudioListener()
        val game = GameLoop(screenWidth, screenHeight, audioListener = audio)
        game.launchBall()

        // Force wall bounce on next update
        game.balls.first().apply {
            x = 5f
            y = 500f
            velocityX = -500f
            velocityY = 0f
        }
        game.update(0.016f)
        assertTrue(audio.events.contains("bounce"))

        // Force power-up collection on paddle
        game.powerUpManager.spawnSpecificPowerUp(
            game.paddle.centerX,
            game.paddle.top,
            PowerUpType.PADDLE_EXTEND
        )
        game.update(0.016f)
        assertTrue(audio.events.contains("powerup:PADDLE_EXTEND"))

        // Force brick destruction
        val targetBrick = game.bricks.first { it.isActive }
        game.balls.first().apply {
            x = (targetBrick.left + targetBrick.right) / 2f
            y = targetBrick.bottom - radius + 2f
            velocityX = 0f
            velocityY = 500f
        }
        game.update(0.016f)
        assertTrue(
            audio.events.contains("brick_destroy") || audio.events.contains("brick_hit")
        )
    }
}
