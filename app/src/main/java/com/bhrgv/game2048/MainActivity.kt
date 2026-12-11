package com.bhrgv.game2048

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var gameView: GameView
    private lateinit var prefs: SharedPreferences
    private var handler = Handler(Looper.getMainLooper())
    private lateinit var splashView: SplashView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("2048", Context.MODE_PRIVATE)
        splashView = SplashView(this)
        setContentView(splashView)
        handler.postDelayed({
            gameView = GameView(this)
            setContentView(gameView)
        }, 1500)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onPause() {
        if (::gameView.isInitialized) gameView.saveState()
        super.onPause()
    }
}

class SplashView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val logo = try {
        BitmapFactory.decodeResource(context.resources, R.drawable.splash_logo)
    } catch (e: Exception) { null }
    private val startTime = SystemClock.uptimeMillis()
    private var textBitmap: Bitmap? = null
    private var lastTextW = 0
    private var lastTextH = 0

    init {
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val elapsed = SystemClock.uptimeMillis() - startTime
        val progress = (elapsed / 1500f).coerceIn(0f, 1f)

        // Gradient
        paint.shader = LinearGradient(0f, 0f, 0f, h, Color.parseColor("#FAF3D4"), Color.parseColor("#F5E29E"), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Logo
        if (logo != null) {
            val logoSize = 0.48f * w
            val logoLeft = (w - logoSize) / 2
            val logoTop = 0.27f * h
            canvas.save()
            val path = Path()
            path.addRoundRect(RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize), 0.17f * logoSize, 0.17f * logoSize, Path.Direction.CW)
            canvas.clipPath(path)
            canvas.drawBitmap(logo, null, RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize), paint)
            canvas.restore()
        }

        // Text "BHRGV DESIGNS" with Shine
        val textStr = "BHRGV DESIGNS"
        paint.color = Color.parseColor("#776E65")
        paint.textSize = 0.08f * w
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER

        val textBounds = Rect()
        paint.getTextBounds(textStr, 0, textStr.length, textBounds)
        val textW = textBounds.width() + 16
        val textH = textBounds.height() + 16

        if (textBitmap == null || textW != lastTextW || textH != lastTextH) {
            textBitmap?.recycle()
            textBitmap = Bitmap.createBitmap(textW, textH, Bitmap.Config.ARGB_8888)
            lastTextW = textW
            lastTextH = textH
        }

        val textCanvas = Canvas(textBitmap!!)
        textCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        textCanvas.drawText(textStr, textBounds.width() / 2f + 8, textBounds.height() - textBounds.bottom.toFloat() + 8, paint)

        // Draw shine to bitmap
        val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        shinePaint.color = Color.parseColor("#FFFFE6")
        shinePaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val shineWidth = 0.3f * w
        val shinePos = (progress * (textW + shineWidth)) - shineWidth
        textCanvas.drawRect(shinePos, 0f, shinePos + shineWidth, textH.toFloat(), shinePaint)

        val textX = (w - textW) / 2
        val textY = 0.625f * h
        canvas.drawBitmap(textBitmap!!, textX, textY - textH + 8, null)

        // Loading Bar
        val barW = 0.56f * w
        val barH = 0.012f * h
        val barLeft = (w - barW) / 2
        val barTop = 0.70f * h
        paint.color = Color.parseColor("#CDC1B4")
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barW, barTop + barH), barH / 2, barH / 2, paint)
        paint.color = Color.parseColor("#EDC22E")
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barW * progress, barTop + barH), barH / 2, barH / 2, paint)

        // "Loading..."
        paint.color = Color.parseColor("#A0968C")
        paint.textSize = 0.05f * w
        paint.isFakeBoldText = false
        canvas.drawText("Loading...", w / 2, 0.75f * h, paint)

        if (progress < 1f) {
            postInvalidateOnAnimation()
        }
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

    private var isAnimating = false
    private var animFromScore = 0
    private var animStartTime = 0L
    private var pendingDirection: GameLogic.Direction? = null
    private var animationMovements: List<GameLogic.TileMovement> = emptyList()
    private val ANIM_DURATION = 110L

    init {
        loadState()
    }

    private fun loadState() {
        try {
            highScore = prefs.getInt("highScore", 0)
            val saved = prefs.getString("savedGame", null)
            if (saved != null) {
                board.restoreState(saved)
            }
        } catch (_: Exception) {}
    }

    fun saveState() {
        val editor = prefs.edit()
        editor.putString("savedGame", board.serializeState())
        editor.apply()
    }

    private fun saveHighScore() {
        val editor = prefs.edit()
        editor.putInt("highScore", highScore)
        editor.apply()
    }

    private fun drawTile(canvas: Canvas, x: Float, y: Float, size: Float, value: Int) {
        paint.color = getColorFor(value)
        canvas.drawRoundRect(RectF(x, y, x + size, y + size), 0.02f * width, 0.02f * width, paint)
        if (value > 0) {
            paint.color = if (value == 2 || value == 4) Color.parseColor("#776E65") else Color.WHITE
            paint.textSize = when {
                value < 100 -> 0.45f * size
                value < 1000 -> 0.38f * size
                value < 10000 -> 0.30f * size
                else -> 0.23f * size
            }
            paint.isFakeBoldText = true
            val text = value.toString()
            val fm = paint.fontMetrics
            val textY = y + size / 2 - (fm.descent + fm.ascent) / 2
            canvas.drawText(text, x + size / 2, textY, paint)
        }
    }

    private fun doMove(direction: GameLogic.Direction) {
        animFromScore = board.score
        if (board.move(direction)) {
            isAnimating = true
            animStartTime = SystemClock.uptimeMillis()
            animationMovements = board.lastMovements
            if (board.score > highScore) {
                highScore = board.score
                saveHighScore()
            }
            saveState()
        } else {
            pendingDirection = null
        }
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

        var eased = 0f
        var progress = 1f
        if (isAnimating) {
            val elapsed = SystemClock.uptimeMillis() - animStartTime
            progress = Math.min(1f, elapsed.toFloat() / ANIM_DURATION)
            eased = 1f - Math.pow((1f - progress).toDouble(), 3.0).toFloat()
        }
        val displayedScore = if (isAnimating) (animFromScore + ((board.score - animFromScore) * eased).roundToInt()) else board.score

        paint.color = Color.WHITE
        paint.textSize = if (displayedScore < 100000) 0.055f * w else 0.04f * w
        canvas.drawText("$displayedScore", scoreRect.centerX(), scoreRect.top + 0.82f * boxH, paint)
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

        if (isAnimating) {
            for (i in 0 until 4) for (j in 0 until 4) {
                val x = boardLeft + gap + j * (tileW + gap)
                val y = boardTop + gap + i * (tileW + gap)
                paint.color = getColorFor(0)
                canvas.drawRoundRect(RectF(x, y, x + tileW, y + tileW), 0.02f * w, 0.02f * w, paint)
            }
            val mergedDrawn = mutableSetOf<Pair<Int, Int>>()
            for (move in animationMovements) {
                if (move.spawned) {
                    val x = boardLeft + gap + move.toCol * (tileW + gap)
                    val y = boardTop + gap + move.toRow * (tileW + gap)
                    val size = tileW * (0.35f + 0.65f * eased)
                    val offset = (tileW - size) / 2
                    drawTile(canvas, x + offset, y + offset, size, move.value)
                } else if (move.merged && eased >= 0.85f) {
                    if (mergedDrawn.add(Pair(move.toRow, move.toCol))) {
                        val x = boardLeft + gap + move.toCol * (tileW + gap)
                        val y = boardTop + gap + move.toRow * (tileW + gap)
                        drawTile(canvas, x, y, tileW, move.value * 2)
                    }
                } else {
                    val fromX = boardLeft + gap + move.fromCol * (tileW + gap)
                    val fromY = boardTop + gap + move.fromRow * (tileW + gap)
                    val toX = boardLeft + gap + move.toCol * (tileW + gap)
                    val toY = boardTop + gap + move.toRow * (tileW + gap)
                    val x = fromX + (toX - fromX) * eased
                    val y = fromY + (toY - fromY) * eased
                    drawTile(canvas, x, y, tileW, move.value)
                }
            }
            if (progress >= 1f) {
                isAnimating = false
                if (pendingDirection != null) {
                    doMove(pendingDirection!!)
                    pendingDirection = null
                }
                invalidate()
            } else {
                postInvalidateOnAnimation()
            }
        } else {
            for (i in 0 until 4) {
                for (j in 0 until 4) {
                    val x = boardLeft + gap + j * (tileW + gap)
                    val y = boardTop + gap + i * (tileW + gap)
                    drawTile(canvas, x, y, tileW, board.board[i][j])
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
                    saveState()
                    invalidate()
                    return true
                }
                val dx = event.x - downX
                val dy = event.y - downY
                if (kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) > SWIPE_THRESHOLD) {
                    val direction = when {
                        kotlin.math.abs(dx) > kotlin.math.abs(dy) -> if (dx > 0) GameLogic.Direction.RIGHT else GameLogic.Direction.LEFT
                        else -> if (dy > 0) GameLogic.Direction.DOWN else GameLogic.Direction.UP
                    }
                    if (isAnimating) {
                        pendingDirection = direction
                    } else {
                        doMove(direction)
                        invalidate()
                    }
                    return true
                } else {
                    if (undoRect.contains(event.x, event.y)) {
                        isAnimating = false
                        pendingDirection = null
                        board.undo()
                        saveState()
                        invalidate()
                        return true
                    }
                    if (restartRect.contains(event.x, event.y)) {
                        isAnimating = false
                        pendingDirection = null
                        board.reset()
                        saveState()
                        invalidate()
                        return true
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
