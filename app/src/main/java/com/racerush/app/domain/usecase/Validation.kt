package com.racerush.app.domain.usecase

import java.security.MessageDigest

enum class FieldError { REQUIRED, INVALID_EMAIL, PASSWORD_TOO_SHORT, PASSWORD_MISMATCH, NAME_TOO_SHORT }

data class FormErrors(
    val name: FieldError? = null,
    val email: FieldError? = null,
    val password: FieldError? = null,
    val confirm: FieldError? = null
) {
    val isValid: Boolean get() = name == null && email == null && password == null && confirm == null
}

/** Reglas de validación de los formularios (sin dependencias de Android). */
object FormValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD = 6
    const val MIN_NAME = 3

    fun email(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        !EMAIL_REGEX.matches(value.trim()) -> FieldError.INVALID_EMAIL
        else -> null
    }

    fun password(value: String): FieldError? = when {
        value.isEmpty() -> FieldError.REQUIRED
        value.length < MIN_PASSWORD -> FieldError.PASSWORD_TOO_SHORT
        else -> null
    }

    fun name(value: String): FieldError? = when {
        value.isBlank() -> FieldError.REQUIRED
        value.trim().length < MIN_NAME -> FieldError.NAME_TOO_SHORT
        else -> null
    }

    fun login(email: String, password: String) =
        FormErrors(email = email(email), password = password(password))

    fun registration(name: String, email: String, password: String, confirm: String) = FormErrors(
        name = name(name),
        email = email(email),
        password = password(password),
        confirm = when {
            confirm.isEmpty() -> FieldError.REQUIRED
            confirm != password -> FieldError.PASSWORD_MISMATCH
            else -> null
        }
    )
}

/** Hash SHA-256 de la contraseña (salada con el correo). Nunca se guarda la contraseña en texto plano. */
object PasswordHasher {
    fun hash(email: String, password: String): String {
        val input = email.trim().lowercase() + ":" + password
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
