package com.scentsafe.android.ui.characters

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.scentsafe.android.model.AlertnessLevel
import com.scentsafe.android.model.CharacterType
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom view that draws a buddy character based on CharacterType and AlertnessLevel.
 * Each character has a unique visual that reflects the driver's alertness state.
 */
class BuddyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var characterType: CharacterType = CharacterType.COFFEE_BUDDY
        set(value) { field = value; invalidate() }

    var alertnessLevel: AlertnessLevel = AlertnessLevel.ENERGIZED
        set(value) { field = value; invalidate() }

    var score: Int = 100
        set(value) { field = value; invalidate() }

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private var animPhase = 0f

    private val levelColor: Int
        get() = when (alertnessLevel) {
            AlertnessLevel.ENERGIZED -> Color.parseColor("#22C55E")
            AlertnessLevel.CONTENT -> Color.parseColor("#84CC16")
            AlertnessLevel.TIRED -> Color.parseColor("#F59E0B")
            AlertnessLevel.DRAINED -> Color.parseColor("#EF4444")
            AlertnessLevel.EXHAUSTED -> Color.parseColor("#991B1B")
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val size = min(width, height) * 0.4f

        when (characterType) {
            CharacterType.BATTERY_BUDDY -> drawBattery(canvas, cx, cy, size)
            CharacterType.SLEEPY_CAT -> drawCat(canvas, cx, cy, size)
            CharacterType.COFFEE_BUDDY -> drawCoffee(canvas, cx, cy, size)
            CharacterType.OWL_BUDDY -> drawOwl(canvas, cx, cy, size)
            CharacterType.PILLOW_PAL -> drawPillow(canvas, cx, cy, size)
            CharacterType.FUEL_GAUGE -> drawFuelGauge(canvas, cx, cy, size)
        }
    }

    private fun drawBattery(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Battery body
        bodyPaint.color = Color.parseColor("#374151")
        bodyPaint.style = Paint.Style.FILL
        val rect = RectF(cx - size * 0.5f, cy - size * 0.7f, cx + size * 0.5f, cy + size * 0.7f)
        canvas.drawRoundRect(rect, size * 0.15f, size * 0.15f, bodyPaint)

        // Battery top cap
        val capRect = RectF(cx - size * 0.2f, cy - size * 0.85f, cx + size * 0.2f, cy - size * 0.7f)
        canvas.drawRoundRect(capRect, size * 0.05f, size * 0.05f, bodyPaint)

        // Fill level
        accentPaint.color = levelColor
        val fillHeight = size * 1.4f * (score / 100f)
        val fillRect = RectF(
            cx - size * 0.42f,
            cy + size * 0.62f - fillHeight,
            cx + size * 0.42f,
            cy + size * 0.62f
        )
        canvas.drawRoundRect(fillRect, size * 0.1f, size * 0.1f, accentPaint)

        // Face
        drawFace(canvas, cx, cy - size * 0.1f, size * 0.3f)
    }

    private fun drawCat(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Cat body (circle)
        bodyPaint.color = Color.parseColor("#FCD34D")
        bodyPaint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, size * 0.7f, bodyPaint)

        // Ears (triangles)
        val earPath = Path()
        earPath.moveTo(cx - size * 0.55f, cy - size * 0.45f)
        earPath.lineTo(cx - size * 0.3f, cy - size * 0.9f)
        earPath.lineTo(cx - size * 0.05f, cy - size * 0.45f)
        earPath.close()
        canvas.drawPath(earPath, bodyPaint)

        val earPath2 = Path()
        earPath2.moveTo(cx + size * 0.55f, cy - size * 0.45f)
        earPath2.lineTo(cx + size * 0.3f, cy - size * 0.9f)
        earPath2.lineTo(cx + size * 0.05f, cy - size * 0.45f)
        earPath2.close()
        canvas.drawPath(earPath2, bodyPaint)

        // Inner ears
        accentPaint.color = Color.parseColor("#F9A8D4")
        val innerEar = Path()
        innerEar.moveTo(cx - size * 0.45f, cy - size * 0.45f)
        innerEar.lineTo(cx - size * 0.3f, cy - size * 0.75f)
        innerEar.lineTo(cx - size * 0.15f, cy - size * 0.45f)
        innerEar.close()
        canvas.drawPath(innerEar, accentPaint)

        val innerEar2 = Path()
        innerEar2.moveTo(cx + size * 0.45f, cy - size * 0.45f)
        innerEar2.lineTo(cx + size * 0.3f, cy - size * 0.75f)
        innerEar2.lineTo(cx + size * 0.15f, cy - size * 0.45f)
        innerEar2.close()
        canvas.drawPath(innerEar2, accentPaint)

        drawFace(canvas, cx, cy, size * 0.3f)
    }

    private fun drawCoffee(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Coffee cup
        bodyPaint.color = Color.WHITE
        bodyPaint.style = Paint.Style.FILL
        val cupRect = RectF(cx - size * 0.5f, cy - size * 0.3f, cx + size * 0.5f, cy + size * 0.8f)
        canvas.drawRoundRect(cupRect, size * 0.1f, size * 0.15f, bodyPaint)

        // Coffee fill
        accentPaint.color = Color.parseColor("#92400E")
        val coffeeLevel = 0.3f + 0.6f * (score / 100f)
        val coffeeFill = RectF(
            cx - size * 0.42f,
            cy + size * 0.72f - size * 1.1f * coffeeLevel,
            cx + size * 0.42f,
            cy + size * 0.72f
        )
        canvas.drawRoundRect(coffeeFill, size * 0.08f, size * 0.1f, accentPaint)

        // Handle
        bodyPaint.style = Paint.Style.STROKE
        bodyPaint.strokeWidth = size * 0.08f
        bodyPaint.color = Color.WHITE
        val handleRect = RectF(cx + size * 0.5f, cy, cx + size * 0.75f, cy + size * 0.4f)
        canvas.drawArc(handleRect, -90f, 180f, false, bodyPaint)
        bodyPaint.style = Paint.Style.FILL

        // Steam (when energized)
        if (alertnessLevel == AlertnessLevel.ENERGIZED || alertnessLevel == AlertnessLevel.CONTENT) {
            accentPaint.color = Color.parseColor("#D1D5DB")
            accentPaint.style = Paint.Style.STROKE
            accentPaint.strokeWidth = size * 0.04f
            val steamPath = Path()
            steamPath.moveTo(cx - size * 0.15f, cy - size * 0.4f)
            steamPath.quadTo(cx - size * 0.25f, cy - size * 0.6f, cx - size * 0.15f, cy - size * 0.8f)
            steamPath.moveTo(cx + size * 0.1f, cy - size * 0.45f)
            steamPath.quadTo(cx, cy - size * 0.65f, cx + size * 0.1f, cy - size * 0.85f)
            canvas.drawPath(steamPath, accentPaint)
            accentPaint.style = Paint.Style.FILL
        }

        drawFace(canvas, cx, cy + size * 0.1f, size * 0.25f)
    }

    private fun drawOwl(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Owl body
        bodyPaint.color = Color.parseColor("#7C3AED")
        bodyPaint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy + size * 0.1f, size * 0.7f, bodyPaint)

        // Owl belly
        accentPaint.color = Color.parseColor("#DDD6FE")
        canvas.drawCircle(cx, cy + size * 0.25f, size * 0.45f, accentPaint)

        // Ear tufts
        val leftTuft = Path()
        leftTuft.moveTo(cx - size * 0.45f, cy - size * 0.45f)
        leftTuft.lineTo(cx - size * 0.55f, cy - size * 0.95f)
        leftTuft.lineTo(cx - size * 0.15f, cy - size * 0.55f)
        leftTuft.close()
        canvas.drawPath(leftTuft, bodyPaint)

        val rightTuft = Path()
        rightTuft.moveTo(cx + size * 0.45f, cy - size * 0.45f)
        rightTuft.lineTo(cx + size * 0.55f, cy - size * 0.95f)
        rightTuft.lineTo(cx + size * 0.15f, cy - size * 0.55f)
        rightTuft.close()
        canvas.drawPath(rightTuft, bodyPaint)

        // Eyes
        val eyeSize = size * 0.22f
        drawOwlEye(canvas, cx - size * 0.25f, cy - size * 0.1f, eyeSize)
        drawOwlEye(canvas, cx + size * 0.25f, cy - size * 0.1f, eyeSize)

        // Beak
        accentPaint.color = Color.parseColor("#FBBF24")
        val beak = Path()
        beak.moveTo(cx, cy + size * 0.05f)
        beak.lineTo(cx - size * 0.08f, cy + size * 0.2f)
        beak.lineTo(cx + size * 0.08f, cy + size * 0.2f)
        beak.close()
        canvas.drawPath(beak, accentPaint)
    }

    private fun drawOwlEye(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Outer
        facePaint.color = Color.WHITE
        canvas.drawCircle(cx, cy, size, facePaint)
        // Pupil
        val pupilSize = if (alertnessLevel.value >= AlertnessLevel.TIRED.value) size * 0.5f else size * 0.3f
        facePaint.color = Color.BLACK
        canvas.drawCircle(cx, cy, pupilSize, facePaint)
        // Highlight
        facePaint.color = Color.WHITE
        canvas.drawCircle(cx - size * 0.2f, cy - size * 0.2f, size * 0.15f, facePaint)
    }

    private fun drawPillow(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Pillow body
        bodyPaint.color = Color.parseColor("#BFDBFE")
        bodyPaint.style = Paint.Style.FILL
        val rect = RectF(cx - size * 0.8f, cy - size * 0.4f, cx + size * 0.8f, cy + size * 0.4f)
        canvas.drawRoundRect(rect, size * 0.25f, size * 0.25f, bodyPaint)

        // Pillow indent
        accentPaint.color = Color.parseColor("#93C5FD")
        val indent = RectF(cx - size * 0.5f, cy - size * 0.2f, cx + size * 0.5f, cy + size * 0.2f)
        canvas.drawRoundRect(indent, size * 0.15f, size * 0.15f, accentPaint)

        drawFace(canvas, cx, cy - size * 0.02f, size * 0.2f)
    }

    private fun drawFuelGauge(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        // Gauge background
        bodyPaint.color = Color.parseColor("#1F2937")
        bodyPaint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, size * 0.7f, bodyPaint)

        // Gauge arc background
        accentPaint.color = Color.parseColor("#374151")
        accentPaint.style = Paint.Style.STROKE
        accentPaint.strokeWidth = size * 0.12f
        accentPaint.strokeCap = Paint.Cap.ROUND
        val gaugeRect = RectF(cx - size * 0.5f, cy - size * 0.5f, cx + size * 0.5f, cy + size * 0.5f)
        canvas.drawArc(gaugeRect, 135f, 270f, false, accentPaint)

        // Gauge arc fill
        accentPaint.color = levelColor
        val sweep = 270f * (score / 100f)
        canvas.drawArc(gaugeRect, 135f, sweep, false, accentPaint)
        accentPaint.style = Paint.Style.FILL

        // Center score
        textPaint.color = Color.WHITE
        textPaint.textSize = size * 0.35f
        canvas.drawText("$score", cx, cy + size * 0.12f, textPaint)

        // F/E labels
        textPaint.textSize = size * 0.15f
        textPaint.color = Color.parseColor("#9CA3AF")
        canvas.drawText("E", cx - size * 0.4f, cy + size * 0.45f, textPaint)
        canvas.drawText("F", cx + size * 0.4f, cy + size * 0.45f, textPaint)
    }

    private fun drawFace(canvas: Canvas, cx: Float, cy: Float, eyeSpacing: Float) {
        facePaint.color = Color.BLACK
        val eyeSize = eyeSpacing * 0.2f

        when {
            alertnessLevel.value >= AlertnessLevel.CONTENT.value -> {
                // Happy open eyes
                canvas.drawCircle(cx - eyeSpacing, cy - eyeSpacing * 0.3f, eyeSize, facePaint)
                canvas.drawCircle(cx + eyeSpacing, cy - eyeSpacing * 0.3f, eyeSize, facePaint)
                // Smile
                facePaint.style = Paint.Style.STROKE
                facePaint.strokeWidth = eyeSize * 0.5f
                val smileRect = RectF(cx - eyeSpacing * 0.7f, cy, cx + eyeSpacing * 0.7f, cy + eyeSpacing * 0.6f)
                canvas.drawArc(smileRect, 0f, 180f, false, facePaint)
                facePaint.style = Paint.Style.FILL
            }
            alertnessLevel == AlertnessLevel.TIRED -> {
                // Half-closed eyes
                facePaint.style = Paint.Style.STROKE
                facePaint.strokeWidth = eyeSize * 0.6f
                canvas.drawLine(cx - eyeSpacing - eyeSize, cy - eyeSpacing * 0.3f, cx - eyeSpacing + eyeSize, cy - eyeSpacing * 0.3f, facePaint)
                canvas.drawLine(cx + eyeSpacing - eyeSize, cy - eyeSpacing * 0.3f, cx + eyeSpacing + eyeSize, cy - eyeSpacing * 0.3f, facePaint)
                facePaint.style = Paint.Style.FILL
                // Flat mouth
                facePaint.style = Paint.Style.STROKE
                facePaint.strokeWidth = eyeSize * 0.4f
                canvas.drawLine(cx - eyeSpacing * 0.5f, cy + eyeSpacing * 0.3f, cx + eyeSpacing * 0.5f, cy + eyeSpacing * 0.3f, facePaint)
                facePaint.style = Paint.Style.FILL
            }
            else -> {
                // Closed eyes (lines)
                facePaint.style = Paint.Style.STROKE
                facePaint.strokeWidth = eyeSize * 0.6f
                canvas.drawLine(cx - eyeSpacing - eyeSize, cy - eyeSpacing * 0.3f, cx - eyeSpacing + eyeSize, cy - eyeSpacing * 0.3f, facePaint)
                canvas.drawLine(cx + eyeSpacing - eyeSize, cy - eyeSpacing * 0.3f, cx + eyeSpacing + eyeSize, cy - eyeSpacing * 0.3f, facePaint)
                facePaint.style = Paint.Style.FILL
                // Frown
                facePaint.style = Paint.Style.STROKE
                facePaint.strokeWidth = eyeSize * 0.4f
                val frownRect = RectF(cx - eyeSpacing * 0.5f, cy + eyeSpacing * 0.1f, cx + eyeSpacing * 0.5f, cy + eyeSpacing * 0.7f)
                canvas.drawArc(frownRect, 180f, 180f, false, facePaint)
                facePaint.style = Paint.Style.FILL
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(
            MeasureSpec.getSize(widthMeasureSpec),
            MeasureSpec.getSize(heightMeasureSpec)
        )
        setMeasuredDimension(size, size)
    }
}
