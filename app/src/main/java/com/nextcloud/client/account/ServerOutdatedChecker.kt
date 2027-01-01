/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.account

import com.owncloud.android.MainApp
import com.owncloud.android.lib.resources.status.OwnCloudVersion

/**
 * Decides whether a server version has reached end of life.
 *
 * Artizhome servers use their own versioning, so their versions are compared against an Artizhome threshold
 * instead of the Nextcloud one.
 */
object ServerOutdatedChecker {
    @JvmStatic
    fun isOutdated(
        version: OwnCloudVersion,
        productName: String?,
        hasExtendedSupport: Boolean,
        hasValidSubscription: Boolean
    ): Boolean {
        if (hasExtendedSupport || hasValidSubscription) {
            return false
        }

        return if (ServerProduct.isArtizhome(productName)) {
            version.isOlderThan(MainApp.ARTIZHOME_OUTDATED_SERVER_VERSION)
        } else {
            MainApp.OUTDATED_SERVER_VERSION.isSameMajorVersion(version) ||
                version.isOlderThan(MainApp.OUTDATED_SERVER_VERSION)
        }
    }
}
