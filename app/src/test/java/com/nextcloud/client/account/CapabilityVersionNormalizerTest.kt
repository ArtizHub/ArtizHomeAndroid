/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.account

import com.owncloud.android.lib.resources.status.OCCapability
import org.junit.Assert.assertEquals
import org.junit.Test

class CapabilityVersionNormalizerTest {

    @Test
    fun `artizhome capability version is replaced with the nextcloud equivalent`() {
        val capability = capability(1, 1, 0)

        CapabilityVersionNormalizer.normalize(capability, ServerProduct.ARTIZHOME)

        assertEquals(32, capability.versionMayor)
        assertEquals(0, capability.versionMinor)
        assertEquals(0, capability.versionMicro)
    }

    @Test
    fun `nextcloud capability version is kept as reported`() {
        val capability = capability(31, 0, 1)

        CapabilityVersionNormalizer.normalize(capability, "Nextcloud")

        assertEquals(31, capability.versionMayor)
        assertEquals(0, capability.versionMinor)
        assertEquals(1, capability.versionMicro)
    }

    @Test
    fun `capability without product name is kept as reported`() {
        val capability = capability(1, 1, 0)

        CapabilityVersionNormalizer.normalize(capability, null)

        assertEquals(1, capability.versionMayor)
        assertEquals(1, capability.versionMinor)
        assertEquals(0, capability.versionMicro)
    }

    @Test
    fun `artizhome capability already at the equivalent version is not changed`() {
        val capability = capability(32, 0, 0)

        CapabilityVersionNormalizer.normalize(capability, ServerProduct.ARTIZHOME)

        assertEquals(32, capability.versionMayor)
        assertEquals(0, capability.versionMinor)
        assertEquals(0, capability.versionMicro)
    }

    @Test
    fun `normalization is idempotent`() {
        val capability = capability(1, 1, 0)

        CapabilityVersionNormalizer.normalize(capability, ServerProduct.ARTIZHOME)
        CapabilityVersionNormalizer.normalize(capability, ServerProduct.ARTIZHOME)

        assertEquals(32, capability.versionMayor)
        assertEquals(0, capability.versionMinor)
        assertEquals(0, capability.versionMicro)
    }

    private fun capability(major: Int, minor: Int, micro: Int): OCCapability = OCCapability().apply {
        versionMayor = major
        versionMinor = minor
        versionMicro = micro
    }
}
