/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Your Name <your@email.com>
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.operations

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangePasswordResponseParserTest {

    @Test
    fun parseSuccessfulV2Response() {
        val result = ChangePasswordResponseParser.parse(200, ocsResponse(200), null)

        assertEquals(ChangePasswordResult.Success, result)
    }

    @Test
    fun parseSuccessfulV1Response() {
        val result = ChangePasswordResponseParser.parse(200, ocsResponse(100), null)

        assertEquals(ChangePasswordResult.Success, result)
    }

    @Test
    fun parseSuccessfulResponseWithoutBody() {
        val result = ChangePasswordResponseParser.parse(200, "", null)

        assertEquals(ChangePasswordResult.Success, result)
    }

    @Test
    fun parsePasswordPolicyViolationKeepsServerMessage() {
        val body = ocsResponse(107, "Password must be at least 10 characters long")

        val result = ChangePasswordResponseParser.parse(400, body, null)

        assertEquals(
            ChangePasswordResult.PasswordPolicyViolation("Password must be at least 10 characters long"),
            result
        )
    }

    @Test
    fun parseInvalidValue() {
        val result = ChangePasswordResponseParser.parse(400, ocsResponse(101), null)

        assertEquals(ChangePasswordResult.InvalidPassword, result)
    }

    @Test
    fun parseUnsupportedBackend() {
        val result = ChangePasswordResponseParser.parse(400, ocsResponse(112), null)

        assertEquals(ChangePasswordResult.NotSupported, result)
    }

    @Test
    fun parseConfirmationRequiredByHeader() {
        val result = ChangePasswordResponseParser.parse(403, ocsResponse(997), "true")

        assertEquals(ChangePasswordResult.ConfirmationRequired, result)
    }

    @Test
    fun parseConfirmationRequiredWithoutBody() {
        val result = ChangePasswordResponseParser.parse(403, "", null)

        assertEquals(ChangePasswordResult.ConfirmationRequired, result)
    }

    @Test
    fun parseUnauthorisedResponse() {
        val result = ChangePasswordResponseParser.parse(401, ocsResponse(997), null)

        assertEquals(ChangePasswordResult.WrongCurrentPassword, result)
    }

    @Test
    fun parseUnknownResponse() {
        val result = ChangePasswordResponseParser.parse(500, "Internal Server Error", null)

        assertEquals(ChangePasswordResult.UnknownError, result)
    }

    private fun ocsResponse(statusCode: Int, message: String = "message"): String = """
        {
          "ocs": {
            "meta": {
              "status": "ok",
              "statuscode": $statusCode,
              "message": "$message"
            },
            "data": []
          }
        }
    """.trimIndent()
}
