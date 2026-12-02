package com.racerush.app.domain.usecase

import com.racerush.app.domain.game.RaceOutcome
import com.racerush.app.domain.model.Achievement
import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.LeaderboardEntry
import com.racerush.app.domain.model.NotificationType
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.model.RaceResult
import com.racerush.app.domain.model.RaceRewards
import com.racerush.app.domain.model.Standing
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.LeaderboardRepository
import com.racerush.app.domain.repository.NotificationRepository
import com.racerush.app.domain.repository.RaceResultRepository
import com.racerush.app.domain.repository.UserRepository

/** Resumen que muestra la pantalla de resultados. */
data class RaceSummary(
    val outcome: RaceOutcome,
    val trackId: Int,
    val mode: RaceMode,
    val rewards: RaceRewards,
    val newRecord: Boolean,
    val previousBestMs: Long?,
    val levelBefore: Int,
    val levelAfter: Int,
    val newAchievements: List<Achievement>,
    val standings: List<Standing>,
    val championshipFinished: Boolean
)

/**
 * Cierra una carrera: calcula recompensas, actualiza el perfil, guarda el historial,
 * registra la ronda del campeonato, publica el tiempo en la tabla y genera notificaciones.
 */
class FinishRaceUseCase(
    private val users: UserRepository,
    private val results: RaceResultRepository,
    private val championships: ChampionshipRepository,
    private val notifications: NotificationRepository,
    private val leaderboard: LeaderboardRepository,
    private val catalog: GameCatalogRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    suspend operator fun invoke(outcome: RaceOutcome, trackId: Int, carId: Int, mode: RaceMode): RaceSummary {
        val user = requireNotNull(users.currentUser()) { "No hay sesión activa" }
        val track = catalog.track(trackId)
        val previousBest = results.bestTime(user.id, trackId)
        val newRecord = previousBest == null || outcome.timeMs < previousBest
        val rewards = GameRules.rewards(outcome.position, outcome.totalRacers, outcome.coinsCollected, mode, newRecord)
        val now = clock()

        results.save(
            RaceResult(
                userId = user.id, trackId = trackId, carId = carId, mode = mode,
                position = outcome.position, totalRacers = outcome.totalRacers, timeMs = outcome.timeMs,
                bestLapMs = outcome.bestLapMs, coinsCollected = outcome.coinsCollected,
                coinsEarned = rewards.coins, xpEarned = rewards.xp, stars = rewards.stars, timestamp = now
            )
        )

        // Campeonato
        var standings = emptyList<Standing>()
        var championshipFinished = false
        var championshipBonus = 0
        if (mode == RaceMode.CHAMPIONSHIP) {
            championships.saveRound(user.id, outcome.finishingOrder)
            val champ = championships.get(user.id)
            if (champ != null) {
                standings = GameRules.standings(champ.alias, catalog.rivalNames(), champ.roundOrders)
                val me = standings.first { it.isPlayer }
                notifications.push(user.id, AppNotification(type = NotificationType.CHAMPIONSHIP_UPDATE,
                    args = listOf(me.position.toString(), me.points.toString()), timestamp = now))
                if (champ.isFinished) {
                    championshipFinished = true
                    if (me.position == 1) {
                        championshipBonus = GameRules.CHAMPION_BONUS
                        notifications.push(user.id, AppNotification(type = NotificationType.CHAMPIONSHIP_WON,
                            args = listOf(champ.season.toString()), timestamp = now))
                    }
                }
            }
        }

        val updated = user.copy(
            coins = user.coins + rewards.coins + championshipBonus,
            xp = user.xp + rewards.xp,
            racesPlayed = user.racesPlayed + 1,
            wins = user.wins + if (outcome.position == 1) 1 else 0,
            podiums = user.podiums + if (outcome.position <= 3) 1 else 0,
            totalCoinsEarned = user.totalCoinsEarned + rewards.coins + championshipBonus,
            championshipsWon = user.championshipsWon + if (championshipBonus > 0) 1 else 0
        )
        users.update(updated)

        notifications.push(user.id, AppNotification(type = NotificationType.RACE_FINISHED,
            args = listOf(outcome.position.toString(), track.name), timestamp = now))
        if (newRecord) {
            notifications.push(user.id, AppNotification(type = NotificationType.NEW_RECORD,
                args = listOf(track.name, GameRules.formatTime(outcome.timeMs)), timestamp = now))
            runCatching {
                leaderboard.submit(trackId, LeaderboardEntry(user.name, catalog.car(carId).name, outcome.timeMs))
            }
        }
        if (updated.level > user.level) {
            notifications.push(user.id, AppNotification(type = NotificationType.LEVEL_UP,
                args = listOf(updated.level.toString()), timestamp = now))
        }
        val achievements = GameRules.newlyUnlocked(user, updated)
        achievements.forEach {
            notifications.push(user.id, AppNotification(type = NotificationType.ACHIEVEMENT,
                args = listOf(it.name), timestamp = now))
        }

        return RaceSummary(
            outcome = outcome, trackId = trackId, mode = mode,
            rewards = rewards.copy(coins = rewards.coins + championshipBonus),
            newRecord = newRecord, previousBestMs = previousBest,
            levelBefore = user.level, levelAfter = updated.level,
            newAchievements = achievements, standings = standings,
            championshipFinished = championshipFinished
        )
    }
}

sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object NotEnoughCoins : PurchaseResult
    data object AlreadyOwned : PurchaseResult
}

/** Compra de autos en el garaje con las monedas ganadas. */
class BuyCarUseCase(
    private val users: UserRepository,
    private val catalog: GameCatalogRepository,
    private val notifications: NotificationRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    suspend operator fun invoke(carId: Int): PurchaseResult {
        val user: PlayerProfile = users.currentUser() ?: return PurchaseResult.NotEnoughCoins
        if (carId in user.ownedCarIds) return PurchaseResult.AlreadyOwned
        val car = catalog.car(carId)
        if (user.coins < car.price) return PurchaseResult.NotEnoughCoins
        val updated = user.copy(coins = user.coins - car.price, ownedCarIds = user.ownedCarIds + carId, selectedCarId = carId)
        users.update(updated)
        notifications.push(user.id, AppNotification(type = NotificationType.CAR_UNLOCKED, args = listOf(car.name), timestamp = clock()))
        GameRules.newlyUnlocked(user, updated).forEach {
            notifications.push(user.id, AppNotification(type = NotificationType.ACHIEVEMENT, args = listOf(it.name), timestamp = clock()))
        }
        return PurchaseResult.Success
    }
}

/** Errores del formulario de inscripción. */
data class JoinErrors(val alias: FieldError? = null, val rulesNotAccepted: Boolean = false) {
    val isValid: Boolean get() = alias == null && !rulesNotAccepted
}

/** Inscripción al campeonato (formulario 2). */
class JoinChampionshipUseCase(
    private val users: UserRepository,
    private val championships: ChampionshipRepository,
    private val notifications: NotificationRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {
    suspend operator fun invoke(alias: String, difficulty: Difficulty, acceptedRules: Boolean): JoinErrors {
        val errors = JoinErrors(alias = FormValidator.name(alias), rulesNotAccepted = !acceptedRules)
        if (!errors.isValid) return errors
        val user = users.currentUser() ?: return errors
        championships.join(user.id, alias.trim(), difficulty)
        notifications.push(user.id, AppNotification(type = NotificationType.CHAMPIONSHIP_JOINED,
            args = listOf(alias.trim()), timestamp = clock()))
        return errors
    }
}
