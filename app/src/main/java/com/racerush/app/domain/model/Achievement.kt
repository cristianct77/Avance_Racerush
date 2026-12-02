package com.racerush.app.domain.model

/** Logros del juego y la meta de cada uno. */
enum class Achievement(val target: Int) {
    FIRST_RACE(1),
    FIRST_WIN(1),
    PODIUM_HUNTER(5),
    ROAD_WARRIOR(10),
    COLLECTOR(2000),
    GARAGE_OWNER(3),
    CHAMPION(1),
    VETERAN(5)          // llegar al nivel 5
}

data class AchievementProgress(
    val achievement: Achievement,
    val current: Int
) {
    val unlocked: Boolean get() = current >= achievement.target
    val progress: Int get() = current.coerceAtMost(achievement.target)
}
