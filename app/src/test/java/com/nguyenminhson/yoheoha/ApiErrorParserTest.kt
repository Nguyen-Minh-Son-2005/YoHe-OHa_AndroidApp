package com.nguyenminhson.yoheoha.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class ApiErrorParserTest {

    @Test
    fun parseRaw_extractsStringMessageFromStandardizedBackendError() {
        val json = """
            {
              "statusCode": 401,
              "error": "Unauthorized",
              "message": "Email hoặc mật khẩu không chính xác",
              "path": "/api/v1/auth/login"
            }
        """.trimIndent()

        assertEquals(
            "Email hoặc mật khẩu không chính xác",
            ApiErrorParser.parseRaw(json, "Fallback")
        )
    }

    @Test
    fun parseRaw_extractsFirstStringFromValidationArray() {
        val json = """
            {
              "statusCode": 400,
              "message": ["Chiều cao tối thiểu là 50 cm", "Cân nặng tối thiểu là 20 kg"]
            }
        """.trimIndent()

        assertEquals(
            "Chiều cao tối thiểu là 50 cm",
            ApiErrorParser.parseRaw(json, "Fallback")
        )
    }

    @Test
    fun parseRaw_fallsBackSafelyOnEmptyOrInvalidJson() {
        assertEquals("Fallback", ApiErrorParser.parseRaw(null, "Fallback"))
        assertEquals("Fallback", ApiErrorParser.parseRaw("", "Fallback"))
        assertEquals("Fallback", ApiErrorParser.parseRaw("<html>502</html>", "Fallback"))
    }

    @Test
    fun parse_localizesHttp429TooManyRequests() {
        val rawBody = """{"statusCode":429,"message":"ThrottlerException: Too Many Requests"}"""
            .toResponseBody("application/json".toMediaType())
        val response = Response.error<String>(429, rawBody)

        assertEquals(
            ApiErrorParser.TOO_MANY_REQUESTS_MESSAGE,
            ApiErrorParser.parse(response, "Fallback")
        )
    }
}
