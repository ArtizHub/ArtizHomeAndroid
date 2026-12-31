/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.operations

sealed interface ChangePasswordResult {
    data object Success : ChangePasswordResult

    data object WrongCurrentPassword : ChangePasswordResult

    data object ConfirmationRequired : ChangePasswordResult

    data object InvalidPassword : ChangePasswordResult

    data class PasswordPolicyViolation(val message: String?) : ChangePasswordResult

    data object NotSupported : ChangePasswordResult

    data object NetworkError : ChangePasswordResult

    data object UnknownError : ChangePasswordResult
}
