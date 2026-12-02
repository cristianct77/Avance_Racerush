package com.racerush.app.domain.model

/** Fila de la clasificación del campeonato. */
data class Standing(
    val position: Int,
    val driver: String,
    val points: Int,
    val wins: Int,
    val isPlayer: Boolean
)

/**
 * Estado del campeonato del jugador.
 * @param roundOrders orden de llegada de cada ronda ya corrida (lista de nombres, del 1° al último).
 */
data class Championship(
    val season: Int,
    val alias: String,
    val difficulty: Difficulty,
    val rounds: List<Track>,
    val roundOrders: List<List<String>>
) {
    val completedRounds: Int get() = roundOrders.size
    val isFinished: Boolean get() = completedRounds >= rounds.size
    val nextRound: Track? get() = rounds.getOrNull(completedRounds)
}
