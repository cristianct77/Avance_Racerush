package com.racerush.app.domain.model

/**
 * Auto del garaje. Las estadísticas van de 0 a 100 y determinan el comportamiento
 * en el motor de carrera. [colorArgb] es un color ARGB (sin depender de Android).
 */
data class Car(
    val id: Int,
    val name: String,
    val speed: Int,
    val grip: Int,
    val boost: Int,
    val price: Int,
    val colorArgb: Int
) {
    /** Velocidad máxima en km/h (170 a 250). */
    val maxSpeedKmh: Float get() = 170f + speed * 0.8f

    /** Aceleración en km/h por segundo. */
    val accelerationKmhPerSec: Float get() = 30f + boost * 0.35f

    /** Promedio de estadísticas, usado para mostrar la "calificación" del auto. */
    val rating: Int get() = (speed + grip + boost) / 3
}
