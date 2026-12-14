package com.example.brickbreaker.audio

import com.example.brickbreaker.powerups.PowerUpType

interface GameAudioListener {
    fun onBallBounce() {}
    fun onBrickHit() {}
    fun onBrickDestroyed() {}
    fun onLifeLost() {}
    fun onPowerUpActivated(type: PowerUpType) {}
    fun onLevelComplete() {}
    fun onGameOver() {}
    fun onGameStart() {}

    fun startMusic() {}
    fun pauseMusic() {}
    fun resumeMusic() {}
    fun stopMusic() {}
}
