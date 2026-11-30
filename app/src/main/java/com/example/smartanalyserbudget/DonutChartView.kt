package com.example.smartanalyserbudget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

/** Graphique circulaire (donut) dessiné à la main, sans bibliothèque externe */
class DonutChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var slices: List<Pair<Double, Int>> = emptyList()
    private var centerTop = ""
    private var centerBottom = ""

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1B2A47.toInt(); typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF65728A.toInt(); textAlign = Paint.Align.CENTER
    }

    fun setData(slices: List<Pair<Double, Int>>, top: String, bottom: String) {
        this.slices = slices
        centerTop = top
        centerBottom = bottom
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val size = min(w, h)
        val stroke = size * 0.17f
        arcPaint.strokeWidth = stroke
        val left = (w - size) / 2f + stroke / 2f
        val top = (h - size) / 2f + stroke / 2f
        val rect = RectF(left, top, left + size - stroke, top + size - stroke)

        val total = slices.sumOf { it.first }
        if (total <= 0.0) {
            arcPaint.color = 0xFFE3EDFC.toInt()
            canvas.drawArc(rect, 0f, 360f, false, arcPaint)
        } else if (slices.size == 1) {
            arcPaint.color = slices[0].second
            canvas.drawArc(rect, 0f, 360f, false, arcPaint)
        } else {
            var start = -90f
            for ((value, color) in slices) {
                val sweep = (value / total * 360.0).toFloat()
                arcPaint.color = color
                canvas.drawArc(rect, start, max(sweep - 2f, 0.5f), false, arcPaint)
                start += sweep
            }
        }

        // Texte au centre (réduit automatiquement s'il est trop large)
        val inner = size - 2 * stroke
        var ts = size * 0.12f
        topPaint.textSize = ts
        while (topPaint.measureText(centerTop) > inner * 0.9f && ts > 8f) {
            ts -= 1f; topPaint.textSize = ts
        }
        bottomPaint.textSize = size * 0.085f
        val cy = h / 2f
        canvas.drawText(centerTop, w / 2f, cy, topPaint)
        canvas.drawText(centerBottom, w / 2f, cy + size * 0.13f, bottomPaint)
    }
}
