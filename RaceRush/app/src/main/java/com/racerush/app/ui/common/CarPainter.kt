package com.racerush.app.ui.common

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/**
 * Dibuja un auto de carreras visto desde arriba (apuntando hacia arriba de la pantalla).
 * Se reutiliza en la carrera y en el garaje para que el estilo sea el mismo.
 */
class CarPainter {
    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6101018.toInt() }
    private val wheel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0A0A.toInt() }
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF3B0.toInt() }
    private val tail = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF1744.toInt() }
    private val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt() }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
    private val flame = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    /**
     * @param cx centro horizontal, @param cy centro vertical, @param w ancho del auto.
     * @param nitro dibuja la llama del nitro, @param tilt inclinación en grados (al girar).
     */
    fun draw(canvas: Canvas, cx: Float, cy: Float, w: Float, color: Int, nitro: Boolean = false, tilt: Float = 0f, alpha: Int = 255) {
        val h = w * 1.9f
        body.color = color; body.alpha = alpha
        dark.color = darken(color); dark.alpha = alpha
        canvas.save()
        canvas.rotate(tilt, cx, cy)

        // Sombra
        r.set(cx - w / 2 + w * 0.08f, cy - h / 2 + w * 0.12f, cx + w / 2 + w * 0.08f, cy + h / 2 + w * 0.12f)
        canvas.drawRoundRect(r, w * 0.3f, w * 0.3f, shadow)

        // Llama del nitro
        if (nitro) {
            flame.color = 0xFF00E5FF.toInt()
            r.set(cx - w * 0.28f, cy + h / 2 - w * 0.05f, cx - w * 0.08f, cy + h / 2 + w * 0.55f)
            canvas.drawOval(r, flame)
            r.set(cx + w * 0.08f, cy + h / 2 - w * 0.05f, cx + w * 0.28f, cy + h / 2 + w * 0.55f)
            canvas.drawOval(r, flame)
            flame.color = 0xFFFFFFFF.toInt()
            r.set(cx - w * 0.23f, cy + h / 2, cx - w * 0.13f, cy + h / 2 + w * 0.3f)
            canvas.drawOval(r, flame)
            r.set(cx + w * 0.13f, cy + h / 2, cx + w * 0.23f, cy + h / 2 + w * 0.3f)
            canvas.drawOval(r, flame)
        }

        // Ruedas
        val ww = w * 0.2f; val wh = h * 0.2f
        for (sx in listOf(-1f, 1f)) for (sy in listOf(-0.3f, 0.3f)) {
            val wx = cx + sx * (w / 2 - ww * 0.15f)
            val wy = cy + sy * h
            r.set(wx - ww / 2, wy - wh / 2, wx + ww / 2, wy + wh / 2)
            canvas.drawRoundRect(r, ww * 0.3f, ww * 0.3f, wheel)
        }

        // Carrocería
        r.set(cx - w * 0.42f, cy - h / 2, cx + w * 0.42f, cy + h / 2)
        canvas.drawRoundRect(r, w * 0.35f, w * 0.35f, body)
        // Alerón trasero
        r.set(cx - w / 2, cy + h / 2 - h * 0.1f, cx + w / 2, cy + h / 2)
        canvas.drawRoundRect(r, w * 0.08f, w * 0.08f, dark)
        // Alerón delantero
        r.set(cx - w * 0.48f, cy - h / 2, cx + w * 0.48f, cy - h / 2 + h * 0.06f)
        canvas.drawRoundRect(r, w * 0.06f, w * 0.06f, dark)
        // Franja central
        r.set(cx - w * 0.07f, cy - h / 2 + h * 0.06f, cx + w * 0.07f, cy + h / 2 - h * 0.1f)
        canvas.drawRect(r, stripe)
        // Cabina
        r.set(cx - w * 0.26f, cy - h * 0.12f, cx + w * 0.26f, cy + h * 0.16f)
        canvas.drawRoundRect(r, w * 0.2f, w * 0.2f, glass)
        // Faros y luces traseras
        r.set(cx - w * 0.36f, cy - h / 2 + h * 0.07f, cx - w * 0.2f, cy - h / 2 + h * 0.12f)
        canvas.drawOval(r, light)
        r.set(cx + w * 0.2f, cy - h / 2 + h * 0.07f, cx + w * 0.36f, cy - h / 2 + h * 0.12f)
        canvas.drawOval(r, light)
        r.set(cx - w * 0.36f, cy + h / 2 - h * 0.16f, cx - w * 0.18f, cy + h / 2 - h * 0.12f)
        canvas.drawRect(r, tail)
        r.set(cx + w * 0.18f, cy + h / 2 - h * 0.16f, cx + w * 0.36f, cy + h / 2 - h * 0.12f)
        canvas.drawRect(r, tail)

        canvas.restore()
    }

    private fun darken(color: Int): Int = Color.rgb(
        (Color.red(color) * 0.55f).toInt(), (Color.green(color) * 0.55f).toInt(), (Color.blue(color) * 0.55f).toInt()
    )
}
