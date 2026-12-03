package com.lexuga.geminitutorial.data.ai

import com.lexuga.geminitutorial.domain.model.AiProvider
import com.lexuga.geminitutorial.domain.model.RecipeSuggestion
import com.lexuga.geminitutorial.domain.service.AgentOutcome
import com.lexuga.geminitutorial.domain.service.AgentService
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MultiProviderAgentService @Inject constructor(
    private val geminiService: GeminiAgentService,
    private val claudeAgentService: ClaudeAgentService
) : AgentService {

    var activeProvider: AiProvider = AiProvider.GEMINI

    val currentService: AgentService
        get() = when (activeProvider) {
            AiProvider.GEMINI -> geminiService
            AiProvider.CLAUDE -> claudeAgentService
        }

    override suspend fun processPrompt(prompt: String) =
        currentService.processPrompt(prompt)

    override suspend fun processImageBytes(
        imageBytes: ByteArray,
        mimeType: String
    ): AgentOutcome =
        currentService.processImageBytes(imageBytes, mimeType)

    override suspend fun generateStructuredRecipe(ingredients: List<String>): RecipeSuggestion =
        currentService.generateStructuredRecipe(ingredients)

    override fun streamCookingAdvice(
        question: String,
        ingredients: List<String>
    ): Flow<String> = currentService.streamCookingAdvice(question, ingredients)

}