package com.racerush.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.racerush.app.domain.usecase.AuthResult
import com.racerush.app.domain.usecase.FormErrors
import com.racerush.app.domain.usecase.LoginUseCase
import com.racerush.app.domain.usecase.RegisterUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val errors: FormErrors = FormErrors(),
    val wrongCredentials: Boolean = false,
    val emailTaken: Boolean = false,
    val success: Boolean = false
)

/** ViewModel de los formularios de inicio de sesión y registro (formulario 1). */
class AuthViewModel(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) = execute { loginUseCase(email, password) }

    fun register(name: String, email: String, password: String, confirm: String) =
        execute { registerUseCase(name, email, password, confirm) }

    fun onNavigated() = _state.update { it.copy(success = false) }

    private fun execute(action: suspend () -> AuthResult) {
        if (_state.value.loading) return
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            _state.value = when (val result = action()) {
                AuthResult.Success -> AuthUiState(success = true)
                AuthResult.WrongCredentials -> AuthUiState(wrongCredentials = true)
                AuthResult.EmailTaken -> AuthUiState(emailTaken = true)
                is AuthResult.Invalid -> AuthUiState(errors = result.errors)
            }
        }
    }
}
