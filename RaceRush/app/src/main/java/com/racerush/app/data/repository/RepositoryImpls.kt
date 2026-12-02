package com.racerush.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.racerush.app.data.local.db.ChampionshipDao
import com.racerush.app.data.local.db.ChampionshipEntity
import com.racerush.app.data.local.db.ChampionshipRoundEntity
import com.racerush.app.data.local.db.NotificationDao
import com.racerush.app.data.local.db.RaceResultDao
import com.racerush.app.data.local.db.UserDao
import com.racerush.app.data.local.db.UserEntity
import com.racerush.app.data.local.db.joinOrder
import com.racerush.app.data.local.db.splitOrder
import com.racerush.app.data.local.db.toDomain
import com.racerush.app.data.local.db.toEntity
import com.racerush.app.data.local.db.updatedWith
import com.racerush.app.data.local.prefs.PreferencesDataSource
import com.racerush.app.data.remote.LeaderboardApi
import com.racerush.app.data.remote.RemoteScore
import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.AppSettings
import com.racerush.app.domain.model.Championship
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.Leaderboard
import com.racerush.app.domain.model.LeaderboardEntry
import com.racerush.app.domain.model.LeaderboardSource
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceResult
import com.racerush.app.domain.repository.ChampionshipRepository
import com.racerush.app.domain.repository.GameCatalogRepository
import com.racerush.app.domain.repository.LeaderboardRepository
import com.racerush.app.domain.repository.NotificationRepository
import com.racerush.app.domain.repository.RaceResultRepository
import com.racerush.app.domain.repository.SettingsRepository
import com.racerush.app.domain.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class UserRepositoryImpl(
    private val dao: UserDao,
    private val prefs: PreferencesDataSource
) : UserRepository {

    override fun observeCurrentUser(): Flow<PlayerProfile?> = prefs.sessionUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else dao.observeById(id).map { it?.toDomain() }
    }

    override suspend fun currentUser(): PlayerProfile? =
        prefs.currentSessionUserId()?.let { dao.findById(it)?.toDomain() }

    override suspend fun createUser(name: String, email: String, passwordHash: String): Long? {
        if (dao.findByEmail(email) != null) return null
        return try {
            dao.insert(UserEntity(name = name, email = email, passwordHash = passwordHash))
        } catch (e: SQLiteConstraintException) {
            null
        }
    }

    override suspend fun authenticate(email: String, passwordHash: String): Long? =
        dao.findByEmail(email)?.takeIf { it.passwordHash == passwordHash }?.id

    override suspend fun startSession(userId: Long) = prefs.setSession(userId)

    override suspend fun logout() = prefs.setSession(null)

    override suspend fun update(profile: PlayerProfile) {
        val entity = dao.findById(profile.id) ?: return
        dao.update(entity.updatedWith(profile))
    }
}

class RaceResultRepositoryImpl(private val dao: RaceResultDao) : RaceResultRepository {
    override suspend fun save(result: RaceResult) { dao.insert(result.toEntity()) }
    override fun observeHistory(userId: Long): Flow<List<RaceResult>> =
        dao.observeByUser(userId).map { list -> list.map { it.toDomain() } }
    override suspend fun bestTime(userId: Long, trackId: Int): Long? = dao.bestTime(userId, trackId)
}

class ChampionshipRepositoryImpl(
    private val dao: ChampionshipDao,
    private val catalog: GameCatalogRepository
) : ChampionshipRepository {

    override fun observe(userId: Long): Flow<Championship?> =
        combine(dao.observe(userId), dao.observeRounds(userId)) { champ, rounds ->
            champ?.let { c -> toDomain(c, rounds.filter { it.season == c.season }) }
        }

    override suspend fun get(userId: Long): Championship? {
        val c = dao.get(userId) ?: return null
        return toDomain(c, dao.rounds(userId, c.season))
    }

    override suspend fun join(userId: Long, alias: String, difficulty: Difficulty) {
        val current = dao.get(userId)
        // Si ya estaba inscrito se actualizan alias/dificultad y se reinicia la temporada.
        dao.upsert(ChampionshipEntity(userId, (current?.season ?: 0) + 1, alias, difficulty.name))
    }

    override suspend fun saveRound(userId: Long, finishingOrder: List<String>) {
        val c = dao.get(userId) ?: return
        val done = dao.rounds(userId, c.season).size
        if (done >= catalog.tracks().size) return
        dao.insertRound(ChampionshipRoundEntity(userId = userId, season = c.season, roundIndex = done,
            finishingOrder = finishingOrder.joinOrder()))
    }

    override suspend fun startNewSeason(userId: Long) {
        val c = dao.get(userId) ?: return
        dao.upsert(c.copy(season = c.season + 1))
    }

    private fun toDomain(c: ChampionshipEntity, rounds: List<ChampionshipRoundEntity>) = Championship(
        season = c.season,
        alias = c.alias,
        difficulty = runCatching { Difficulty.valueOf(c.difficulty) }.getOrDefault(Difficulty.PRO),
        rounds = catalog.tracks(),
        roundOrders = rounds.sortedBy { it.roundIndex }.map { it.finishingOrder.splitOrder() }
    )
}

/**
 * Guarda las notificaciones en Room y avisa a [onPushed] para mostrarlas en el sistema
 * (la capa de datos no depende del NotificationManager de Android).
 */
class NotificationRepositoryImpl(
    private val dao: NotificationDao,
    private val onPushed: (AppNotification) -> Unit
) : NotificationRepository {
    override fun observe(userId: Long): Flow<List<AppNotification>> =
        dao.observe(userId).map { list -> list.mapNotNull { it.toDomain() } }
    override fun observeUnreadCount(userId: Long): Flow<Int> = dao.observeUnread(userId)
    override suspend fun push(userId: Long, notification: AppNotification) {
        dao.insert(notification.toEntity(userId))
        runCatching { onPushed(notification) }
    }
    override suspend fun markAllRead(userId: Long) = dao.markAllRead(userId)
    override suspend fun clear(userId: Long) = dao.clear(userId)
}

class SettingsRepositoryImpl(private val prefs: PreferencesDataSource) : SettingsRepository {
    override val settings: Flow<AppSettings> = prefs.settings
    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        prefs.saveSettings(transform(prefs.settings.first()))
    }
}

/** Tabla de tiempos: intenta el servicio REST (global) y si falla usa los tiempos locales de Room. */
class LeaderboardRepositoryImpl(
    private val api: LeaderboardApi,
    private val dao: RaceResultDao,
    private val catalog: GameCatalogRepository
) : LeaderboardRepository {

    override suspend fun top(trackId: Int): Leaderboard {
        if (api.isConfigured) {
            val remote = runCatching { api.fetchScores() }.getOrNull()
            if (remote != null) {
                val best = remote.filter { it.trackId == trackId }
                    .groupBy { it.entry.player }
                    .map { (_, scores) -> scores.minBy { it.entry.timeMs }.entry }
                    .sortedBy { it.timeMs }
                    .take(LIMIT)
                return Leaderboard(trackId, LeaderboardSource.GLOBAL, best)
            }
        }
        val local = dao.topTimes(trackId, LIMIT).map { LeaderboardEntry(it.player, catalog.car(it.carId).name, it.timeMs) }
        return Leaderboard(trackId, LeaderboardSource.LOCAL, local)
    }

    override suspend fun submit(trackId: Int, entry: LeaderboardEntry) {
        if (api.isConfigured) api.submit(RemoteScore(trackId, entry))
    }

    private companion object { const val LIMIT = 10 }
}
