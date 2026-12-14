# Brick Breaker — Android (Kotlin + OpenGL ES 2.0)

Videojuego **Brick Breaker (rompe ladrillos)** desarrollado para Android en **Kotlin**, utilizando **OpenGL ES 2.0** (`GLSurfaceView`) para el renderizado en tiempo real y **Android Canvas** para la interfaz HUD superpuesta, en orientación horizontal y modo inmersivo de pantalla completa.

> Para consultar la arquitectura completa, decisiones de diseño, balance de dificultad y detalle técnico por módulo, revisa [INFORME.md](INFORME.md).

---

## Características principales

- **Motor gráfico OpenGL ES 2.0:** Renderizado fluido con proyección ortográfica 2D, formas geométricas e íconos personalizados en `ShapeRenderer` y `GameRenderer`.
- **HUD e interfaz superpuesta:** Puntuación, nivel actual, vidas y pantallas de estado (`READY`, `PAUSED`, `LEVEL_COMPLETE`, `GAME_OVER`, `WON`) dibujadas con Android Canvas.
- **Ladrillos con resistencia y bloques móviles:**
  - Colores fijos por resistencia restante: **Verde** (1 golpe), **Naranja** (2 golpes), **Morado** (3+ golpes).
  - **Bloques móviles** que oscilan horizontalmente sin superponerse con ladrillos vecinos.
- **Sistema de Power-ups circulares:** Aparición aleatoria (25 %) al destruir ladrillos, con temporizadores independientes basados en `deltaTime`:
  - **Multiball** *(Amarillo — 3 puntos)*: Divide la pelota activa en tres pelotas independientes.
  - **Paddle Extend** *(Verde — barra horizontal)*: Amplía temporalmente la paleta respetando los límites de pantalla.
  - **Slow Ball** *(Azul claro — barras verticales)*: Reduce temporalmente la velocidad de todas las pelotas sin acumular reducciones.
  - **Fireball** *(Rojo/Naranja — núcleo brillante)*: Destruye ladrillos en un impacto sin rebotar ni perder velocidad contra ellos.
- **Dos modos de juego y niveles aleatorios:**
  - **Modo clásico progresivo:** Patrones rectangular, alternado y piramidal con incremento de velocidad balanceado (tope de 190 %).
  - **Modo aleatorio por dificultad:** Generación procedural parametrizada en **Fácil** (7 cols, 3–5 filas), **Normal** (8 cols, 4–6 filas) y **Difícil** (10 cols, 5–7 filas).
- **Sistema de audio:** Música de fondo en bucle (`MediaPlayer`) y efectos de sonido precargados (`SoundPool`), con controles independientes y persistentes.
- **Menú principal, pausa y récords:**
  - Acceso a **Jugar**, **Modo Aleatorio**, **Cómo Jugar (Tutorial)**, **Configuración**, **Récords** y **Salir**.
  - Ícono discreto en la barra HUD para pausar/reanudar y ajustar música o efectos en plena partida, además de pausa automática al minimizar la app.
  - Top **10 mejores puntuaciones** con fecha y hora persistidas en `SharedPreferences`.

---

## Estructura del proyecto

```text
app/src/main/
├── res/raw/
│   ├── background.mp3
│   ├── brick.mp3
│   └── powerup.mp3
└── java/com/example/brickbreaker/
    ├── MainActivity.kt              # Navegación, menús, tutorial, configuración y ciclo de vida
    ├── audio/
    │   ├── GameAudioListener.kt     # Contrato de eventos de audio
    │   └── AudioManager.kt          # SoundPool + MediaPlayer con toggles persistentes
    ├── game/
    │   ├── GameLoop.kt              # Estados, puntuación, vidas, niveles y coordinación
    │   ├── GameRenderer.kt          # Renderizado OpenGL ES 2.0 (ladrillos, paleta, pelotas, power-ups)
    │   ├── GameStatus.kt            # Snapshot de estado para el HUD
    │   ├── GameView.kt              # GLSurfaceView y entrada táctil
    │   └── ShapeRenderer.kt         # Shaders y dibujo de rectángulos y círculos
    ├── levels/
    │   └── LevelManager.kt          # Patrones progresivos y generador aleatorio por dificultad
    ├── objects/
    │   ├── Ball.kt                  # Pelota y estado Fireball
    │   ├── Brick.kt                 # Ladrillos con resistencia y desplazamiento horizontal
    │   ├── Paddle.kt                # Paleta con ancho dinámico acotado a pantalla
    │   └── PowerUp.kt               # Potenciador en caída
    ├── physics/
    │   ├── CollisionDetector.kt     # Colisiones círculo-rectángulo y AABB
    │   └── PhysicsEngine.kt         # Múltiples pelotas, bloques móviles y eventos de impacto
    ├── powerups/
    │   ├── ActivePowerUp.kt         # Temporizador de efectos activos
    │   ├── PowerUpManager.kt        # Aparición, recolección, activación y expiración
    │   └── PowerUpType.kt           # Tipos, duraciones y colores
    ├── ui/
    │   └── GameOverlayView.kt       # HUD y mensajes de estado en Android Canvas
    └── utils/
        └── GamePreferences.kt       # Persistencia de audio y Top 10 de récords con fecha
```

---

## Requisitos y compilación

- **Android Studio** (o Gradle JDK 11+)
- **minSdk:** 23 | **compileSdk / targetSdk:** 37 | **Orientación:** Landscape

### Ejecutar pruebas unitarias y compilar APK Debug

En Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

El APK generado se ubicará en `app/build/outputs/apk/debug/app-debug.apk`.
