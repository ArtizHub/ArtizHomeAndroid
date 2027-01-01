/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.utils.extensions

import com.nextcloud.android.lib.resources.groupfolders.Groupfolder
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupfolderExtensionsTest {

    @Test
    fun `normalized path adds leading slash`() {
        val groupfolder = Groupfolder(1L, "team")

        assertEquals("/team", groupfolder.normalizedPath())
    }

    @Test
    fun `normalized path keeps single leading slash`() {
        assertEquals("/team", normalizeGroupfolderPath("/team"))
    }

    @Test
    fun `normalized path trims trailing slash`() {
        assertEquals("/team", normalizeGroupfolderPath("team/"))
        assertEquals("/team", normalizeGroupfolderPath("/team/"))
    }

    @Test
    fun `normalized path keeps nested path`() {
        assertEquals("/subfolder/group", normalizeGroupfolderPath("/subfolder/group"))
        assertEquals("/subfolder/group", normalizeGroupfolderPath("subfolder/group"))
    }
}
