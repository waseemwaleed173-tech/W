package com.example.data.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface WaleedApiService {
    @POST
    suspend fun createJob(
        @Url url: String,
        @Body request: CreateJobRequest
    ): CreateJobResponse

    @GET
    suspend fun getJobStatus(
        @Url url: String
    ): Response<JobStatusResponse>
}

object WaleedNetworkClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("http://10.0.2.2:3000/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val api: WaleedApiService = retrofit.create(WaleedApiService::class.java)

    private val errorAdapter = moshi.adapter(ApiErrorResponse::class.java)

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "http://10.0.2.2:3000"
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun extractErrorMessage(throwable: Throwable): String {
        return when (throwable) {
            is HttpException -> {
                val body = throwable.response()?.errorBody()?.string()
                val parsed = runCatching {
                    if (!body.isNullOrBlank()) errorAdapter.fromJson(body)?.error else null
                }.getOrNull()
                parsed ?: "Server returned HTTP ${throwable.code()}"
            }
            else -> throwable.localizedMessage ?: "Unable to reach Waleed AI server"
        }
    }

    fun parseErrorBody(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return runCatching { errorAdapter.fromJson(rawBody)?.error }.getOrNull()
    }
}
