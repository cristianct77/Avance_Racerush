package com.racerush.app.domain

import com.racerush.app.domain.usecase.FieldError
import com.racerush.app.domain.usecase.FormValidator
import com.racerush.app.domain.usecase.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormValidatorTest {

    @Test
    fun `correo vacio es obligatorio`() {
        assertEquals(FieldError.REQUIRED, FormValidator.email("  "))
    }

    @Test
    fun `correo sin dominio es invalido`() {
        assertEquals(FieldError.INVALID_EMAIL, FormValidator.email("piloto@correo"))
    }

    @Test
    fun `correo institucional es valido`() {
        assertNull(FormValidator.email("ccastrot@udistrital.edu.co"))
    }

    @Test
    fun `contrasena corta es rechazada`() {
        assertEquals(FieldError.PASSWORD_TOO_SHORT, FormValidator.password("12345"))
        assertNull(FormValidator.password("123456"))
    }

    @Test
    fun `registro detecta contrasenas distintas`() {
        val errors = FormValidator.registration("Cristian", "a@b.co", "secreto1", "secreto2")
        assertEquals(FieldError.PASSWORD_MISMATCH, errors.confirm)
        assertFalse(errors.isValid)
    }

    @Test
    fun `registro valido no tiene errores`() {
        assertTrue(FormValidator.registration("Daniel", "d@udistrital.edu.co", "racer123", "racer123").isValid)
    }

    @Test
    fun `hash es determinista, ignora mayusculas del correo y no es la contrasena`() {
        val a = PasswordHasher.hash("Fidel@UD.edu.co", "racer123")
        val b = PasswordHasher.hash("fidel@ud.edu.co", "racer123")
        assertEquals(a, b)
        assertEquals(64, a.length)
        assertNotEquals("racer123", a)
        assertNotEquals(a, PasswordHasher.hash("fidel@ud.edu.co", "otra-clave"))
    }
}
