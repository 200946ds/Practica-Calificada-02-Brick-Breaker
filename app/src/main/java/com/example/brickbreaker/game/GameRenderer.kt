
package com.example.brickbreaker.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.brickbreaker.audio.GameAudioListener
import com.example.brickbreaker.levels.Difficulty
import com.example.brickbreaker.objects.PowerUp
import com.example.brickbreaker.powerups.PowerUpType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.min

class GameRenderer(
    private val audioListener: GameAudioListener? = null,
    private val onGameFinished: ((Int) -> Unit)? = null
) : GLSurfaceView.Renderer {

    private lateinit var shapeRenderer: ShapeRenderer

    private var gameLoop: GameLoop? = null

    private var screenWidth = 0f
    private var screenHeight = 0f

    private val projectionMatrix = FloatArray(16)

    private var lastFrameTime = 0L
    private var lastStatusTime = 0L

    var onStatusUpdate: ((GameStatus) -> Unit)? = null

    private val paddleColor = floatArrayOf(
        0.0f, 0.85f, 0.75f, 1.0f
    )

    private val ballColor = floatArrayOf(
        1.0f, 1.0f, 1.0f, 1.0f
    )

    private val fireballColor = floatArrayOf(
        1.0f, 0.35f, 0.05f, 1.0f
    )

    private val fireballCoreColor = floatArrayOf(
        1.0f, 0.85f, 0.25f, 1.0f
    )

    override fun onSurfaceCreated(
        gl: GL10?,
        config: EGLConfig?
    ) {

        GLES20.glClearColor(
            0.04f,
            0.06f,
            0.12f,
            1.0f
        )

        shapeRenderer = ShapeRenderer()
        shapeRenderer.initialize()

        lastFrameTime = 0L
        lastStatusTime = 0L
    }

    override fun onSurfaceChanged(
        gl: GL10?,
        width: Int,
        height: Int
    ) {

        GLES20.glViewport(
            0,
            0,
            width,
            height
        )

        val newWidth = width.toFloat()
        val newHeight = height.toFloat()

        val dimensionsChanged = screenWidth != newWidth || screenHeight != newHeight

        screenWidth = newWidth
        screenHeight = newHeight

        Matrix.orthoM(
            projectionMatrix,
            0,
            0f,
            screenWidth,
            0f,
            screenHeight,
            -1f,
            1f
        )

        if (gameLoop == null || dimensionsChanged) {
            gameLoop = GameLoop(
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                audioListener = audioListener,
                onGameFinished = onGameFinished
            )
        }

        lastFrameTime = 0L
        lastStatusTime = 0L

        publishStatus(force = true)
    }

    override fun onDrawFrame(gl: GL10?) {

        GLES20.glClear(
            GLES20.GL_COLOR_BUFFER_BIT
        )

        val game = gameLoop ?: return

        val currentTime = System.nanoTime()

        val deltaTime = if (lastFrameTime == 0L || game.state == GameState.PAUSED) {
            0f
        } else {
            ((currentTime - lastFrameTime) / 1_000_000_000f)
                .coerceIn(0f, 0.033f)
        }

        lastFrameTime = if (game.state == GameState.PAUSED) 0L else currentTime

        game.update(deltaTime)

        drawBricks(game)
        drawPowerUps(game)
        drawPaddle(game)
        drawBalls(game)

        // Actualizar el HUD aproximadamente 10 veces por segundo
        if (currentTime - lastStatusTime >= 100_000_000L) {

            publishStatus()

            lastStatusTime = currentTime
        }
    }


    private fun drawBricks(game: GameLoop) {

        for (brick in game.bricks) {

            if (!brick.isActive) continue

            shapeRenderer.drawRect(
                brick.left,
                brick.bottom,
                brick.right,
                brick.top,
                brick.getCurrentColor(),
                projectionMatrix
            )
        }
    }

    private fun drawPaddle(game: GameLoop) {

        val paddle = game.paddle

        shapeRenderer.drawRect(
            paddle.left,
            paddle.bottom,
            paddle.right,
            paddle.top,
            paddleColor,
            projectionMatrix
        )
    }

    private fun drawPowerUps(game: GameLoop) {

        for (powerUp in game.powerUpManager.fallingPowerUps) {

            if (!powerUp.isActive) continue

            val radius = min(powerUp.width, powerUp.height) / 2f

            shapeRenderer.drawCircle(
                powerUp.x,
                powerUp.y,
                radius,
                powerUp.type.getColor(),
                projectionMatrix,
                segments = 32
            )

            drawPowerUpIcon(powerUp, radius)
        }
    }

    private fun drawPowerUpIcon(powerUp: PowerUp, radius: Float) {
        val x = powerUp.x
        val y = powerUp.y

        when (powerUp.type) {
            PowerUpType.MULTIBALL -> {
                val dotRadius = radius * 0.19f
                shapeRenderer.drawCircle(x, y + radius * 0.34f, dotRadius, ballColor, projectionMatrix, 16)
                shapeRenderer.drawCircle(x - radius * 0.32f, y - radius * 0.24f, dotRadius, ballColor, projectionMatrix, 16)
                shapeRenderer.drawCircle(x + radius * 0.32f, y - radius * 0.24f, dotRadius, ballColor, projectionMatrix, 16)
            }

            PowerUpType.PADDLE_EXTEND -> {
                shapeRenderer.drawRect(
                    x - radius * 0.60f,
                    y - radius * 0.14f,
                    x + radius * 0.60f,
                    y + radius * 0.14f,
                    ballColor,
                    projectionMatrix
                )
            }

            PowerUpType.SLOW_BALL -> {
                shapeRenderer.drawRect(
                    x - radius * 0.32f,
                    y - radius * 0.38f,
                    x - radius * 0.10f,
                    y + radius * 0.38f,
                    ballColor,
                    projectionMatrix
                )
                shapeRenderer.drawRect(
                    x + radius * 0.10f,
                    y - radius * 0.38f,
                    x + radius * 0.32f,
                    y + radius * 0.38f,
                    ballColor,
                    projectionMatrix
                )
            }

            PowerUpType.FIREBALL -> {
                shapeRenderer.drawCircle(
                    x,
                    y,
                    radius * 0.56f,
                    fireballCoreColor,
                    projectionMatrix,
                    segments = 24
                )
                shapeRenderer.drawCircle(
                    x,
                    y,
                    radius * 0.26f,
                    ballColor,
                    projectionMatrix,
                    segments = 18
                )
            }
        }
    }

    private fun drawBalls(game: GameLoop) {

        for (ball in game.balls) {

            if (ball.isFireball) {

                shapeRenderer.drawCircle(
                    ball.x,
                    ball.y,
                    ball.radius,
                    fireballColor,
                    projectionMatrix
                )

                shapeRenderer.drawCircle(
                    ball.x,
                    ball.y,
                    ball.radius * 0.55f,
                    fireballCoreColor,
                    projectionMatrix,
                    segments = 24
                )

            } else {

                shapeRenderer.drawCircle(
                    ball.x,
                    ball.y,
                    ball.radius,
                    ballColor,
                    projectionMatrix
                )
            }
        }
    }

    // Enviar información del juego al HUD
    private fun publishStatus(force: Boolean = false) {

        val game = gameLoop ?: return

        val status = GameStatus(
            score = game.score,
            lives = game.lives,
            level = game.level,
            state = game.state
        )

        onStatusUpdate?.invoke(status)
    }

    // Recibir los eventos táctiles
    fun handleTouch(x: Float, isDown: Boolean) {

        val game = gameLoop ?: return

        if (isDown) {

            game.handleTap(x)

        } else {

            game.movePaddle(x)
        }
    }

    fun pauseGame() {
        gameLoop?.pause()
        lastFrameTime = 0L
        publishStatus(force = true)
    }

    fun resumeGame() {
        gameLoop?.resume()
        lastFrameTime = 0L
        publishStatus(force = true)
    }

    fun togglePause() {
        gameLoop?.togglePause()
        lastFrameTime = 0L
        publishStatus(force = true)
    }

    fun restartGame() {
        gameLoop?.restart()
        lastFrameTime = 0L
        publishStatus(force = true)
    }

    fun startMode(randomLevels: Boolean, difficulty: Difficulty) {
        gameLoop?.configureMode(randomLevels, difficulty)
        lastFrameTime = 0L
        publishStatus(force = true)
    }
}
