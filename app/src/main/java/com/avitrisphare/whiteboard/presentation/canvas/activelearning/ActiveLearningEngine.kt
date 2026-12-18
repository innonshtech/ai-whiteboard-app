package com.avitrisphare.whiteboard.presentation.canvas.activelearning

import kotlin.math.max
import kotlin.random.Random

data class FlashCard(
    val id: String,
    val question: String,
    val answer: String,
)

data class FlashCardDeck(
    val id: String,
    val title: String,
    val cards: List<FlashCard>,
)

data class WordEntry(
    val term: String,
    val clue: String = "",
)

data class WordPlacement(
    val word: String,
    val clue: String,
    val startRow: Int,
    val startCol: Int,
    val dRow: Int,
    val dCol: Int,
    val number: Int = 0,
)

data class WordSearchPuzzle(
    val size: Int,
    val grid: List<List<Char>>,
    val placements: List<WordPlacement>,
)

data class CrosswordPuzzle(
    val rows: Int,
    val cols: Int,
    val grid: List<List<Char?>>,
    val placements: List<WordPlacement>,
)

enum class GameBadge(val label: String) {
    STREAK_5("5 Streak"),
    FULL_MARKS("Full Marks"),
}

data class QuizPlayerScore(
    val name: String,
    val points: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val badges: Set<GameBadge> = emptySet(),
)

data class QuickQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
)

object ActiveLearningEngine {

    /**
     * Maps a final wheel rotation angle (in degrees, clockwise) to the winning slice index.
     */
    fun pickSliceForAngle(sliceCount: Int, totalRotationDeg: Float): Int {
        if (sliceCount <= 0) return -1
        val normalized = ((totalRotationDeg % 360f) + 360f) % 360f
        val sliceAngle = 360f / sliceCount
        // Pointer is at the top (270 deg in Canvas coordinates, or 0 offset from top).
        val pointerAngle = (360f - normalized) % 360f
        return ((pointerAngle / sliceAngle).toInt()) % sliceCount
    }

    /**
     * Generates a Word Search grid from a list of teacher-provided terms.
     */
    fun generateWordSearch(
        rawTerms: List<String>,
        minSize: Int = 10,
        random: Random = Random.Default,
    ): WordSearchPuzzle {
        val cleanTerms = rawTerms
            .map { it.trim().uppercase().filter { ch -> ch in 'A'..'Z' } }
            .filter { it.length >= 2 }
            .distinct()

        val maxLen = cleanTerms.maxOfOrNull { it.length } ?: 0
        val size = max(minSize, maxLen + 2)
        val board = Array(size) { Array<Char?>(size) { null } }
        val directions = listOf(
            0 to 1,   // right
            1 to 0,   // down
            1 to 1,   // diagonal down-right
            -1 to 1,  // diagonal up-right
        )
        val placements = mutableListOf<WordPlacement>()

        for (word in cleanTerms.sortedByDescending { it.length }) {
            var placed = false
            for (attempt in 0 until 80) {
                val (dr, dc) = directions[random.nextInt(directions.size)]
                val r = random.nextInt(size)
                val c = random.nextInt(size)
                if (canPlaceWordSearch(board, size, word, r, c, dr, dc)) {
                    for (i in word.indices) {
                        board[r + i * dr][c + i * dc] = word[i]
                    }
                    placements.add(WordPlacement(word, "", r, c, dr, dc))
                    placed = true
                    break
                }
            }
            if (!placed) {
                // Deterministic scan fallback (horizontal)
                outer@ for (r in 0 until size) {
                    for (c in 0..(size - word.length)) {
                        if (canPlaceWordSearch(board, size, word, r, c, 0, 1)) {
                            for (i in word.indices) board[r][c + i] = word[i]
                            placements.add(WordPlacement(word, "", r, c, 0, 1))
                            break@outer
                        }
                    }
                }
            }
        }

        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val finalGrid = List(size) { r ->
            List(size) { c ->
                board[r][c] ?: alphabet[random.nextInt(alphabet.length)]
            }
        }
        return WordSearchPuzzle(size = size, grid = finalGrid, placements = placements)
    }

    private fun canPlaceWordSearch(
        board: Array<Array<Char?>>,
        size: Int,
        word: String,
        r: Int,
        c: Int,
        dr: Int,
        dc: Int,
    ): Boolean {
        for (i in word.indices) {
            val nr = r + i * dr
            val nc = c + i * dc
            if (nr !in 0 until size || nc !in 0 until size) return false
            val existing = board[nr][nc]
            if (existing != null && existing != word[i]) return false
        }
        return true
    }

    /**
     * Generates a Crossword grid from teacher-provided terms & clues.
     * Uses letter intersections where possible and falls back to open rows so all terms fit.
     */
    fun generateCrossword(rawEntries: List<WordEntry>): CrosswordPuzzle {
        val entries = rawEntries
            .map {
                WordEntry(
                    term = it.term.trim().uppercase().filter { ch -> ch in 'A'..'Z' },
                    clue = it.clue.trim(),
                )
            }
            .filter { it.term.length >= 2 }
            .distinctBy { it.term }
            .sortedByDescending { it.term.length }

        if (entries.isEmpty()) {
            return CrosswordPuzzle(0, 0, emptyList(), emptyList())
        }

        val gridSize = max(16, entries.maxOf { it.term.length } * 2 + 4)
        val board = Array(gridSize) { Array<Char?>(gridSize) { null } }
        val placed = mutableListOf<WordPlacement>()

        // Place first (longest) word horizontally near center
        val first = entries.first()
        val startR = gridSize / 2
        val startC = (gridSize - first.term.length) / 2
        for (i in first.term.indices) {
            board[startR][startC + i] = first.term[i]
        }
        placed.add(WordPlacement(first.term, first.clue, startR, startC, 0, 1, number = 1))

        var nextNum = 2
        for (entry in entries.drop(1)) {
            val word = entry.term
            var foundSpot: WordPlacement? = null

            // Try intersecting with already placed characters
            search@ for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    val ch = board[r][c] ?: continue
                    for (idx in word.indices) {
                        if (word[idx] != ch) continue
                        // Try vertical
                        val vr = r - idx
                        if (canPlaceCrossword(board, gridSize, word, vr, c, 1, 0)) {
                            foundSpot = WordPlacement(word, entry.clue, vr, c, 1, 0, number = nextNum)
                            break@search
                        }
                        // Try horizontal
                        val hc = c - idx
                        if (canPlaceCrossword(board, gridSize, word, r, hc, 0, 1)) {
                            foundSpot = WordPlacement(word, entry.clue, r, hc, 0, 1, number = nextNum)
                            break@search
                        }
                    }
                }
            }

