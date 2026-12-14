
package com.example.brickbreaker.objects

class Ball(
    var x: Float,
    var y: Float,
    val radius: Float
) {

    var velocityX = 0f
    var velocityY = 0f

    var isLaunched = false
    var isFireball = false

    // Actualizar posición según velocidad y tiempo
    fun update(deltaTime: Float) {

        if (!isLaunched) return

        x += velocityX * deltaTime
        y += velocityY * deltaTime
    }

    // Lanzar la pelota
    fun launch(speed: Float) {

        if (isLaunched) return

        velocityX = speed * 0.35f
        velocityY = speed * 0.94f

        isLaunched = true
    }

    // Establecer velocidad y conservar su magnitud
    fun setVelocity(vx: Float, vy: Float, speed: Float) {

        val magnitude = kotlin.math.sqrt(vx * vx + vy * vy)

        if (magnitude <= 0.0001f) return

        velocityX = (vx / magnitude) * speed
        velocityY = (vy / magnitude) * speed
    }

    // Detener y volver a posicionar la pelota
    fun reset(newX: Float, newY: Float) {

        x = newX
        y = newY

        velocityX = 0f
        velocityY = 0f

        isLaunched = false
        isFireball = false
    }
}
