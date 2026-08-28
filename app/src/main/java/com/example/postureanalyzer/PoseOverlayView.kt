package com.example.postureanalyzer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import android.view.View
import java.util.Locale

class PoseOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var points: List<PointF> = emptyList()
    private var imageWidth: Int = 0
    private var imageHeight: Int = 0
    private var metrics: PostureMetrics? = null

    private val dotPaint = Paint().apply {
        color = Color.CYAN
        style = Paint.Style.FILL
        strokeWidth = 8f
        isAntiAlias = true
    }

    private val linePaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.YELLOW
        textSize = 45f
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    fun setResults(points: List<PointF>, imageWidth: Int, imageHeight: Int, metrics: PostureMetrics) {
        this.points = points
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        this.metrics = metrics
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentMetrics = metrics
        if (points.isEmpty() || (imageWidth == 0) || (imageHeight == 0) || (currentMetrics == null)) return

        val scale = maxOf(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        val offsetX = (width - imageWidth * scale) / 2f
        val offsetY = (height - imageHeight * scale) / 2f

        // Desenhar métricas
        val shoulderText = currentMetrics.shoulderAngle?.let { String.format(Locale.US, "%.1f°", it) } ?: "N/A"
        val hipText = currentMetrics.hipAngle?.let { String.format(Locale.US, "%.1f°", it) } ?: "N/A"
        val trunkText = currentMetrics.trunkAngle?.let { String.format(Locale.US, "%.1f°", it) } ?: "N/A"
        val headText = currentMetrics.headTilt?.let { String.format(Locale.US, "%.1f°", it) } ?: "N/A"

        canvas.drawText("Inclinação Ombros: $shoulderText", 50f, 80f, textPaint)
        canvas.drawText("Inclinação Quadril: $hipText", 50f, 140f, textPaint)
        canvas.drawText("Inclinação Tronco: $trunkText", 50f, 200f, textPaint)
        canvas.drawText("Inclinação Cabeça: $headText", 50f, 260f, textPaint)

        // Desenhar pontos
        points.forEach { point ->
            val x = point.x * scale + offsetX
            val y = point.y * scale + offsetY
            canvas.drawCircle(x, y, 10f, dotPaint)
        }
    }
}
