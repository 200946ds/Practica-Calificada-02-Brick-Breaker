
package com.example.brickbreaker.game

data class GameStatus(
    val score: Int,
    val lives: Int,
    val level: Int,
    val state: GameState
)
