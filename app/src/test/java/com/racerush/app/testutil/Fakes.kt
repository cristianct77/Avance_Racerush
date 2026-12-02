package com.racerush.app.testutil

import com.racerush.app.domain.model.AppNotification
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
import com.racerush.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Implementaciones en memoria de los repositorios, para probar los casos de uso. */
class FakeUserRepository : UserRepository {
    private data class Account(val profile: PlayerProfile, val hash: String)
    private val accounts = mutableListOf<Account>()
    private val session = MutableStateFlow<Long?>(null)

    override fun observeCurrentUser(): Flow<PlayerProfile?> = session.map { id -> accounts.firstOrNull { it.profile.id == id }?.profile }
    override suspend fun currentUser(): PlayerProfile? = accounts.firstOrNull { it.profile.id == session.value }?.profile

    override suspend fun createUser(name: String, email: String, passwordHash: String): Long? {
        if (accounts.any { it.profile.email == email }) return null
        val id = accounts.size + 1L
        accounts += Account(newProfile(id, name, email), passwordHash)
        return id
    }

    override suspend fun authenticate(email: String, passwordHash: String): Long? =
        accounts.firstOrNull { it.profile.email == email && it.hash == passwordHash }?.profile?.id

    override suspend fun startSession(userId: Long) { session.value = userId }
    override suspend fun logout() { session.value = null }

    override suspend fun update(profile: PlayerProfile) {
        val i = accounts.indexOfFirst { it.profile.id == profile.id }
        accounts[i] = accounts[i].copy(profile = profile)
    }

    companion object {
        fun newProfile(id: Long, name: String, email: String) = PlayerProfile(
            id = id, name = name, email = email, coins = 0, xp = 0, selectedCarId = 1, ownedCarIds = setOf(1),
            racesPlayed = 0, wins = 0, podiums = 0, totalCoinsEarned = 0, championshipsWon = 0
        )
    }
}

class FakeRaceResultRepository : RaceResultRepository {
    val saved = mutableListOf<RaceResult>()
    override suspend fun save(result: RaceResult) { saved += result }
    override fun observeHistory(userId: Long): Flow<List<RaceResult>> = MutableStateFlow(saved.toList())
    override suspend fun bestTime(userId: Long, trackId: Int): Long? =
        saved.filter { it.userId == userId && it.trackId == trackId }.minOfOrNull { it.timeMs }
}

class FakeChampionshipRepository(private val catalog: GameCatalogRepository) : ChampionshipRepository {
    private var championship: Championship? = null
    override fun observe(userId: Long): Flow<Championship?> = MutableStateFlow(championship)
    override suspend fun get(userId: Long): Championship? = championship
    override suspend fun join(userId: Long, alias: String, difficulty: Difficulty) {
        championship = Championship(1, alias, difficulty, catalog.tracks(), emptyList())
    }
    override suspend fun saveRound(userId: Long, finishingOrder: List<String>) {
        championship = championship?.let { it.copy(roundOrders = it.roundOrders + listOf(finishingOrder)) }
    }
    override suspend fun startNewSeason(userId: Long) {
        championship = championship?.let { it.copy(season = it.season + 1, roundOrders = emptyList()) }
    }
}

class FakeNotificationRepository : NotificationRepository {
    val pushed = mutableListOf<AppNotification>()
    override fun observe(userId: Long): Flow<List<AppNotification>> = MutableStateFlow(pushed.toList())
    override fun observeUnreadCount(userId: Long): Flow<Int> = MutableStateFlow(pushed.count { !it.read })
    override suspend fun push(userId: Long, notification: AppNotification) { pushed += notification }
    override suspend fun markAllRead(userId: Long) {}
    override suspend fun clear(userId: Long) { pushed.clear() }
}

class FakeLeaderboardRepository : LeaderboardRepository {
    val submitted = mutableListOf<Pair<Int, LeaderboardEntry>>()
    override suspend fun top(trackId: Int) =
        Leaderboard(trackId, LeaderboardSource.LOCAL, submitted.filter { it.first == trackId }.map { it.second })
    override suspend fun submit(trackId: Int, entry: LeaderboardEntry) { submitted += trackId to entry }
}
