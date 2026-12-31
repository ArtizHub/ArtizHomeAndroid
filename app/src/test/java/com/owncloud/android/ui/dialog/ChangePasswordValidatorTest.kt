/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChangePasswordValidatorTest {

    @Test
    fun validateEmptyFields() {
        val result = ChangePasswordValidator.validate("current", "", "")

        assertEquals(ChangePasswordValidationError.EMPTY_FIELDS, result)
    }

    @Test
    fun validateMismatch() {
        val result = ChangePasswordValidator.validate("current", "newPassword", "otherPassword")

        assertEquals(ChangePasswordValidationError.MISMATCH, result)
    }

    @Test
    fun validateTooLongPassword() {
        val tooLong = "a".repeat(MAX_PASSWORD_LENGTH + 1)

        val result = ChangePasswordValidator.validate("current", tooLong, tooLong)

        assertEquals(ChangePasswordValidationError.TOO_LONG, result)
    }

    @Test
    fun validateMaxLengthPassword() {
        val maxLength = "a".repeat(MAX_PASSWORD_LENGTH)

        val result = ChangePasswordValidator.validate("current", maxLength, maxLength)

        assertNull(result)
    }

    @Test
    fun validateValidInput() {
        val result = ChangePasswordValidator.validate("current", "newPassword", "newPassword")

        assertNull(result)
    }

    companion object {
        private const val MAX_PASSWORD_LENGTH = 469
    }
}
