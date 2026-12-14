
package com.example.brickbreaker.objects

import kotlin.math.abs

class Brick(
    var left: Float,
    val bottom: Float,
    var right: Float,
    val top: Float,
    val color: FloatArray,
    val maxHealth: Int = 1,
    var velocityX: Float = 0f,
    private val minX: Float = left,
    private val maxX: Float = right
) {

    var health = maxHealth

    var isActive = true

    // Actualizar posición si el ladrillo es móvil
    fun update(deltaTime: Float) {
        if (!isActive || velocityX == 0f) return

        val width = right - left
        left += velocityX * deltaTime
        right = left + width

        if (left <= minX) {
            left = minX
            right = left + width
            velocityX = abs(velocityX)
        } else if (right >= maxX) {
            right = maxX
            left = right - width
            velocityX = -abs(velocityX)
        }
    }

    // Recibir un impacto
    fun hit() {

        if (!isActive) return

        health--

        if (health <= 0) {
            isActive = false
        }
    }

    // Destruir el ladrillo inmediatamente
    fun destroy() {
        if (!isActive) return
        health = 0
        isActive = false
    }

    // Reiniciar resistencia
    fun reset() {

        health = maxHealth
        isActive = true
    }

    // Obtener color según resistencia
    fun getCurrentColor(): FloatArray {

        return when (health) {

            1 -> floatArrayOf(
                0.20f, 0.78f, 0.47f, 1f
            )

            2 -> floatArrayOf(
                1.00f, 0.65f, 0.12f, 1f
            )

            else -> floatArrayOf(
                0.65f, 0.42f, 0.95f, 1f
            )
        }
    }

}
