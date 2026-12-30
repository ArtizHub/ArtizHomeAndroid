/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.updater

import android.app.Dialog
import android.os.Bundle
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import com.owncloud.android.ui.activity.settings.util.showIfAbsent

/**
 * Shows [UpdateDialog] for an available update. The APK must already be downloaded.
 */
class UpdateDialogFragment : DialogFragment() {

    private var onInstall: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val version = requireArguments().getString(ARG_VERSION).orEmpty()
        val releaseNotes = requireArguments().getString(ARG_RELEASE_NOTES)

        val composeView = ComposeView(requireContext()).apply {
            setContent {
                MaterialTheme {
                    UpdateDialog(
                        version = version,
                        releaseNotes = releaseNotes,
                        onDismiss = { dismiss() },
                        onInstall = {
                            dismiss()
                            onInstall?.invoke()
                        }
                    )
                }
            }
        }

        return Dialog(requireContext()).apply {
            setContentView(composeView)
            setCanceledOnTouchOutside(true)
        }
    }

    companion object {
        const val TAG = "update_dialog"
        private const val ARG_VERSION = "version"
        private const val ARG_RELEASE_NOTES = "release_notes"

        fun show(fragmentManager: FragmentManager, version: String, releaseNotes: String?, onInstallClick: () -> Unit) {
            UpdateDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_VERSION, version)
                    putString(ARG_RELEASE_NOTES, releaseNotes)
                }
                onInstall = onInstallClick
            }.showIfAbsent(fragmentManager, TAG)
        }
    }
}
