package com.example.brickbreaker

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.brickbreaker.audio.AudioManager
import com.example.brickbreaker.game.GameState
import com.example.brickbreaker.game.GameView
import com.example.brickbreaker.levels.Difficulty
import com.example.brickbreaker.ui.GameOverlayView
import com.example.brickbreaker.utils.GamePreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private enum class Screen {
        MAIN_MENU,
        RANDOM_DIFFICULTY,
        TUTORIAL,
        GAME,
        SETTINGS_FROM_MENU,
        SETTINGS_IN_GAME,
        RECORDS
    }

    private lateinit var preferences: GamePreferences
    private lateinit var audioManager: AudioManager

    private lateinit var gameView: GameView
    private lateinit var overlayView: GameOverlayView
    private lateinit var hudSettingsButton: ImageButton

    private lateinit var mainMenuView: LinearLayout
    private lateinit var randomDifficultyView: LinearLayout
    private lateinit var tutorialView: LinearLayout
    private lateinit var settingsView: LinearLayout
    private lateinit var recordsView: LinearLayout

    private lateinit var settingsTitleView: TextView
    private lateinit var musicToggleButton: Button
    private lateinit var sfxToggleButton: Button
    private lateinit var settingsResumeButton: Button
    private lateinit var settingsMainMenuButton: Button
    private lateinit var settingsBackButton: Button
    private lateinit var recordsListTextView: TextView

    private var currentScreen = Screen.MAIN_MENU
    private var currentGameState = GameState.READY

    private val recordDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    private fun enableImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()

        preferences = GamePreferences(this)
        audioManager = AudioManager(this, preferences)

        val root = FrameLayout(this)

        gameView = GameView(
            context = this,
            audioListener = audioManager,
            onGameFinished = { finalScore ->
                preferences.saveScore(finalScore)
            }
        )
        overlayView = GameOverlayView(this)

        root.addView(
            gameView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(
            overlayView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        hudSettingsButton = createHudSettingsButton()
        val displayMetrics = resources.displayMetrics
        val hudHeight = (displayMetrics.heightPixels * 0.105f).toInt()
        val iconSize = (hudHeight * 0.76f).toInt().coerceAtLeast(48)
        val hudButtonParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.TOP or Gravity.START).apply {
            leftMargin = (displayMetrics.widthPixels * 0.70f).toInt()
            topMargin = ((hudHeight - iconSize) / 2f).toInt()
        }
        root.addView(hudSettingsButton, hudButtonParams)

        mainMenuView = buildMainMenuView()
        randomDifficultyView = buildRandomDifficultyView()
        tutorialView = buildTutorialView()
        settingsView = buildSettingsView()
        recordsView = buildRecordsView()

        val fullParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        root.addView(mainMenuView, fullParams)
        root.addView(randomDifficultyView, fullParams)
        root.addView(tutorialView, fullParams)
        root.addView(settingsView, fullParams)
        root.addView(recordsView, fullParams)

        gameView.setStatusListener { status ->
            overlayView.updateStatus(status)
            runOnUiThread {
                currentGameState = status.state
                updateHudButtonVisibility()
            }
        }

        setContentView(root)
        navigateTo(Screen.MAIN_MENU)
    }

    private fun createHudSettingsButton(): ImageButton {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(140, 28, 48, 82))
            setStroke(2, Color.argb(180, 90, 175, 230))
        }
        return ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_preferences)
            setColorFilter(Color.WHITE)
            background = bg
            contentDescription = "Pausa y configuración"
            setPadding(10, 10, 10, 10)
            setOnClickListener {
                openInGameSettings()
            }
        }
    }

    private fun buildMainMenuView(): LinearLayout {
        val container = createMenuOverlayContainer()
        val card = createCardContainer()
        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "BRICK BREAKER"
            textSize = 28f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(100, 215, 255))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "OpenGL ES 2.0"
            textSize = 12f
            setTextColor(Color.rgb(165, 185, 215))
            gravity = Gravity.CENTER
            setPadding(0, 2, 0, 16)
        }

        scrollContent.addView(title)
        scrollContent.addView(subtitle)
        scrollContent.addView(
            createStyledButton("JUGAR", Color.rgb(30, 165, 110)) {
                startGameMode(randomLevels = false, difficulty = Difficulty.NORMAL)
            }
        )
        scrollContent.addView(
            createStyledButton("MODO ALEATORIO", Color.rgb(42, 120, 185)) {
                navigateTo(Screen.RANDOM_DIFFICULTY)
            }
        )
        scrollContent.addView(
            createStyledButton("CÓMO JUGAR", Color.rgb(38, 72, 120)) {
                navigateTo(Screen.TUTORIAL)
            }
        )
        scrollContent.addView(
            createStyledButton("CONFIGURACIÓN", Color.rgb(38, 72, 120)) {
                navigateTo(Screen.SETTINGS_FROM_MENU)
            }
        )
        scrollContent.addView(
            createStyledButton("RÉCORDS", Color.rgb(38, 72, 120)) {
                refreshRecordsText()
                navigateTo(Screen.RECORDS)
            }
        )
        scrollContent.addView(
            createStyledButton("SALIR", Color.rgb(145, 50, 62)) {
                finish()
            }
        )

        val scrollView = ScrollView(this).apply {
            addView(scrollContent)
        }
        card.addView(scrollView)
        container.addView(card)
        return container
    }

    private fun buildRandomDifficultyView(): LinearLayout {
        val container = createMenuOverlayContainer()
        val card = createCardContainer()

        val title = TextView(this).apply {
            text = "NIVELES ALEATORIOS"
            textSize = 22f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(100, 215, 255))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 8)
        }

        val desc = TextView(this).apply {
            text = "Elige la dificultad de generación"
            textSize = 13f
            setTextColor(Color.rgb(175, 195, 225))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        }

        card.addView(title)
        card.addView(desc)
        card.addView(
            createStyledButton("FÁCIL", Color.rgb(30, 165, 110)) {
                startGameMode(randomLevels = true, difficulty = Difficulty.EASY)
            }
        )
        card.addView(
            createStyledButton("NORMAL", Color.rgb(42, 120, 185)) {
                startGameMode(randomLevels = true, difficulty = Difficulty.NORMAL)
            }
        )
        card.addView(
            createStyledButton("DIFÍCIL", Color.rgb(190, 95, 45)) {
                startGameMode(randomLevels = true, difficulty = Difficulty.HARD)
            }
        )
        card.addView(
            createStyledButton("VOLVER", Color.rgb(65, 85, 115)) {
                navigateTo(Screen.MAIN_MENU)
            }
        )

        container.addView(card)
        return container
    }

    private fun buildTutorialView(): LinearLayout {
        val container = createMenuOverlayContainer()
        val card = createCardContainer(widthFactor = 0.62f)
        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "CÓMO JUGAR"
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(100, 215, 255))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }

        val body = TextView(this).apply {
            text = """
                • CONTROL DE PALETA: Desliza el dedo horizontalmente sobre la pantalla para mover la paleta. Toca para lanzar la pelota.
                
                • LADRILLOS:
                  - Verde: 1 golpe | Naranja: 2 golpes | Morado: 3+ golpes.
                  - Algunos ladrillos se desplazan lateralmente en niveles avanzados.
                
                • POWER-UPS (al destruir ladrillos):
                  - Amarillo: Multiball (3 pelotas simultáneas).
                  - Verde: Paleta extendida temporalmente.
                  - Azul claro: Cámara lenta en las pelotas.
                  - Rojo/Naranja: Bola de fuego (destruye ladrillos sin rebotar).
                
                • PAUSA Y AUDIO: Usa el ícono de engranaje en la barra superior para pausar o ajustar música y efectos.
            """.trimIndent()
            textSize = 14f
            setTextColor(Color.WHITE)
            setLineSpacing(6f, 1.1f)
            setPadding(0, 0, 0, 18)
        }

        val backButton = createStyledButton("ENTENDIDO", Color.rgb(30, 165, 110)) {
            navigateTo(Screen.MAIN_MENU)
        }

        scrollContent.addView(title)
        scrollContent.addView(body)
        scrollContent.addView(backButton)

        val scrollView = ScrollView(this).apply {
            addView(scrollContent)
        }
        card.addView(scrollView)
        container.addView(card)
        return container
    }

    private fun buildSettingsView(): LinearLayout {
        val container = createMenuOverlayContainer(semiTransparent = true)
        val card = createCardContainer()

        settingsTitleView = TextView(this).apply {
            text = "CONFIGURACIÓN"
            textSize = 22f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }

        musicToggleButton = createStyledButton("", Color.rgb(38, 72, 120)) {
            audioManager.toggleMusic()
            syncAudioButtonsText()
        }

        sfxToggleButton = createStyledButton("", Color.rgb(38, 72, 120)) {
            audioManager.toggleSfx()
            syncAudioButtonsText()
        }

        settingsResumeButton = createStyledButton("REANUDAR", Color.rgb(30, 165, 110)) {
            resumeFromInGameSettings()
        }

        settingsMainMenuButton = createStyledButton("MENÚ PRINCIPAL", Color.rgb(145, 50, 62)) {
            returnToMainMenuFromGame()
        }

        settingsBackButton = createStyledButton("VOLVER", Color.rgb(65, 85, 115)) {
            navigateTo(Screen.MAIN_MENU)
        }

        card.addView(settingsTitleView)
        card.addView(musicToggleButton)
        card.addView(sfxToggleButton)
        card.addView(settingsResumeButton)
        card.addView(settingsMainMenuButton)
        card.addView(settingsBackButton)

        container.addView(card)
        syncAudioButtonsText()
        return container
    }

    private fun buildRecordsView(): LinearLayout {
        val container = createMenuOverlayContainer()
        val card = createCardContainer(widthFactor = 0.54f)
        val scrollContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "MEJORES RÉCORDS"
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(255, 205, 85))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 14)
        }

        recordsListTextView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(6f, 1.15f)
            setPadding(0, 4, 0, 18)
        }

        val backButton = createStyledButton("VOLVER", Color.rgb(65, 85, 115)) {
            navigateTo(Screen.MAIN_MENU)
        }

        scrollContent.addView(title)
        scrollContent.addView(recordsListTextView)
        scrollContent.addView(backButton)

        val scrollView = ScrollView(this).apply {
            addView(scrollContent)
        }
        card.addView(scrollView)
        container.addView(card)
        refreshRecordsText()
        return container
    }

    private fun createMenuOverlayContainer(semiTransparent: Boolean = false): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setBackgroundColor(
                if (semiTransparent) Color.argb(200, 6, 12, 26)
                else Color.rgb(10, 16, 32)
            )
        }
    }

    private fun createCardContainer(widthFactor: Float = 0.44f): LinearLayout {
        val bg = GradientDrawable().apply {
            cornerRadius = 28f
            setColor(Color.rgb(20, 34, 58))
            setStroke(2, Color.rgb(55, 95, 145))
        }
        val widthPx = (resources.displayMetrics.widthPixels * widthFactor).toInt().coerceAtLeast(360)
        val maxHeightPx = (resources.displayMetrics.heightPixels * 0.90f).toInt()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = bg
            setPadding(32, 24, 32, 24)
            layoutParams = LinearLayout.LayoutParams(
                widthPx,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (maxHeightPx > 0) {
                    // ScrollView interno evita desbordes en pantallas horizontales pequeñas
                }
            }
        }
    }

    private fun createStyledButton(
        label: String,
        bgColor: Int,
        onClick: () -> Unit
    ): Button {
        val bg = GradientDrawable().apply {
            cornerRadius = 16f
            setColor(bgColor)
        }
        return Button(this).apply {
            text = label
            textSize = 14f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.WHITE)
            background = bg
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 10
            }
            setPadding(20, 12, 20, 12)
            setOnClickListener { onClick() }
        }
    }

    private fun syncAudioButtonsText() {
        musicToggleButton.text = if (audioManager.isMusicEnabled) {
            "MÚSICA: ACTIVADA"
        } else {
            "MÚSICA: DESACTIVADA"
        }
        sfxToggleButton.text = if (audioManager.isSfxEnabled) {
            "EFECTOS DE SONIDO: ACTIVADOS"
        } else {
            "EFECTOS DE SONIDO: DESACTIVADOS"
        }
    }

    private fun refreshRecordsText() {
        val records = preferences.getHighScoreRecords()
        recordsListTextView.text = if (records.isEmpty()) {
            "Aún no hay récords registrados"
        } else {
            records.mapIndexed { index, record ->
                val dateStr = if (record.timestampMillis > 0L) {
                    recordDateFormat.format(Date(record.timestampMillis))
                } else {
                    "—"
                }
                "${index + 1}.  ${record.score} pts   •   $dateStr"
            }.joinToString("\n")
        }
    }

    private fun startGameMode(randomLevels: Boolean, difficulty: Difficulty) {
        currentGameState = GameState.READY
        gameView.startMode(randomLevels, difficulty)
        navigateTo(Screen.GAME)
    }

    private fun openInGameSettings() {
        if (currentGameState == GameState.PLAYING) {
            gameView.pauseGame()
        }
        syncAudioButtonsText()
        navigateTo(Screen.SETTINGS_IN_GAME)
    }

    private fun resumeFromInGameSettings() {
        if (currentGameState == GameState.PAUSED) {
            gameView.resumeGame()
        }
        navigateTo(Screen.GAME)
    }

    private fun returnToMainMenuFromGame() {
        audioManager.stopMusic()
        gameView.restartGame()
        navigateTo(Screen.MAIN_MENU)
    }

    private fun navigateTo(screen: Screen) {
        currentScreen = screen

        mainMenuView.visibility = if (screen == Screen.MAIN_MENU) View.VISIBLE else View.GONE
        randomDifficultyView.visibility = if (screen == Screen.RANDOM_DIFFICULTY) View.VISIBLE else View.GONE
        tutorialView.visibility = if (screen == Screen.TUTORIAL) View.VISIBLE else View.GONE
        recordsView.visibility = if (screen == Screen.RECORDS) View.VISIBLE else View.GONE

        val showSettings = screen == Screen.SETTINGS_FROM_MENU || screen == Screen.SETTINGS_IN_GAME
        settingsView.visibility = if (showSettings) View.VISIBLE else View.GONE

        if (showSettings) {
            syncAudioButtonsText()
            val inGame = screen == Screen.SETTINGS_IN_GAME
            settingsTitleView.text = if (inGame) "PAUSA Y CONFIGURACIÓN" else "CONFIGURACIÓN"
            settingsResumeButton.visibility = if (inGame) View.VISIBLE else View.GONE
            settingsMainMenuButton.visibility = if (inGame) View.VISIBLE else View.GONE
            settingsBackButton.visibility = if (inGame) View.GONE else View.VISIBLE
        }

        updateHudButtonVisibility()
    }

    private fun updateHudButtonVisibility() {
        val showHudIcon = currentScreen == Screen.GAME &&
            (currentGameState == GameState.READY ||
                currentGameState == GameState.PLAYING ||
                currentGameState == GameState.PAUSED)
        hudSettingsButton.visibility = if (showHudIcon) View.VISIBLE else View.GONE
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when (currentScreen) {
            Screen.MAIN_MENU -> finish()
            Screen.RANDOM_DIFFICULTY,
            Screen.TUTORIAL,
            Screen.SETTINGS_FROM_MENU,
            Screen.RECORDS -> navigateTo(Screen.MAIN_MENU)
            Screen.GAME -> openInGameSettings()
            Screen.SETTINGS_IN_GAME -> resumeFromInGameSettings()
        }
    }

    override fun onPause() {
        if (currentScreen == Screen.GAME && currentGameState == GameState.PLAYING) {
            gameView.pauseGame()
        }
        audioManager.pauseMusic()
        super.onPause()
        gameView.onPause()
    }

    override fun onResume() {
        super.onResume()
        gameView.onResume()
        if (currentScreen == Screen.GAME && currentGameState == GameState.PAUSED) {
            navigateTo(Screen.SETTINGS_IN_GAME)
        }
    }

    override fun onDestroy() {
        audioManager.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveMode()
        }
    }
}
