package com.example.neuralforge.data.openrouter

import com.example.neuralforge.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

object OpenRouterServiceFactory {
    private const val BASE_URL = "https://openrouter.ai/api/v1/"

    fun createRepository(
        apiKey: String = BuildConfig.OPENROUTER_API_KEY,
        modelName: String = BuildConfig.OPENROUTER_MODEL
    ): OpenRouterRepository {
        val api = buildApi(apiKey)
        return DefaultOpenRouterRepository(
            api = api,
            apiKey = apiKey,
            configuredModel = modelName
        )
    }

    /**
     * Creates an [EventQuestRepository] for the EventMaster NPC, sharing the
     * same API key and model configuration as the main quest system.
     */
    fun createEventQuestRepository(
        apiKey: String = BuildConfig.OPENROUTER_API_KEY,
        modelName: String = BuildConfig.OPENROUTER_MODEL
    ): EventQuestRepository {
        val api = buildApi(apiKey)
        return DefaultEventQuestRepository(
            api = api,
            apiKey = apiKey,
            configuredModel = modelName
        )
    }

    private fun buildApi(apiKey: String): OpenRouterApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("HTTP-Referer", "https://neuralforge.app")
                    .header("X-Title", "NeuralForge Quest")

                if (apiKey.isNotBlank()) {
                    requestBuilder.header("Authorization", "Bearer $apiKey")
                }

                chain.proceed(requestBuilder.build())
            }
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                }
            )
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(OpenRouterApi::class.java)
    }
}
