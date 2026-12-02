package com.racerush.app.domain.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Motor de la carrera (lógica pura, sin Android, probado con pruebas unitarias).
 *
 * Unidades: distancia en metros, velocidad en km/h, carril de -1 (borde izquierdo) a 1 (borde derecho)
 * relativo al centro de la vía. El ViewModel llama a [update] en cada cuadro con el tiempo transcurrido.
 */
class RaceEngine(
    private val config: RaceConfig,
    private val random: Random = Random.Default,
    pickups: List<Pickup>? = null,
    obstacles: List<Obstacle>? = null
) {
    class Pickup(val distance: Float, val lane: Float, val type: PickupType) { var taken = false }
    class Obstacle(val distance: Float, val lane: Float, val type: ObstacleType) { var hit = false }

    private class Rival(
        val name: String,
        val colorIndex: Int,
        var lane: Float,
        var targetLane: Float,
        var distance: Float,
        val pace: Float,
        var speed: Float = 0f,
        var laneTimer: Float = 0f,
        var crashTimer: Float = 0f,
        var finishTimeMs: Long = -1L
    )

    val geometry = TrackGeometry(config.track.curviness)
    private val car = config.car
    private val totalDistance = config.track.totalDistanceMeters
    private val lapLength = config.track.lapLengthMeters

    private val pickups: List<Pickup> = pickups ?: generatePickups()
    private val obstacles: List<Obstacle> = obstacles ?: generateObstacles()
    private val rivals: List<Rival> = createRivals()

    private var phase = RacePhase.COUNTDOWN
    private var countdownLeft = COUNTDOWN_SECONDS
    private var elapsedMs = 0L
    private var lapStartMs = 0L
    private var bestLapMs = 0L
    private var lap = 1

    private var speed = 0f
    private var lane = 0f
    private var distance = 0f
    private var nitroCharge = 0.5f
    private var nitroActive = false
    private var spinTimer = 0f
    private var crashTimer = 0f
    private var coins = 0
    private var crashes = 0
    private var position = rivals.size + 1
    private var outcome: RaceOutcome? = null
    private var time = 0f

    val totalRacers: Int get() = rivals.size + 1

    fun snapshot(events: Set<RaceEvent> = emptySet()): RaceSnapshot = RaceSnapshot(
        phase = phase,
        countdown = kotlin.math.ceil(countdownLeft).toInt().coerceAtLeast(0),
        elapsedMs = elapsedMs,
        lap = lap,
        totalLaps = config.track.laps,
        lapTimeMs = elapsedMs - lapStartMs,
        bestLapMs = bestLapMs,
        position = position,
        totalRacers = totalRacers,
        speedKmh = speed,
        nitroCharge = nitroCharge,
        nitroActive = nitroActive,
        playerLane = lane,
        playerDistance = distance,
        progress = (distance / totalDistance).coerceIn(0f, 1f),
        coins = coins,
        spinning = spinTimer > 0f,
        crashed = crashTimer > 0f,
        offRoad = abs(lane) > 1f,
        rivals = rivals.filter { it.distance - distance in VIEW_BEHIND..VIEW_AHEAD }
            .map { RivalSprite(it.name, it.lane, it.distance - distance, it.colorIndex) },
        pickups = this.pickups.filter { !it.taken && it.distance - distance in VIEW_BEHIND..VIEW_AHEAD }
            .map { PickupSprite(it.type, it.lane, it.distance - distance) },
        obstacles = this.obstacles.filter { it.distance - distance in VIEW_BEHIND..VIEW_AHEAD }
            .map { ObstacleSprite(it.type, it.lane, it.distance - distance) },
        events = events,
        outcome = outcome
    )

    /** Avanza la simulación [dtSeconds] segundos y devuelve el nuevo estado. */
    fun update(dtSeconds: Float, input: RaceInput): RaceSnapshot {
        val dt = dtSeconds.coerceIn(0f, MAX_DT)
        val events = mutableSetOf<RaceEvent>()
        when (phase) {
            RacePhase.COUNTDOWN -> updateCountdown(dt, events)
            RacePhase.RACING -> updateRace(dt, input, events)
            RacePhase.FINISHED -> Unit
        }
        return snapshot(events)
    }

    private fun updateCountdown(dt: Float, events: MutableSet<RaceEvent>) {
        val before = kotlin.math.ceil(countdownLeft).toInt()
        countdownLeft -= dt
        val after = kotlin.math.ceil(countdownLeft).toInt()
        if (countdownLeft <= 0f) {
            countdownLeft = 0f
            phase = RacePhase.RACING
            events += RaceEvent.GO
        } else if (after != before) {
            events += RaceEvent.COUNTDOWN_TICK
        }
    }

    private fun updateRace(dt: Float, input: RaceInput, events: MutableSet<RaceEvent>) {
        time += dt
        elapsedMs += (dt * 1000).toLong()
        spinTimer = max(0f, spinTimer - dt)
        crashTimer = max(0f, crashTimer - dt)

        // --- Nitro ---
        nitroActive = input.nitro && nitroCharge > 0f && crashTimer <= 0f
        nitroCharge = if (nitroActive) max(0f, nitroCharge - NITRO_DRAIN * dt)
        else min(1f, nitroCharge + NITRO_REGEN * dt)

        // --- Velocidad ---
        val offRoad = abs(lane) > 1f
        var target = car.maxSpeedKmh
        if (nitroActive) target *= 1.25f + car.boost * 0.0015f
        if (offRoad) target *= 0.55f
        if (crashTimer > 0f) target *= 0.6f
        val accel = car.accelerationKmhPerSec * (if (nitroActive) 1.8f else 1f)
        speed = if (speed < target) min(target, speed + accel * dt) else max(target, speed - 70f * dt)

        // --- Dirección y fuerza centrífuga en las curvas ---
        val step = speed / 3.6f * dt
        val curveShift = geometry.centerAt(distance + step) - geometry.centerAt(distance)
        val drift = 0.9f - car.grip * 0.006f
        val steerRate = 1.5f + car.grip * 0.012f
        val steer = if (spinTimer > 0f) sin(time * 22f) * 1.4f else input.steer.coerceIn(-1f, 1f)
        lane += steer * steerRate * dt - curveShift * drift
        lane = lane.coerceIn(-MAX_LANE, MAX_LANE)

        // --- Avance y vueltas ---
        distance += step
        val newLap = min(config.track.laps, (distance / lapLength).toInt() + 1)
        if (newLap > lap) {
            val lapMs = elapsedMs - lapStartMs
            bestLapMs = if (bestLapMs == 0L) lapMs else min(bestLapMs, lapMs)
            lapStartMs = elapsedMs
            lap = newLap
            events += RaceEvent.LAP
        }

        collectPickups(events)
        hitObstacles(events)
        updateRivals(dt, events)

        val newPosition = 1 + rivals.count { it.distance > distance }
        if (newPosition < position) events += RaceEvent.OVERTAKE
        position = newPosition

        if (distance >= totalDistance) finish(events)
    }

    private fun collectPickups(events: MutableSet<RaceEvent>) {
        pickups.forEach { p ->
            if (!p.taken && abs(p.distance - distance) < PICKUP_RADIUS_M && abs(p.lane - lane) < PICKUP_RADIUS_LANE) {
                p.taken = true
                when (p.type) {
                    PickupType.COIN -> { coins++; events += RaceEvent.COIN }
                    PickupType.NITRO -> { nitroCharge = min(1f, nitroCharge + 0.35f); events += RaceEvent.NITRO_PICKUP }
                }
            }
        }
    }

    private fun hitObstacles(events: MutableSet<RaceEvent>) {
        obstacles.forEach { o ->
            if (!o.hit && abs(o.distance - distance) < CAR_LENGTH_M / 2 && abs(o.lane - lane) < CAR_WIDTH_LANE) {
                o.hit = true
                when (o.type) {
                    ObstacleType.CONE -> crash(events)
                    ObstacleType.OIL -> { spinTimer = 1.0f; speed *= 0.8f; events += RaceEvent.OIL }
                }
            }
        }
    }

    private fun crash(events: MutableSet<RaceEvent>) {
        if (crashTimer > 0f) return
        crashTimer = 0.8f
        speed *= 0.55f
        crashes++
        events += RaceEvent.CRASH
    }

    private fun updateRivals(dt: Float, events: MutableSet<RaceEvent>) {
        rivals.forEach { r ->
            r.crashTimer = max(0f, r.crashTimer - dt)
            // Ritmo propio + pequeña variación + "rubber banding" para mantener la carrera reñida.
            val gap = r.distance - distance
            val band = when {
                gap > 140f -> 0.95f
                gap < -140f -> 1.07f
                else -> 1f
            }
            var target = BASE_RIVAL_SPEED * r.pace * band * (1f + 0.04f * sin(time * 0.8f + r.colorIndex))
            if (r.crashTimer > 0f) target *= 0.6f
            r.speed = if (r.speed < target) min(target, r.speed + RIVAL_ACCEL * dt) else max(target, r.speed - 60f * dt)

            // IA: esquiva obstáculos y cambia de carril cada cierto tiempo.
            r.laneTimer -= dt
            val danger = obstacles.any { !it.hit && it.distance - r.distance in 0f..28f && abs(it.lane - r.targetLane) < 0.4f }
            if (danger || r.laneTimer <= 0f) {
                r.targetLane = LANES.filter { candidate ->
                    obstacles.none { !it.hit && it.distance - r.distance in 0f..28f && abs(it.lane - candidate) < 0.4f }
                }.ifEmpty { LANES }.random(random)
                r.laneTimer = 2.5f + random.nextFloat() * 3f
            }
            r.lane += (r.targetLane - r.lane).coerceIn(-1.2f * dt, 1.2f * dt)
            r.distance += r.speed / 3.6f * dt
            if (r.finishTimeMs < 0 && r.distance >= totalDistance) r.finishTimeMs = elapsedMs

            // Choque con el jugador.
            if (abs(r.distance - distance) < CAR_LENGTH_M && abs(r.lane - lane) < CAR_WIDTH_LANE) {
                crash(events)
                r.crashTimer = 0.4f
                r.lane = (r.lane + if (r.lane >= lane) 0.25f else -0.25f).coerceIn(-0.9f, 0.9f)
            }
        }
    }

    private fun finish(events: MutableSet<RaceEvent>) {
        phase = RacePhase.FINISHED
        val lastLap = elapsedMs - lapStartMs
        bestLapMs = if (bestLapMs == 0L) lastLap else min(bestLapMs, lastLap)
        val finishedBefore = rivals.filter { it.finishTimeMs in 0..elapsedMs }.sortedBy { it.finishTimeMs }
        val others = rivals.filter { it !in finishedBefore }.sortedByDescending { it.distance }
        val order = finishedBefore.map { it.name } + config.playerName + others.map { it.name }
        position = finishedBefore.size + 1
        outcome = RaceOutcome(position, totalRacers, elapsedMs, bestLapMs, coins, crashes, order)
        events += RaceEvent.FINISHED
    }

    private fun createRivals(): List<Rival> {
        val names = config.rivalNames.take(RIVALS)
        return names.mapIndexed { i, name ->
            val pace = config.track.rivalPace * config.difficulty.paceMultiplier * (0.94f + random.nextFloat() * 0.09f)
            val startLane = if (i % 2 == 0) -0.5f else 0.5f
            Rival(name, i, startLane, startLane, GRID_GAP_M * (names.size - i), pace)
        }
    }

    private fun generatePickups(): List<Pickup> {
        val list = mutableListOf<Pickup>()
        var d = 70f
        while (d < totalDistance - 40f) {
            val lane = LANES.random(random)
            if (random.nextFloat() < 0.8f) {
                repeat(3) { k -> list += Pickup(d + k * 7f, lane, PickupType.COIN) }
            } else {
                list += Pickup(d, lane, PickupType.NITRO)
            }
            d += 55f + random.nextFloat() * 45f
        }
        return list
    }

    private fun generateObstacles(): List<Obstacle> {
        val list = mutableListOf<Obstacle>()
        val spacing = 160f / config.track.obstacleDensity.coerceAtLeast(0.1f)
        var d = 140f
        while (d < totalDistance - 60f) {
            // Evita poner un obstáculo encima de una moneda.
            val lane = LANES.random(random)
            if (pickups.none { abs(it.distance - d) < 10f && abs(it.lane - lane) < 0.4f }) {
                val type = if (random.nextFloat() < 0.65f) ObstacleType.CONE else ObstacleType.OIL
                list += Obstacle(d, lane, type)
            }
            d += spacing * (0.7f + random.nextFloat() * 0.6f)
        }
        return list
    }

    companion object {
        const val RIVALS = 5
        const val COUNTDOWN_SECONDS = 3f
        const val MAX_DT = 0.05f
        const val MAX_LANE = 1.3f
        const val VIEW_BEHIND = -25f
        const val VIEW_AHEAD = 140f
        const val CAR_LENGTH_M = 4.5f
        const val CAR_WIDTH_LANE = 0.32f
        const val PICKUP_RADIUS_M = 3f
        const val PICKUP_RADIUS_LANE = 0.3f
        const val NITRO_DRAIN = 0.4f
        const val NITRO_REGEN = 0.03f
        const val BASE_RIVAL_SPEED = 205f
        const val RIVAL_ACCEL = 38f
        const val GRID_GAP_M = 9f
        val LANES = listOf(-0.62f, 0f, 0.62f)
    }
}
