/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.client.account

/**
 * Product name a server reports in the `productname` field of `/status.php`.
 */
object ServerProduct {
    const val ARTIZHOME = "artizhome"

    /** AccountManager user data key holding the product name of the account's server. */
    const val ACCOUNT_DATA_KEY = "oc_product_name"

    @JvmStatic
    fun isArtizhome(productName: String?): Boolean = ARTIZHOME.equals(productName?.trim(), ignoreCase = true)
}
