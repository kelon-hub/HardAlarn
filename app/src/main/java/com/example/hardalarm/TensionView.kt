package com.example.hardalarm

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import androidx.core.content.res.ResourcesCompat

class TensionView(context: Context) : View(context) {

    private var level: Float = 0.3f

    private val trackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22222E")
        style = Paint.Style.FILL
    }

    private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val thumbBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val thumbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#121212")
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = runCatching { ResourcesCompat.getFont(context, R.font.comic_sans_pixel) }.getOrNull()
    }

    private val trackRect = RectF()
    private val activeRect = RectF()

    fun setLevel(fraction: Float) {
        level = fraction.coerceIn(0.05f, 1.0f)
        invalidate()
    }
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (150 * resources.displayMetrics.density / 2.75f).toInt().coerceAtLeast(130)
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val padX = 48f
        gradientPaint.shader = LinearGradient(
            padX, 0f, w - padX, 0f,
            intArrayOf(
                Color.parseColor("#00E676"),
                Color.parseColor("#FFEA00"),
                Color.parseColor("#FF1744")
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val padX = 48f
        val barTop = 58f
        val barBottom = 86f
        val radius = (barBottom - barTop) / 2f

        val pct = (level * 100).toInt()
        val asciiFace = when {
            level < 0.45f -> "^‿^"
            level < 0.78f -> "=_="
            else -> ">Д<"
        }
        labelPaint.color = getCurrentColor(level)
        canvas.drawText("Напряжённость: $pct%  ($asciiFace)", w / 2f, 38f, labelPaint)

        trackRect.set(padX, barTop, w - padX, barBottom)
        canvas.drawRoundRect(trackRect, radius, radius, trackBgPaint)

        val thumbX = padX + (w - 2 * padX) * level
        activeRect.set(padX, barTop, thumbX.coerceAtLeast(padX + radius), barBottom)
        canvas.drawRoundRect(activeRect, radius, radius, gradientPaint)

        val centerY = (barTop + barBottom) / 2f
        val headR = 32f
        thumbBgPaint.color = getCurrentColor(level)
        canvas.drawCircle(thumbX, centerY, headR, thumbBgPaint)
        canvas.drawCircle(thumbX, centerY, headR, thumbBorderPaint)

        drawSmileyFace(canvas, thumbX, centerY, headR)
    }
        private fun drawSmileyFace(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val eyeOffsetX = r * 0.36f
        val eyeY = cy - r * 0.15f

        when {
            level < 0.45f -> {
                canvas.drawCircle(cx - eyeOffsetX, eyeY, 3.5f, facePaint)
                canvas.drawCircle(cx + eyeOffsetX, eyeY, 3.5f, facePaint)
                val smileRect = RectF(cx - r * 0.42f, cy - r * 0.1f, cx + r * 0.42f, cy + r * 0.48f)
                canvas.drawArc(smileRect, 15f, 150f, false, facePaint)
            }
            level < 0.78f -> {
                canvas.drawLine(cx - eyeOffsetX - 7f, eyeY, cx - eyeOffsetX + 7f, eyeY, facePaint)
                canvas.drawLine(cx + eyeOffsetX - 7f, eyeY, cx + eyeOffsetX + 7f, eyeY, facePaint)
                canvas.drawLine(cx - r * 0.35f, cy + r * 0.32f, cx + r * 0.35f, cy + r * 0.32f, facePaint)
            }
            else -> {
                canvas.drawLine(cx - eyeOffsetX - 7f, eyeY - 6f, cx - eyeOffsetX + 6f, eyeY + 2f, facePaint)
                canvas.drawLine(cx - eyeOffsetX - 7f, eyeY + 6f, cx - eyeOffsetX + 6f, eyeY - 2f, facePaint)
                canvas.drawLine(cx + eyeOffsetX + 7f, eyeY - 6f, cx + eyeOffsetX - 6f, eyeY + 2f, facePaint)
                canvas.drawLine(cx + eyeOffsetX + 7f, eyeY + 6f, cx + eyeOffsetX - 6f, eyeY - 2f, facePaint)
                canvas.drawCircle(cx, cy + r * 0.34f, r * 0.22f, facePaint)
            }
        }
    }

    private fun getCurrentColor(f: Float): Int {
        return when {
            f < 0.55f -> blendColors(Color.parseColor("#00E676"), Color.parseColor("#FFEA00"), f / 0.55f)
            else -> blendColors(Color.parseColor("#FFEA00"), Color.parseColor("#FF1744"), (f - 0.55f) / 0.45f)
        }
    }

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = (Color.alpha(c1) * inv + Color.alpha(c2) * r).toInt()
        val red = (Color.red(c1) * inv + Color.red(c2) * r).toInt()
        val green = (Color.green(c1) * inv + Color.green(c2) * r).toInt()
        val blue = (Color.blue(c1) * inv + Color.blue(c2) * r).toInt()
        return Color.argb(a, red, green, blue)
    }
}
