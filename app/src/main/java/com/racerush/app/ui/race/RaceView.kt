package com.racerush.app.ui.race

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import com.racerush.app.domain.game.ObstacleType
import com.racerush.app.domain.game.PickupType
import com.racerush.app.domain.game.RaceEvent
import com.racerush.app.domain.game.RaceSnapshot
import com.racerush.app.domain.game.TrackGeometry
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.model.TrackTheme
import com.racerush.app.ui.common.CarPainter
import com.racerush.app.ui.common.TrackStyle
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lienzo del juego. Usa [Choreographer] para pedir un cuadro por cada refresco de pantalla
 * (60/90/120 Hz) y notifica a [onFrame] el tiempo transcurrido; luego dibuja el [RaceSnapshot]
 * con Canvas: escenario temático, vía con curvas, objetos, rivales y el auto del jugador.
 */
class RaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    /** Se invoca en cada cuadro con los segundos transcurridos. */
    var onFrame: ((Float) -> Unit)? = null

    private var running = false
    private var lastFrameNanos = 0L
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            val dt = if (lastFrameNanos == 0L) 0f else (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
            lastFrameNanos = frameTimeNanos
            onFrame?.invoke(dt)
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private var snapshot: RaceSnapshot? = null
    private var geometry: TrackGeometry? = null
    private var track: Track? = null
    private var style: TrackStyle = TrackStyle.of(TrackTheme.DESERT)
    private var playerColor = 0xFFE10600.toInt()
    private val rivalColors = intArrayOf(0xFFFFC20E.toInt(), 0xFF2F6BFF.toInt(), 0xFF00C853.toInt(), 0xFFFF7A1A.toInt(), 0xFFE0E0E0.toInt())

    private val carPainter = CarPainter()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private var shake = 0f
    private var lastLane = 0f
    private var tilt = 0f
    private var time = 0f

    fun setup(track: Track, geometry: TrackGeometry, playerColor: Int) {
        this.track = track
        this.geometry = geometry
        this.style = TrackStyle.of(track.theme)
        this.playerColor = playerColor
        invalidate()
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    fun render(s: RaceSnapshot, dt: Float) {
        snapshot = s
        time += dt
        if (RaceEvent.CRASH in s.events) shake = 1f
        shake = (shake - dt * 2.5f).coerceAtLeast(0f)
        val laneDelta = s.playerLane - lastLane
        lastLane = s.playerLane
        tilt = tilt * 0.8f + (laneDelta * 900f).coerceIn(-12f, 12f) * 0.2f
        invalidate()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = snapshot ?: return
        val geo = geometry ?: return
        val w = width.toFloat(); val h = height.toFloat()
        if (w == 0f || h == 0f) return

        val playerY = h * PLAYER_Y
        val ppm = playerY / METERS_AHEAD
        val half = w * ROAD_HALF
        val baseCenter = geo.centerAt(s.playerDistance)
        fun centerX(d: Float) = w / 2 + (geo.centerAt(d) - baseCenter) * half - s.playerLane * half * CAMERA_FOLLOW
        fun yOf(rel: Float) = playerY - rel * ppm

        canvas.save()
        if (shake > 0f) canvas.translate((Random.nextFloat() - 0.5f) * 26f * shake, (Random.nextFloat() - 0.5f) * 18f * shake)

        // --- Suelo con franjas que dan sensación de velocidad ---
        canvas.drawColor(style.ground)
        paint.color = style.groundAlt
        val bandLen = 12f
        var y = 0f
        while (y < h) {
            val d = s.playerDistance + (playerY - y) / ppm
            if (floor(d / bandLen).toInt() % 2 == 0) canvas.drawRect(0f, y, w, y + STRIP, paint)
            y += STRIP
        }

        // --- Vía por franjas horizontales (permite dibujar las curvas) ---
        y = 0f
        val rumble = half * 0.09f
        while (y < h) {
            val d = s.playerDistance + (playerY - (y + STRIP / 2)) / ppm
            val cx = centerX(d)
            paint.color = style.asphalt
            canvas.drawRect(cx - half, y, cx + half, y + STRIP + 1, paint)
            paint.color = if (floor(d / 4f).toInt() % 2 == 0) style.rumbleA else style.rumbleB
            canvas.drawRect(cx - half - rumble, y, cx - half, y + STRIP + 1, paint)
            canvas.drawRect(cx + half, y, cx + half + rumble, y + STRIP + 1, paint)
            if (floor(d / 6f).toInt() % 2 == 0) {
                paint.color = 0x99FFFFFF.toInt()
                val lw = w * 0.007f
                canvas.drawRect(cx - half * 0.31f - lw, y, cx - half * 0.31f + lw, y + STRIP + 1, paint)
                canvas.drawRect(cx + half * 0.31f - lw, y, cx + half * 0.31f + lw, y + STRIP + 1, paint)
            }
            y += STRIP
        }

        drawStartLines(canvas, s, ::centerX, ::yOf, half)
        drawDecor(canvas, s, ::centerX, ::yOf, half, w)

        // --- Obstáculos y objetos ---
        s.obstacles.forEach { o ->
            val ox = centerX(s.playerDistance + o.relativeMeters) + o.lane * half
            val oy = yOf(o.relativeMeters)
            val size = half * 0.16f
            when (o.type) {
                ObstacleType.CONE -> {
                    paint.color = 0xFFFF7A1A.toInt()
                    path.reset()
                    path.moveTo(ox, oy - size); path.lineTo(ox + size * 0.75f, oy + size * 0.7f); path.lineTo(ox - size * 0.75f, oy + size * 0.7f); path.close()
                    canvas.drawPath(path, paint)
                    paint.color = 0xFFFFFFFF.toInt()
                    canvas.drawRect(ox - size * 0.38f, oy, ox + size * 0.38f, oy + size * 0.18f, paint)
                }
                ObstacleType.OIL -> {
                    paint.color = 0xE6101010.toInt()
                    rect.set(ox - size * 1.3f, oy - size * 0.7f, ox + size * 1.3f, oy + size * 0.7f)
                    canvas.drawOval(rect, paint)
                    paint.color = 0x55B388FF
                    rect.set(ox - size * 0.6f, oy - size * 0.35f, ox + size * 0.2f, oy)
                    canvas.drawOval(rect, paint)
                }
            }
        }
        s.pickups.forEach { p ->
            val px = centerX(s.playerDistance + p.relativeMeters) + p.lane * half
            val py = yOf(p.relativeMeters)
            val size = half * 0.11f
            when (p.type) {
                PickupType.COIN -> {
                    val spin = abs(sin(time * 5f + p.relativeMeters * 0.1f)).coerceAtLeast(0.25f)
                    paint.color = 0xFFB8860B.toInt()
                    rect.set(px - size * spin, py - size, px + size * spin, py + size)
                    canvas.drawOval(rect, paint)
                    paint.color = 0xFFFFD54F.toInt()
                    rect.set(px - size * spin * 0.78f, py - size * 0.78f, px + size * spin * 0.78f, py + size * 0.78f)
                    canvas.drawOval(rect, paint)
                }
                PickupType.NITRO -> {
                    paint.color = 0x5500E5FF
                    canvas.drawCircle(px, py, size * 1.9f, paint)
                    paint.color = 0xFF00E5FF.toInt()
                    rect.set(px - size * 0.7f, py - size * 1.3f, px + size * 0.7f, py + size * 1.3f)
                    canvas.drawRoundRect(rect, size * 0.6f, size * 0.6f, paint)
                    paint.color = 0xFFFFFFFF.toInt()
                    rect.set(px - size * 0.2f, py - size * 0.8f, px + size * 0.2f, py + size * 0.8f)
                    canvas.drawRoundRect(rect, size * 0.2f, size * 0.2f, paint)
                }
            }
        }

        // --- Rivales ---
        val carW = half * 0.3f
        s.rivals.sortedByDescending { it.relativeMeters }.forEach { r ->
            val rx = centerX(s.playerDistance + r.relativeMeters) + r.lane * half
            carPainter.draw(canvas, rx, yOf(r.relativeMeters), carW, rivalColors[r.colorIndex % rivalColors.size])
        }

        // --- Jugador ---
        val px = centerX(s.playerDistance) + s.playerLane * half
        val blink = s.crashed && ((time * 12).toInt() % 2 == 0)
        val spinTilt = if (s.spinning) sin(time * 30f) * 25f else tilt
        carPainter.draw(canvas, px, playerY, carW, playerColor, nitro = s.nitroActive, tilt = spinTilt, alpha = if (blink) 120 else 255)

        // --- Líneas de velocidad con nitro ---
        if (s.nitroActive) {
            paint.color = 0x66FFFFFF
            val gap = h / 7f
            val off = (time * h * 3f) % gap
            for (lx in floatArrayOf(w * 0.06f, w * 0.94f, w * 0.14f, w * 0.86f)) {
                var ly = -gap + off + (lx % 37f)
                while (ly < h) { canvas.drawRect(lx - 2f, ly, lx + 2f, ly + gap * 0.45f, paint); ly += gap }
            }
        }
        canvas.restore()
    }

    private fun drawStartLines(canvas: Canvas, s: RaceSnapshot, centerX: (Float) -> Float, yOf: (Float) -> Float, half: Float) {
        val t = track ?: return
        for (lap in 0..t.laps) {
            val d = lap * t.lapLengthMeters
            val rel = d - s.playerDistance
            if (rel !in -30f..METERS_AHEAD) continue
            val cx = centerX(d)
            val ly = yOf(rel)
            val squares = 10
            val size = 2 * half / squares
            for (row in 0 until 2) for (i in 0 until squares) {
                paint.color = if ((i + row) % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF111111.toInt()
                canvas.drawRect(cx - half + i * size, ly + row * size * 0.5f, cx - half + (i + 1) * size, ly + (row + 1) * size * 0.5f, paint)
            }
        }
    }

    /** Decoración lateral según el tema de la pista. */
    private fun drawDecor(canvas: Canvas, s: RaceSnapshot, centerX: (Float) -> Float, yOf: (Float) -> Float, half: Float, w: Float) {
        val spacing = 26f
        var d = floor((s.playerDistance - 30f) / spacing) * spacing
        while (d < s.playerDistance + METERS_AHEAD) {
            val rel = d - s.playerDistance
            val cy = yOf(rel)
            val cx = centerX(d)
            val seed = (d / spacing).toInt()
            for (side in intArrayOf(-1, 1)) {
                val offset = half * (1.3f + ((seed * 7 + side * 3) and 3) * 0.12f)
                val x = cx + side * offset
                if (x < -60f || x > w + 60f) continue
                when (track?.theme ?: TrackTheme.DESERT) {
                    TrackTheme.DESERT -> drawCactus(canvas, x, cy, half * 0.09f, seed)
                    TrackTheme.CITY -> drawBuilding(canvas, x, cy, side, half, w, seed)
                    TrackTheme.MOUNTAIN -> drawPine(canvas, x, cy, half * 0.16f)
                    TrackTheme.NIGHT -> drawNeonPost(canvas, x, cy, half * 0.05f, seed)
                }
            }
            d += spacing
        }
    }

    private fun drawCactus(canvas: Canvas, x: Float, y: Float, s: Float, seed: Int) {
        if (seed % 3 == 0) {
            paint.color = style.decorAlt
            canvas.drawCircle(x, y, s * 1.3f, paint)
            return
        }
        paint.color = style.decor
        rect.set(x - s * 0.5f, y - s * 2f, x + s * 0.5f, y + s * 2f); canvas.drawRoundRect(rect, s, s, paint)
        rect.set(x - s * 1.6f, y - s * 1.2f, x - s * 0.4f, y - s * 0.6f); canvas.drawRoundRect(rect, s, s, paint)
        rect.set(x + s * 0.4f, y - s * 0.4f, x + s * 1.5f, y + s * 0.2f); canvas.drawRoundRect(rect, s, s, paint)
    }

    private fun drawBuilding(canvas: Canvas, x: Float, y: Float, side: Int, half: Float, w: Float, seed: Int) {
        val depth = half * (0.5f + (seed and 3) * 0.15f)
        val left = if (side < 0) 0f else x
        val right = if (side < 0) x else w
        paint.color = style.decor
        canvas.drawRect(left, y - depth * 0.5f, right, y + depth * 0.5f, paint)
        paint.color = style.decorAlt
        var wx = left + 10f
        while (wx < right - 10f) {
            if (((wx.toInt() / 18) + seed) % 3 != 0) canvas.drawRect(wx, y - depth * 0.3f, wx + 8f, y - depth * 0.3f + 8f, paint)
            wx += 22f
        }
    }

    private fun drawPine(canvas: Canvas, x: Float, y: Float, s: Float) {
        paint.color = 0x33000000
        canvas.drawCircle(x + s * 0.2f, y + s * 0.2f, s, paint)
        paint.color = style.decor
        path.reset()
        for (i in 0 until 8) {
            val angle = i * Math.PI.toFloat() / 4f
            val r = if (i % 2 == 0) s else s * 0.55f
            val px = x + r * kotlin.math.cos(angle); val py = y + r * sin(angle)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawNeonPost(canvas: Canvas, x: Float, y: Float, s: Float, seed: Int) {
        val color = if (seed % 2 == 0) style.decor else style.decorAlt
        paint.color = (color and 0x00FFFFFF) or 0x44000000
        canvas.drawCircle(x, y, s * 3.2f, paint)
        paint.color = color
        canvas.drawCircle(x, y, s, paint)
    }

    private companion object {
        const val PLAYER_Y = 0.74f
        const val METERS_AHEAD = 110f
        const val ROAD_HALF = 0.36f
        const val CAMERA_FOLLOW = 0.25f
        const val STRIP = 10f
    }
}
