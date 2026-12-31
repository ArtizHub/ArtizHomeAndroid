/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.operations

import com.google.gson.JsonParser

internal object ChangePasswordResponseParser {

    private const val NODE_OCS = "ocs"
    private const val NODE_META = "meta"
    private const val NODE_STATUS_CODE = "statuscode"
    private const val NODE_MESSAGE = "message"

    private const val OCS_STATUS_OK = 100
    private const val OCS_STATUS_INVALID_VALUE = 101
    private const val OCS_STATUS_PASSWORD_POLICY_VIOLATION = 107
    private const val OCS_STATUS_NOT_SUPPORTED = 112
    private const val OCS_STATUS_UNAUTHORISED = 997

    private const val HTTP_UNAUTHORIZED = 401
    private const val HTTP_FORBIDDEN = 403

    private const val NOT_CONFIRMED_HEADER_VALUE = "true"

    fun parse(httpStatus: Int, responseBody: String?, notConfirmedHeader: String?): ChangePasswordResult {
        val meta = parseMeta(responseBody)

        return when {
            meta?.statusCode == OCS_STATUS_OK -> ChangePasswordResult.Success

            meta?.statusCode == OCS_STATUS_NOT_SUPPORTED -> ChangePasswordResult.NotSupported

            meta?.statusCode == OCS_STATUS_PASSWORD_POLICY_VIOLATION ->
                ChangePasswordResult.PasswordPolicyViolation(meta.message)

            meta?.statusCode == OCS_STATUS_INVALID_VALUE -> ChangePasswordResult.InvalidPassword

            isConfirmationRequired(httpStatus, meta, notConfirmedHeader) -> ChangePasswordResult.ConfirmationRequired

            isUnauthorized(httpStatus, meta) -> ChangePasswordResult.WrongCurrentPassword

            else -> ChangePasswordResult.UnknownError
        }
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
