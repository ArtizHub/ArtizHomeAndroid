/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.operations

import android.net.Uri
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.PutMethod
import com.owncloud.android.lib.common.utils.Log_OC
import okhttp3.FormBody
import java.io.IOException

class ChangePasswordOperation(private val userId: String, private val newPassword: String) {

    fun execute(client: NextcloudClient): ChangePasswordResult {
        val method = PutMethod(
            buildUrl(client),
            true,
            FormBody.Builder()
                .add(PARAM_KEY, FIELD_PASSWORD)
                .add(PARAM_VALUE, newPassword)
                .build()
        )

        return try {
            val httpStatus = client.execute(method)
            ChangePasswordResponseParser.parse(
                httpStatus,
                method.getResponseBodyAsString(),
                method.getResponseHeader(HEADER_NOT_CONFIRMED)
            )
        } catch (e: IOException) {
            Log_OC.e(TAG, "Changing password for user $userId failed", e)
            ChangePasswordResult.NetworkError
        } finally {
            method.releaseConnection()
        }
    }

    private fun buildUrl(client: NextcloudClient): String =
        "${client.baseUri}$USERS_PATH${Uri.encode(userId)}?$PARAM_FORMAT=$FORMAT_JSON"

    companion object {
        private val TAG = ChangePasswordOperation::class.java.simpleName
        private const val USERS_PATH = "/ocs/v2.php/cloud/users/"
        private const val HEADER_NOT_CONFIRMED = "X-NC-Auth-NotConfirmed"
        private const val PARAM_KEY = "key"
        private const val PARAM_VALUE = "value"
        private const val PARAM_FORMAT = "format"
        private const val FORMAT_JSON = "json"
        private const val FIELD_PASSWORD = "password"
    }
}
