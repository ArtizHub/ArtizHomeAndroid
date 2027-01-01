/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.preferences

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.owncloud.android.R

enum class AppLanguage(@StringRes val summaryResId: Int) {
    SYSTEM(R.string.prefs_value_language_system),
    ENGLISH(R.string.prefs_value_language_english),
    RUSSIAN(R.string.prefs_value_language_russian);

    fun apply() {
        AppCompatDelegate.setApplicationLocales(toLocaleList())
    }

    private fun toLocaleList(): LocaleListCompat = when (this) {
        SYSTEM -> LocaleListCompat.getEmptyLocaleList()
        ENGLISH -> LocaleListCompat.forLanguageTags(LANGUAGE_CODE_ENGLISH)
        RUSSIAN -> LocaleListCompat.forLanguageTags(LANGUAGE_CODE_RUSSIAN)
    }

    companion object {
        private const val LANGUAGE_CODE_ENGLISH = "en"
        private const val LANGUAGE_CODE_RUSSIAN = "ru"

        fun current(): AppLanguage {
            val locale = AppCompatDelegate.getApplicationLocales()[0] ?: return SYSTEM

            return if (locale.language == LANGUAGE_CODE_RUSSIAN) RUSSIAN else ENGLISH
        }
    }
}
