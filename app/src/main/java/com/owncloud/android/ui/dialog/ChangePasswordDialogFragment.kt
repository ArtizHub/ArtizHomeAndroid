/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nextcloud.client.di.Injectable
import com.nextcloud.repository.ChangePasswordRepository
import com.owncloud.android.R
import com.owncloud.android.databinding.DialogChangePasswordBinding
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.operations.ChangePasswordResult
import com.owncloud.android.ui.dialog.extensions.themeButtons
import com.owncloud.android.utils.theme.ViewThemeUtils
import kotlinx.coroutines.launch
import javax.inject.Inject

class ChangePasswordDialogFragment :
    DialogFragment(),
    Injectable {

    @Inject
    lateinit var viewThemeUtils: ViewThemeUtils

    @Inject
    lateinit var changePasswordRepository: ChangePasswordRepository

    private lateinit var binding: DialogChangePasswordBinding
    private var positiveButton: MaterialButton? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogChangePasswordBinding.inflate(layoutInflater)

        viewThemeUtils.material.run {
            colorTextInputLayout(binding.currentPasswordContainer)
            colorTextInputLayout(binding.newPasswordContainer)
            colorTextInputLayout(binding.confirmPasswordContainer)
        }

        binding.currentPassword.doAfterTextChanged { onInputChanged() }
        binding.newPassword.doAfterTextChanged { onInputChanged() }
        binding.confirmPassword.doAfterTextChanged { onInputChanged() }

        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.change_password_dialog_title)
            .setView(binding.root)
            .setPositiveButton(R.string.change_password_action, null)
            .setNegativeButton(R.string.common_cancel, null)

        viewThemeUtils.dialog.colorMaterialAlertDialogBackground(requireContext(), builder)

        return builder.create()
    }

    override fun onStart() {
        super.onStart()
        dialog?.themeButtons(viewThemeUtils)

        positiveButton = (dialog as? AlertDialog)?.getButton(AlertDialog.BUTTON_POSITIVE) as? MaterialButton
        positiveButton?.setOnClickListener { submit() }
        updatePositiveButtonState()
    }

    private fun onInputChanged() {
        binding.errorMessage.isVisible = false
        updatePositiveButtonState()
    }

    private fun updatePositiveButtonState() {
        positiveButton?.isEnabled = validationError() == null
    }

    private fun validationError(): ChangePasswordValidationError? = ChangePasswordValidator.validate(
        currentPassword = binding.currentPassword.text?.toString().orEmpty(),
        newPassword = binding.newPassword.text?.toString().orEmpty(),
        confirmPassword = binding.confirmPassword.text?.toString().orEmpty()
    )

    private fun submit() {
        val error = validationError()
        if (error != null) {
            Log_OC.d(TAG, "Password change not submitted: validation failed with $error")
            showError(getString(error.messageRes))
            return
        }

        val currentPassword = binding.currentPassword.text?.toString().orEmpty()
        val newPassword = binding.newPassword.text?.toString().orEmpty()
        Log_OC.d(TAG, "Submitting password change: new password length=${newPassword.length}")

        setLoading(true)
        lifecycleScope.launch {
            val result = changePasswordRepository.changePassword(currentPassword, newPassword)
            Log_OC.d(TAG, "Password change completed: $result")
            setLoading(false)
            onPasswordChangeResult(result)
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressIndicator.isVisible = loading
        binding.currentPassword.isEnabled = !loading
        binding.newPassword.isEnabled = !loading
        binding.confirmPassword.isEnabled = !loading
        positiveButton?.isEnabled = !loading && validationError() == null
    }

    private fun onPasswordChangeResult(result: ChangePasswordResult) {
        when (result) {
            ChangePasswordResult.Success -> {
                setFragmentResult(REQUEST_KEY, bundleOf())
                dismiss()
            }

            else -> showError(errorMessage(result))
        }
    }

    private fun errorMessage(result: ChangePasswordResult): String = when (result) {
        ChangePasswordResult.WrongCurrentPassword -> getString(R.string.change_password_error_wrong_current_password)

        ChangePasswordResult.ConfirmationRequired ->
            getString(R.string.change_password_error_confirmation_required)

        ChangePasswordResult.InvalidPassword -> getString(R.string.change_password_error_too_long)

        ChangePasswordResult.NotSupported -> getString(R.string.change_password_error_not_supported)

        ChangePasswordResult.NetworkError -> getString(R.string.change_password_error_network)

        is ChangePasswordResult.PasswordPolicyViolation ->
            result.message?.takeIf { it.isNotBlank() } ?: getString(R.string.change_password_error_password_policy)

        else -> getString(R.string.change_password_error_unknown)
    }

    private fun showError(message: String) {
        binding.errorMessage.text = message
        binding.errorMessage.isVisible = true
    }

    companion object {
        private const val TAG = "ChangePassword"
        const val DIALOG_TAG = "change_password_dialog"
        const val REQUEST_KEY = "change_password_request"
    }
}
