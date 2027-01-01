/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.account

import com.owncloud.android.MainApp
import com.owncloud.android.lib.resources.status.OCCapability

/**
 * Maps the server version reported in capabilities to a Nextcloud version the client can compare against.
 *
 * Artizhome servers use their own versioning, so the capabilities version of an Artizhome server is replaced with
 * the Nextcloud version whose API it implements.
 */
object CapabilityVersionNormalizer {
    private const val VERSION_SEPARATOR = "."
    private const val MAJOR_INDEX = 0
    private const val MINOR_INDEX = 1
    private const val MICRO_INDEX = 2

    @JvmStatic
    fun normalize(capability: OCCapability, productName: String?) {
        if (!ServerProduct.isArtizhome(productName)) return

        val equivalent = MainApp.ARTIZHOME_NEXTCLOUD_EQUIVALENT_VERSION
        if (!capability.version.isOlderThan(equivalent)) return

        val parts = equivalent.version.split(VERSION_SEPARATOR).mapNotNull { it.toIntOrNull() }
        capability.versionMayor = parts.getOrElse(MAJOR_INDEX) { capability.versionMayor }
        capability.versionMinor = parts.getOrElse(MINOR_INDEX) { capability.versionMinor }
        capability.versionMicro = parts.getOrElse(MICRO_INDEX) { capability.versionMicro }
    }
}
