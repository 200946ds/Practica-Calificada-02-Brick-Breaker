package com.example.brickbreaker.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.brickbreaker.R
import com.example.brickbreaker.powerups.PowerUpType
import com.example.brickbreaker.utils.GamePreferences

class AudioManager(
    context: Context,
    private val preferences: GamePreferences = GamePreferences(context)
) : GameAudioListener {

    private val appContext = context.applicationContext

    private var soundPool: SoundPool? = null
    private var mediaPlayer: MediaPlayer? = null

    private var brickSoundId: Int = 0
    private var powerUpSoundId: Int = 0

    // Sonidos pendientes de archivos (descomentar cuando estén disponibles en res/raw):
    // private var bounceSoundId: Int = 0
    // private var brickDestroySoundId: Int = 0
    // private var lifeLostSoundId: Int = 0
    // private var levelCompleteSoundId: Int = 0
    // private var gameOverSoundId: Int = 0
    // private var gameStartSoundId: Int = 0
    // private var multiballSoundId: Int = 0
    // private var paddleExtendSoundId: Int = 0
    // private var slowBallSoundId: Int = 0
    // private var fireballSoundId: Int = 0

    @Volatile
    var isMusicEnabled: Boolean = preferences.isMusicEnabled
        private set

    @Volatile
    var isSfxEnabled: Boolean = preferences.isSfxEnabled
        private set

    @Volatile
    private var isReleased = false

    @Volatile
    private var shouldMusicBePlaying = false

    init {
        initialize()
    }

    private fun initialize() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build().apply {
                brickSoundId = load(appContext, R.raw.brick, 1)
                powerUpSoundId = load(appContext, R.raw.powerup, 1)

                // bounceSoundId = load(appContext, R.raw.bounce, 1)
                // brickDestroySoundId = load(appContext, R.raw.brick_destroy, 1)
                // lifeLostSoundId = load(appContext, R.raw.life_lost, 1)
                // levelCompleteSoundId = load(appContext, R.raw.level_complete, 1)
                // gameOverSoundId = load(appContext, R.raw.game_over, 1)
                // gameStartSoundId = load(appContext, R.raw.game_start, 1)
                // multiballSoundId = load(appContext, R.raw.powerup_multiball, 1)
                // paddleExtendSoundId = load(appContext, R.raw.powerup_paddle_extend, 1)
                // slowBallSoundId = load(appContext, R.raw.powerup_slow_ball, 1)
                // fireballSoundId = load(appContext, R.raw.powerup_fireball, 1)
            }

        mediaPlayer = MediaPlayer.create(appContext, R.raw.background)?.apply {
            isLooping = true
            setVolume(0.5f, 0.5f)
        }
    }

    private fun playSound(soundId: Int) {
        if (!isSfxEnabled || isReleased || soundId == 0) return
        soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
    }

    override fun onBallBounce() {
        if (!isSfxEnabled || isReleased) return
        // playSound(bounceSoundId)
    }

    override fun onBrickHit() {
        playSound(brickSoundId)
    }

    override fun onBrickDestroyed() {
        // playSound(brickDestroySoundId)
        playSound(brickSoundId)
    }

    override fun onLifeLost() {
        if (!isSfxEnabled || isReleased) return
        // playSound(lifeLostSoundId)
    }

    override fun onPowerUpActivated(type: PowerUpType) {
        if (!isSfxEnabled || isReleased) return
        // Sonido específico por tipo de power-up:
        // when (type) {
        //     PowerUpType.MULTIBALL -> playSound(multiballSoundId)
        //     PowerUpType.PADDLE_EXTEND -> playSound(paddleExtendSoundId)
        //     PowerUpType.SLOW_BALL -> playSound(slowBallSoundId)
        //     PowerUpType.FIREBALL -> playSound(fireballSoundId)
        // }
        playSound(powerUpSoundId)
    }

    override fun onLevelComplete() {
        if (!isSfxEnabled || isReleased) return
        // playSound(levelCompleteSoundId)
    }

    override fun onGameOver() {
        if (!isSfxEnabled || isReleased) return
        // playSound(gameOverSoundId)
    }

    override fun onGameStart() {
        if (!isSfxEnabled || isReleased) return
        // playSound(gameStartSoundId)
    }

    override fun startMusic() {
        shouldMusicBePlaying = true
        if (!isMusicEnabled || isReleased) return
        val player = mediaPlayer ?: return
        try {
            if (!player.isPlaying) {
                player.start()
            }
        } catch (_: IllegalStateException) {
        }
    }

    override fun pauseMusic() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
            }
        } catch (_: IllegalStateException) {
        }
    }

    override fun resumeMusic() {
        if (!shouldMusicBePlaying || !isMusicEnabled || isReleased) return
        val player = mediaPlayer ?: return
        try {
            if (!player.isPlaying) {
                player.start()
            }
        } catch (_: IllegalStateException) {
        }
    }

    override fun stopMusic() {
        shouldMusicBePlaying = false
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
            }
            player.seekTo(0)
        } catch (_: IllegalStateException) {
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        isMusicEnabled = enabled
        preferences.isMusicEnabled = enabled
        if (enabled) {
            resumeMusic()
        } else {
            pauseMusic()
        }
    }

    fun setSfxEnabled(enabled: Boolean) {
        isSfxEnabled = enabled
        preferences.isSfxEnabled = enabled
    }

    fun toggleMusic(): Boolean {
        setMusicEnabled(!isMusicEnabled)
        return isMusicEnabled
    }

    fun toggleSfx(): Boolean {
        setSfxEnabled(!isSfxEnabled)
        return isSfxEnabled
    }

    /** Releases all audio resources so nothing can play after the session ends. */
    fun release() {
        if (isReleased) return
        isReleased = true
        shouldMusicBePlaying = false

        try {
            mediaPlayer?.stop()
        } catch (_: IllegalStateException) {
        }
        mediaPlayer?.release()
        mediaPlayer = null

        soundPool?.release()
        soundPool = null
    }
}
