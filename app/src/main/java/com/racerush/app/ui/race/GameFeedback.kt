package com.racerush.app.ui.race

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.racerush.app.domain.game.RaceEvent

/** Sonidos (tonos sintetizados, sin archivos de audio) y vibración según los eventos de la carrera. */
class GameFeedback(context: Context, private val soundEnabled: Boolean, private val vibrationEnabled: Boolean) {

    private val tones: ToneGenerator? =
        if (soundEnabled) runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull() else null

    private val vibrator: Vibrator? = if (!vibrationEnabled) null else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun onEvents(events: Set<RaceEvent>) {
        if (events.isEmpty()) return
        when {
            RaceEvent.CRASH in events -> { tone(ToneGenerator.TONE_PROP_NACK, 180); vibrate(90) }
            RaceEvent.OIL in events -> { tone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200); vibrate(50) }
            RaceEvent.GO in events -> { tone(ToneGenerator.TONE_DTMF_D, 450); vibrate(40) }
            RaceEvent.FINISHED in events -> tone(ToneGenerator.TONE_CDMA_CONFIRM, 600)
            RaceEvent.COUNTDOWN_TICK in events -> tone(ToneGenerator.TONE_DTMF_1, 160)
            RaceEvent.LAP in events -> tone(ToneGenerator.TONE_PROP_ACK, 250)
            RaceEvent.NITRO_PICKUP in events -> tone(ToneGenerator.TONE_DTMF_9, 90)
            RaceEvent.OVERTAKE in events -> vibrate(15)
            RaceEvent.COIN in events -> tone(ToneGenerator.TONE_DTMF_6, 50)
        }
    }

    private fun tone(type: Int, durationMs: Int) {
        runCatching { tones?.startTone(type, durationMs) }
    }

    private fun vibrate(ms: Long) {
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    fun release() {
        tones?.release()
    }
}
