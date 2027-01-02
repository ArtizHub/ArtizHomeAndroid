/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.resources.groupfolders

sealed interface GroupfolderQuota {
    data class Limited(val limit: Long) : GroupfolderQuota
    data object NoSpace : GroupfolderQuota
    data object Unlimited : GroupfolderQuota
    data object Unknown : GroupfolderQuota
}
