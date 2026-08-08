package com.fittrack.ai.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenRouterRequest(
    val model: String,
    val messages: List<OpenRouterMessage>,
    val temperature: Double? = 0.7,
    @SerialName("response_format") val responseFormat: ResponseFormat? = null
)

@Serializable
data class ResponseFormat(
    val type: String = "json_object"
)

@Serializable
data class OpenRouterMessage(
    val role: String,
    val content: String // For standard text prompt
)

@Serializable
data class OpenRouterVisionRequest(
    val model: String,
    val messages: List<OpenRouterVisionMessage>
)

@Serializable
data class OpenRouterVisionMessage(
    val role: String,
    val content: List<VisionContentPart>
)

@Serializable
data class VisionContentPart(
    val type: String,
    val text: String? = null,
    @SerialName("image_url") val imageUrl: ImageUrlPart? = null
)

@Serializable
data class ImageUrlPart(
    val url: String
)

@Serializable
data class OpenRouterResponse(
    val id: String? = null,
    val choices: List<Choice>? = null,
    val error: OpenRouterError? = null
)

@Serializable
data class Choice(
    val message: OpenRouterResponseMessage? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
data class OpenRouterResponseMessage(
    val role: String? = null,
    val content: String? = null
)

@Serializable
data class OpenRouterError(
    val message: String,
    val code: Int? = null,
    val type: String? = null
)

// Data structure for Food Vision JSON parsing
@Serializable
data class FoodAnalysisResult(
    val foods: List<AnalyzedFoodItem> = emptyList(),
    val total: AnalyzedNutritionTotal = AnalyzedNutritionTotal(),
    val confidence: String = "Medium"
)

@Serializable
data class AnalyzedFoodItem(
    val name: String,
    @SerialName("estimated_quantity_g") val estimatedQuantityG: Int = 100,
    val calories: Int = 0,
    @SerialName("protein_g") val proteinG: Int = 0,
    @SerialName("carbs_g") val carbsG: Int = 0,
    @SerialName("fat_g") val fatG: Int = 0,
    @SerialName("fiber_g") val fiberG: Int = 0
)

@Serializable
data class AnalyzedNutritionTotal(
    val calories: Int = 0,
    @SerialName("protein_g") val proteinG: Int = 0,
    @SerialName("carbs_g") val carbsG: Int = 0,
    @SerialName("fat_g") val fatG: Int = 0,
    @SerialName("fiber_g") val fiberG: Int = 0
)
