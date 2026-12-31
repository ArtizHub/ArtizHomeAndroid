/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.dialog

import androidx.annotation.StringRes
import com.owncloud.android.R

enum class ChangePasswordValidationError(@StringRes val messageRes: Int) {
    EMPTY_FIELDS(R.string.change_password_error_empty),
    MISMATCH(R.string.change_password_error_mismatch),
    TOO_LONG(R.string.change_password_error_too_long)
}
