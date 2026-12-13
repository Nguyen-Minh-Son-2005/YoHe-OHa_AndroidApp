package com.nguyenminhson.yoheoha.data.remote

import android.content.Context
import com.nguyenminhson.yoheoha.BuildConfig
import com.nguyenminhson.yoheoha.data.session.SessionManager
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object NetworkModule {

    @Volatile
    private var apiService: YoheOhaApiService? = null

    @Volatile
    private var preferredDebugBaseUrl: HttpUrl? = null

    fun getApiService(
        context: Context,
        sessionManager: SessionManager = SessionManager(context)
    ): YoheOhaApiService {
        return apiService ?: synchronized(this) {
            apiService ?: createApiService(sessionManager).also { apiService = it }
        }
    }

    private fun createApiService(sessionManager: SessionManager): YoheOhaApiService {

        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val clientBuilder = OkHttpClient.Builder()
            .addInterceptor(sessionManager.getAuthInterceptor())

        if (BuildConfig.DEBUG) {
            val debugCandidates = buildList {
                BuildConfig.BASE_URL.toHttpUrlOrNull()?.let { add(it) }
                BuildConfig.FALLBACK_BASE_URLS
                    .split(",")
                    .mapNotNull { it.trim().toHttpUrlOrNull() }
                    .forEach { add(it) }
            }.distinct()

            if (debugCandidates.size > 1) {
                clientBuilder.addInterceptor(DebugFallbackBaseUrlInterceptor(debugCandidates))
            }
        }

        val okHttpClient = clientBuilder
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(YoheOhaApiService::class.java)
    }

    private class DebugFallbackBaseUrlInterceptor(
        private val candidates: List<HttpUrl>
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val originalRequest = chain.request()
            val preferred = preferredDebugBaseUrl
            val orderedCandidates = if (preferred != null && preferred in candidates) {
                listOf(preferred) + candidates.filter { it != preferred }
            } else {
                candidates
            }

            var lastException: IOException? = null
            for (candidate in orderedCandidates) {
                if (chain.call().isCanceled()) break
                val targetRequest = if (
                    originalRequest.url.scheme == candidate.scheme &&
                    originalRequest.url.host == candidate.host &&
                    originalRequest.url.port == candidate.port
                ) {
                    originalRequest
                } else {
                    val rewrittenUrl = originalRequest.url.newBuilder()
                        .scheme(candidate.scheme)
                        .host(candidate.host)
                        .port(candidate.port)
                        .build()
                    originalRequest.newBuilder().url(rewrittenUrl).build()
                }

                try {
                    val response = chain
                        .withConnectTimeout(3, TimeUnit.SECONDS)
                        .proceed(targetRequest)
                    preferredDebugBaseUrl = candidate
                    return response
                } catch (e: IOException) {
                    lastException = e
                }
            }

            throw lastException ?: IOException("Failed to connect to any configured backend host")
        }
    }
}
