package com.racerush.app.domain.repository

import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.AppSettings
import com.racerush.app.domain.model.Car
import com.racerush.app.domain.model.Championship
import com.racerush.app.domain.model.Difficulty
import com.racerush.app.domain.model.Leaderboard
import com.racerush.app.domain.model.LeaderboardEntry
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceResult
import com.racerush.app.domain.model.Track
import kotlinx.coroutines.flow.Flow

/*
 * Contratos de la capa de dominio. Las implementaciones viven en la capa `data`
 * (Room, DataStore y REST). Los ViewModels y casos de uso solo conocen estas interfaces,
 * lo que permite probarlos con implementaciones falsas.
 */

/** Catálogo estático de autos, pistas y rivales. */
interface GameCatalogRepository {
    fun cars(): List<Car>
    fun tracks(): List<Track>
    fun rivalNames(): List<String>
    fun car(id: Int): Car = cars().firstOrNull { it.id == id } ?: cars().first()
    fun track(id: Int): Track = tracks().firstOrNull { it.id == id } ?: tracks().first()
}

/** Usuarios, sesión y progreso del jugador. */
interface UserRepository {
    fun observeCurrentUser(): Flow<PlayerProfile?>
    suspend fun currentUser(): PlayerProfile?
    /** Devuelve el id del nuevo usuario o null si el correo ya existe. */
    suspend fun createUser(name: String, email: String, passwordHash: String): Long?
    /** Devuelve el id del usuario si las credenciales coinciden. */
    suspend fun authenticate(email: String, passwordHash: String): Long?
    suspend fun startSession(userId: Long)
    suspend fun logout()
    suspend fun update(profile: PlayerProfile)
}

interface RaceResultRepository {
    suspend fun save(result: RaceResult)
    fun observeHistory(userId: Long): Flow<List<RaceResult>>
    suspend fun bestTime(userId: Long, trackId: Int): Long?
}

interface ChampionshipRepository {
    fun observe(userId: Long): Flow<Championship?>
    suspend fun get(userId: Long): Championship?
    suspend fun join(userId: Long, alias: String, difficulty: Difficulty)
    suspend fun saveRound(userId: Long, finishingOrder: List<String>)
    suspend fun startNewSeason(userId: Long)
}

interface NotificationRepository {
    fun observe(userId: Long): Flow<List<AppNotification>>
    fun observeUnreadCount(userId: Long): Flow<Int>
    /** Guarda la notificación y, si está permitido, la muestra en el sistema. */
    suspend fun push(userId: Long, notification: AppNotification)
    suspend fun markAllRead(userId: Long)
    suspend fun clear(userId: Long)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

/** Tabla de mejores tiempos: global (servicio REST) con respaldo local. */
interface LeaderboardRepository {
    suspend fun top(trackId: Int): Leaderboard
    suspend fun submit(trackId: Int, entry: LeaderboardEntry)
}
