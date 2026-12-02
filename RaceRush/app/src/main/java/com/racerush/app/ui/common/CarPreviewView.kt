package com.racerush.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/** Vista animada del auto (menú y garaje): auto con brillo y líneas de pista en movimiento. */
class CarPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val painter = CarPainter()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private var carColor = 0xFFE10600.toInt()
    private var locked = false
    private var startTime = System.nanoTime()

    fun setCar(color: Int, isLocked: Boolean = false) {
        carColor = color
        locked = isLocked
        glow.shader = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w == 0f || h == 0f) return
        val t = (System.nanoTime() - startTime) / 1_000_000_000f

        if (glow.shader == null) {
            glow.shader = RadialGradient(w / 2, h / 2, min(w, h) * 0.6f,
                (carColor and 0x00FFFFFF) or 0x66000000, 0x00000000, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(w / 2, h / 2, min(w, h) * 0.6f, glow)

        // Líneas de velocidad desplazándose hacia abajo
        val gap = h / 5f
        val offset = (t * h * 1.4f) % gap
        for (lane in listOf(0.18f, 0.82f)) {
            var y = -gap + offset
            while (y < h) {
                canvas.drawRoundRect(w * lane - 3f, y, w * lane + 3f, y + gap * 0.5f, 3f, 3f, line)
                y += gap
            }
        }

        val carW = min(w * 0.28f, h * 0.42f)
        val bob = sin(t * 3f) * carW * 0.04f
        painter.draw(canvas, w / 2, h / 2 + bob, carW, carColor, nitro = !locked, alpha = if (locked) 110 else 255)
        postInvalidateOnAnimation()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        glow.shader = null
    }
}
