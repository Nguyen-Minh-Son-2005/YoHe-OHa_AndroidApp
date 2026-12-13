package com.nguyenminhson.yoheoha.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
