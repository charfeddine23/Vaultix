package com.example.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Single shared base OkHttpClient so all networking modules share one
 * connection pool and dispatcher instead of spinning up separate thread pools.
 * Callers needing custom timeouts or redirect flags derive via [newClientBuilder].
 */
object SharedHttpClient {
    val base: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun newClientBuilder(): OkHttpClient.Builder = base.newBuilder()
}
