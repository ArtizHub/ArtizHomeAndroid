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
        val url = buildUrl(client)
        val method = PutMethod(
            url,
            true,
            FormBody.Builder()
                .add(PARAM_KEY, FIELD_PASSWORD)
                .add(PARAM_VALUE, newPassword)
                .build()
        )

        Log_OC.d(TAG, "Sending password change request: PUT $url, new password length=${newPassword.length}")

        return try {
            val httpStatus = client.execute(method)
            val responseBody = method.getResponseBodyAsString()
            val notConfirmedHeader = method.getResponseHeader(HEADER_NOT_CONFIRMED)

            Log_OC.d(
                TAG,
                "Password change response: httpStatus=$httpStatus, " +
                    "notConfirmedHeader=$notConfirmedHeader, body=${responseBody.take(MAX_LOGGED_BODY_LENGTH)}"
            )

            val result = ChangePasswordResponseParser.parse(httpStatus, responseBody, notConfirmedHeader)
            Log_OC.d(TAG, "Password change result: $result")
            result
        } catch (e: IOException) {
            Log_OC.e(TAG, "Password change request failed for user $userId", e)
            ChangePasswordResult.NetworkError
        } finally {
            method.releaseConnection()
        }
    }

    private fun buildUrl(client: NextcloudClient): String =
        "${client.baseUri}$USERS_PATH${Uri.encode(userId)}?$PARAM_FORMAT=$FORMAT_JSON"

    companion object {
        private const val TAG = "ChangePassword"
        private const val USERS_PATH = "/ocs/v2.php/cloud/users/"
        private const val HEADER_NOT_CONFIRMED = "X-NC-Auth-NotConfirmed"
        private const val PARAM_KEY = "key"
        private const val PARAM_VALUE = "value"
        private const val PARAM_FORMAT = "format"
        private const val FORMAT_JSON = "json"
        private const val FIELD_PASSWORD = "password"
        private const val MAX_LOGGED_BODY_LENGTH = 500
    }
}
