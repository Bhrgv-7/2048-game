package com.bhrgv.game2048

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View

class MainActivity : Activity() {
    private lateinit var gameView: GameView
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("2048", Context.MODE_PRIVATE)
        gameView = GameView(this)
        setContentView(gameView)
    }
}

class GameView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val board = GameLogic()
    private var highScore = 0
    private var prefs: SharedPreferences = context.getSharedPreferences("2048", Context.MODE_PRIVATE)

    private var downX = 0f
    private var downY = 0f
    private val SWIPE_THRESHOLD = 60f

    init {
        loadState()
    }

    private fun loadState() {
        try {
            highScore = prefs.getInt("highScore", 0)
        } catch (_: Exception) {}
    }

    private fun saveHighScore() {
        val editor = prefs.edit()
        editor.putInt("highScore", highScore)
        editor.apply()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val margin = 0.04f * w
        // background
        paint.color = Color.parseColor("#FAF8EF")
        canvas.drawRect(0f, 0f, w, h, paint)
        // header
        paint.color = Color.parseColor("#776E65")
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 0.13f * w
        paint.isFakeBoldText = true
        canvas.drawText("2048", margin, 0.06f * h + 0.11f * w, paint)
        // score boxes
        val boxW = 0.22f * w
        val boxH = 0.075f * h
        val boxR = 0.03f * w
        paint.color = Color.parseColor("#BBADA0")
        val scoreRect = RectF(w - margin - 2 * boxW - 0.02f * w, 0.06f * h, w - margin - boxW - 0.02f * w, 0.06f * h + boxH)
        val highRect = RectF(w - margin - boxW, 0.06f * h, w - margin, 0.06f * h + boxH)
        canvas.drawRoundRect(scoreRect, boxR, boxR, paint)
        canvas.drawRoundRect(highRect, boxR, boxR, paint)
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.parseColor("#EEE4DA")
        paint.textSize = 0.032f * w
        canvas.drawText("SCORE", scoreRect.centerX(), scoreRect.top + 0.38f * boxH, paint)
        canvas.drawText("HIGH SCORE", highRect.centerX(), highRect.top + 0.38f * boxH, paint)
        paint.color = Color.WHITE
        paint.textSize = if (board.score < 100000) 0.055f * w else 0.04f * w
        canvas.drawText("${board.score}", scoreRect.centerX(), scoreRect.top + 0.82f * boxH, paint)
        paint.textSize = if (highScore < 100000) 0.055f * w else 0.04f * w
        canvas.drawText("${highScore}", highRect.centerX(), highRect.top + 0.82f * boxH, paint)
        // buttons
        val btnW = 0.11f * w
        val btnH = btnW
        val btnR = 0.02f * w
        paint.color = Color.parseColor("#BBADA0")
        val undoRect = RectF(w - margin - 2 * btnW - 0.02f * w, scoreRect.bottom + 0.02f * w, w - margin - btnW - 0.02f * w, scoreRect.bottom + 0.02f * w + btnH)
        val restartRect = RectF(w - margin - btnW, scoreRect.bottom + 0.02f * w, w - margin, scoreRect.bottom + 0.02f * w + btnH)
        canvas.drawRoundRect(undoRect, btnR, btnR, paint)
        canvas.drawRoundRect(restartRect, btnR, btnR, paint)
        paint.color = Color.WHITE
        paint.textSize = 0.06f * w
        canvas.drawText("↶", undoRect.centerX(), undoRect.centerY() + 0.02f * w, paint)
        canvas.drawText("↻", restartRect.centerX(), restartRect.centerY() + 0.02f * w, paint)
        // board
        val boardSize = 0.92f * w
        val boardTop = Math.max(0.3f * h, restartRect.bottom + 0.03f * h)
        val boardLeft = (w - boardSize) / 2
        paint.color = Color.parseColor("#BBADA0")
        canvas.drawRoundRect(RectF(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize), 0.02f * w, 0.02f * w, paint)
        // tiles
        val gap = 0.03f * w
        val tileW = (boardSize - 5 * gap) / 4
        paint.textAlign = Paint.Align.CENTER
        for (i in 0 until 4) {
            for (j in 0 until 4) {
                val x = boardLeft + gap + j * (tileW + gap)
                val y = boardTop + gap + i * (tileW + gap)
                val value = board.board[i][j]
                paint.color = getColorFor(value)
                canvas.drawRoundRect(RectF(x, y, x + tileW, y + tileW), 0.02f * w, 0.02f * w, paint)
                if (value > 0) {
                    paint.color = if (value == 2 || value == 4) Color.parseColor("#776E65") else Color.WHITE
                    paint.textSize = when {
                        value < 100 -> 0.45f * tileW
                        value < 1000 -> 0.38f * tileW
                        value < 10000 -> 0.30f * tileW
                        else -> 0.23f * tileW
                    }
                    paint.isFakeBoldText = true
                    val text = value.toString()
                    val fm = paint.fontMetrics
                    val textY = y + tileW / 2 - (fm.descent + fm.ascent) / 2
                    canvas.drawText(text, x + tileW / 2, textY, paint)
                }
            }
        }
        // overlay win/gameover
        if (board.win || board.gameOver) {
            paint.color = Color.parseColor("#80FAF8EF")
            canvas.drawRect(boardLeft, boardTop, boardLeft + boardSize, boardTop + boardSize, paint)
            paint.color = Color.parseColor("#776E65")
            paint.textSize = 0.15f * w
            canvas.drawText(if (board.win) "YOU WIN!" else "GAME OVER", w / 2, boardTop + boardSize / 2, paint)
            if (board.win) {
                paint.textSize = 0.08f * w
                canvas.drawText("Tap to continue", w / 2, boardTop + boardSize / 2 + 0.15f * w, paint)
            }
        }
    }

    private fun getColorFor(value: Int): Int {
        return when (value) {
            0 -> Color.parseColor("#CDC1B4")
            2 -> Color.parseColor("#EEE4DA")
            4 -> Color.parseColor("#EDE0C8")
            8 -> Color.parseColor("#F2B179")
            16 -> Color.parseColor("#F59563")
            32 -> Color.parseColor("#F67C5F")
            64 -> Color.parseColor("#F65E3B")
            128 -> Color.parseColor("#EDCF72")
            256 -> Color.parseColor("#EDCC61")
            512 -> Color.parseColor("#EDC850")
            1024 -> Color.parseColor("#EDC53F")
            2048 -> Color.parseColor("#EDC22E")
            4096 -> Color.parseColor("#E6B800")
            8192 -> Color.parseColor("#FF9900")
            16384 -> Color.parseColor("#FF6600")
            32768 -> Color.parseColor("#CC33FF")
            else -> Color.parseColor("#3C3A32")
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        val margin = 0.04f * w
        val boxW = 0.22f * w
        val boxH = 0.075f * h
        val btnW = 0.11f * w
        val btnH = btnW
        val scoreRect = RectF(w - margin - 2 * boxW - 0.02f * w, 0.06f * h, w - margin - boxW - 0.02f * w, 0.06f * h + boxH)
        val undoRect = RectF(w - margin - 2 * btnW - 0.02f * w, scoreRect.bottom + 0.02f * w, w - margin - btnW - 0.02f * w, scoreRect.bottom + 0.02f * w + btnH)
        val restartRect = RectF(w - margin - btnW, scoreRect.bottom + 0.02f * w, w - margin, scoreRect.bottom + 0.02f * w + btnH)

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (board.win) {
                    board.dismissWin()
                    invalidate()
                    return true
                }
                val dx = event.x - downX
                val dy = event.y - downY
                if (kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) > SWIPE_THRESHOLD) {
                    // Swipe
                    val oldScore = board.score
                    when {
                        kotlin.math.abs(dx) > kotlin.math.abs(dy) -> {
                            if (dx > 0) board.move(GameLogic.Direction.RIGHT) else board.move(GameLogic.Direction.LEFT)
                        }
                        else -> {
                            if (dy > 0) board.move(GameLogic.Direction.DOWN) else board.move(GameLogic.Direction.UP)
                        }
                    }
                    if (board.score > highScore) {
                        highScore = board.score
                        saveHighScore()
                    }
                    invalidate()
                    return true
                } else {
                    // Tap
                    if (undoRect.contains(event.x, event.y)) {
                        board.undo()
                        invalidate()
                        return true
                    }
                    if (restartRect.contains(event.x, event.y)) {
                        board.reset()
                        invalidate()
                        return true
                    }
                }
                // No action
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
