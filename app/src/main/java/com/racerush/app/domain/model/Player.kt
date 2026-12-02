package com.racerush.app.domain.model

/** Perfil del jugador autenticado, con su progreso y estadísticas. */
data class PlayerProfile(
    val id: Long,
    val name: String,
    val email: String,
    val coins: Int,
    val xp: Int,
    val selectedCarId: Int,
    val ownedCarIds: Set<Int>,
    val racesPlayed: Int,
    val wins: Int,
    val podiums: Int,
    val totalCoinsEarned: Int,
    val championshipsWon: Int
) {
    val level: Int get() = PlayerLevel.levelFor(xp)
}

/** Reglas de nivel: cada nivel requiere 500 XP más que el anterior (máximo 50). */
object PlayerLevel {
    const val XP_PER_LEVEL = 500
    const val MAX_LEVEL = 50

    fun levelFor(xp: Int): Int = (1 + xp.coerceAtLeast(0) / XP_PER_LEVEL).coerceAtMost(MAX_LEVEL)

    /** Progreso dentro del nivel actual, de 0 a 499. */
    fun progressInLevel(xp: Int): Int =
        if (levelFor(xp) >= MAX_LEVEL) XP_PER_LEVEL else xp.coerceAtLeast(0) % XP_PER_LEVEL
}

/** Preferencias del juego. */
data class AppSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.BUTTONS,
    val tutorialSeen: Boolean = false
)

enum class ControlMode { BUTTONS, TILT }
