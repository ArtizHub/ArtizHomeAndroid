/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.nextcloud.repository

import android.content.Context
import android.net.Uri
import com.google.gson.JsonParser
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.OwnCloudBasicCredentials
import com.owncloud.android.lib.common.OwnCloudClientFactory
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.operations.ChangePasswordOperation
import com.owncloud.android.operations.ChangePasswordResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.httpclient.HttpStatus
import java.io.IOException
import javax.inject.Inject

class ChangePasswordRepository @Inject constructor(
    private val context: Context,
    private val clientRepository: ClientRepository
) {

    suspend fun isPasswordChangeSupported(): Boolean = withContext(Dispatchers.IO) {
        Log_OC.d(TAG, "Checking whether password change is supported")
        val client = clientRepository.getNextcloudClient()
        if (client == null) {
            Log_OC.w(TAG, "Password change support check skipped: client is null")
            return@withContext false
        }

        val capabilities = fetchCurrentUserCapabilities(client)
        Log_OC.d(TAG, "Password change support: $capabilities")
        capabilities?.canChangePassword == true
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): ChangePasswordResult =
        withContext(Dispatchers.IO) {
            Log_OC.d(
                TAG,
                "Password change started: current length=${currentPassword.length}, new length=${newPassword.length}"
            )

            val client = clientRepository.getNextcloudClient()
            if (client == null) {
                Log_OC.w(TAG, "Password change aborted: client is null")
                return@withContext ChangePasswordResult.NetworkError
            }

            val currentUser = fetchCurrentUserCapabilities(client)
            if (currentUser == null) {
                Log_OC.w(TAG, "Password change aborted: current user capabilities are unavailable")
                return@withContext ChangePasswordResult.NetworkError
            }
            val baseUri = client.baseUri

            val passwordClient = createPasswordAuthClient(baseUri, currentUser.id, currentPassword)
            val result = ChangePasswordOperation(currentUser.id, newPassword).execute(passwordClient)

            if (isAmbiguous(result)) {
                // The change can be applied even though the response was lost, unexpected or a retried
                // request authenticated with the password that had just been replaced.
                val newPasswordAccepted = isPasswordAccepted(baseUri, currentUser.id, newPassword)
                val currentPasswordAccepted = isPasswordAccepted(baseUri, currentUser.id, currentPassword)
                Log_OC.d(
                    TAG,
                    "Password change verification after $result: " +
                        "newPasswordAccepted=$newPasswordAccepted, currentPasswordAccepted=$currentPasswordAccepted"
                )
                if (newPasswordAccepted && !currentPasswordAccepted) {
                    return@withContext ChangePasswordResult.Success
                }
            }

            Log_OC.d(TAG, "Password change finished with result $result")
            result
        }

    private fun isAmbiguous(result: ChangePasswordResult): Boolean =
        result == ChangePasswordResult.WrongCurrentPassword ||
            result == ChangePasswordResult.NetworkError ||
            result == ChangePasswordResult.UnknownError

    private fun fetchCurrentUserCapabilities(client: NextcloudClient): CurrentUserCapabilities? {
        val url = "${client.baseUri}$CURRENT_USER_PATH?$PARAM_FORMAT=$FORMAT_JSON"
        val method = GetMethod(url, true)
        Log_OC.d(TAG, "Reading current user capabilities: GET $url")

        return try {
            val status = client.execute(method)
            val responseBody = method.getResponseBodyAsString()
            Log_OC.d(
                TAG,
                "Current user capabilities response: httpStatus=$status, " +
                    "body=${responseBody.take(MAX_LOGGED_BODY_LENGTH)}"
            )
            if (status != HttpStatus.SC_OK) {
                Log_OC.w(TAG, "Reading current user failed with status $status")
                return null
            }
            parseCurrentUserCapabilities(responseBody)
        } catch (e: IOException) {
            Log_OC.e(TAG, "Reading current user failed", e)
            null
        } finally {
            method.releaseConnection()
        }
    }

    private fun parseCurrentUserCapabilities(responseBody: String): CurrentUserCapabilities? = runCatching {
        val data = JsonParser.parseString(responseBody).asJsonObject
            .getAsJsonObject(NODE_OCS)
            .getAsJsonObject(NODE_DATA)

        CurrentUserCapabilities(
            id = data.get(NODE_ID).asString,
            canChangePassword = data.getAsJsonObject(NODE_BACKEND_CAPABILITIES)
                .get(NODE_SET_PASSWORD).asBoolean
        )
    }.onFailure { Log_OC.e(TAG, "Could not parse current user capabilities", it) }.getOrNull()

    private fun isPasswordAccepted(baseUri: Uri, userId: String, password: String): Boolean {
        val client = createPasswordAuthClient(baseUri, userId, password)
        return fetchCurrentUserCapabilities(client) != null
    }

    private fun createPasswordAuthClient(baseUri: Uri, userId: String, password: String): NextcloudClient {
        Log_OC.d(TAG, "Creating password auth client: baseUri=$baseUri, userId=$userId")
        val credentials = OwnCloudBasicCredentials(userId, password).toOkHttpCredentials()
        val factoryClient = OwnCloudClientFactory.createNextcloudClient(baseUri, userId, credentials, context, false)

        // A retried or redirected request would authenticate with the password that was just replaced
        val noRetryClient = factoryClient.client.newBuilder()
            .retryOnConnectionFailure(false)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        return NextcloudClient(baseUri, userId, credentials, noRetryClient, context)
    }

    companion object {
        private const val TAG = "ChangePassword"
        private const val CURRENT_USER_PATH = "/ocs/v2.php/cloud/user"
        private const val PARAM_FORMAT = "format"
        private const val FORMAT_JSON = "json"
        private const val NODE_OCS = "ocs"
        private const val NODE_DATA = "data"
        private const val NODE_ID = "id"
        private const val NODE_BACKEND_CAPABILITIES = "backendCapabilities"
        private const val NODE_SET_PASSWORD = "setPassword"
        private const val MAX_LOGGED_BODY_LENGTH = 500
    }
}
