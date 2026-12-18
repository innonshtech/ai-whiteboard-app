package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ActiveLearningEngineTest {

    @Test
    fun `pickSliceForAngle maps rotation to valid slice index`() {
        val idx0 = ActiveLearningEngine.pickSliceForAngle(4, 0f)
        val idx1 = ActiveLearningEngine.pickSliceForAngle(4, 270f)
        assertTrue(idx0 in 0..3)
        assertTrue(idx1 in 0..3)
        assertEquals(-1, ActiveLearningEngine.pickSliceForAngle(0, 45f))
    }

    @Test
    fun `generateWordSearch places all valid terms`() {
        val puzzle = ActiveLearningEngine.generateWordSearch(
            rawTerms = listOf("atom", "cell", "gravity", "energy"),
            minSize = 10,
            random = Random(42),
        )
        assertTrue(puzzle.size >= 10)
        assertEquals(4, puzzle.placements.size)
        puzzle.placements.forEach { p ->
            val extracted = (p.word.indices).map { i ->
                puzzle.grid[p.startRow + i * p.dRow][p.startCol + i * p.dCol]
            }.joinToString("")
            assertEquals(p.word, extracted)
        }
    }

    @Test
    fun `generateCrossword places all terms with clues`() {
        val puzzle = ActiveLearningEngine.generateCrossword(
            listOf(
                WordEntry("ATOM", "Smallest unit"),
                WordEntry("MATTER", "Has mass"),
                WordEntry("ENERGY", "Work capacity"),
            )
        )
        assertTrue(puzzle.rows > 0 && puzzle.cols > 0)
        assertEquals(3, puzzle.placements.size)
    }

    @Test
    fun `recordQuizAnswer awards points with no negative marking and unlocks badges`() {
        var player = QuizPlayerScore("Aarav")
        // Wrong answer should not deduct points
        player = ActiveLearningEngine.recordQuizAnswer(player, isCorrect = false, pointsPerCorrect = 10)
        assertEquals(0, player.points)
        assertEquals(0, player.currentStreak)

        // 5 consecutive correct answers unlock STREAK_5; cap at 50 points
        repeat(6) {
            player = ActiveLearningEngine.recordQuizAnswer(
                player,
                isCorrect = true,
                pointsPerCorrect = 10,
                maxPointsCap = 50,
            )
        }
        assertEquals(50, player.points)
        assertTrue(GameBadge.STREAK_5 in player.badges)

        // Full marks check on clean round
        var perfectPlayer = QuizPlayerScore("Priya")
        repeat(3) {
            perfectPlayer = ActiveLearningEngine.recordQuizAnswer(
                perfectPlayer,
                isCorrect = true,
                pointsPerCorrect = 10,
                totalQuestionsInRound = 3,
            )
        }
        assertTrue(GameBadge.FULL_MARKS in perfectPlayer.badges)

        val board = ActiveLearningEngine.sortedLeaderboard(listOf(perfectPlayer, player))
        assertEquals("Aarav", board.first().name)
    }
}
