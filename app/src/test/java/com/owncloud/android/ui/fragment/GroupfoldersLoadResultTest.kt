/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.fragment

import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.resources.groupfolders.GroupfolderData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupfoldersLoadResultTest {

    @Test
    fun `successful result with folders maps to success`() {
        val folders = mapOf("1" to GroupfolderData(1L, "team", 1024L, 2048L))

        val result = GroupfoldersLoadResult.from(successResult(folders))

        assertTrue(result is GroupfoldersLoadResult.Success)
        assertEquals(folders, (result as GroupfoldersLoadResult.Success).groupfolders)
    }

    @Test
    fun `successful result with empty map maps to empty`() {
        val result = GroupfoldersLoadResult.from(successResult(emptyMap()))

        assertEquals(GroupfoldersLoadResult.Empty, result)
    }

    @Test
    fun `failed result maps to error`() {
        val result = RemoteOperationResult<Map<String, GroupfolderData>>(RemoteOperationResult.ResultCode.UNKNOWN_ERROR)

        assertEquals(GroupfoldersLoadResult.Error, GroupfoldersLoadResult.from(result))
    }

    @Test
    fun `successful result without data maps to error`() {
        val result = RemoteOperationResult<Map<String, GroupfolderData>>(RemoteOperationResult.ResultCode.OK)

        assertEquals(GroupfoldersLoadResult.Error, GroupfoldersLoadResult.from(result))
    }

    @Test
    fun `missing result maps to error`() {
        assertEquals(GroupfoldersLoadResult.Error, GroupfoldersLoadResult.from(null))
    }

    private fun successResult(
        folders: Map<String, GroupfolderData>
    ): RemoteOperationResult<Map<String, GroupfolderData>> =
        RemoteOperationResult<Map<String, GroupfolderData>>(RemoteOperationResult.ResultCode.OK).apply {
            setResultData(folders)
        }
}
