package com.nguyenminhson.yoheoha.data.remote

import com.google.gson.JsonParser
import retrofit2.Response

object ApiErrorParser {

    const val TOO_MANY_REQUESTS_MESSAGE =
        "Thao tác quá nhiều! Bạn đang gửi yêu cầu quá nhanh, vui lòng đợi vài giây rồi thử lại."

    fun <T> parse(response: Response<T>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = parseRaw(raw, fallback)
        if (response.code() == 429) {
            return if (
                parsed == fallback ||
                parsed.contains("Throttler", ignoreCase = true) ||
                parsed.contains("Too Many Requests", ignoreCase = true)
            ) {
                TOO_MANY_REQUESTS_MESSAGE
            } else {
                parsed
            }
        }
        return parsed
    }

    fun parseRaw(rawBody: String?, fallback: String): String {
        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallback

        return runCatching {
            val element = JsonParser.parseString(trimmed)
            if (!element.isJsonObject) return@runCatching fallback

            val obj = element.asJsonObject
            val msgElement = obj.get("message") ?: return@runCatching fallback

            when {
                msgElement.isJsonPrimitive && msgElement.asJsonPrimitive.isString -> {
                    msgElement.asString.takeIf { it.isNotBlank() } ?: fallback
                }
                msgElement.isJsonArray -> {
                    msgElement.asJsonArray
                        .firstOrNull { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                        ?.asString
                        ?.takeIf { it.isNotBlank() }
                        ?: fallback
                }
                else -> fallback
            }
        }.getOrDefault(fallback)
    }
}
