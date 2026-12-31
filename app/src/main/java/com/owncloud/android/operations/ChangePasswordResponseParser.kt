/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.operations

import com.google.gson.JsonParser

internal object ChangePasswordResponseParser {

    private const val NODE_OCS = "ocs"
    private const val NODE_META = "meta"
    private const val NODE_STATUS_CODE = "statuscode"
    private const val NODE_MESSAGE = "message"

    // OCS v1 reports success as 100, OCS v2 passes the HTTP status through
    private const val OCS_STATUS_OK_V1 = 100
    private const val OCS_STATUS_OK_V2 = 200
    private const val OCS_STATUS_INVALID_VALUE = 101
    private const val OCS_STATUS_PASSWORD_POLICY_VIOLATION = 107
    private const val OCS_STATUS_NOT_SUPPORTED = 112
    private const val OCS_STATUS_UNAUTHORISED = 997

    private const val HTTP_OK = 200
    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403

    private const val NOT_CONFIRMED_HEADER_VALUE = "true"

    fun parse(httpStatus: Int, responseBody: String?, notConfirmedHeader: String?): ChangePasswordResult {
        val meta = parseMeta(responseBody)

        return when {
            isSuccess(httpStatus, meta) -> ChangePasswordResult.Success

            meta?.statusCode == OCS_STATUS_NOT_SUPPORTED -> ChangePasswordResult.NotSupported

            meta?.statusCode == OCS_STATUS_PASSWORD_POLICY_VIOLATION ->
                ChangePasswordResult.PasswordPolicyViolation(meta.message)

            meta?.statusCode == OCS_STATUS_INVALID_VALUE -> ChangePasswordResult.InvalidPassword

            isConfirmationRequired(httpStatus, meta, notConfirmedHeader) -> ChangePasswordResult.ConfirmationRequired

            isUnauthorized(httpStatus, meta) -> ChangePasswordResult.WrongCurrentPassword

            else -> ChangePasswordResult.UnknownError
        }
    }

    private fun isSuccess(httpStatus: Int, meta: OcsMeta?): Boolean = when (meta?.statusCode) {
        OCS_STATUS_OK_V1, OCS_STATUS_OK_V2 -> true
        null -> httpStatus == HTTP_OK
        else -> false
    }

    private fun isConfirmationRequired(httpStatus: Int, meta: OcsMeta?, notConfirmedHeader: String?): Boolean =
        notConfirmedHeader.equals(NOT_CONFIRMED_HEADER_VALUE, ignoreCase = true) ||
            httpStatus == HTTP_FORBIDDEN ||
            meta?.statusCode == HTTP_FORBIDDEN

    private fun isUnauthorized(httpStatus: Int, meta: OcsMeta?): Boolean =
        httpStatus == HTTP_UNAUTHORIZED || meta?.statusCode == OCS_STATUS_UNAUTHORISED

    private fun parseMeta(responseBody: String?): OcsMeta? {
        if (responseBody.isNullOrBlank()) return null

        return runCatching {
            val meta = JsonParser.parseString(responseBody).asJsonObject
                .getAsJsonObject(NODE_OCS)
                .getAsJsonObject(NODE_META)

            OcsMeta(
                statusCode = meta.getAsJsonPrimitive(NODE_STATUS_CODE).asInt,
                message = meta.get(NODE_MESSAGE)?.takeIf { !it.isJsonNull }?.asString
            )
        }.getOrNull()
    }

    private data class OcsMeta(val statusCode: Int, val message: String?)
}
