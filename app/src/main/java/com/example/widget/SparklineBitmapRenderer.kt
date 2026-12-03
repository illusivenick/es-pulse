package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.example.data.FuturesQuoteSnapshot

object SparklineBitmapRenderer {

    private const val WIDTH_PX = 340
    private const val HEIGHT_PX = 104

    private val COLOR_POSITIVE = Color.parseColor("#10B981")
    private val COLOR_POSITIVE_FILL_TOP = Color.parseColor("#4D10B981")
    private val COLOR_POSITIVE_FILL_BOTTOM = Color.parseColor("#0010B981")

    private val COLOR_NEGATIVE = Color.parseColor("#EF4444")
    private val COLOR_NEGATIVE_FILL_TOP = Color.parseColor("#4DEF4444")
    private val COLOR_NEGATIVE_FILL_BOTTOM = Color.parseColor("#00EF4444")

    private val COLOR_NEUTRAL = Color.parseColor("#94A3B8")
    private val COLOR_NEUTRAL_FILL_TOP = Color.parseColor("#3894A3B8")
    private val COLOR_NEUTRAL_FILL_BOTTOM = Color.parseColor("#0094A3B8")

    private val COLOR_BASELINE = Color.parseColor("#64748B")
    private val COLOR_GRID = Color.parseColor("#1E293B")

    fun render(snapshot: FuturesQuoteSnapshot): Bitmap? {
        val points = snapshot.intradayPoints
        if (points.size < 2) return null

        val bitmap = Bitmap.createBitmap(WIDTH_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padLeft = 8f
        val padRight = 14f
        val padTop = 10f
        val padBottom = 10f
        val drawWidth = WIDTH_PX - padLeft - padRight
        val drawHeight = HEIGHT_PX - padTop - padBottom

        val prices = points.map { it.price }
        val minVal = minOf(prices.min(), snapshot.previousClose)
        val maxVal = maxOf(prices.max(), snapshot.previousClose)
        val rawSpan = maxVal - minVal
        val span = if (rawSpan < 0.25) 1.0 else rawSpan * 1.12
        val mid = (maxVal + minVal) / 2.0
        val lowBound = mid - span / 2.0
        val highBound = mid + span / 2.0

        fun yFor(price: Double): Float {
            val normalized = ((price - lowBound) / (highBound - lowBound)).toFloat()
            return (padTop + drawHeight * (1f - normalized)).coerceIn(padTop, padTop + drawHeight)
        }

        // Subtle mid horizontal grid hairline
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_GRID
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(padLeft, padTop + drawHeight * 0.5f, WIDTH_PX - padRight, padTop + drawHeight * 0.5f, gridPaint)

        // Dashed prior-day close baseline
        val baselineY = yFor(snapshot.previousClose)
        val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BASELINE
            strokeWidth = 2f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        canvas.drawLine(padLeft, baselineY, WIDTH_PX - padRight, baselineY, baselinePaint)

        val lineColor = when {
            snapshot.isPositive -> COLOR_POSITIVE
            snapshot.isNegative -> COLOR_NEGATIVE
            else -> COLOR_NEUTRAL
        }
        val fillTopColor = when {
            snapshot.isPositive -> COLOR_POSITIVE_FILL_TOP
            snapshot.isNegative -> COLOR_NEGATIVE_FILL_TOP
            else -> COLOR_NEUTRAL_FILL_TOP
        }
        val fillBottomColor = when {
            snapshot.isPositive -> COLOR_POSITIVE_FILL_BOTTOM
            snapshot.isNegative -> COLOR_NEGATIVE_FILL_BOTTOM
            else -> COLOR_NEUTRAL_FILL_BOTTOM
        }

        val linePath = Path()
        val fillPath = Path()
        val stepX = drawWidth / (points.size - 1).coerceAtLeast(1)

        var lastX = padLeft
        var lastY = yFor(points.first().price)

        points.forEachIndexed { index, sample ->
            val x = padLeft + index * stepX
            val y = yFor(sample.price)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, padTop + drawHeight)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        fillPath.lineTo(lastX, padTop + drawHeight)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                padTop,
                0f,
                padTop + drawHeight,
                fillTopColor,
                fillBottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(fillPath, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            strokeWidth = 3.2f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(linePath, strokePaint)

        // Glowing terminal pulse dot at the latest price
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillTopColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(lastX, lastY, 8f, haloPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lineColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(lastX, lastY, 4f, dotPaint)

        return bitmap
    }
}
