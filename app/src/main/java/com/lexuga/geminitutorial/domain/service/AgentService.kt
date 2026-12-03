package com.lexuga.geminitutorial.domain.service

import com.lexuga.geminitutorial.domain.model.RecipeSuggestion
import kotlinx.coroutines.flow.Flow

sealed interface AgentOutcome {
    data class TextReply(val message: String) : AgentOutcome
    data class ItemsAdded(val count: Int) : AgentOutcome
    data object RequestClearConfirmation : AgentOutcome
    data class ItemsDetectedFromImage(val items: List<String>) : AgentOutcome

}

interface AgentService {
    suspend fun processPrompt(prompt: String): AgentOutcome
    suspend fun processImageBytes(imageBytes: ByteArray, mimeType: String = "image/jpeg") : AgentOutcome
    suspend fun generateStructuredRecipe(ingredients: List<String>): RecipeSuggestion
    fun streamCookingAdvice(question: String, ingredients: List<String>): Flow<String>
}