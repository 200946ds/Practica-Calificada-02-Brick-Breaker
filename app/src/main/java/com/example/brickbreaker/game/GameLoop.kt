
package com.example.brickbreaker.game

import com.example.brickbreaker.audio.GameAudioListener
import com.example.brickbreaker.levels.Difficulty
import com.example.brickbreaker.levels.LevelManager
import com.example.brickbreaker.objects.Ball
import com.example.brickbreaker.objects.Paddle
import com.example.brickbreaker.physics.PhysicsEngine
import com.example.brickbreaker.powerups.PowerUpManager

enum class GameState {
    READY,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
    WON
}

class GameLoop(
    private val screenWidth: Float,
    private val screenHeight: Float,
    val powerUpManager: PowerUpManager = PowerUpManager(screenWidth, screenHeight),
    var audioListener: GameAudioListener? = null,
    var onGameFinished: ((Int) -> Unit)? = null
) {

    val ballRadius = screenHeight * 0.018f
    private val basePaddleWidth = screenWidth * 0.16f

    val paddle = Paddle(
        centerX = screenWidth / 2f,
        bottom = screenHeight * 0.08f,
        width = basePaddleWidth,
        height = screenHeight * 0.025f,
        screenWidth = screenWidth
    )

    val balls = mutableListOf(
        Ball(
            x = screenWidth / 2f,
            y = paddle.top + ballRadius,
            radius = ballRadius
        )
    )

    val ball: Ball
        get() = balls.first()

    val bricks = mutableListOf<com.example.brickbreaker.objects.Brick>()

    private val levelManager = LevelManager(
        screenWidth,
        screenHeight
    )

    var score = 0
        private set

    var lives = 3
        private set

    var level = 1
        private set

    @Volatile
    var state = GameState.READY
        private set

    var useRandomLevels: Boolean = false
        private set

    var difficulty: Difficulty = Difficulty.NORMAL
        private set

    private var isScoreRecordedForSession = false

    private val baseBallSpeed = screenHeight * 0.65f

    private val currentBallSpeed: Float
        get() {
            val levelMultiplier = (1f + (level - 1) * 0.15f).coerceAtMost(1.90f)
            val difficultyMultiplier = if (useRandomLevels) difficulty.speedMultiplier else 1f
            return baseBallSpeed * levelMultiplier * difficultyMultiplier
        }

    private lateinit var physicsEngine: PhysicsEngine

    init {
        loadLevel()
    }

    // Cargar el escenario correspondiente
    private fun loadLevel() {

        bricks.clear()

        val generatedBricks = if (useRandomLevels) {
            levelManager.generateRandomLevel(level, difficulty)
        } else {
            levelManager.generateLevel(level)
        }

        bricks.addAll(generatedBricks)

        resetSingleBall()

        powerUpManager.clearAll(
            paddle = paddle,
            balls = balls,
            basePaddleWidth = basePaddleWidth,
            baseLevelSpeed = currentBallSpeed
        )

        createPhysicsEngine()
    }

    private fun resetSingleBall() {
        balls.clear()
        balls.add(
            Ball(
                x = paddle.centerX,
                y = paddle.top + ballRadius,
                radius = ballRadius
            )
        )
    }

    // Crear motor de físicas para el nivel actual
    private fun createPhysicsEngine() {

        physicsEngine = PhysicsEngine(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            balls = balls,
            paddle = paddle,
            bricks = bricks
        )
    }

    // Actualizar la lógica del juego
    fun update(deltaTime: Float) {

        if (state != GameState.PLAYING) return

        // Sumar la resistencia restante antes de actualizar
        val healthBefore = bricks
            .filter { it.isActive }
            .sumOf { it.health }

        val effectiveSpeed = powerUpManager.getEffectiveBallSpeed(currentBallSpeed)

        val alive = physicsEngine.update(
            deltaTime = deltaTime,
            ballSpeed = effectiveSpeed,
            onBallBounce = {
                audioListener?.onBallBounce()
            },
            onBrickHit = {
                audioListener?.onBrickHit()
            },
            onBrickDestroyed = { destroyedBrick ->
                audioListener?.onBrickDestroyed()
                powerUpManager.maybeSpawnFromBrick(destroyedBrick)
            }
        )

        // Sumar la resistencia restante después de actualizar
        val healthAfter = bricks
            .filter { it.isActive }
            .sumOf { it.health }

        // Cada punto de resistencia eliminado otorga 10 puntos
        score += (healthBefore - healthAfter) * 10

        // Todas las pelotas cayeron
        if (!alive) {

            lives--
            audioListener?.onLifeLost()

            powerUpManager.clearAll(
                paddle = paddle,
                balls = balls,
                basePaddleWidth = basePaddleWidth,
                baseLevelSpeed = currentBallSpeed
            )

            if (lives > 0) {

                resetSingleBall()
                audioListener?.pauseMusic()

                state = GameState.READY

            } else {

                audioListener?.stopMusic()
                audioListener?.onGameOver()
                state = GameState.GAME_OVER
                if (!isScoreRecordedForSession && score > 0) {
                    isScoreRecordedForSession = true
                    onGameFinished?.invoke(score)
                }
            }

            return
        }

        powerUpManager.update(
            deltaTime = deltaTime,
            paddle = paddle,
            balls = balls,
            basePaddleWidth = basePaddleWidth,
            baseLevelSpeed = currentBallSpeed,
            onPowerUpActivated = { type ->
                audioListener?.onPowerUpActivated(type)
            }
        )

        // Comprobar si se completó el nivel
        val remainingBricks = bricks.count {
            it.isActive
        }

        if (remainingBricks == 0) {

            powerUpManager.clearAll(
                paddle = paddle,
                balls = balls,
                basePaddleWidth = basePaddleWidth,
                baseLevelSpeed = currentBallSpeed
            )

            audioListener?.stopMusic()
            audioListener?.onLevelComplete()
            state = GameState.LEVEL_COMPLETE
        }
    }

    // Mover paleta
    fun movePaddle(x: Float) {

        if (state == GameState.PAUSED) return

        paddle.moveTo(x)

        if (state == GameState.READY) {

            balls.firstOrNull()?.reset(
                paddle.centerX,
                paddle.top + ballRadius
            )
        }
    }

    // Pausar partida
    @Synchronized
    fun pause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED
            audioListener?.pauseMusic()
        }
    }

    // Reanudar partida
    @Synchronized
    fun resume() {
        if (state == GameState.PAUSED) {
            state = GameState.PLAYING
            audioListener?.resumeMusic()
        }
    }

    // Alternar pausa
    @Synchronized
    fun togglePause() {
        when (state) {
            GameState.PLAYING -> pause()
            GameState.PAUSED -> resume()
            else -> Unit
        }
    }

    // Lanzar pelota
    fun launchBall() {

        if (state == GameState.READY) {

            balls.firstOrNull()?.launch(currentBallSpeed)

            state = GameState.PLAYING
            audioListener?.onGameStart()
            audioListener?.startMusic()
        }
    }

    // Avanzar al siguiente nivel
    fun advanceLevel() {

        if (state != GameState.LEVEL_COMPLETE) return

        level++

        loadLevel()

        state = GameState.READY
    }

    // Configurar modo de juego y reiniciar
    fun configureMode(randomLevels: Boolean, selectedDifficulty: Difficulty) {
        useRandomLevels = randomLevels
        difficulty = selectedDifficulty
        restart()
    }

    // Reiniciar toda la partida
    fun restart() {

        audioListener?.stopMusic()

        score = 0
        lives = 3
        level = 1
        isScoreRecordedForSession = false

        paddle.moveTo(screenWidth / 2f)

        loadLevel()

        state = GameState.READY
    }

    // Procesar toque del jugador
    fun handleTap(x: Float) {

        when (state) {

            GameState.READY -> {

                movePaddle(x)
                launchBall()
            }

            GameState.LEVEL_COMPLETE -> {

                advanceLevel()
            }

            GameState.GAME_OVER,
            GameState.WON -> {

                restart()

                movePaddle(x)
            }

            GameState.PLAYING -> {

                movePaddle(x)
            }

            GameState.PAUSED -> {
                // Ignorar toques sobre el área de juego mientras está pausado
            }
        }
    }
}
