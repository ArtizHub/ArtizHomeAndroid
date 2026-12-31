/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings

import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.nextcloud.client.account.User
import com.nextcloud.repository.ChangePasswordRepository
import com.nextcloud.utils.SnackbarUtil
import com.owncloud.android.R
import com.owncloud.android.lib.common.accounts.AccountUtils
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.ui.activity.settings.util.registerForResult
import com.owncloud.android.ui.activity.settings.util.showIfAbsent
import com.owncloud.android.ui.dialog.ChangePasswordDialogFragment
import com.owncloud.android.ui.helpers.CredentialsUpdateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChangePasswordLauncher(
    private val fragment: Fragment,
    private val user: User,
    private val repository: ChangePasswordRepository
) {

    private val credentialsUpdateHelper = CredentialsUpdateHelper(fragment.requireContext())
    private val credentialsUpdateLauncher = fragment.registerForResult { }

    init {
        fragment.parentFragmentManager.setFragmentResultListener(
            ChangePasswordDialogFragment.REQUEST_KEY,
            fragment
        ) { _, _ -> onPasswordChanged() }
    }

    suspend fun isPasswordChangeSupported(): Boolean = repository.isPasswordChangeSupported()

    fun launch() {
        Log_OC.d(TAG, "Opening change password dialog")
        ChangePasswordDialogFragment()
            .showIfAbsent(fragment.parentFragmentManager, ChangePasswordDialogFragment.DIALOG_TAG)
    }

    private fun onPasswordChanged() {
        Log_OC.d(TAG, "Password changed, checking stored credentials")
        SnackbarUtil.show(fragment, R.string.change_password_success)

        fragment.lifecycleScope.launch {
            val credentialsValid = withContext(Dispatchers.IO) {
                credentialsUpdateHelper.areCurrentCredentialsValid(user)
            }
            Log_OC.d(TAG, "Stored credentials valid after password change: $credentialsValid")
            if (!credentialsValid) {
                requestCredentialsUpdate()
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun requestCredentialsUpdate() {
        val account = user.toPlatformAccount()
        Log_OC.d(TAG, "Requesting credentials update for ${account.name}")

        try {
            withContext(Dispatchers.IO) { credentialsUpdateHelper.invalidateCredentials(account) }
            credentialsUpdateLauncher.launch(credentialsUpdateHelper.createUpdateCredentialsIntent(account))
        } catch (e: AccountUtils.AccountNotFoundException) {
            Log_OC.e(TAG, "Account not found while requesting credentials update", e)
        }
    }

    companion object {
        private const val TAG = "ChangePassword"
    }
}
