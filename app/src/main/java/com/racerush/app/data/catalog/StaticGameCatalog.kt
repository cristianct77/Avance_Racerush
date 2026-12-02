package com.racerush.app.data.catalog

import com.racerush.app.domain.model.Car
import com.racerush.app.domain.model.Track
import com.racerush.app.domain.model.TrackTheme
import com.racerush.app.domain.repository.GameCatalogRepository

/** Catálogo fijo del juego: 6 autos, 4 pistas y 5 rivales controlados por la IA. */
class StaticGameCatalog : GameCatalogRepository {

    private val cars = listOf(
        Car(1, "SPEEDSTER V1", speed = 50, grip = 70, boost = 65, price = 0, colorArgb = 0xFFE10600.toInt()),
        Car(2, "THUNDER GT", speed = 72, grip = 55, boost = 60, price = 1500, colorArgb = 0xFF2F6BFF.toInt()),
        Car(3, "NITRO X", speed = 65, grip = 75, boost = 85, price = 3000, colorArgb = 0xFF00C853.toInt()),
        Car(4, "VOLT E", speed = 70, grip = 80, boost = 95, price = 4500, colorArgb = 0xFF00E5FF.toInt()),
        Car(5, "PHANTOM R", speed = 88, grip = 78, boost = 72, price = 6500, colorArgb = 0xFF9C27FF.toInt()),
        Car(6, "TITAN RS", speed = 98, grip = 90, boost = 88, price = 10000, colorArgb = 0xFFFFC20E.toInt())
    )

    private val tracks = listOf(
        Track(1, "Circuito del Desierto", TrackTheme.DESERT, laps = 3, lapLengthMeters = 800f,
            curviness = 0.35f, obstacleDensity = 0.7f, rivalPace = 0.92f),
        Track(2, "Sprint Urbano", TrackTheme.CITY, laps = 3, lapLengthMeters = 750f,
            curviness = 0.5f, obstacleDensity = 1.0f, rivalPace = 0.96f),
        Track(3, "Paso de Montaña", TrackTheme.MOUNTAIN, laps = 3, lapLengthMeters = 900f,
            curviness = 0.85f, obstacleDensity = 0.9f, rivalPace = 0.99f),
        Track(4, "Neón Nocturno", TrackTheme.NIGHT, laps = 3, lapLengthMeters = 950f,
            curviness = 0.65f, obstacleDensity = 1.3f, rivalPace = 1.03f)
    )

    private val rivals = listOf("N. Reyes", "A. Díaz", "K. Osei", "L. Gómez", "M. Silva")

    override fun cars() = cars
    override fun tracks() = tracks
    override fun rivalNames() = rivals
}
