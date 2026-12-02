package com.racerush.app.domain.model

enum class TrackTheme { DESERT, CITY, MOUNTAIN, NIGHT }

/**
 * Pista de carreras.
 * @param lapLengthMeters longitud de una vuelta en metros.
 * @param curviness intensidad de las curvas (0 = recta, 1 = muy sinuosa).
 * @param obstacleDensity probabilidad relativa de conos y aceite.
 * @param rivalPace multiplicador del ritmo de los rivales en esta pista.
 */
data class Track(
    val id: Int,
    val name: String,
    val theme: TrackTheme,
    val laps: Int,
    val lapLengthMeters: Float,
    val curviness: Float,
    val obstacleDensity: Float,
    val rivalPace: Float
) {
    val totalDistanceMeters: Float get() = lapLengthMeters * laps
}

/** Dificultad del campeonato: afecta el ritmo de los rivales. */
enum class Difficulty(val paceMultiplier: Float) {
    AMATEUR(0.93f),
    PRO(1.0f)
}

/** Modo de juego de una carrera. */
enum class RaceMode { QUICK, CHAMPIONSHIP }
