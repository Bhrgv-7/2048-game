// Game logic for 4x4 2048
package com.bhrgv.game2048

import kotlin.random.Random

class GameLogic {
    data class TileMovement(val fromRow: Int, val fromCol: Int, val toRow: Int, val toCol: Int, val value: Int, val merged: Boolean, val spawned: Boolean)
    var lastMovements: List<TileMovement> = emptyList()

    var board = Array(4) { IntArray(4) }
    var score = 0
    private val random = Random.Default
    private var undoBoard: Array<IntArray>? = null
    private var undoScore: Int = 0
    private var undoHasWon = false
    private var undoWin = false
    private var undoGameOver = false
    var gameOver = false
    var win = false
    var hasWon = false

    init {
        reset()
    }

    fun reset() {
        for (i in board.indices) board[i].fill(0)
        score = 0
        gameOver = false
        win = false
        hasWon = false
        undoBoard = null
        lastMovements = emptyList()
        spawnTile()
        spawnTile()
    }

    fun dismissWin() {
        win = false
    }

    fun spawnTile() {
        spawnTileInternal()
    }

    private fun spawnTileInternal(): TileMovement? {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 4) for (c in 0 until 4) if (board[r][c] == 0) empty.add(Pair(r, c))
        if (empty.isEmpty()) return null
        val (r, c) = empty[random.nextInt(empty.size)]
        val value = if (random.nextDouble() < 0.9) 2 else 4
        board[r][c] = value
        return TileMovement(r, c, r, c, value, merged = false, spawned = true)
    }

    fun move(direction: Direction): Boolean {
        if (gameOver || win) {
            lastMovements = emptyList()
            return false
        }
        // Save undo state
        undoBoard = board.map { it.clone() }.toTypedArray()
        undoScore = score
        undoHasWon = hasWon
        undoWin = win
        undoGameOver = gameOver

        var moved = false
        val allMovements = mutableListOf<TileMovement>()

        when (direction) {
            Direction.LEFT -> {
                for (r in 0 until 4) {
                    val (changed, newRow, moves) = processLine(board[r], r, isHorizontal = true, reversed = false)
                    if (changed) moved = true
                    board[r] = newRow
                    allMovements.addAll(moves)
                }
            }
            Direction.RIGHT -> {
                for (r in 0 until 4) {
                    val reversed = board[r].reversedArray()
                    val (changed, newRow, moves) = processLine(reversed, r, isHorizontal = true, reversed = true)
                    if (changed) moved = true
                    board[r] = newRow.reversedArray()
                    allMovements.addAll(moves)
                }
            }
            Direction.UP -> {
                for (c in 0 until 4) {
                    val col = IntArray(4) { board[it][c] }
                    val (changed, newCol, moves) = processLine(col, c, isHorizontal = false, reversed = false)
                    if (changed) moved = true
                    for (r in 0 until 4) board[r][c] = newCol[r]
                    allMovements.addAll(moves)
                }
            }
            Direction.DOWN -> {
                for (c in 0 until 4) {
                    val col = IntArray(4) { board[it][c] }.reversedArray()
                    val (changed, newCol, moves) = processLine(col, c, isHorizontal = false, reversed = true)
                    if (changed) moved = true
                    val res = newCol.reversedArray()
                    for (r in 0 until 4) board[r][c] = res[r]
                    allMovements.addAll(moves)
                }
            }
        }
        if (moved) {
            val spawned = spawnTileInternal()
            if (spawned != null) {
                allMovements.add(spawned)
            }
            lastMovements = allMovements
        } else {
            undoBoard = null // Only allow undo for effective moves
            lastMovements = emptyList()
        }
        checkGameState()
        return moved
    }

    private fun processLine(line: IntArray, fixedIdx: Int, isHorizontal: Boolean, reversed: Boolean): Triple<Boolean, IntArray, List<TileMovement>> {
        val originalIndices = line.indices.filter { line[it] != 0 }
        val nonZero = originalIndices.map { line[it] }
        val out = mutableListOf<Int>()
        val movements = mutableListOf<TileMovement>()
        var scoreDelta = 0
        var i = 0
        var outIdx = 0

        while (i < nonZero.size) {
            val val1 = nonZero[i]
            val oldIdx1 = originalIndices[i]

            if (i < nonZero.size - 1 && val1 == nonZero[i + 1]) {
                val val2 = nonZero[i + 1]
                val oldIdx2 = originalIndices[i + 1]
                val merged = val1 * 2

                val (r1, c1) = getPos(fixedIdx, oldIdx1, isHorizontal, reversed)
                val (r2, c2) = getPos(fixedIdx, oldIdx2, isHorizontal, reversed)
                val (rDest, cDest) = getPos(fixedIdx, outIdx, isHorizontal, reversed)

                movements.add(TileMovement(r1, c1, rDest, cDest, val1, merged = true, spawned = false))
                movements.add(TileMovement(r2, c2, rDest, cDest, val2, merged = true, spawned = false))

                out.add(merged)
                scoreDelta += merged
                i += 2
            } else {
                val (r, c) = getPos(fixedIdx, oldIdx1, isHorizontal, reversed)
                val (rDest, cDest) = getPos(fixedIdx, outIdx, isHorizontal, reversed)
                movements.add(TileMovement(r, c, rDest, cDest, val1, merged = false, spawned = false))
                out.add(val1)
                i += 1
            }
            outIdx++
        }

        while (out.size < 4) out.add(0)
        val outArr = out.toIntArray()
        val changed = !line.contentEquals(outArr)
        if (scoreDelta > 0) score += scoreDelta
        return Triple(changed, outArr, movements)
    }

    private fun getPos(fixed: Int, varIdx: Int, isHorizontal: Boolean, reversed: Boolean): Pair<Int, Int> {
        val v = if (reversed) 3 - varIdx else varIdx
        return if (isHorizontal) Pair(fixed, v) else Pair(v, fixed)
    }

    private fun checkGameState() {
        if (!hasWon && board.any { row -> row.any { it >= 2048 } }) {
            hasWon = true
            win = true
        }
        gameOver = board.all { row -> row.all { it != 0 } } && !canMove()
    }

    private fun canMove(): Boolean {
        for (r in 0 until 4) for (c in 0 until 4) {
            val v = board[r][c]
            if (v == 0) return true
            if (r < 3 && board[r + 1][c] == v) return true
            if (c < 3 && board[r][c + 1] == v) return true
        }
        return false
    }

    fun undo() {
        lastMovements = emptyList()
        if (undoBoard != null) {
            board = undoBoard!!.map { it.clone() }.toTypedArray()
            score = undoScore
            hasWon = undoHasWon
            win = undoWin
            gameOver = undoGameOver
            undoBoard = null
        }
    }

    enum class Direction { LEFT, RIGHT, UP, DOWN }

    fun serializeState(): String {
        val boardStr = board.joinToString(",") { it.joinToString(",") }
        val undoBoardStr = undoBoard?.joinToString(",") { it.joinToString(",") } ?: "none"
        return "v1;$boardStr;$score;$hasWon;$win;$gameOver;$undoBoardStr;$undoScore;$undoHasWon;$undoWin;$undoGameOver"
    }

    fun restoreState(data: String): Boolean {
        val parts = data.split(";")
        if (parts.size != 11) return false
        try {
            if (parts[0] != "v1") return false
            val boardParts = parts[1].split(",")
            if (boardParts.size != 16) return false
            val newBoard = Array(4) { r -> IntArray(4) { c -> boardParts[r * 4 + c].toInt() } }
            // Validate board: 0 or powers of two >= 2
            for (r in 0 until 4) for (c in 0 until 4) if (newBoard[r][c] != 0 && (newBoard[r][c] < 2 || !isPowerOfTwo(newBoard[r][c]))) return false

            val newScore = parts[2].toInt()
            if (newScore < 0) return false

            val newHasWon = parseStrictBoolean(parts[3]) ?: return false
            val newWin = parseStrictBoolean(parts[4]) ?: return false
            val newGameOver = parseStrictBoolean(parts[5]) ?: return false

            val newUndoBoard = if (parts[6] == "none") null
                else {
                    val undoParts = parts[6].split(",")
                    if (undoParts.size != 16) return false
                    Array(4) { r -> IntArray(4) { c -> undoParts[r * 4 + c].toInt() } }
                }

            if (newUndoBoard != null) {
                 for (r in 0 until 4) for (c in 0 until 4) if (newUndoBoard[r][c] != 0 && (newUndoBoard[r][c] < 2 || !isPowerOfTwo(newUndoBoard[r][c]))) return false
            }

            val newUndoScore = parts[7].toInt()
            if (newUndoScore < 0) return false
            val newUndoHasWon = parseStrictBoolean(parts[8]) ?: return false
            val newUndoWin = parseStrictBoolean(parts[9]) ?: return false
            val newUndoGameOver = parseStrictBoolean(parts[10]) ?: return false

            // Apply
            board = newBoard
            score = newScore
            hasWon = newHasWon
            win = newWin
            gameOver = newGameOver
            undoBoard = newUndoBoard
            undoScore = newUndoScore
            undoHasWon = newUndoHasWon
            undoWin = newUndoWin
            undoGameOver = newUndoGameOver
            lastMovements = emptyList()
            return true
        } catch (e: Exception) {
            return false
        }
    }

    private fun parseStrictBoolean(s: String): Boolean? {
        return when (s) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }

    private fun isPowerOfTwo(n: Int): Boolean = n > 0 && (n and (n - 1) == 0)
}
