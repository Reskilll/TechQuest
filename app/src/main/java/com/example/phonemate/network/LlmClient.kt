package com.example.phonemate.network

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface LlmClient {
    suspend fun getAnswer(prompt: String): Result<String>
}

// Retrofit Interface for OpenRouter/OpenAI chat completions
interface OpenRouterApi {
    @POST("chat/completions")
    suspend fun createChatCompletion(
        @Header("Authorization") authHeader: String,
        @Body request: ChatCompletionRequest
    ): ChatCompletionResponse
}

data class ChatCompletionRequest(
    val model: String,
    val messages: List<Message>
)

data class Message(
    val role: String,
    val content: String
)

data class ChatCompletionResponse(
    val choices: List<Choice>?
)

data class Choice(
    val message: Message?
)

class LlmClientImpl : LlmClient {

    private val api: OpenRouterApi

    init {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(NetworkConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        api = retrofit.create(OpenRouterApi::class.java)
    }

    override suspend fun getAnswer(prompt: String): Result<String> {
        return try {
            val request = ChatCompletionRequest(
                model = NetworkConfig.MODEL,
                messages = listOf(
                    Message(role = "user", content = prompt)
                )
            )
            
            val response = api.createChatCompletion(
                authHeader = "Bearer ${NetworkConfig.API_KEY}",
                request = request
            )
            
            val answer = response.choices?.firstOrNull()?.message?.content
            if (answer.isNullOrBlank()) {
                Result.failure(Exception("Empty response from LLM"))
            } else {
                Result.success(answer.trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
