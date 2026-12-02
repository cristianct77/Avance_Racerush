package com.racerush.app.domain.model

/** Resultado de carrera guardado en el historial. */
data class RaceResult(
    val id: Long = 0,
    val userId: Long,
    val trackId: Int,
    val carId: Int,
    val mode: RaceMode,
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

/** Recompensas calculadas al terminar una carrera. */
data class RaceRewards(
    val coins: Int,
    val xp: Int,
    val stars: Int,
    val championshipPoints: Int
)

/** Entrada de la tabla de mejores tiempos. */
data class LeaderboardEntry(
    val player: String,
    val carName: String,
    val timeMs: Long
)

enum class LeaderboardSource { GLOBAL, LOCAL }

data class Leaderboard(
    val trackId: Int,
    val source: LeaderboardSource,
    val entries: List<LeaderboardEntry>
)
