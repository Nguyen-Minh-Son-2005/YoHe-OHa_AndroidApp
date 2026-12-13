package com.nguyenminhson.yoheoha.data.remote

import com.google.gson.JsonParser
import retrofit2.Response

object ApiErrorParser {

    fun <T> parse(response: Response<T>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        return parseRaw(raw, fallback)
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
