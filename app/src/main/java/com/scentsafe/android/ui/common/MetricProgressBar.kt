package com.scentsafe.android.ui.common

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * Custom progress bar for driving metrics (Eye Fatigue, Drowsiness, Focus).
 * Shows a label, a horizontal bar, and a percentage value.
 */
class MetricProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var label: String = ""
        set(value) { field = value; invalidate() }

    var progress: Float = 0f
        set(value) { field = value.coerceIn(0f, 100f); invalidate() }

    var barColor: Int = Color.parseColor("#B8963F")
        set(value) { field = value; invalidate() }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E8E0CC")
    }

    private val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        textAlign = Paint.Align.RIGHT
    }

    private val barRect = RectF()
    private val barHeight = 24f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val textY = labelPaint.textSize
        canvas.drawText(label, 0f, textY, labelPaint)

        val valueText = "${progress.toInt()}%"
        canvas.drawText(valueText, width.toFloat(), textY, valuePaint)

        val barTop = textY + 12f
        val barBottom = barTop + barHeight

        // Background bar
        barRect.set(0f, barTop, width.toFloat(), barBottom)
        canvas.drawRoundRect(barRect, barHeight / 2, barHeight / 2, bgPaint)

        // Foreground bar
        fgPaint.color = barColor
        val fillWidth = width * (progress / 100f)
        barRect.set(0f, barTop, fillWidth, barBottom)
        canvas.drawRoundRect(barRect, barHeight / 2, barHeight / 2, fgPaint)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (labelPaint.textSize + 12 + barHeight + 8).toInt()
        setMeasuredDimension(w, h)
    }
}
