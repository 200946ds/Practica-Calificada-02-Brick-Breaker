package com.example.brickbreaker.powerups

enum class PowerUpType(
    val defaultDuration: Float
) {
    MULTIBALL(0f),
    PADDLE_EXTEND(10f),
    SLOW_BALL(8f),
    FIREBALL(8f);

    fun getColor(): FloatArray {
        return when (this) {
            MULTIBALL -> floatArrayOf(1.00f, 0.85f, 0.15f, 1f)
            PADDLE_EXTEND -> floatArrayOf(0.22f, 0.88f, 0.45f, 1f)
            SLOW_BALL -> floatArrayOf(0.25f, 0.78f, 1.00f, 1f)
            FIREBALL -> floatArrayOf(1.00f, 0.32f, 0.12f, 1f)
        }
    }
}
