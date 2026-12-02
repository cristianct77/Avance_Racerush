package com.racerush.app.domain.usecase

import com.racerush.app.domain.model.Achievement
import com.racerush.app.domain.model.AchievementProgress
import com.racerush.app.domain.model.PlayerProfile
import com.racerush.app.domain.model.RaceMode
import com.racerush.app.domain.model.RaceRewards
import com.racerush.app.domain.model.Standing

/** Reglas puras de puntuación y recompensas. */
object GameRules {

    /** Puntos de campeonato estilo F1 para 6 pilotos. */
    val CHAMPIONSHIP_POINTS = listOf(25, 18, 15, 12, 10, 8)

    private val POSITION_COINS = listOf(500, 350, 250, 150, 100, 50)
    const val COIN_VALUE = 10
    const val RECORD_BONUS = 200
    const val CHAMPION_BONUS = 2000

    fun pointsFor(position: Int): Int = CHAMPIONSHIP_POINTS.getOrElse(position - 1) { 0 }

    fun stars(position: Int): Int = when {
        position == 1 -> 3
        position <= 3 -> 2
        else -> 1
    }

    fun rewards(position: Int, totalRacers: Int, coinsCollected: Int, mode: RaceMode, newRecord: Boolean): RaceRewards {
        val base = POSITION_COINS.getOrElse(position - 1) { 0 } + coinsCollected * COIN_VALUE +
            if (newRecord) RECORD_BONUS else 0
        val multiplier = if (mode == RaceMode.CHAMPIONSHIP) 1.5f else 1f
        val xp = 100 + (totalRacers - position).coerceAtLeast(0) * 30 + if (position == 1) 50 else 0
        return RaceRewards(
            coins = (base * multiplier).toInt(),
            xp = xp,
            stars = stars(position),
            championshipPoints = if (mode == RaceMode.CHAMPIONSHIP) pointsFor(position) else 0
        )
    }

    /**
     * Calcula la tabla del campeonato a partir del orden de llegada de cada ronda.
     * Empates: gana quien tenga más victorias y luego el orden alfabético.
     */
    fun standings(playerAlias: String, rivals: List<String>, roundOrders: List<List<String>>): List<Standing> {
        val drivers = listOf(playerAlias) + rivals
        val points = drivers.associateWith { 0 }.toMutableMap()
        val wins = drivers.associateWith { 0 }.toMutableMap()
        roundOrders.forEach { order ->
            order.forEachIndexed { index, name ->
                if (name in points) {
                    points[name] = points.getValue(name) + pointsFor(index + 1)
                    if (index == 0) wins[name] = wins.getValue(name) + 1
                }
            }
        }
        return drivers
            .sortedWith(compareByDescending<String> { points.getValue(it) }
                .thenByDescending { wins.getValue(it) }
                .thenBy { if (it == playerAlias) 0 else 1 }
                .thenBy { it })
            .mapIndexed { i, name ->
                Standing(i + 1, name, points.getValue(name), wins.getValue(name), name == playerAlias)
            }
    }

    fun achievements(profile: PlayerProfile): List<AchievementProgress> = Achievement.entries.map { a ->
        val current = when (a) {
            Achievement.FIRST_RACE, Achievement.ROAD_WARRIOR -> profile.racesPlayed
            Achievement.FIRST_WIN -> profile.wins
            Achievement.PODIUM_HUNTER -> profile.podiums
            Achievement.COLLECTOR -> profile.totalCoinsEarned
            Achievement.GARAGE_OWNER -> profile.ownedCarIds.size
            Achievement.CHAMPION -> profile.championshipsWon
            Achievement.VETERAN -> profile.level
        }
        AchievementProgress(a, current)
    }

    /** Logros que pasan de bloqueados a desbloqueados entre dos perfiles. */
    fun newlyUnlocked(before: PlayerProfile, after: PlayerProfile): List<Achievement> {
        val old = achievements(before).filter { it.unlocked }.map { it.achievement }.toSet()
        return achievements(after).filter { it.unlocked && it.achievement !in old }.map { it.achievement }
    }

    fun formatTime(ms: Long): String {
        val total = ms.coerceAtLeast(0)
        val minutes = total / 60_000
        val seconds = (total / 1000) % 60
        val millis = total % 1000
        return "%d:%02d.%03d".format(minutes, seconds, millis)
    }
}
