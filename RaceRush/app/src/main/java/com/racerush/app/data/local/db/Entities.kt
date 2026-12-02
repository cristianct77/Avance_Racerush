package com.racerush.app.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val coins: Int = 0,
    val xp: Int = 0,
    val selectedCarId: Int = 1,
    /** Ids de autos comprados separados por coma, por ejemplo "1,3". */
    val ownedCarIds: String = "1",
    val racesPlayed: Int = 0,
    val wins: Int = 0,
    val podiums: Int = 0,
    val totalCoinsEarned: Int = 0,
    val championshipsWon: Int = 0
)

@Entity(tableName = "race_results", indices = [Index("userId"), Index("trackId")])
data class RaceResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val trackId: Int,
    val carId: Int,
    val mode: String,
    val position: Int,
    val totalRacers: Int,
    val timeMs: Long,
    val bestLapMs: Long,
    val coinsCollected: Int,
    val coinsEarned: Int,
    val xpEarned: Int,
    val stars: Int,
    val timestamp: Long
)

@Entity(tableName = "championships")
data class ChampionshipEntity(
    @PrimaryKey val userId: Long,
    val season: Int,
    val alias: String,
    val difficulty: String
)

@Entity(tableName = "championship_rounds", indices = [Index("userId")])
data class ChampionshipRoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val season: Int,
    val roundIndex: Int,
    /** Orden de llegada separado por "|". */
    val finishingOrder: String
)

@Entity(tableName = "notifications", indices = [Index("userId")])
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: String,
    /** Argumentos separados por "|". */
    val args: String,
    val timestamp: Long,
    val read: Boolean = false
)

/** Resultado de la consulta de mejores tiempos locales (no es una tabla). */
data class LocalBestTime(
    val player: String,
    val carId: Int,
    val timeMs: Long
)
