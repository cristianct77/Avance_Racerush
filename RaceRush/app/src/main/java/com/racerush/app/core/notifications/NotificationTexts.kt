package com.racerush.app.core.notifications

import android.content.Context
import com.racerush.app.R
import com.racerush.app.domain.model.Achievement
import com.racerush.app.domain.model.AppNotification
import com.racerush.app.domain.model.NotificationType

/** Arma los textos de las notificaciones (español / inglés) a partir del tipo y sus argumentos. */
object NotificationTexts {

    private fun AppNotification.arg(i: Int) = args.getOrElse(i) { "" }

    fun title(ctx: Context, n: AppNotification): String = ctx.getString(
        when (n.type) {
            NotificationType.RACE_FINISHED -> R.string.notif_race_title
            NotificationType.NEW_RECORD -> R.string.notif_record_title
            NotificationType.CHAMPIONSHIP_JOINED -> R.string.notif_joined_title
            NotificationType.CHAMPIONSHIP_UPDATE -> R.string.notif_champ_title
            NotificationType.CHAMPIONSHIP_WON -> R.string.notif_champ_won_title
            NotificationType.CAR_UNLOCKED -> R.string.notif_car_title
            NotificationType.LEVEL_UP -> R.string.notif_level_title
            NotificationType.ACHIEVEMENT -> R.string.notif_achievement_title
        }
    )

    fun body(ctx: Context, n: AppNotification): String = when (n.type) {
        NotificationType.RACE_FINISHED -> ctx.getString(R.string.notif_race_body, n.arg(0), n.arg(1))
        NotificationType.NEW_RECORD -> ctx.getString(R.string.notif_record_body, n.arg(1), n.arg(0))
        NotificationType.CHAMPIONSHIP_JOINED -> ctx.getString(R.string.notif_joined_body, n.arg(0))
        NotificationType.CHAMPIONSHIP_UPDATE -> ctx.getString(R.string.notif_champ_body, n.arg(0), n.arg(1))
        NotificationType.CHAMPIONSHIP_WON -> ctx.getString(R.string.notif_champ_won_body, n.arg(0))
        NotificationType.CAR_UNLOCKED -> ctx.getString(R.string.notif_car_body, n.arg(0))
        NotificationType.LEVEL_UP -> ctx.getString(R.string.notif_level_body, n.arg(0))
        NotificationType.ACHIEVEMENT -> {
            val a = runCatching { Achievement.valueOf(n.arg(0)) }.getOrNull()
            if (a == null) "" else ctx.getString(AchievementTexts.title(a))
        }
    }
}

/** Títulos y descripciones de los logros. */
object AchievementTexts {
    fun title(a: Achievement): Int = when (a) {
        Achievement.FIRST_RACE -> R.string.ach_first_race
        Achievement.FIRST_WIN -> R.string.ach_first_win
        Achievement.PODIUM_HUNTER -> R.string.ach_podium
        Achievement.ROAD_WARRIOR -> R.string.ach_road_warrior
        Achievement.COLLECTOR -> R.string.ach_collector
        Achievement.GARAGE_OWNER -> R.string.ach_garage
        Achievement.CHAMPION -> R.string.ach_champion
        Achievement.VETERAN -> R.string.ach_veteran
    }

    fun description(a: Achievement): Int = when (a) {
        Achievement.FIRST_RACE -> R.string.ach_first_race_desc
        Achievement.FIRST_WIN -> R.string.ach_first_win_desc
        Achievement.PODIUM_HUNTER -> R.string.ach_podium_desc
        Achievement.ROAD_WARRIOR -> R.string.ach_road_warrior_desc
        Achievement.COLLECTOR -> R.string.ach_collector_desc
        Achievement.GARAGE_OWNER -> R.string.ach_garage_desc
        Achievement.CHAMPION -> R.string.ach_champion_desc
        Achievement.VETERAN -> R.string.ach_veteran_desc
    }
}
