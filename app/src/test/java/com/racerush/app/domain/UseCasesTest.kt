package com.racerush.app.domain

import com.racerush.app.data.catalog.StaticGameCatalog
import com.racerush.app.domain.game.RaceOutcome
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.NotificationType
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.usecase.AuthResult
import com.racerush.app.domain.usecase.BuyCarUseCase
import com.racerush.app.domain.usecase.FinishRaceUseCase
import com.racerush.app.domain.usecase.JoinChampionshipUseCase
import com.racerush.app.domain.usecase.LoginUseCase
import com.racerush.app.domain.usecase.PurchaseResult
import com.racerush.app.domain.usecase.RegisterUseCase
import com.racerush.app.testutil.FakeChampionshipRepository
import com.racerush.app.testutil.FakeLeaderboardRepository
import com.racerush.app.testutil.FakeNotificationRepository
import com.racerush.app.testutil.FakeRaceResultRepository
import com.racerush.app.testutil.FakeUserRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UseCasesTest {

    private val catalog = StaticGameCatalog()
    private lateinit var users: FakeUserRepository
    private lateinit var results: FakeRaceResultRepository
    private lateinit var championships: FakeChampionshipRepository
    private lateinit var notifications: FakeNotificationRepository
    private lateinit var leaderboard: FakeLeaderboardRepository
    private lateinit var finishRace: FinishRaceUseCase

    @Before
    fun setUp() = runBlocking {
        users = FakeUserRepository()
        results = FakeRaceResultRepository()
        championships = FakeChampionshipRepository(catalog)
        notifications = FakeNotificationRepository()
        leaderboard = FakeLeaderboardRepository()
        finishRace = FinishRaceUseCase(users, results, championships, notifications, leaderboard, catalog) { 1000L }
        RegisterUseCase(users)("Cristian", "ccastrot@udistrital.edu.co", "racer123", "racer123")
        Unit
    }

    private fun outcome(position: Int, timeMs: Long = 90_000) = RaceOutcome(
        position = position, totalRacers = 6, timeMs = timeMs, bestLapMs = 29_000, coinsCollected = 10, crashes = 0,
        finishingOrder = (listOf("N. Reyes", "A. Díaz", "K. Osei", "L. Gómez", "M. Silva").toMutableList()
            .apply { add(position - 1, "Cristian") })
    )

    @Test
    fun `registro inicia sesion y no permite correos repetidos`() = runBlocking {
        assertEquals("Cristian", users.currentUser()?.name)
        val again = RegisterUseCase(users)("Otro", "CCASTROT@udistrital.edu.co", "racer123", "racer123")
        assertEquals(AuthResult.EmailTaken, again)
    }

    @Test
    fun `login con contrasena incorrecta falla`() = runBlocking {
        users.logout()
        val login = LoginUseCase(users)
        assertEquals(AuthResult.WrongCredentials, login("ccastrot@udistrital.edu.co", "otra123"))
        assertEquals(AuthResult.Success, login("ccastrot@udistrital.edu.co", "racer123"))
        assertTrue(login("", "") is AuthResult.Invalid)
    }

    @Test
    fun `terminar una carrera actualiza el perfil y guarda el historial`() = runBlocking {
        val summary = finishRace(outcome(1), trackId = 1, carId = 1, mode = RaceMode.QUICK)
        val user = users.currentUser()!!
        assertEquals(1, user.racesPlayed)
        assertEquals(1, user.wins)
        assertEquals(summary.rewards.coins, user.coins)
        assertEquals(1, results.saved.size)
        assertTrue(summary.newRecord)
        assertEquals(1, leaderboard.submitted.size)
        assertTrue(notifications.pushed.any { it.type == NotificationType.RACE_FINISHED })
    }

    @Test
    fun `un tiempo peor no es record`() = runBlocking {
        finishRace(outcome(2, timeMs = 80_000), 1, 1, RaceMode.QUICK)
        val second = finishRace(outcome(2, timeMs = 95_000), 1, 1, RaceMode.QUICK)
        assertFalse(second.newRecord)
        assertEquals(80_000L, second.previousBestMs)
    }

    @Test
    fun `campeonato completo con victorias otorga el titulo`() = runBlocking {
        val join = JoinChampionshipUseCase(users, championships, notifications) { 1L }
        assertTrue(join("Cristian", Difficulty.AMATEUR, acceptedRules = true).isValid)
        var last = finishRace(outcome(1), 1, 1, RaceMode.CHAMPIONSHIP)
        repeat(catalog.tracks().size - 1) { last = finishRace(outcome(1), 1, 1, RaceMode.CHAMPIONSHIP) }
        assertTrue(last.championshipFinished)
        assertEquals(1, last.standings.first { it.isPlayer }.position)
        assertEquals(1, users.currentUser()!!.championshipsWon)
        assertTrue(notifications.pushed.any { it.type == NotificationType.CHAMPIONSHIP_WON })
    }

    @Test
    fun `inscripcion exige alias y aceptar reglamento`() = runBlocking {
        val join = JoinChampionshipUseCase(users, championships, notifications) { 1L }
        val errors = join("", Difficulty.PRO, acceptedRules = false)
        assertFalse(errors.isValid)
        assertTrue(errors.rulesNotAccepted)
    }

    @Test
    fun `comprar un auto descuenta monedas`() = runBlocking {
        val buy = BuyCarUseCase(users, catalog, notifications) { 1L }
        assertEquals(PurchaseResult.NotEnoughCoins, buy(2))
        users.update(users.currentUser()!!.copy(coins = 2000))
        assertEquals(PurchaseResult.Success, buy(2))
        val user = users.currentUser()!!
        assertEquals(500, user.coins)
        assertTrue(2 in user.ownedCarIds)
        assertEquals(2, user.selectedCarId)
        assertEquals(PurchaseResult.AlreadyOwned, buy(2))
    }
}
