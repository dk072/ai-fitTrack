package com.fittrack.ai.data.repository

import com.fittrack.ai.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class AIRepository {
    private val jsonParser = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    suspend fun testConnection(apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(Exception("API Key is empty. Please enter your OpenRouter key."))
        }
        try {
            val request = OpenRouterRequest(
                model = model,
                messages = listOf(
                    OpenRouterMessage(role = "user", content = "Test connection. Reply with 'OK'.")
                )
            )
            val response = OpenRouterClient.service.createChatCompletion(
                authorization = "Bearer $apiKey",
                request = request
            )

            if (response.isSuccessful) {
                val body = response.body()
                val choiceText = body?.choices?.firstOrNull()?.message?.content
                if (body?.error != null) {
                    Result.failure(Exception(body.error.message))
                } else if (!choiceText.isNullOrBlank()) {
                    Result.success("✓ Connected successfully (Model: $model)")
                } else {
                    Result.failure(Exception("Received empty response from OpenRouter model."))
                }
            } else {
                val errCode = response.code()
                val errMsg = when (errCode) {
                    401 -> "Invalid API Key (HTTP 401 Unauthorized)."
                    429 -> "Rate limit or quota exceeded (HTTP 429)."
                    404 -> "Selected model '$model' not found or unavailable."
                    else -> "API Error: HTTP $errCode ${response.message()}"
                }
                Result.failure(Exception(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage ?: "Unable to connect to OpenRouter"}"))
        }
    }

    suspend fun analyzeFoodImage(
        apiKey: String,
        model: String,
        base64Jpeg: String
    ): Result<FoodAnalysisResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(Exception("Please configure your OpenRouter API Key in Settings first."))
        }
        try {
            val systemPrompt = """
                You are an expert nutritionist AI. Identify all foods shown in the image.
                Estimate serving size in grams, calories, protein (g), carbs (g), fat (g), and fiber (g).
                Return ONLY a JSON object matching this schema:
                {
                  "foods": [
                    {
                      "name": "Food Name",
                      "estimated_quantity_g": 150,
                      "calories": 200,
                      "protein_g": 10,
                      "carbs_g": 30,
                      "fat_g": 5,
                      "fiber_g": 3
                    }
                  ],
                  "total": {
                    "calories": 200,
                    "protein_g": 10,
                    "carbs_g": 30,
                    "fat_g": 5,
                    "fiber_g": 3
                  },
                  "confidence": "High"
                }
            """.trimIndent()

            val request = OpenRouterVisionRequest(
                model = model,
                messages = listOf(
                    OpenRouterVisionMessage(
                        role = "user",
                        content = listOf(
                            VisionContentPart(type = "text", text = systemPrompt),
                            VisionContentPart(
                                type = "image_url",
                                imageUrl = ImageUrlPart(url = "data:image/jpeg;base64,$base64Jpeg")
                            )
                        )
                    )
                )
            )

            val response = OpenRouterClient.service.createVisionCompletion(
                authorization = "Bearer $apiKey",
                request = request
            )

            if (response.isSuccessful) {
                val rawContent = response.body()?.choices?.firstOrNull()?.message?.content
                if (!rawContent.isNullOrBlank()) {
                    // Extract JSON substring if model included markdown ```json ... ```
                    val cleanJson = extractJson(rawContent)
                    val result = jsonParser.decodeFromString<FoodAnalysisResult>(cleanJson)
                    Result.success(result)
                } else {
                    Result.failure(Exception("Empty vision analysis response."))
                }
            } else {
                Result.failure(Exception("Vision API Error: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Food analysis error: ${e.localizedMessage}"))
        }
    }

    suspend fun askAICoach(
        apiKey: String,
        model: String,
        systemContext: String,
        userQuery: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(Exception("Please configure your OpenRouter API Key in Settings first."))
        }
        try {
            val request = OpenRouterRequest(
                model = model,
                messages = listOf(
                    OpenRouterMessage(role = "system", content = systemContext),
                    OpenRouterMessage(role = "user", content = userQuery)
                )
            )
            val response = OpenRouterClient.service.createChatCompletion(
                authorization = "Bearer $apiKey",
                request = request
            )
            if (response.isSuccessful) {
                val content = response.body()?.choices?.firstOrNull()?.message?.content
                if (!content.isNullOrBlank()) {
                    Result.success(content)
                } else {
                    Result.failure(Exception("Empty response from AI Coach."))
                }
            } else {
                Result.failure(Exception("API Error: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error: ${e.localizedMessage}"))
        }
    }

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start != -1 && end != -1 && end > start) {
            text.substring(start, end + 1)
        } else {
            text
        }
    }
}
