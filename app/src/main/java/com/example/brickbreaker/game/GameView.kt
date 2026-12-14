
package com.example.brickbreaker.game

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.brickbreaker.audio.GameAudioListener
import com.example.brickbreaker.levels.Difficulty

class GameView(
    context: Context,
    audioListener: GameAudioListener? = null,
    onGameFinished: ((Int) -> Unit)? = null
) : GLSurfaceView(context) {

    private val gameRenderer: GameRenderer

    init {

        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true

        gameRenderer = GameRenderer(audioListener, onGameFinished)

        setRenderer(gameRenderer)

        renderMode = RENDERMODE_CONTINUOUSLY
    }

    // Conectar la interfaz con el renderizador
    fun setStatusListener(
        listener: (GameStatus) -> Unit
    ) {

        gameRenderer.onStatusUpdate = listener
    }

    fun pauseGame() {
        gameRenderer.pauseGame()
    }

    fun resumeGame() {
        queueEvent {
            gameRenderer.resumeGame()
        }
    }

    fun togglePause() {
        queueEvent {
            gameRenderer.togglePause()
        }
    }

    fun restartGame() {
        queueEvent {
            gameRenderer.restartGame()
        }
    }

    fun startMode(randomLevels: Boolean, difficulty: Difficulty) {
        queueEvent {
            gameRenderer.startMode(randomLevels, difficulty)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {

        val touchX = event.x

        when (event.actionMasked) {

            MotionEvent.ACTION_DOWN -> {

                queueEvent {
                    gameRenderer.handleTouch(
                        touchX,
                        true
                    )
                }

                return true
            }

            MotionEvent.ACTION_MOVE -> {

                queueEvent {
                    gameRenderer.handleTouch(
                        touchX,
                        false
                    )
                }

                return true
            }

            MotionEvent.ACTION_UP -> {

                performClick()

                return true
            }

            MotionEvent.ACTION_CANCEL -> {

                return true
            }
        }

        return true
    }

    override fun performClick(): Boolean {

        super.performClick()
        return true
    }
}
