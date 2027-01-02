/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.resources.groupfolders

import com.google.gson.annotations.SerializedName

data class GroupfolderData(
    val id: Long,
    @SerializedName("mount_point")
    val mountPoint: String,
    val size: Long,
    val quota: Long
)
