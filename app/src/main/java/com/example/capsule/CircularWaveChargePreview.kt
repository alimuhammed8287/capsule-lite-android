package com.example.capsule

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Shared renderer used by the live Settings preview and the actual Circular Wave pill icon. */
internal class CircularWaveChargeRenderer(context: Context) {
    private val density = context.resources.displayMetrics.density.coerceAtLeast(0.1f)
    private val active = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val remaining = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bolt = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val boltPath = Path()
    private val charged = Path()

    fun draw(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        unitPx: Float,
        percent: Int,
        tint: Int,
        waveSpacingDp: Int,
        thicknessDp: Int,
        remainderThicknessDp: Int,
        remainderColor: Int,
        waveRemainderGapDp: Int,
        waveHeightPercent: Int,
        innerWaveSpacingPercent: Int,
        edgeSoftnessPercent: Int,
        phase: Float,
        motionEnabled: Boolean,
        referenceRingSizeDp: Int = (unitPx / density).toInt().coerceIn(36, 80)
    ) {
        if (unitPx <= 0f) return
        val progress = percent.coerceIn(0, 100) / 100f
        val referenceUnitPx = referenceRingSizeDp.coerceIn(36, 80) * density
        val displayScale = unitPx / referenceUnitPx
        // Fill more of the icon's view box: the old 0.305 radius made the ring look
        // undersized, especially in the compact pill. Keep enough inset for thick
        // strokes and deep waves so the edge never clips at the largest settings.
        // The sliders describe a canonical ring; scale both tracks with the actual
        // view size so a 22 dp companion retains the same visual weight as the main ring.
        val configuredThickness = thicknessDp.coerceIn(2, 10) * density
        val thickness = min((configuredThickness * displayScale).coerceAtLeast(0.75f), unitPx * 0.18f)
        val configuredRemainderThickness = remainderThicknessDp.coerceIn(1, 10) * density
        val remainderThickness = min((configuredRemainderThickness * displayScale).coerceAtLeast(0.75f), unitPx * 0.18f)
        val waveAmount = waveHeightPercent.coerceIn(2, 22) / 100f
        val softness = edgeSoftnessPercent.coerceIn(0, 100) / 100f
        val largestStroke = max(thickness, remainderThickness)
        val radiusLimit = (unitPx / 2f - largestStroke / 2f - density * 1.5f * displayScale)
            .coerceAtLeast(unitPx * 0.23f)
        val radius = min(unitPx * 0.36f, radiusLimit / (1f + waveAmount))
        // Use the configured full-size ring as the geometry reference. Collapsed and
        // companion rings scale this same contour instead of changing lobe count as
        // their view bounds change.
        val referenceThickness = min(configuredThickness, referenceUnitPx * 0.18f)
        val referenceRemainderThickness = min(configuredRemainderThickness, referenceUnitPx * 0.18f)
        val referenceLargestStroke = max(referenceThickness, referenceRemainderThickness)
        val referenceRadiusLimit = (referenceUnitPx / 2f - referenceLargestStroke / 2f - density * 1.5f)
            .coerceAtLeast(referenceUnitPx * 0.23f)
        val referenceRadius = min(referenceUnitPx * 0.36f, referenceRadiusLimit / (1f + waveAmount))
        val circumferenceDp = (2f * Math.PI.toFloat()) * (referenceRadius / density)
        val spacing = waveSpacingDp.coerceIn(3, 24).toFloat()
        val lobes = (circumferenceDp / spacing + 0.5f).toInt().coerceIn(3, 32)
        val innerSpacing = innerWaveSpacingPercent.coerceIn(0, 70) / 100f * 0.42f
        // The remainder is a still circular arc, while only the charged contour is scalloped
        // and animated. Give the tracks physical clearance so round stroke caps cannot
        // swallow the visible seam, including when the compact ring scales down.
        remaining.color = remainderColor
        remaining.alpha = 255
        remaining.strokeWidth = remainderThickness
        val full = progress >= 0.999f
        val tau = Math.PI * 2.0
        val chargedSweep = tau * progress
        val remainderSweep = tau - chargedSweep
        val oval = android.graphics.RectF(
            centerX - radius, centerY - radius, centerX + radius, centerY + radius
        )
        val endpointGap = if (progress > 0f && !full) {
            val targetClearance = waveRemainderGapDp.coerceIn(0, 12) * density * displayScale
            val roundCapClearance = (thickness + remainderThickness) / 2f
            val requestedHalfGap = ((targetClearance + roundCapClearance) / (2f * radius))
                .toDouble()
            min(requestedHalfGap, min(chargedSweep, remainderSweep) * 0.24)
        } else 0.0
        if (!full) {
            if (progress <= 0f) {
                canvas.drawCircle(centerX, centerY, radius, remaining)
            } else {
                val remainderStart = Math.toDegrees(chargedSweep + endpointGap).toFloat() - 90f
                val remainderArcSweep = Math.toDegrees(remainderSweep - 2.0 * endpointGap).toFloat()
                if (remainderArcSweep > 0f) {
                    canvas.drawArc(oval, remainderStart, remainderArcSweep, false, remaining)
                }
            }
        }

        active.color = tint
        active.alpha = 255
        active.strokeWidth = thickness
        if (progress > 0f) {
            charged.reset()
            val phaseOffset = if (motionEnabled) phase.coerceIn(0f, 1f) * (Math.PI * 2.0) else 0.0
            appendScallopedSegment(
                charged,
                if (full) 0.0 else endpointGap,
                if (full) tau else (chargedSweep - endpointGap).coerceAtLeast(endpointGap),
                centerX, centerY, radius, waveAmount, lobes, innerSpacing, softness,
                phaseOffset, close = full
            )
            // No traveling white highlight: the charged wave shape itself animates,
            // while the remaining-charge track stays visually anchored.
            canvas.drawPath(charged, active)
        }

        drawBolt(canvas, centerX, centerY, unitPx, tint)
    }

