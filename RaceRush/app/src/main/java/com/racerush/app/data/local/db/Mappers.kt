package com.racerush.app.data.local.db

import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.NotificationType
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.model.RaceResult

/* Conversión entre entidades de Room y modelos de dominio. */

private const val SEP = "|"

fun UserEntity.toDomain() = PlayerProfile(
    id = id, name = name, email = email, coins = coins, xp = xp, selectedCarId = selectedCarId,
    ownedCarIds = ownedCarIds.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet().ifEmpty { setOf(1) },
    racesPlayed = racesPlayed, wins = wins, podiums = podiums,
    totalCoinsEarned = totalCoinsEarned, championshipsWon = championshipsWon
)

/** Aplica el perfil de dominio sobre la entidad conservando el hash de la contraseña. */
fun UserEntity.updatedWith(p: PlayerProfile) = copy(
    name = p.name, coins = p.coins, xp = p.xp, selectedCarId = p.selectedCarId,
    ownedCarIds = p.ownedCarIds.sorted().joinToString(","), racesPlayed = p.racesPlayed, wins = p.wins,
    podiums = p.podiums, totalCoinsEarned = p.totalCoinsEarned, championshipsWon = p.championshipsWon
)

fun RaceResult.toEntity() = RaceResultEntity(
    id = id, userId = userId, trackId = trackId, carId = carId, mode = mode.name, position = position,
    totalRacers = totalRacers, timeMs = timeMs, bestLapMs = bestLapMs, coinsCollected = coinsCollected,
    coinsEarned = coinsEarned, xpEarned = xpEarned, stars = stars, timestamp = timestamp
)

fun RaceResultEntity.toDomain() = RaceResult(
    id = id, userId = userId, trackId = trackId, carId = carId,
    mode = runCatching { RaceMode.valueOf(mode) }.getOrDefault(RaceMode.QUICK),
    position = position, totalRacers = totalRacers, timeMs = timeMs, bestLapMs = bestLapMs,
    coinsCollected = coinsCollected, coinsEarned = coinsEarned, xpEarned = xpEarned, stars = stars, timestamp = timestamp
)

fun NotificationEntity.toDomain(): AppNotification? {
    val t = runCatching { NotificationType.valueOf(type) }.getOrNull() ?: return null
    return AppNotification(id, t, if (args.isEmpty()) emptyList() else args.split(SEP), timestamp, read)
}

fun AppNotification.toEntity(userId: Long) = NotificationEntity(
    userId = userId, type = type.name, args = args.joinToString(SEP) { it.replace(SEP, "/") },
    timestamp = timestamp, read = read
)

fun List<String>.joinOrder(): String = joinToString(SEP)
fun String.splitOrder(): List<String> = if (isEmpty()) emptyList() else split(SEP)
