package com.example.brickbreaker.levels

import com.example.brickbreaker.objects.Brick
import kotlin.math.abs
import kotlin.random.Random

enum class Difficulty(
    val label: String,
    val speedMultiplier: Float,
    val maxHealthCap: Int,
    val movingBrickChance: Float,
    val minFillProbability: Float,
    val maxFillProbability: Float,
    val columns: Int,
    val baseRows: Int,
    val maxRows: Int
) {
    EASY("Fácil", 0.85f, 2, 0.12f, 0.48f, 0.65f, columns = 7, baseRows = 3, maxRows = 5),
    NORMAL("Normal", 1.00f, 3, 0.24f, 0.60f, 0.78f, columns = 8, baseRows = 4, maxRows = 6),
    HARD("Difícil", 1.15f, 3, 0.36f, 0.72f, 0.90f, columns = 10, baseRows = 5, maxRows = 7)
}

class LevelManager(
    private val screenWidth: Float,
    private val screenHeight: Float
) {

    fun generateLevel(level: Int): MutableList<Brick> {
        val bricks = mutableListOf<Brick>()

        val columns = 8
        val rows = (4 + (level - 1) / 2).coerceAtMost(7)

        val margin = screenWidth * 0.04f
        val spacing = screenWidth * 0.008f
        val totalWidth = screenWidth - 2f * margin
        val brickWidth = (totalWidth - (columns - 1) * spacing) / columns
        val brickHeight = screenHeight * 0.045f
        val topOffset = screenHeight * 0.14f

        val colors = rowColors()
        val moveSpeed = screenWidth * (0.07f + (level - 1).coerceAtMost(6) * 0.01f)

        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val shouldCreate = when (level % 3) {
                    1 -> true
                    2 -> (row + column) % 2 == 0 || row == 0
                    else -> {
                        val distanceFromCenter = abs(column - 3.5f)
                        distanceFromCenter <= row + 1.5f
                    }
                }

                if (!shouldCreate) continue

                val left = margin + column * (brickWidth + spacing)
                val top = screenHeight - topOffset - row * (brickHeight + spacing)
                val bottom = top - brickHeight

                // Progresión balanceada: a partir del nivel 5 mezcla resistencias 1, 2 y 3
                val health = when {
                    level >= 5 -> when {
                        row <= 1 || (row + column) % 3 == 0 -> 3
                        (row + column) % 2 == 0 -> 2
                        else -> 1
                    }
                    level >= 3 && (row + column) % 3 == 0 -> 3
                    level >= 2 && (row + column) % 2 == 0 -> 2
                    else -> 1
                }

                val isMoving = level >= 2 && level % 3 != 1 && row == rows - 1 && column % 2 == 0
                val vx = if (isMoving) {
                    if (column < columns / 2) moveSpeed else -moveSpeed
                } else {
                    0f
                }

                bricks.add(
                    Brick(
                        left = left,
                        bottom = bottom,
                        right = left + brickWidth,
                        top = top,
                        color = colors[row % colors.size],
                        maxHealth = health,
                        velocityX = vx,
                        minX = margin,
                        maxX = screenWidth - margin
                    )
                )
            }
        }

        return bricks
    }

    /** Generates a randomized level parametrized by difficulty and level progression. */
    fun generateRandomLevel(
        level: Int,
        difficulty: Difficulty,
        random: Random = Random.Default
    ): MutableList<Brick> {
        val bricks = mutableListOf<Brick>()

        val columns = difficulty.columns
        val rows = (difficulty.baseRows + (level - 1) / 2).coerceAtMost(difficulty.maxRows)

        val margin = screenWidth * 0.04f
        val spacing = screenWidth * 0.008f
        val totalWidth = screenWidth - 2f * margin
        val brickWidth = (totalWidth - (columns - 1) * spacing) / columns
        val brickHeight = screenHeight * 0.045f
        val topOffset = screenHeight * 0.14f

        val colors = rowColors()
        val levelProgress = ((level - 1) / 6f).coerceIn(0f, 1f)
        val fillProb = difficulty.minFillProbability +
            (difficulty.maxFillProbability - difficulty.minFillProbability) * levelProgress
        val symmetric = random.nextBoolean()
        val moveSpeed = screenWidth * (0.07f + (level - 1).coerceAtMost(6) * 0.01f) * difficulty.speedMultiplier

        val grid = Array(rows) { BooleanArray(columns) }
        for (row in 0 until rows) {
            val colLimit = if (symmetric) columns / 2 else columns
            for (column in 0 until colLimit) {
                val active = random.nextFloat() < fillProb
                grid[row][column] = active
                if (symmetric) {
                    grid[row][columns - 1 - column] = active
                }
            }
        }

        // Garantizar al menos una fila mínima de ladrillos para que el nivel sea jugable
        if (grid.sumOf { row -> row.count { it } } < columns) {
            for (column in 0 until columns) {
                grid[0][column] = true
            }
        }

        for (row in 0 until rows) {
            for (column in 0 until columns) {
                if (!grid[row][column]) continue

                val left = margin + column * (brickWidth + spacing)
                val top = screenHeight - topOffset - row * (brickHeight + spacing)
                val bottom = top - brickHeight

                val roll = random.nextFloat()
                val rawHealth = when (difficulty) {
                    Difficulty.EASY -> if (roll < 0.25f + levelProgress * 0.20f) 2 else 1
                    Difficulty.NORMAL -> when {
                        roll < 0.18f + levelProgress * 0.22f -> 3
                        roll < 0.50f + levelProgress * 0.15f -> 2
                        else -> 1
                    }
                    Difficulty.HARD -> when {
                        roll < 0.35f + levelProgress * 0.30f -> 3
                        roll < 0.78f -> 2
                        else -> 1
                    }
                }
                val health = rawHealth.coerceIn(1, difficulty.maxHealthCap)

                // Solo hacer móviles ladrillos que tienen espacio libre adyacente
                val hasAdjacentGap =
                    (column > 0 && !grid[row][column - 1]) ||
                        (column < columns - 1 && !grid[row][column + 1])
                val isMoving = hasAdjacentGap && random.nextFloat() < difficulty.movingBrickChance
                val vx = if (isMoving) {
                    if (random.nextBoolean()) moveSpeed else -moveSpeed
                } else {
                    0f
                }

                bricks.add(
                    Brick(
                        left = left,
                        bottom = bottom,
                        right = left + brickWidth,
                        top = top,
                        color = colors[row % colors.size],
                        maxHealth = health,
                        velocityX = vx,
                        minX = margin,
                        maxX = screenWidth - margin
                    )
                )
            }
        }

        return bricks
    }

    private fun rowColors(): Array<FloatArray> = arrayOf(
        floatArrayOf(1f, 0.25f, 0.30f, 1f),
        floatArrayOf(1f, 0.60f, 0.20f, 1f),
        floatArrayOf(0.95f, 0.85f, 0.20f, 1f),
        floatArrayOf(0.20f, 0.75f, 0.95f, 1f),
        floatArrayOf(0.25f, 0.85f, 0.50f, 1f),
        floatArrayOf(0.65f, 0.40f, 0.95f, 1f),
        floatArrayOf(0.95f, 0.40f, 0.75f, 1f)
    )
}
