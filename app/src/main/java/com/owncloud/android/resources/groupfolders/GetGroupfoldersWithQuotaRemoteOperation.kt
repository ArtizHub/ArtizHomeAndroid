/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2027 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.resources.groupfolders

import com.google.gson.reflect.TypeToken
import com.nextcloud.common.NextcloudClient
import com.nextcloud.operations.GetMethod
import com.owncloud.android.lib.common.operations.RemoteOperationResult
import com.owncloud.android.lib.common.utils.Log_OC
import com.owncloud.android.lib.ocs.ServerResponse
import com.owncloud.android.lib.resources.OCSRemoteOperation
import org.apache.commons.httpclient.HttpStatus

/**
 * Loads the groupfolders available to the current user together with their size and quota.
 */
class GetGroupfoldersWithQuotaRemoteOperation : OCSRemoteOperation<Map<String, GroupfolderData>>() {

    @Suppress("TooGenericExceptionCaught")
    override fun run(client: NextcloudClient): RemoteOperationResult<Map<String, GroupfolderData>> {
        var result: RemoteOperationResult<Map<String, GroupfolderData>>
        var getMethod: GetMethod? = null
        try {
            getMethod = GetMethod(
                client.baseUri.toString() + GROUPFOLDERS_ENDPOINT + JSON_FORMAT + APPLICABLE,
                true
            )
            val status = client.execute(getMethod)
            if (status == HttpStatus.SC_OK) {
                val groupfolders = getServerResponse(
                    getMethod,
                    object : TypeToken<ServerResponse<Map<String, GroupfolderData>>>() {}
                )?.ocs?.data

                if (groupfolders != null) {
                    result = RemoteOperationResult(true, getMethod)
                    result.setResultData(groupfolders)
                } else {
                    result = RemoteOperationResult(false, getMethod)
                }
            } else {
                result = RemoteOperationResult(false, getMethod)
            }
        } catch (e: Exception) {
            result = RemoteOperationResult(e)
            Log_OC.e(TAG, "Get groupfolders failed: ${e.message}", e)
        } finally {
            getMethod?.releaseConnection()
        }
        return result
    }

    companion object {
        private val TAG = GetGroupfoldersWithQuotaRemoteOperation::class.java.simpleName
        private const val GROUPFOLDERS_ENDPOINT = "/index.php/apps/groupfolders/folders"
        private const val JSON_FORMAT = "?format=json"
        private const val APPLICABLE = "&applicable=1"
    }
}
