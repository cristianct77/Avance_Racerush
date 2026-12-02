package com.racerush.app.ui.common

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import com.racerush.app.R
import com.racerush.app.RaceRushApp
import com.racerush.app.core.di.AppContainer
import com.racerush.app.domain.usecase.FieldError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Contenedor de dependencias de la app. */
val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as RaceRushApp).container

/**
 * Crea un ViewModel con acceso al [AppContainer] (inyección de dependencias manual).
 * Uso: `private val viewModel by appViewModels { HomeViewModel(it.users, it.catalog) }`
 */
inline fun <reified VM : ViewModel> Fragment.appViewModels(noinline create: (AppContainer) -> VM): Lazy<VM> =
    viewModels(factoryProducer = {
        viewModelFactory { initializer { create((requireActivity().application as RaceRushApp).container) } }
    })

/** Recolecta un Flow solo mientras la vista está visible (STARTED), evitando fugas de memoria. */
fun <T> Fragment.collectWhileStarted(flow: Flow<T>, action: suspend (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { action(it) }
        }
    }
}

/** Navega solo si la acción existe en el destino actual (evita dobles clics que cierran la app). */
fun Fragment.navigateSafe(@IdRes actionId: Int, args: Bundle? = null) {
    val nav = findNavController()
    if (nav.currentDestination?.getAction(actionId) != null) nav.navigate(actionId, args)
}

@StringRes
fun FieldError.message(): Int = when (this) {
    FieldError.REQUIRED -> R.string.error_required
    FieldError.INVALID_EMAIL -> R.string.error_email
    FieldError.PASSWORD_TOO_SHORT -> R.string.error_password
    FieldError.PASSWORD_MISMATCH -> R.string.error_password_match
    FieldError.NAME_TOO_SHORT -> R.string.error_name_short
}

fun Fragment.errorText(error: FieldError?): String? = error?.let { getString(it.message()) }
