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
        val client = clientRepository.getNextcloudClient() ?: return@withContext false
        fetchCurrentUserCapabilities(client)?.canChangePassword == true
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): ChangePasswordResult =
        withContext(Dispatchers.IO) {
            val client = clientRepository.getNextcloudClient() ?: return@withContext ChangePasswordResult.NetworkError
            val currentUser = fetchCurrentUserCapabilities(client)
                ?: return@withContext ChangePasswordResult.NetworkError

            val passwordClient = createPasswordAuthClient(client.baseUri, currentUser.id, currentPassword)
            ChangePasswordOperation(currentUser.id, newPassword).execute(passwordClient)
        }

    private fun fetchCurrentUserCapabilities(client: NextcloudClient): CurrentUserCapabilities? {
        val method = GetMethod("${client.baseUri}$CURRENT_USER_PATH?$PARAM_FORMAT=$FORMAT_JSON", true)

        return try {
            val status = client.execute(method)
            if (status != HttpStatus.SC_OK) {
                Log_OC.w(TAG, "Reading current user failed with status $status")
                return null
            }
            parseCurrentUserCapabilities(method.getResponseBodyAsString())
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
    }.getOrNull()

    private fun createPasswordAuthClient(baseUri: Uri, userId: String, currentPassword: String): NextcloudClient {
        val credentials = OwnCloudBasicCredentials(userId, currentPassword).toOkHttpCredentials()
        return OwnCloudClientFactory.createNextcloudClient(baseUri, userId, credentials, context, true)
    }

    companion object {
        private val TAG = ChangePasswordRepository::class.java.simpleName
        private const val CURRENT_USER_PATH = "/ocs/v2.php/cloud/user"
        private const val PARAM_FORMAT = "format"
        private const val FORMAT_JSON = "json"
        private const val NODE_OCS = "ocs"
        private const val NODE_DATA = "data"
        private const val NODE_ID = "id"
        private const val NODE_BACKEND_CAPABILITIES = "backendCapabilities"
        private const val NODE_SET_PASSWORD = "setPassword"
    }
}
