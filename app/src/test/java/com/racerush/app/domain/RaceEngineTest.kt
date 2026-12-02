package com.racerush.app.domain

import com.racerush.app.data.catalog.StaticGameCatalog
import com.racerush.app.domain.game.ObstacleType
import com.racerush.app.domain.game.PickupType
import com.racerush.app.domain.game.RaceConfig
import com.racerush.app.domain.game.RaceEngine
import com.racerush.app.domain.game.RaceEvent
import com.racerush.app.domain.game.RaceInput
import com.racerush.app.domain.game.RacePhase
import com.racerush.app.domain.game.RaceSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class RaceEngineTest {

    private val catalog = StaticGameCatalog()
    private lateinit var config: RaceConfig

    @Before
    fun setUp() {
        config = RaceConfig(catalog.track(1), catalog.car(1), "Yo", catalog.rivalNames())
    }

    private fun RaceEngine.run(seconds: Float, input: RaceInput = RaceInput()): RaceSnapshot {
        var s = snapshot()
        var t = 0f
        while (t < seconds && s.phase != RacePhase.FINISHED) { s = update(1f / 60f, input); t += 1f / 60f }
        return s
    }

    @Test
    fun `la carrera empieza con cuenta regresiva de 3 segundos`() {
        val engine = RaceEngine(config, Random(1), emptyList(), emptyList())
        assertEquals(RacePhase.COUNTDOWN, engine.snapshot().phase)
        assertEquals(3, engine.snapshot().countdown)
        val s = engine.run(3.05f)
        assertEquals(RacePhase.RACING, s.phase)
    }

    @Test
    fun `el auto acelera hasta su velocidad maxima`() {
        val solo = config.copy(track = config.track.copy(curviness = 0f), rivalNames = emptyList())
        val engine = RaceEngine(solo, Random(1), emptyList(), emptyList())
        engine.run(3.1f)
        val s = engine.run(12f)
        assertEquals(catalog.car(1).maxSpeedKmh, s.speedKmh, 1f)
    }

    @Test
    fun `girar a la derecha mueve el carril a la derecha`() {
        val engine = RaceEngine(config.copy(track = config.track.copy(curviness = 0f)), Random(1), emptyList(), emptyList())
        engine.run(3.1f)
        val s = engine.run(0.3f, RaceInput(steer = 1f))
        assertTrue(s.playerLane > 0.3f)
    }

    @Test
    fun `el nitro supera la velocidad maxima normal`() {
        val engine = RaceEngine(config, Random(1), emptyList(), emptyList())
        engine.run(3.1f)
        engine.run(12f)
        val s = engine.run(0.8f, RaceInput(nitro = true))
        assertTrue(s.nitroActive || s.nitroCharge == 0f)
        assertTrue(s.speedKmh > catalog.car(1).maxSpeedKmh + 5f)
    }

    @Test
    fun `recoger una moneda suma al contador`() {
        val coin = RaceEngine.Pickup(distance = 30f, lane = 0f, type = PickupType.COIN)
        val engine = RaceEngine(config.copy(track = config.track.copy(curviness = 0f)), Random(1), listOf(coin), emptyList())
        var collected = false
        engine.run(3.1f)
        repeat(600) { if (RaceEvent.COIN in engine.update(1f / 60f, RaceInput()).events) collected = true }
        assertTrue(collected)
        assertEquals(1, engine.snapshot().coins)
    }

    @Test
    fun `chocar un cono reduce la velocidad`() {
        val cone = RaceEngine.Obstacle(distance = 150f, lane = 0f, type = ObstacleType.CONE)
        val engine = RaceEngine(config.copy(track = config.track.copy(curviness = 0f)), Random(1), emptyList(), listOf(cone))
        engine.run(3.1f)
        var before = 0f
        var crashed = false
        repeat(1200) {
            val prev = engine.snapshot().speedKmh
            val s = engine.update(1f / 60f, RaceInput())
            if (RaceEvent.CRASH in s.events && !crashed) { crashed = true; before = prev; assertTrue(s.speedKmh < before * 0.7f) }
        }
        assertTrue(crashed)
    }

    @Test
    fun `la carrera termina con un resultado coherente`() {
        val engine = RaceEngine(config, Random(42))
        val s = engine.run(400f, RaceInput())
        assertEquals(RacePhase.FINISHED, s.phase)
        assertNotNull(s.outcome)
        val outcome = s.outcome!!
        assertEquals(6, outcome.totalRacers)
        assertTrue(outcome.position in 1..6)
        assertEquals(6, outcome.finishingOrder.toSet().size)
        assertEquals("Yo", outcome.finishingOrder[outcome.position - 1])
        assertTrue(outcome.bestLapMs in 1..outcome.timeMs)
    }
}
