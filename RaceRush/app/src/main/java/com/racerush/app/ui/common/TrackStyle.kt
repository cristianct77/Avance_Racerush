package com.racerush.app.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.racerush.app.R
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.model.TrackTheme

/** Estilo visual de cada pista: colores del escenario, fondo de tarjeta y dificultad. */
data class TrackStyle(
    val ground: Int,
    val groundAlt: Int,
    val asphalt: Int,
    val rumbleA: Int,
    val rumbleB: Int,
    val decor: Int,
    val decorAlt: Int,
    val sky: Int,
    @DrawableRes val cardBackground: Int
) {
    companion object {
        fun of(theme: TrackTheme): TrackStyle = when (theme) {
            TrackTheme.DESERT -> TrackStyle(0xFFE0A55B.toInt(), 0xFFD49448.toInt(), 0xFF4A4038.toInt(),
                0xFFE10600.toInt(), 0xFFFFFFFF.toInt(), 0xFF3E8E41.toInt(), 0xFFB5651D.toInt(), 0xFFFFD8A8.toInt(),
                R.drawable.bg_track_desert)
            TrackTheme.CITY -> TrackStyle(0xFF3A3F4B.toInt(), 0xFF333844.toInt(), 0xFF26272E.toInt(),
                0xFFFFC20E.toInt(), 0xFF1A1A1A.toInt(), 0xFF1D2230.toInt(), 0xFFFFE082.toInt(), 0xFF8FA3C7.toInt(),
                R.drawable.bg_track_city)
            TrackTheme.MOUNTAIN -> TrackStyle(0xFF3E8E5A.toInt(), 0xFF367F4F.toInt(), 0xFF3A3A40.toInt(),
                0xFFE10600.toInt(), 0xFFFFFFFF.toInt(), 0xFF1E5631.toInt(), 0xFF7A7F87.toInt(), 0xFFBFE3C8.toInt(),
                R.drawable.bg_track_mountain)
            TrackTheme.NIGHT -> TrackStyle(0xFF120A26.toInt(), 0xFF170D30.toInt(), 0xFF1B1B24.toInt(),
                0xFFFF2BD6.toInt(), 0xFF00E5FF.toInt(), 0xFF00E5FF.toInt(), 0xFFFF2BD6.toInt(), 0xFF2A1458.toInt(),
                R.drawable.bg_track_night)
        }

        @StringRes
        fun difficulty(track: Track): Int = when {
            track.rivalPace >= 1.02f -> R.string.difficulty_extreme
            track.rivalPace >= 0.98f -> R.string.difficulty_hard
            track.rivalPace >= 0.95f -> R.string.difficulty_medium
            else -> R.string.difficulty_easy
        }
    }
}
