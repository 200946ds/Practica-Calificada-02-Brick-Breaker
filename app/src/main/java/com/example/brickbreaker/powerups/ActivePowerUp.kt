package com.example.brickbreaker.powerups

data class ActivePowerUp(
    val type: PowerUpType,
    var remainingTime: Float,
    val duration: Float
) {

    /** Decrements remaining time and returns true while the effect is still active. */
    fun update(deltaTime: Float): Boolean {
        remainingTime -= deltaTime
        return remainingTime > 0f
    }

    /** Resets the effect timer when the same power-up is collected again. */
    fun refresh(newDuration: Float = duration) {
        remainingTime = newDuration
    }
}
