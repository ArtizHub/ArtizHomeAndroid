/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.utils.extensions

import com.owncloud.android.lib.resources.users.GetUserInfoRemoteOperation
import com.owncloud.android.resources.groupfolders.GroupfolderData
import com.owncloud.android.resources.groupfolders.GroupfolderQuota
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupfolderExtensionsTest {

    @Test
    fun `normalized path adds leading slash`() {
        val groupfolder = GroupfolderData(1L, "team", 0L, 0L)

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

    @Test
    fun `positive quota maps to limited`() {
        val groupfolder = GroupfolderData(1L, "team", 100L, 1024L)

        assertEquals(GroupfolderQuota.Limited(1024L), groupfolder.quotaState())
    }

    @Test
    fun `zero quota maps to no space`() {
        val groupfolder = GroupfolderData(1L, "team", 100L, 0L)

        assertEquals(GroupfolderQuota.NoSpace, groupfolder.quotaState())
    }

    @Test
    fun `unlimited quota maps to unlimited`() {
        val groupfolder = GroupfolderData(1L, "team", 100L, GetUserInfoRemoteOperation.SPACE_UNLIMITED)

        assertEquals(GroupfolderQuota.Unlimited, groupfolder.quotaState())
    }

    @Test
    fun `unresolved quota codes map to unknown`() {
        val unresolvedCodes = listOf(
            GetUserInfoRemoteOperation.SPACE_NOT_COMPUTED,
            GetUserInfoRemoteOperation.SPACE_UNKNOWN,
            // groupfolders FolderManager::SPACE_DEFAULT, resolved by the server into a real quota
            GROUPFOLDER_SPACE_DEFAULT
        )

        unresolvedCodes.forEach { quota ->
            val groupfolder = GroupfolderData(1L, "team", 100L, quota)

            assertEquals(GroupfolderQuota.Unknown, groupfolder.quotaState())
        }
    }

    companion object {
        private const val GROUPFOLDER_SPACE_DEFAULT = -4L
    }
}
