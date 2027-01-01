/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.account

import com.owncloud.android.lib.resources.status.NextcloudVersion
import com.owncloud.android.lib.resources.status.OwnCloudVersion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerOutdatedCheckerTest {

    @Test
    fun `artizhome server older than 1_1_1 is outdated`() {
        assertTrue(isOutdated(OwnCloudVersion("1.0.9"), ServerProduct.ARTIZHOME))
        assertTrue(isOutdated(OwnCloudVersion("1.1.0"), ServerProduct.ARTIZHOME))
        assertTrue(isOutdated(OwnCloudVersion("1.1.0.9"), ServerProduct.ARTIZHOME))
    }

    @Test
    fun `artizhome server 1_1_1 or newer is up to date`() {
        assertFalse(isOutdated(OwnCloudVersion("1.1.1"), ServerProduct.ARTIZHOME))
        assertFalse(isOutdated(OwnCloudVersion("1.1.1.0"), ServerProduct.ARTIZHOME))
        assertFalse(isOutdated(OwnCloudVersion("1.2.0"), ServerProduct.ARTIZHOME))
    }

    @Test
    fun `artizhome product name is matched case insensitively`() {
        assertFalse(isOutdated(OwnCloudVersion("1.1.1"), "Artizhome"))
        assertTrue(isOutdated(OwnCloudVersion("1.0.0"), " ARTIZHOME "))
    }

    @Test
    fun `artizhome server with extended support or subscription is never outdated`() {
        val version = OwnCloudVersion("1.0.0")

        assertFalse(isOutdated(version, ServerProduct.ARTIZHOME, hasExtendedSupport = true))
        assertFalse(isOutdated(version, ServerProduct.ARTIZHOME, hasValidSubscription = true))
    }

    @Test
    fun `nextcloud server is compared against the nextcloud threshold`() {
        assertTrue(isOutdated(NextcloudVersion.nextcloud_30, "Nextcloud"))
        assertFalse(isOutdated(NextcloudVersion.nextcloud_31, "Nextcloud"))
    }

    @Test
    fun `server without product name keeps the nextcloud threshold`() {
        assertTrue(isOutdated(NextcloudVersion.nextcloud_30, null))
        assertFalse(isOutdated(NextcloudVersion.nextcloud_31, null))
    }

    private fun isOutdated(
        version: OwnCloudVersion,
        productName: String?,
        hasExtendedSupport: Boolean = false,
        hasValidSubscription: Boolean = false
    ): Boolean = ServerOutdatedChecker.isOutdated(version, productName, hasExtendedSupport, hasValidSubscription)
}
