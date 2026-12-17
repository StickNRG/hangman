
package com.example.hangman

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class HangmanView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var errors: Int = 0
        set(value) {
            field = value.coerceIn(0, 7)
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        val baseX = w * 0.15f
        val baseY = h * 0.88f
        val beamX = w * 0.65f
        val topY = h * 0.12f
        val ropeBottom = h * 0.30f

        // 1. Основание
        if (errors >= 1) {
            canvas.drawLine(baseX, baseY, w * 0.55f, baseY, paint)
        }

        // 2. Стойка
        if (errors >= 2) {
            canvas.drawLine(baseX + 25f, baseY, baseX + 25f, topY, paint)
        }

        // 3. Перекладина и верёвка
        if (errors >= 3) {
            canvas.drawLine(baseX + 25f, topY, beamX, topY, paint)
            canvas.drawLine(beamX, topY, beamX, ropeBottom, paint)
        }

        val radius = w * 0.075f
        val headY = ropeBottom + radius

        // 4. Голова
        if (errors >= 4) {
            canvas.drawCircle(beamX, headY, radius, paint)
        }

        val bodyTop = headY + radius
        val bodyBottom = h * 0.65f

        // 5. Туловище
        if (errors >= 5) {
            canvas.drawLine(beamX, bodyTop, beamX, bodyBottom, paint)
        }

        // 6. Руки
        if (errors >= 6) {
            canvas.drawLine(
                beamX, bodyTop + 15f,
                beamX - 45f, bodyTop + 55f, paint
            )
            canvas.drawLine(
                beamX, bodyTop + 15f,
                beamX + 45f, bodyTop + 55f, paint
            )
        }

        // 7. Ноги
        if (errors >= 7) {
            canvas.drawLine(
                beamX, bodyBottom,
                beamX - 45f, bodyBottom + 55f, paint
            )
            canvas.drawLine(
                beamX, bodyBottom,
                beamX + 45f, bodyBottom + 55f, paint
            )
        }
    }
}
