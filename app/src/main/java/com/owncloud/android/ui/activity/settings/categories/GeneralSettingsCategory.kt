/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Alper Ozturk <alper.ozturk@nextcloud.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings.categories

import android.content.pm.PackageManager
import androidx.core.content.edit
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import com.nextcloud.client.account.User
import com.nextcloud.client.preferences.AppLanguage
import com.nextcloud.client.preferences.AppPreferences
import com.nextcloud.client.preferences.AppPreferencesImpl
import com.nextcloud.client.preferences.DarkMode
import com.nextcloud.client.updater.UpdateDialogFragment
import com.nextcloud.client.updater.UpdateManager
import com.nextcloud.client.updater.UpdateNotificationHelper
import com.nextcloud.client.updater.UpdateResult
import com.nextcloud.ui.dialog.chooseStorage.ChooseStorageLocationDialogFragment
import com.nextcloud.utils.SnackbarUtil
import com.owncloud.android.MainApp
import com.owncloud.android.R
import com.owncloud.android.datastorage.DataStorageProvider
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.ui.activity.settings.storage.migration.StorageMigration
import com.owncloud.android.ui.activity.settings.storage.migration.model.StorageMigrationProgressListener
import com.owncloud.android.ui.activity.settings.util.findThemedCategory
import com.owncloud.android.ui.activity.settings.util.setOnClickAction
import com.owncloud.android.ui.activity.settings.util.showIfAbsent
import com.owncloud.android.ui.dialog.LanguageSelectionDialog
import com.owncloud.android.ui.dialog.ThemeSelectionDialog
import com.owncloud.android.utils.theme.ViewThemeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GeneralSettingsCategory(
    private val fragment: PreferenceFragmentCompat,
    private val user: User,
    private val preferences: AppPreferences,
    private val viewThemeUtils: ViewThemeUtils,
    private val migrationScope: CoroutineScope
) : SettingsCategory,
    StorageMigrationProgressListener {

    private val activity = fragment.requireActivity()
    private val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(activity.applicationContext)
    private var storagePath = readStoragePath()
    private val updateManager = UpdateManager(activity.applicationContext)

    init {
        val fragmentManager = fragment.childFragmentManager

        fragmentManager.setFragmentResultListener(
            ChooseStorageLocationDialogFragment.REQUEST_KEY,
            fragment
        ) { _, result ->
            result.getString(ChooseStorageLocationDialogFragment.RESULT_STORAGE_PATH)?.let(::onStorageLocationSelected)
        }

        fragmentManager.setFragmentResultListener(ThemeSelectionDialog.REQUEST_KEY, fragment) { _, result ->
            result.getString(ThemeSelectionDialog.RESULT_DARK_MODE)?.let(::onThemeSelected)
        }

        fragmentManager.setFragmentResultListener(LanguageSelectionDialog.REQUEST_KEY, fragment) { _, result ->
            result.getString(LanguageSelectionDialog.RESULT_LANGUAGE)?.let(::onLanguageSelected)
        }
    }

    override fun setup() {
        fragment.findThemedCategory(CATEGORY_KEY, viewThemeUtils)

        fragment.findPreference<Preference>(AppPreferencesImpl.DATA_STORAGE_LOCATION)?.setOnClickAction {
            ChooseStorageLocationDialogFragment().showIfAbsent(
                fragment.childFragmentManager,
                ChooseStorageLocationDialogFragment.TAG
            )
        }

        setupThemePreference()
        setupLanguagePreference()
        setupUpdateCheckPreference()
    }

    override fun onStorageMigrationFinished(storagePath: String, succeed: Boolean) {
        if (!succeed) return

        saveStoragePath(storagePath)
    }

    override fun onCancelMigration() = Unit

    private fun setupThemePreference() {
        val themePreference = fragment.findPreference<Preference>(DARK_MODE_KEY) ?: return
        themePreference.setSummary(preferences.darkThemeMode.summaryResId)

        themePreference.setOnClickAction {
            ThemeSelectionDialog().showIfAbsent(fragment.childFragmentManager, ThemeSelectionDialog.TAG)
        }
    }

    private fun setupLanguagePreference() {
        val languagePreference = fragment.findPreference<Preference>(LANGUAGE_KEY) ?: return
        languagePreference.setSummary(AppLanguage.current().summaryResId)

        languagePreference.setOnClickAction {
            LanguageSelectionDialog().showIfAbsent(fragment.childFragmentManager, LanguageSelectionDialog.TAG)
        }
    }

    private fun setupUpdateCheckPreference() {
        val updatePreference = fragment.findPreference<Preference>(CHECK_FOR_UPDATES_KEY) ?: return
        updatePreference.setSummary(activity.getString(R.string.prefs_check_for_updates_summary, currentVersion()))

        updatePreference.setOnClickAction {
            checkForUpdates()
        }
    }

    private fun checkForUpdates() {
        val progressSnackbar = SnackbarUtil.showIndefinite(fragment, R.string.update_check_in_progress)

        migrationScope.launch {
            val result = updateManager.checkAndUpdate()
            withContext(Dispatchers.Main) {
                SnackbarUtil.dismiss(progressSnackbar)
                showUpdateResult(result)
            }
        }
    }

    private fun showUpdateResult(result: UpdateResult) {
        if (!fragment.isAdded) return

        when (result) {
            is UpdateResult.Downloaded -> {
                showUpdateAvailable(result.version, result.apkFile)
            }

            UpdateResult.UpToDate -> {
                SnackbarUtil.show(fragment, R.string.update_check_up_to_date)
            }

            UpdateResult.NoApkFound -> {
                SnackbarUtil.show(fragment, R.string.update_check_no_apk)
            }

            is UpdateResult.Error -> {
                SnackbarUtil.show(fragment, R.string.update_check_error, result.message)
            }

            is UpdateResult.UpdateAvailable -> Unit // checkAndUpdate() downloads before returning this
        }
    }

    private fun showUpdateAvailable(version: String, apkFile: java.io.File) {
        UpdateDialogFragment.show(
            fragmentManager = fragment.childFragmentManager,
            version = version,
            releaseNotes = null,
            onInstallClick = {
                UpdateNotificationHelper.installApk(activity, apkFile)
            }
        )
    }

    private fun currentVersion(): String = try {
        activity.packageManager.getPackageInfo(activity.packageName, 0).versionName.orEmpty()
    } catch (exception: PackageManager.NameNotFoundException) {
        Log_OC.w(TAG, "The installed package version could not be read: ${exception.message}")
        ""
    }

    private fun onStorageLocationSelected(newPath: String) {
        if (DataStorageProvider.instance.isSameLocation(storagePath, newPath)) return

        StorageMigration(activity, user, storagePath, newPath, viewThemeUtils, migrationScope, this).migrate()
    }

    private fun onThemeSelected(themeValue: String) {
        val mode = DarkMode.entries.firstOrNull { it.name == themeValue } ?: DarkMode.SYSTEM

        fragment.findPreference<Preference>(DARK_MODE_KEY)?.setSummary(mode.summaryResId)
    }

    private fun onLanguageSelected(languageValue: String) {
        val language = AppLanguage.entries.firstOrNull { it.name == languageValue } ?: AppLanguage.SYSTEM

        fragment.findPreference<Preference>(LANGUAGE_KEY)?.setSummary(language.summaryResId)
    }

    private fun readStoragePath(): String {
        val defaultPath = activity.applicationContext.filesDir.absolutePath

        return sharedPreferences.getString(AppPreferencesImpl.STORAGE_PATH, defaultPath) ?: defaultPath
    }

    private fun saveStoragePath(newStoragePath: String) {
        storagePath = newStoragePath
        MainApp.setStoragePath(newStoragePath)

        sharedPreferences.edit { putString(AppPreferencesImpl.STORAGE_PATH, newStoragePath) }
    }

    companion object {
        private const val TAG = "GeneralSettingsCategory"
        private const val CATEGORY_KEY = "general"
        private const val DARK_MODE_KEY = "darkMode"
        private const val LANGUAGE_KEY = "language"
        private const val CHECK_FOR_UPDATES_KEY = "check_for_updates"
    }
}
