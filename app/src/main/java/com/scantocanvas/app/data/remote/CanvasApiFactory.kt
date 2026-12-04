package com.scantocanvas.app.data.remote

import com.scantocanvas.app.BuildConfig
import com.google.gson.GsonBuilder
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class CanvasApiFactory {
    private val gson = GsonBuilder().setLenient().create()
    private var cacheKey: String? = null
    private var cachedApi: CanvasApi? = null

    fun api(baseUrl: String, token: String): CanvasApi = synchronized(this) {
        val key = baseUrl + "\n" + token
        val existing = cachedApi
        if (existing != null && cacheKey == key) {
            return existing
        }
        val created = retrofit(baseUrl, token).create(CanvasApi::class.java)
        cachedApi = created
        cacheKey = key
        created
    }

    fun invalidate() = synchronized(this) {
        cachedApi = null
        cacheKey = null
    }

    fun plainClient(): OkHttpClient = uploadClient

    private fun retrofit(baseUrl: String, token: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authedClient(token))
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    private fun authedClient(token: String): OkHttpClient {
        val builder = baseBuilder()
            .addInterceptor(bearer(token))
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(debugLogging())
        }
        return builder.build()
    }

    private val uploadClient: OkHttpClient by lazy {
        baseBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .writeTimeout(3, TimeUnit.MINUTES)
            .build()
    }

    private fun baseBuilder(): OkHttpClient.Builder {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
    }

    private fun bearer(token: String): Interceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", "ScanToCanvas/1.0")
            .build()
        chain.proceed(request)
    }

    private fun debugLogging(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor { message ->
            if (message.contains("Authorization", ignoreCase = true) ||
                message.contains("Bearer ", ignoreCase = true)
            ) {
                return@HttpLoggingInterceptor
            }
            android.util.Log.d("CanvasHttp", message)
        }.apply { level = HttpLoggingInterceptor.Level.BASIC }
    }
}
