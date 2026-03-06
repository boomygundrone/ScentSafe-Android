package com.scentsafe.android.ui.common

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.scentsafe.android.model.AlertnessLevel
import kotlin.math.min

/**
 * Circular gauge view displaying alertness score (0-100) with colored arc.
 */
class ScoreGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var score: Int = 100
        set(value) { field = value.coerceIn(0, 100); invalidate() }

    var alertnessLevel: AlertnessLevel = AlertnessLevel.ENERGIZED
        set(value) { field = value; invalidate() }

    private val bgArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val fgArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    private val arcRect = RectF()

    private fun levelColor(): Int = when (alertnessLevel) {
        AlertnessLevel.ENERGIZED -> Color.parseColor("#22C55E")
        AlertnessLevel.CONTENT -> Color.parseColor("#84CC16")
        AlertnessLevel.TIRED -> Color.parseColor("#F59E0B")
        AlertnessLevel.DRAINED -> Color.parseColor("#EF4444")
        AlertnessLevel.EXHAUSTED -> Color.parseColor("#991B1B")
    }

    private fun levelText(): String = when (alertnessLevel) {
        AlertnessLevel.ENERGIZED -> "Energized"
        AlertnessLevel.CONTENT -> "Content"
        AlertnessLevel.TIRED -> "Tired"
        AlertnessLevel.DRAINED -> "Drained"
        AlertnessLevel.EXHAUSTED -> "Exhausted"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        val strokeWidth = size * 0.08f
        val padding = strokeWidth / 2 + 4f

        bgArcPaint.strokeWidth = strokeWidth
        bgArcPaint.color = Color.parseColor("#E8E0CC")

        fgArcPaint.strokeWidth = strokeWidth
        fgArcPaint.color = levelColor()

        arcRect.set(padding, padding, size - padding, size - padding)

        val startAngle = 135f
        val totalSweep = 270f
        val scoreSweep = totalSweep * (score / 100f)

        canvas.drawArc(arcRect, startAngle, totalSweep, false, bgArcPaint)
        canvas.drawArc(arcRect, startAngle, scoreSweep, false, fgArcPaint)

        // Score text
        scorePaint.color = fgArcPaint.color
        scorePaint.textSize = size * 0.25f
        canvas.drawText("$score", size / 2, size / 2 + size * 0.05f, scorePaint)

        // Level label
        labelPaint.color = Color.parseColor("#6B7280")
        labelPaint.textSize = size * 0.08f
        canvas.drawText(levelText(), size / 2, size / 2 + size * 0.18f, labelPaint)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(
            MeasureSpec.getSize(widthMeasureSpec),
            MeasureSpec.getSize(heightMeasureSpec)
        )
        setMeasuredDimension(size, size)
    }
}
