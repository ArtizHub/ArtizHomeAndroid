/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.fragment

import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.resources.groupfolders.GroupfolderData

sealed class GroupfoldersLoadResult {
    data class Success(val groupfolders: Map<String, GroupfolderData>) : GroupfoldersLoadResult()
    data object Empty : GroupfoldersLoadResult()
    data object Error : GroupfoldersLoadResult()

    companion object {
        fun from(result: RemoteOperationResult<Map<String, GroupfolderData>>?): GroupfoldersLoadResult {
            if (result == null || !result.isSuccess) return Error

            val groupfolders = result.resultData ?: return Error
            return if (groupfolders.isEmpty()) Empty else Success(groupfolders)
        }
    }
}
