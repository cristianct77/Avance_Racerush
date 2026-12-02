package com.racerush.app.domain.usecase

import com.racerush.app.domain.repository.UserRepository

sealed interface AuthResult {
    data object Success : AuthResult
    data class Invalid(val errors: FormErrors) : AuthResult
    data object WrongCredentials : AuthResult
    data object EmailTaken : AuthResult
}

class LoginUseCase(private val users: UserRepository) {
    suspend operator fun invoke(email: String, password: String): AuthResult {
        val errors = FormValidator.login(email, password)
        if (!errors.isValid) return AuthResult.Invalid(errors)
        val id = users.authenticate(email.trim().lowercase(), PasswordHasher.hash(email, password))
            ?: return AuthResult.WrongCredentials
        users.startSession(id)
        return AuthResult.Success
    }
}

class RegisterUseCase(private val users: UserRepository) {
    suspend operator fun invoke(name: String, email: String, password: String, confirm: String): AuthResult {
        val errors = FormValidator.registration(name, email, password, confirm)
        if (!errors.isValid) return AuthResult.Invalid(errors)
        val id = users.createUser(name.trim(), email.trim().lowercase(), PasswordHasher.hash(email, password))
            ?: return AuthResult.EmailTaken
        users.startSession(id)
        return AuthResult.Success
    }
}
