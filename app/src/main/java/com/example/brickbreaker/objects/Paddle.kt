
package com.example.brickbreaker.objects

class Paddle(
    var centerX: Float,
    val bottom: Float,
    width: Float,
    val height: Float,
    private val screenWidth: Float
) {

    var width: Float = width
        private set

    val left: Float
        get() = centerX - width / 2f

    val right: Float
        get() = centerX + width / 2f

    val top: Float
        get() = bottom + height

    // Actualizar ancho manteniendo la paleta dentro de la pantalla
    fun setWidth(newWidth: Float) {
        width = newWidth.coerceIn(1f, screenWidth)
        moveTo(centerX)
    }

    // Mover la paleta a una posición determinada
    fun moveTo(x: Float) {

        centerX = x.coerceIn(
            width / 2f,
            screenWidth - width / 2f
        )
    }
}
