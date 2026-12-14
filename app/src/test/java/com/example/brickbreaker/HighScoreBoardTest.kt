package com.example.brickbreaker

import com.example.brickbreaker.utils.HighScoreBoard
import com.example.brickbreaker.utils.ScoreRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HighScoreBoardTest {

    @Test
    fun insertRecordSortsDescendingAndCapsAtTenEntries() {
        var records = emptyList<ScoreRecord>()
        val rawScores = listOf(100, 450, 300, 90, 800, 250, 600, 1200, 50, 720, 950, 410)
        rawScores.forEachIndexed { index, score ->
            records = HighScoreBoard.insertRecord(
                existing = records,
                newScore = score,
                timestampMillis = 1000L + index,
                maxEntries = 10
            )
        }

        assertEquals(10, records.size)
        assertEquals(
            listOf(1200, 950, 800, 720, 600, 450, 410, 300, 250, 100),
            records.map { it.score }
        )
    }

    @Test
    fun zeroOrNegativeScoresAreIgnored() {
        val initial = listOf(ScoreRecord(300, 1000L), ScoreRecord(150, 900L))
        assertEquals(initial, HighScoreBoard.insertRecord(initial, 0, 2000L))
        assertEquals(initial, HighScoreBoard.insertRecord(initial, -50, 2000L))
    }

    @Test
    fun serializeAndDeserializePreservesScoresAndDates() {
        val original = listOf(
            ScoreRecord(950, 1700000000000L),
            ScoreRecord(420, 1700000100000L),
            ScoreRecord(180, 1700000200000L)
        )
        val raw = HighScoreBoard.serialize(original)
        val parsed = HighScoreBoard.deserialize(raw)

        assertEquals(original, parsed)
        assertTrue(HighScoreBoard.deserialize(null).isEmpty())
        assertTrue(HighScoreBoard.deserialize("").isEmpty())
    }
}
