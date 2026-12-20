package com.motionx.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.View

class SkeletonPreviewView(context: Context) : View(context) {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(76, 220, 190)
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 119, 143)
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }
    private var points: List<MotionPoint> = emptyList()

    fun setFrame(frame: MotionFrame?) {
        points = frame?.points ?: emptyList()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(15, 22, 34))
        if (points.size < 33) {
            canvas.drawText("POSE PREVIEW", width / 2f, height / 2f, mutedPaint)
            canvas.drawText("Import a video to detect movement", width / 2f, height / 2f + 48f, mutedPaint.apply { textSize = 22f })
            mutedPaint.textSize = 34f
            return
        }

        val scale = minOf(width * 0.82f, height * 0.86f)
        val offsetX = (width - scale) / 2f
        val offsetY = (height - scale) / 2f
        fun px(i: Int) = offsetX + points[i].imageX.coerceIn(0f, 1f) * scale
        fun py(i: Int) = offsetY + points[i].imageY.coerceIn(0f, 1f) * scale

        val links = arrayOf(
            intArrayOf(11,12), intArrayOf(11,13), intArrayOf(13,15),
            intArrayOf(12,14), intArrayOf(14,16), intArrayOf(11,23),
            intArrayOf(12,24), intArrayOf(23,24), intArrayOf(23,25),
            intArrayOf(25,27), intArrayOf(27,29), intArrayOf(29,31),
            intArrayOf(24,26), intArrayOf(26,28), intArrayOf(28,30),
            intArrayOf(30,32), intArrayOf(0,11), intArrayOf(0,12)
        )
        links.forEach { link ->
            val a = points[link[0]]
            val b = points[link[1]]
            if (a.visibility > 0.35f && b.visibility > 0.35f) {
                canvas.drawLine(px(link[0]), py(link[0]), px(link[1]), py(link[1]), linePaint)
            }
        }
        points.forEachIndexed { index, point ->
            if (point.visibility > 0.35f && index in listOf(0,11,12,13,14,15,16,23,24,25,26,27,28)) {
                canvas.drawCircle(px(index), py(index), 7f, pointPaint)
            }
        }
    }
}
