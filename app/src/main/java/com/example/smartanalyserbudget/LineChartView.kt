package com.example.smartanalyserbudget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Courbe d'évolution dessinée à la main : touchez un point pour voir sa valeur */
class LineChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var values: List<Double> = emptyList()
    private var labels: List<String> = emptyList()
    private var selected = -1
    private var xs = FloatArray(0)
    private val d = resources.displayMetrics.density

    private val blue = 0xFF1E6FE8.toInt()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f * d; color = blue
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint = Paint().apply { color = 0xFFE3EDFC.toInt(); strokeWidth = 1f * d }
    private val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.5f * d; color = blue
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF65728A.toInt(); textSize = 10f * d; textAlign = Paint.Align.CENTER
    }
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blue }
    private val bubbleText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt(); textSize = 12f * d; textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    fun setData(values: List<Double>, labels: List<String>) {
        this.values = values
        this.labels = labels
        selected = values.indexOfLast { it > 0 }
        invalidate()
    }

    private fun computeXs(): FloatArray {
        val left = 24f * d
        val right = width - 24f * d
        val n = values.size
        return FloatArray(n) { i -> if (n == 1) (left + right) / 2f else left + (right - left) * i / (n - 1) }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val n = values.size
        if (n == 0) return

        val top = 44f * d
        val bottom = height - 28f * d
        xs = computeXs()
        val maxV = max(values.maxOrNull() ?: 0.0, 1.0)
        val ys = FloatArray(n) { i -> bottom - (values[i] / maxV * (bottom - top)).toFloat() }

        // Lignes de repère
        for (k in 0..2) {
            val y = top + (bottom - top) * k / 2f
            canvas.drawLine(16f * d, y, width - 16f * d, y, gridPaint)
        }

        if (n > 1) {
            val line = Path().apply {
                moveTo(xs[0], ys[0])
                for (i in 1 until n) {
                    val cx = (xs[i - 1] + xs[i]) / 2f
                    cubicTo(cx, ys[i - 1], cx, ys[i], xs[i], ys[i])
                }
            }
            val fill = Path(line).apply {
                lineTo(xs[n - 1], bottom); lineTo(xs[0], bottom); close()
            }
            fillPaint.shader = LinearGradient(0f, top, 0f, bottom, 0x551E6FE8, 0x001E6FE8, Shader.TileMode.CLAMP)
            canvas.drawPath(fill, fillPaint)
            canvas.drawPath(line, linePaint)
        }

        // Points
        for (i in 0 until n) {
            val r = if (i == selected) 6f * d else 4f * d
            canvas.drawCircle(xs[i], ys[i], r, dotFill)
            canvas.drawCircle(xs[i], ys[i], r, dotStroke)
        }

        // Libellés
        for (i in 0 until min(n, labels.size)) {
            canvas.drawText(labels[i], xs[i], height - 8f * d, labelPaint)
        }

        // Bulle de valeur
        if (selected in 0 until n) {
            val txt = Fmt.money(values[selected])
            val bw = bubbleText.measureText(txt) + 20f * d
            val bh = 26f * d
            val cx = xs[selected].coerceIn(bw / 2f, width - bw / 2f)
            val by = max(ys[selected] - 16f * d - bh, 2f * d)
            canvas.drawRoundRect(RectF(cx - bw / 2f, by, cx + bw / 2f, by + bh), 10f * d, 10f * d, bubblePaint)
            canvas.drawText(txt, cx, by + bh / 2f + 4.5f * d, bubbleText)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                if (xs.isNotEmpty()) {
                    var best = 0
                    var bestDist = Float.MAX_VALUE
                    for (i in xs.indices) {
                        val dist = abs(xs[i] - e.x)
                        if (dist < bestDist) { bestDist = dist; best = i }
                    }
                    if (best != selected) { selected = best; invalidate() }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(e)
    }
}
