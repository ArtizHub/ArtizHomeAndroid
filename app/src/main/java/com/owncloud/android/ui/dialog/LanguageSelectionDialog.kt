/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nextcloud.client.di.Injectable
import com.nextcloud.client.preferences.AppLanguage
import com.owncloud.android.R
import com.owncloud.android.databinding.DialogLanguageSelectionBinding
import com.owncloud.android.ui.dialog.extensions.themeButtons
import com.owncloud.android.utils.theme.ViewThemeUtils
import javax.inject.Inject

class LanguageSelectionDialog :
    DialogFragment(),
    Injectable {

    @Inject
    lateinit var viewThemeUtils: ViewThemeUtils

    private lateinit var binding: DialogLanguageSelectionBinding

    private var selectedLanguage: AppLanguage = AppLanguage.SYSTEM

    override fun onStart() {
        super.onStart()
        dialog?.themeButtons(viewThemeUtils)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogLanguageSelectionBinding.inflate(layoutInflater)

        selectedLanguage = AppLanguage.current()
        val radioGroup = binding.languageRadioGroup

        viewThemeUtils.platform.run {
            colorTextView(binding.dialogTitle)
            themeRadioButton(binding.languageSystem)
            themeRadioButton(binding.languageEnglish)
            themeRadioButton(binding.languageRussian)
        }

        when (selectedLanguage) {
            AppLanguage.SYSTEM -> radioGroup.check(R.id.language_system)
            AppLanguage.ENGLISH -> radioGroup.check(R.id.language_english)
            AppLanguage.RUSSIAN -> radioGroup.check(R.id.language_russian)
        }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedLanguage = when (checkedId) {
                R.id.language_system -> AppLanguage.SYSTEM
                R.id.language_english -> AppLanguage.ENGLISH
                R.id.language_russian -> AppLanguage.RUSSIAN
                else -> AppLanguage.SYSTEM
            }
        }

        val builder = MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .setPositiveButton(R.string.common_ok) { _, _ ->
                applyLanguage(selectedLanguage)
                dismiss()
            }

        viewThemeUtils.dialog.colorMaterialAlertDialogBackground(requireContext(), builder)

        return builder.create()
    }

    private fun applyLanguage(language: AppLanguage) {
        language.apply()

        setFragmentResult(REQUEST_KEY, bundleOf(RESULT_LANGUAGE to language.name))
    }

    companion object {
        const val TAG = "language_selection"
        const val REQUEST_KEY = "language_selection_request"
        const val RESULT_LANGUAGE = "language"
    }
}
