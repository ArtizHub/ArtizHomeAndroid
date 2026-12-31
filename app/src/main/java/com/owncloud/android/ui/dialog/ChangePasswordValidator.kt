/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.dialog

object ChangePasswordValidator {

    // Matches IUserManager::MAX_PASSWORD_LENGTH on the server
    private const val MAX_PASSWORD_LENGTH = 469

    fun validate(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): ChangePasswordValidationError? = when {
        currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty() ->
            ChangePasswordValidationError.EMPTY_FIELDS

        newPassword.length > MAX_PASSWORD_LENGTH -> ChangePasswordValidationError.TOO_LONG

        newPassword != confirmPassword -> ChangePasswordValidationError.MISMATCH

        else -> null
    }
}
