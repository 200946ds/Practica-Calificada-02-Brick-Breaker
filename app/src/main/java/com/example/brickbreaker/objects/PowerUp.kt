package com.example.brickbreaker.objects

import com.example.brickbreaker.powerups.PowerUpType

class PowerUp(
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val type: PowerUpType,
    val fallSpeed: Float
) {

    var isActive = true

    val left: Float
        get() = x - width / 2f

    val right: Float
        get() = x + width / 2f

    val bottom: Float
        get() = y - height / 2f

    val top: Float
        get() = y + height / 2f

    /** Moves the power-up downward and deactivates it once it leaves the screen. */
    fun update(deltaTime: Float) {
        if (!isActive) return

        y -= fallSpeed * deltaTime

        if (top < 0f) {
            isActive = false
        }
    }
}
