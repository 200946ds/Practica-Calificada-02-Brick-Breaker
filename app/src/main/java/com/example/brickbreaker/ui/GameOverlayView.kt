
package com.example.brickbreaker.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.example.brickbreaker.game.GameState
import com.example.brickbreaker.game.GameStatus

class GameOverlayView(context: Context) : View(context) {

    private var gameStatus = GameStatus(
        score = 0,
        lives = 3,
        level = 1,
        state = GameState.READY
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        isClickable = false
        isFocusable = false
    }

    // Recibir los datos actualizados del juego
    fun updateStatus(status: GameStatus) {

        post {
            gameStatus = status
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {

        super.onDraw(canvas)

        val scale = width / 1000f

        drawHUD(canvas, scale)


        when (gameStatus.state) {

            GameState.READY -> {
                drawMessage(
                    canvas,
                    scale,
                    "TOCA PARA LANZAR",
                    "Prepara tu siguiente movimiento"
                )
            }

            GameState.PLAYING -> {
                // No mostrar mensajes
            }

            GameState.PAUSED -> {
                drawMessage(
                    canvas,
                    scale,
                    "JUEGO EN PAUSA",
                    "Pulsa REANUDAR para continuar"
                )
            }

            GameState.LEVEL_COMPLETE -> {
                drawEndScreen(
                    canvas,
                    scale,
                    "¡NIVEL COMPLETADO!",
                    "Puntuacion: ${gameStatus.score}",
                    "TOCA PARA CONTINUAR"
                )
            }

            GameState.GAME_OVER -> {
                drawEndScreen(
                    canvas,
                    scale,
                    "GAME OVER",
                    "Puntuacion: ${gameStatus.score}",
                    "TOCA PARA REINICIAR"
                )
            }

            GameState.WON -> {
                drawEndScreen(
                    canvas,
                    scale,
                    "¡VICTORIA!",
                    "Puntuacion: ${gameStatus.score}",
                    "TOCA PARA JUGAR OTRA VEZ"
                )
            }
        }

    }

    // Dibujar el panel superior
    private fun drawHUD(
        canvas: Canvas,
        scale: Float
    ) {

        val panelHeight = height * 0.105f

        paint.color = Color.argb(190, 10, 20, 40)
        paint.style = Paint.Style.FILL

        canvas.drawRect(
            0f,
            0f,
            width.toFloat(),
            panelHeight,
            paint
        )

        paint.color = Color.WHITE
        paint.textSize = 19f * scale
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD

        paint.textAlign = Paint.Align.LEFT

        canvas.drawText(
            "PUNTOS",
            width * 0.04f,
            panelHeight * 0.32f,
            paint
        )

        paint.textSize = 27f * scale

        canvas.drawText(
            gameStatus.score.toString(),
            width * 0.04f,
            panelHeight * 0.82f,
            paint
        )

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 19f * scale

        canvas.drawText(
            "NIVEL",
            width * 0.50f,
            panelHeight * 0.32f,
            paint
        )

        paint.textSize = 27f * scale

        canvas.drawText(
            String.format("%02d", gameStatus.level),
            width * 0.50f,
            panelHeight * 0.82f,
            paint
        )

        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 19f * scale

        canvas.drawText(
            "VIDAS",
            width * 0.96f,
            panelHeight * 0.32f,
            paint
        )

        paint.textSize = 27f * scale
        paint.color = Color.rgb(255, 100, 110)

        val hearts = "♥ ".repeat(gameStatus.lives).trim()

        canvas.drawText(
            hearts.ifEmpty { "0" },
            width * 0.96f,
            panelHeight * 0.82f,
            paint
        )
    }

    // Mensaje de preparación
    private fun drawMessage(
        canvas: Canvas,
        scale: Float,
        title: String,
        subtitle: String
    ) {

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD

        paint.color = Color.WHITE
        paint.textSize = 27f * scale

        canvas.drawText(
            title,
            width / 2f,
            height * 0.72f,
            paint
        )

        paint.typeface = android.graphics.Typeface.DEFAULT
        paint.textSize = 16f * scale
        paint.color = Color.LTGRAY

        canvas.drawText(
            subtitle,
            width / 2f,
            height * 0.76f,
            paint
        )
    }

    // Pantallas de victoria y derrota
    private fun drawEndScreen(
        canvas: Canvas,
        scale: Float,
        title: String,
        subtitle: String,
        instruction: String
    ) {

        // Fondo semitransparente
        paint.color = Color.argb(200, 5, 10, 25)

        canvas.drawRect(
            0f,
            0f,
            width.toFloat(),
            height.toFloat(),
            paint
        )

        val centerX = width / 2f
        val centerY = height / 2f

        val panel = RectF(
            width * 0.20f,
            height * 0.30f,
            width * 0.80f,
            height * 0.70f
        )

        paint.color = Color.rgb(24, 39, 65)
        paint.style = Paint.Style.FILL

        canvas.drawRoundRect(
            panel,
            24f * scale,
            24f * scale,
            paint
        )

        // Título
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
        paint.textSize = 40f * scale

        paint.color = if (gameStatus.state == GameState.WON) {
            Color.rgb(70, 230, 160)
        } else {
            Color.rgb(255, 100, 110)
        }

        canvas.drawText(
            title,
            centerX,
            centerY - 35f * scale,
            paint
        )

        // Puntuación final
        paint.color = Color.WHITE
        paint.textSize = 24f * scale
        paint.typeface = android.graphics.Typeface.DEFAULT

        canvas.drawText(
            subtitle,
            centerX,
            centerY + 10f * scale,
            paint
        )

        // Instrucción de reinicio
        paint.color = Color.rgb(130, 210, 255)
        paint.textSize = 17f * scale

        canvas.drawText(
            instruction,
            centerX,
            centerY + 65f * scale,
            paint
        )

        paint.style = Paint.Style.FILL
    }
}
