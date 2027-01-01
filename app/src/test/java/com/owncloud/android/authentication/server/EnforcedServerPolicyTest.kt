/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.authentication.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnforcedServerPolicyTest {

    @Test
    fun `primary server is the first enforced server`() {
        val json = "[{\"name\":\"artizhome\",\"url\":\"https://artizhome.ru\"}]"

        val server = EnforcedServerPolicy.primaryServer(json)

        assertEquals("artizhome", server?.name)
        assertEquals("https://artizhome.ru", server?.url)
    }

    @Test
    fun `primary server is null when no server is enforced`() {
        assertNull(EnforcedServerPolicy.primaryServer(""))
    }
}
