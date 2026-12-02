package com.racerush.app.domain.model

/**
 * Tipos de notificación. Los textos se arman en la capa de UI con recursos de strings
 * (español / inglés) usando los [AppNotification.args].
 */
enum class NotificationType {
    RACE_FINISHED,        // args: posición, pista
    NEW_RECORD,           // args: pista, tiempo
    CHAMPIONSHIP_JOINED,  // args: alias
    CHAMPIONSHIP_UPDATE,  // args: posición, puntos
    CHAMPIONSHIP_WON,     // args: temporada
    CAR_UNLOCKED,         // args: auto
    LEVEL_UP,             // args: nivel
    ACHIEVEMENT           // args: id del logro
}

data class AppNotification(
    val id: Long = 0,
    val type: NotificationType,
    val args: List<String>,
    val timestamp: Long,
    val read: Boolean = false
)