            // Fallback: place in an open horizontal row if no intersection worked
            if (foundSpot == null) {
                fallback@ for (r in 0 until gridSize step 2) {
                    for (c in 0..(gridSize - word.length)) {
                        if (canPlaceCrossword(board, gridSize, word, r, c, 0, 1, requireEmptyAll = true)) {
                            foundSpot = WordPlacement(word, entry.clue, r, c, 0, 1, number = nextNum)
                            break@fallback
                        }
                    }
                }
            }

            if (foundSpot != null) {
                for (i in word.indices) {
                    board[foundSpot.startRow + i * foundSpot.dRow][foundSpot.startCol + i * foundSpot.dCol] = word[i]
                }
                placed.add(foundSpot)
                nextNum++
            }
        }

        // Trim empty outer rows/cols
        var minR = gridSize
        var maxR = -1
        var minC = gridSize
        var maxC = -1
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (board[r][c] != null) {
                    minR = minOf(minR, r)
                    maxR = maxOf(maxR, r)
                    minC = minOf(minC, c)
                    maxC = maxOf(maxC, c)
                }
            }
        }
        val rows = maxR - minR + 1
        val cols = maxC - minC + 1
        val trimmed = List(rows) { r -> List(cols) { c -> board[minR + r][minC + c] } }
        val adjustedPlacements = placed.map {
            it.copy(startRow = it.startRow - minR, startCol = it.startCol - minC)
        }
        return CrosswordPuzzle(rows = rows, cols = cols, grid = trimmed, placements = adjustedPlacements)
    }

    private fun canPlaceCrossword(
        board: Array<Array<Char?>>,
        size: Int,
        word: String,
        r: Int,
        c: Int,
        dr: Int,
        dc: Int,
        requireEmptyAll: Boolean = false,
    ): Boolean {
        if (r < 0 || c < 0) return false
        val endR = r + (word.length - 1) * dr
        val endC = c + (word.length - 1) * dc
        if (endR >= size || endC >= size) return false

        // Cell before start and after end must be empty
        val prevR = r - dr
        val prevC = c - dc
        if (prevR in 0 until size && prevC in 0 until size && board[prevR][prevC] != null) return false
        val nextR = endR + dr
        val nextC = endC + dc
        if (nextR in 0 until size && nextC in 0 until size && board[nextR][nextC] != null) return false

        var intersections = 0
        for (i in word.indices) {
            val nr = r + i * dr
            val nc = c + i * dc
            val existing = board[nr][nc]
            if (existing != null) {
                if (requireEmptyAll || existing != word[i]) return false
                intersections++
            } else {
                // Perpendicular neighbors must be empty unless intersecting
                val p1r = nr + dc
                val p1c = nc + dr
                val p2r = nr - dc
                val p2c = nc - dr
                if (p1r in 0 until size && p1c in 0 until size && board[p1r][p1c] != null) return false
                if (p2r in 0 until size && p2c in 0 until size && board[p2r][p2c] != null) return false
            }
        }
        return requireEmptyAll || intersections > 0
    }

    /**
     * Records a quiz answer for a player.
     * Correct = +pointsPerCorrect (no negative marking on wrong answers).
     */
    fun recordQuizAnswer(
        player: QuizPlayerScore,
        isCorrect: Boolean,
        pointsPerCorrect: Int = 10,
        totalQuestionsInRound: Int = 0,
        maxPointsCap: Int = Int.MAX_VALUE,
    ): QuizPlayerScore {
        val newCorrect = if (isCorrect) player.correctCount + 1 else player.correctCount
        val newWrong = if (isCorrect) player.wrongCount else player.wrongCount + 1
        val rawPoints = if (isCorrect) player.points + max(0, pointsPerCorrect) else player.points
        val newPoints = minOf(maxPointsCap, rawPoints)
        val newStreak = if (isCorrect) player.currentStreak + 1 else 0
        val newMaxStreak = max(player.maxStreak, newStreak)

        val badges = player.badges.toMutableSet()
        if (newStreak >= 5) badges.add(GameBadge.STREAK_5)
        if (totalQuestionsInRound > 0 && newCorrect >= totalQuestionsInRound && newWrong == 0) {
            badges.add(GameBadge.FULL_MARKS)
        }

        return player.copy(
            points = newPoints,
            correctCount = newCorrect,
            wrongCount = newWrong,
            currentStreak = newStreak,
            maxStreak = newMaxStreak,
            badges = badges,
        )
    }

    fun sortedLeaderboard(players: List<QuizPlayerScore>): List<QuizPlayerScore> {
        return players.sortedWith(
            compareByDescending<QuizPlayerScore> { it.points }
                .thenByDescending { it.correctCount }
                .thenBy { it.name.lowercase() }
        )
    }
}