    private fun shapedWave(angleFromTop: Double, lobes: Int, innerSpacing: Float, softness: Float): Float {
        val waveAngle = lobes * angleFromTop
        val baseWave = ((sin(waveAngle) - innerSpacing.toDouble() * sin(waveAngle * 3.0)) /
            (1.0 + innerSpacing)).toFloat()
        // Higher softness blends toward the naturally smooth sine contour.
        val exponent = 0.82f + 0.18f * softness
        return (if (baseWave < 0f) -1f else 1f) *
            abs(baseWave).toDouble().pow(exponent.toDouble()).toFloat()
    }

    private fun appendScallopedSegment(
        path: Path,
        startAngle: Double,
        endAngle: Double,
        centerX: Float,
        centerY: Float,
        radius: Float,
        waveAmount: Float,
        lobes: Int,
        innerSpacing: Float,
        softness: Float,
        phaseOffset: Double,
        close: Boolean
    ) {
        if (endAngle <= startAngle) return
        val span = endAngle - startAngle
        val sampleCount = max(24, (640.0 * span / (Math.PI * 2.0)).toInt())
        for (i in 0..sampleCount) {
            val angleFromTop = startAngle + span * i / sampleCount
            val wave = shapedWave(angleFromTop + phaseOffset, lobes, innerSpacing, softness)
            val r = radius * (1f + waveAmount * wave)
            val angle = angleFromTop - Math.PI / 2.0
            val x = centerX + kotlin.math.cos(angle).toFloat() * r
            val y = centerY + kotlin.math.sin(angle).toFloat() * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (close) path.close()
    }

    private fun drawBolt(canvas: Canvas, centerX: Float, centerY: Float, unitPx: Float, tint: Int) {
        val u = unitPx * 0.22f
        bolt.color = tint
        bolt.alpha = 255
        boltPath.reset()
        boltPath.moveTo(centerX + u * 0.18f, centerY - u)
        boltPath.lineTo(centerX - u * 0.55f, centerY + u * 0.12f)
        boltPath.lineTo(centerX - u * 0.05f, centerY + u * 0.12f)
        boltPath.lineTo(centerX - u * 0.18f, centerY + u)
        boltPath.lineTo(centerX + u * 0.58f, centerY - u * 0.16f)
        boltPath.lineTo(centerX + u * 0.08f, centerY - u * 0.16f)
        boltPath.close()
        canvas.drawPath(boltPath, bolt)
    }

}

/** Live Circular Wave settings preview, rendered through the same renderer as the pill. */
class CircularWaveChargePreviewView(context: Context) : View(context) {
    private val renderer = CircularWaveChargeRenderer(context)
    private var chargePercent = 50
    private var ringSizeDp = 48
    private var waveSpacingDp = 12
    private var thicknessDp = 3
    private var remainderThicknessDp = 2
    private var remainderColor = 0xFF777777.toInt()
    private var waveRemainderGapDp = 2
    private var cycleDurationMs = 6_980L
    private var waveHeightPercent = 9
    private var innerWaveSpacingPercent = 28
    private var edgeSoftnessPercent = 55
    private var tint = 0xFFFFFFFF.toInt()
    private var motionEnabled = true
    private var phase = 0f

