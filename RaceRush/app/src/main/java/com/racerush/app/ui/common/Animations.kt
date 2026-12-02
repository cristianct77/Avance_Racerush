package com.racerush.app.ui.common

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView

/* Microanimaciones reutilizables para dar dinamismo a la interfaz. */

/** Latido infinito (botón JUGAR). Devuelve el animador para poder detenerlo. */
fun View.startPulse(scale: Float = 1.06f): ObjectAnimator =
    ObjectAnimator.ofPropertyValuesHolder(
        this,
        PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, scale),
        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, scale)
    ).apply {
        duration = 700
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = AccelerateDecelerateInterpolator()
        start()
    }

/** Aparición con rebote. [then] se ejecuta al terminar (para encadenar otra animación). */
fun View.popIn(delayMs: Long = 0, then: (() -> Unit)? = null) {
    animate().cancel()
    scaleX = 0.4f; scaleY = 0.4f; alpha = 0f
    animate().scaleX(1f).scaleY(1f).alpha(1f)
        .setStartDelay(delayMs).setDuration(380)
        .setInterpolator(OvershootInterpolator(2.2f))
        .withEndAction { then?.invoke() }
        .start()
}

/** Desvanece la vista después de [delayMs] y la oculta. */
fun View.fadeOutLater(delayMs: Long, onHidden: (() -> Unit)? = null) {
    animate().alpha(0f).setStartDelay(delayMs).setDuration(250)
        .setInterpolator(AccelerateDecelerateInterpolator())
        .withEndAction { visibility = View.GONE; onHidden?.invoke() }
        .start()
}

/** Entrada deslizando hacia arriba. */
fun View.slideUpIn(delayMs: Long = 0) {
    translationY = 60f; alpha = 0f
    animate().translationY(0f).alpha(1f).setStartDelay(delayMs).setDuration(380).start()
}

/** Efecto de presión al tocar (feedback táctil visual). */
fun View.bounceClick(onClick: (View) -> Unit) {
    setOnClickListener { v ->
        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
        }.start()
        onClick(v)
    }
}

/** Contador animado de 0 a [target] (monedas, XP). */
fun TextView.countUp(target: Int, format: (Int) -> String = { it.toString() }, durationMs: Long = 900) {
    ValueAnimator.ofInt(0, target).apply {
        duration = durationMs
        addUpdateListener { text = format(it.animatedValue as Int) }
        start()
    }
}
