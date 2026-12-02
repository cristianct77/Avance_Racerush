package com.racerush.app.domain

import com.racerush.app.domain.model.Achievement
import com.racerush.app.domain.model.PlayerLevel
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.usecase.GameRules
import com.racerush.app.testutil.FakeUserRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {

    @Test
    fun `puntos de campeonato siguen la tabla F1`() {
        assertEquals(25, GameRules.pointsFor(1))
        assertEquals(8, GameRules.pointsFor(6))
        assertEquals(0, GameRules.pointsFor(7))
    }

    @Test
    fun `estrellas segun posicion`() {
        assertEquals(3, GameRules.stars(1))
        assertEquals(2, GameRules.stars(3))
        assertEquals(1, GameRules.stars(6))
    }

    @Test
    fun `recompensa de carrera rapida`() {
        val r = GameRules.rewards(position = 1, totalRacers = 6, coinsCollected = 12, mode = RaceMode.QUICK, newRecord = false)
        assertEquals(500 + 12 * GameRules.COIN_VALUE, r.coins)
        assertEquals(100 + 5 * 30 + 50, r.xp)
        assertEquals(0, r.championshipPoints)
    }

    @Test
    fun `campeonato multiplica monedas y da puntos`() {
        val quick = GameRules.rewards(2, 6, 0, RaceMode.QUICK, newRecord = true)
        val champ = GameRules.rewards(2, 6, 0, RaceMode.CHAMPIONSHIP, newRecord = true)
        assertEquals((quick.coins * 1.5f).toInt(), champ.coins)
        assertEquals(18, champ.championshipPoints)
    }

    @Test
    fun `clasificacion suma puntos de varias rondas`() {
        val rivals = listOf("A", "B", "C", "D", "E")
        val rounds = listOf(
            listOf("Yo", "A", "B", "C", "D", "E"),
            listOf("A", "Yo", "B", "C", "D", "E")
        )
        val table = GameRules.standings("Yo", rivals, rounds)
        assertEquals("Yo", table[0].driver)       // 25 + 18 = 43
        assertEquals(43, table[0].points)
        assertEquals("A", table[1].driver)        // 18 + 25 = 43, empate: el jugador va primero por regla de desempate
        assertEquals(43, table[1].points)
        assertTrue(table[0].isPlayer)
        assertEquals(6, table.size)
        assertEquals((1..6).toList(), table.map { it.position })
    }

    @Test
    fun `nivel sube cada 500 xp`() {
        assertEquals(1, PlayerLevel.levelFor(0))
        assertEquals(2, PlayerLevel.levelFor(500))
        assertEquals(250, PlayerLevel.progressInLevel(1250))
        assertEquals(PlayerLevel.MAX_LEVEL, PlayerLevel.levelFor(10_000_000))
    }

    @Test
    fun `logros recien desbloqueados`() {
        val before = FakeUserRepository.newProfile(1, "Yo", "yo@ud.co")
        val after = before.copy(racesPlayed = 1, wins = 1, podiums = 1)
        val unlocked = GameRules.newlyUnlocked(before, after)
        assertTrue(Achievement.FIRST_RACE in unlocked)
        assertTrue(Achievement.FIRST_WIN in unlocked)
        assertEquals(2, unlocked.size)
    }

    @Test
    fun `formato de tiempo`() {
        assertEquals("1:05.042", GameRules.formatTime(65_042))
    }
}
