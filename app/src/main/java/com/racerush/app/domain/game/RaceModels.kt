package com.racerush.app.domain.game

import com.racerush.app.domain.model.Car
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.Track

/** Entrada del jugador en cada cuadro: dirección (-1 izquierda .. 1 derecha) y nitro. */
data class RaceInput(val steer: Float = 0f, val nitro: Boolean = false)

enum class RacePhase { COUNTDOWN, RACING, FINISHED }

/** Eventos que ocurren en un cuadro (la UI los usa para sonido, vibración y mensajes). */
enum class RaceEvent { COUNTDOWN_TICK, GO, COIN, NITRO_PICKUP, CRASH, OIL, LAP, OVERTAKE, FINISHED }

enum class PickupType { COIN, NITRO }
enum class ObstacleType { CONE, OIL }

data class RaceConfig(
    val track: Track,
    val car: Car,
    val playerName: String,
    val rivalNames: List<String>,
    val difficulty: Difficulty = Difficulty.PRO
)

/** Objetos visibles en pantalla, con distancia relativa al jugador (en metros). */
data class RivalSprite(val name: String, val lane: Float, val relativeMeters: Float, val colorIndex: Int)
data class PickupSprite(val type: PickupType, val lane: Float, val relativeMeters: Float)
data class ObstacleSprite(val type: ObstacleType, val lane: Float, val relativeMeters: Float)

/** Resultado final de la carrera. */
data class RaceOutcome(
    val position: Int,
    val totalRacers: Int,
    val timeMs: Long,
    val bestLapMs: Long,
    val coinsCollected: Int,
    val crashes: Int,
    val finishingOrder: List<String>
)

/** Estado inmutable de un cuadro: es lo único que la vista necesita para dibujar. */
data class RaceSnapshot(
    val phase: RacePhase,
    val countdown: Int,
    val elapsedMs: Long,
    val lap: Int,
    val totalLaps: Int,
    val lapTimeMs: Long,
    val bestLapMs: Long,
    val position: Int,
    val totalRacers: Int,
    val speedKmh: Float,
    val nitroCharge: Float,
    val nitroActive: Boolean,
    val playerLane: Float,
    val playerDistance: Float,
    val progress: Float,
    val coins: Int,
    val spinning: Boolean,
    val crashed: Boolean,
    val offRoad: Boolean,
    val rivals: List<RivalSprite>,
    val pickups: List<PickupSprite>,
    val obstacles: List<ObstacleSprite>,
    val events: Set<RaceEvent>,
    val outcome: RaceOutcome?
)

/**
 * Geometría de la pista: desplazamiento horizontal del centro de la vía (en "anchos medios"
 * de vía) según la distancia recorrida. Dos senos superpuestos generan curvas suaves.
 */
class TrackGeometry(private val curviness: Float) {
    fun centerAt(distance: Float): Float {
        val a = kotlin.math.sin(distance * TWO_PI / 420f)
        val b = kotlin.math.sin(distance * TWO_PI / 170f + 1.3f)
        return curviness * (1.1f * a + 0.45f * b)
    }

    private companion object { const val TWO_PI = 6.2831855f }
}
