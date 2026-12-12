package com.cau.lift

import com.cau.lift.data.model.validateRegistration
import org.junit.Assert.*
import org.junit.Test

class RegistrationValidationTest {
    @Test
    fun numericUsernameAndShortPasswordHaveOnlyPasswordError() {
        val errors = validateRegistration("1234", "1234")
        assertNull(errors.username)
        assertEquals("비밀번호는 8자 이상이어야 합니다", errors.password)
    }

    @Test
    fun boundariesAndAllowedCharactersAreAcceptedWithoutCompositionRules() {
        assertFalse(validateRegistration("123", "12345678").hasErrors)
        assertFalse(validateRegistration("a_.-9", "가".repeat(8)).hasErrors)
        assertFalse(validateRegistration("a".repeat(32), "x".repeat(128)).hasErrors)
        assertFalse(validateRegistration("123", " ".repeat(8)).hasErrors)
    }

    @Test
    fun invalidFieldsAreReportedSeparately() {
        assertNotNull(validateRegistration("ab", "12345678").username)
        assertNotNull(validateRegistration("a".repeat(33), "12345678").username)
        assertNotNull(validateRegistration("a b", "12345678").username)
        assertNotNull(validateRegistration("한글명", "12345678").username)
        assertEquals("비밀번호는 128자 이하여야 합니다",
            validateRegistration("123", "a".repeat(129)).password)
        val empty = validateRegistration("", "")
        assertNotNull(empty.username)
        assertNotNull(empty.password)
    }
}
