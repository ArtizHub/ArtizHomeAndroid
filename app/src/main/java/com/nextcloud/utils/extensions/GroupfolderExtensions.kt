/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.utils.extensions

import com.owncloud.android.lib.resources.users.GetUserInfoRemoteOperation
import com.owncloud.android.resources.groupfolders.GroupfolderData
import com.owncloud.android.resources.groupfolders.GroupfolderQuota

fun GroupfolderData.normalizedPath(): String = normalizeGroupfolderPath(mountPoint)

fun normalizeGroupfolderPath(path: String): String = "/" + path.trim('/')

fun GroupfolderData.quotaState(): GroupfolderQuota = when {
    quota > 0 -> GroupfolderQuota.Limited(quota)
    quota == 0L -> GroupfolderQuota.NoSpace
    quota == GetUserInfoRemoteOperation.SPACE_UNLIMITED -> GroupfolderQuota.Unlimited
    else -> GroupfolderQuota.Unknown
}
