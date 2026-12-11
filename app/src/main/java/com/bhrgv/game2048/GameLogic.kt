// Game logic for 4x4 2048
package com.bhrgv.game2048

import kotlin.random.Random

class GameLogic {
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
        spawnTile()
        spawnTile()
    }

    fun dismissWin() {
        win = false
    }

    fun spawnTile() {
        val empty = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until 4) for (c in 0 until 4) if (board[r][c] == 0) empty.add(Pair(r, c))
        if (empty.isEmpty()) return
        val (r, c) = empty[random.nextInt(empty.size)]
        board[r][c] = if (random.nextDouble() < 0.9) 2 else 4
    }

    fun move(direction: Direction): Boolean {
        if (gameOver || win) return false
        // Save undo state
        undoBoard = board.map { it.clone() }.toTypedArray()
        undoScore = score
        undoHasWon = hasWon
        undoWin = win
        undoGameOver = gameOver
        var moved = false
        when (direction) {
            Direction.LEFT -> {
                for (r in 0 until 4) {
                    val (changed, newRow) = mergeRow(board[r])
                    if (changed) moved = true
                    board[r] = newRow
                }
            }
            Direction.RIGHT -> {
                for (r in 0 until 4) {
                    val reversed = board[r].reversedArray()
                    val (changed, newRow) = mergeRow(reversed)
                    if (changed) moved = true
                    board[r] = newRow.reversedArray()
                }
            }
            Direction.UP -> {
                for (c in 0 until 4) {
                    val col = IntArray(4) { board[it][c] }
                    val (changed, newCol) = mergeRow(col)
                    if (changed) moved = true
                    for (r in 0 until 4) board[r][c] = newCol[r]
                }
            }
            Direction.DOWN -> {
                for (c in 0 until 4) {
                    val col = IntArray(4) { board[it][c] }.reversedArray()
                    val (changed, newCol) = mergeRow(col)
                    if (changed) moved = true
                    val res = newCol.reversedArray()
                    for (r in 0 until 4) board[r][c] = res[r]
                }
            }
        }
        if (moved) {
            spawnTile()
        } else {
            undoBoard = null // Only allow undo for effective moves
        }
        checkGameState()
        return moved
    }

    private fun mergeRow(row: IntArray): Pair<Boolean, IntArray> {
        val nonZero = row.filter { it != 0 }.toMutableList()
        val out = mutableListOf<Int>()
        var scoreDelta = 0
        var i = 0
        while (i < nonZero.size) {
            if (i < nonZero.size - 1 && nonZero[i] == nonZero[i + 1]) {
                val merged = nonZero[i] * 2
                out.add(merged)
                scoreDelta += merged
                i += 2
            } else {
                out.add(nonZero[i])
                i += 1
            }
        }
        while (out.size < 4) out.add(0)
        val changed = !row.contentEquals(out.toIntArray())
        // Update score
        if (scoreDelta > 0) score += scoreDelta
        return Pair(changed, out.toIntArray())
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
}
