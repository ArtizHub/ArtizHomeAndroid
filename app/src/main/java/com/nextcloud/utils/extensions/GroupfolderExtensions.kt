/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.utils.extensions

import com.nextcloud.android.lib.resources.groupfolders.Groupfolder

fun Groupfolder.normalizedPath(): String = normalizeGroupfolderPath(mountPoint)

fun normalizeGroupfolderPath(path: String): String = "/" + path.trim('/')