    private val motionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedFraction
            invalidate()
        }
    }
    init {
        contentDescription = "Circular Wave preview at 50 percent, expanded and collapsed sizes"
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun setPreviewSurface(top: Int, bottom: Int, outline: Int) {
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(top, bottom)
        ).apply {
            cornerRadius = 22f * resources.displayMetrics.density
            setStroke((1f * resources.displayMetrics.density).toInt().coerceAtLeast(1), outline)
        }
    }

    fun updateSettings(
        ringSizeDp: Int,
        waveSpacingDp: Int,
        thicknessDp: Int,
        remainderThicknessDp: Int,
        remainderColor: Int,
        waveRemainderGapDp: Int,
        cycleDurationMs: Long,
        waveHeightPercent: Int,
        innerWaveSpacingPercent: Int,
        edgeSoftnessPercent: Int,
        tint: Int,
        motionEnabled: Boolean
    ) {
        val previousDuration = this.cycleDurationMs
        this.ringSizeDp = ringSizeDp.coerceIn(36, 80)
        this.waveSpacingDp = waveSpacingDp.coerceIn(3, 24)
        this.thicknessDp = thicknessDp.coerceIn(2, 10)
        this.remainderThicknessDp = remainderThicknessDp.coerceIn(1, 10)
        this.remainderColor = remainderColor
        this.waveRemainderGapDp = waveRemainderGapDp.coerceIn(0, 12)
        this.cycleDurationMs = cycleDurationMs.coerceIn(580L, 24_000L)
        this.waveHeightPercent = waveHeightPercent.coerceIn(2, 22)
        this.innerWaveSpacingPercent = innerWaveSpacingPercent.coerceIn(0, 70)
        this.edgeSoftnessPercent = edgeSoftnessPercent.coerceIn(0, 100)
        this.tint = tint
        this.motionEnabled = motionEnabled

        if (previousDuration != this.cycleDurationMs) {
            val currentPhase = phase
            motionAnimator.duration = this.cycleDurationMs
            if (motionAnimator.isStarted) {
                motionAnimator.cancel()
                motionAnimator.start()
                motionAnimator.currentPlayTime = (currentPhase * motionAnimator.duration).toLong()
            }
        }
        updateMotion()
        invalidate()
    }

    fun setPreviewTint(color: Int) {
        tint = color
        invalidate()
    }

    fun setPreviewChargePercent(percent: Int) {
        chargePercent = percent.coerceIn(0, 100)
        contentDescription = "Circular Wave preview at $chargePercent percent, expanded and collapsed sizes"
        updateMotion()
        invalidate()
    }

    private fun updateMotion() {
        // At 100%, the gap closes and the full wavy contour keeps moving.
        val shouldAnimate = motionEnabled && isAttachedToWindow && isShown &&
            windowVisibility == View.VISIBLE
        if (shouldAnimate) {
            if (!motionAnimator.isStarted) {
                motionAnimator.duration = cycleDurationMs
                motionAnimator.start()
            }
        } else {
            motionAnimator.cancel()
            if (!motionEnabled) {
                phase = 0f
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateMotion()
    }

    override fun onDetachedFromWindow() {
        motionAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateMotion()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        updateMotion()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        updateMotion()
        val density = resources.displayMetrics.density
        val expandedSize = ringSizeDp * density
        val compactSize = (ringSizeDp * 0.72f).toInt().coerceIn(26, 46) * density
        val centerY = height / 2f
        renderer.draw(
            canvas, width * 0.28f, centerY, expandedSize, chargePercent, tint,
            waveSpacingDp, thicknessDp, remainderThicknessDp, remainderColor, waveRemainderGapDp,
            waveHeightPercent, innerWaveSpacingPercent, edgeSoftnessPercent, phase,
            motionEnabled, ringSizeDp
        )
        renderer.draw(
            canvas, width * 0.72f, centerY, compactSize, chargePercent, tint,
            waveSpacingDp, thicknessDp, remainderThicknessDp, remainderColor, waveRemainderGapDp,
            waveHeightPercent, innerWaveSpacingPercent, edgeSoftnessPercent, phase,
            motionEnabled, ringSizeDp
        )
    }
}
