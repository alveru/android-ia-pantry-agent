package com.lexuga.geminitutorial.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Part
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.lexuga.geminitutorial.domain.model.RecipeSuggestion
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import com.lexuga.geminitutorial.domain.service.AgentOutcome
import com.lexuga.geminitutorial.domain.service.AgentService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

class GeminiAgentService @Inject constructor(
    private val repository: ShoppingRepository
) : AgentService {

    val agentModel = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            requestOptions = RequestOptions(timeoutInMillis = 120_000),
            tools = AgentTools.allTools
        )

    private val recipeJsonModel = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = AgentTools.recipeSuggestionSchema
            }
        )

    private val chat = agentModel.startChat()

    override suspend fun processPrompt(prompt: String): AgentOutcome {

        val response = chat.sendMessage(prompt)

        if (response.functionCalls.isEmpty()) {
            return AgentOutcome.TextReply(response.text ?: "No response")
        }

        val readResponses = mutableListOf<Part>()
        var addedCount = 0

        for (call in response.functionCalls) {
            when (call.name) {
                AgentTools.ADD_ITEM -> {
                    val item = call.args["item"]?.jsonPrimitive?.content
                    if (!item.isNullOrBlank()) {
                        repository.addItem(item)
                        addedCount++
                    }
                }

                AgentTools.CLEAR_LIST -> {
                    return AgentOutcome.RequestClearConfirmation
                }

                AgentTools.GET_LIST -> {
                    val current = repository.getItems()
                    val summary =
                        if (current.isEmpty()) "The list is empty." else current.joinToString(", ")
                    readResponses.add(
                        FunctionResponsePart(
                            AgentTools.GET_LIST,
                            JsonObject(
                                mapOf(
                                    "items" to JsonPrimitive(summary)
                                )
                            )
                        )
                    )
                }
            }
        }

        if (readResponses.isNotEmpty()) {
            val followUp = chat.sendMessage(Content(role = "user", parts = readResponses))
            return AgentOutcome.TextReply(followUp.text ?: "Done.")
        }

        return if (addedCount > 0) {
            AgentOutcome.ItemsAdded(addedCount)
        } else {
            AgentOutcome.TextReply(response.text ?: "Done.")
        }
    }

    override suspend fun generateStructuredRecipe(ingredients: List<String>): RecipeSuggestion {
        val response = recipeJsonModel.generateContent(
            "Create a simple healthy recipe using: ${ingredients.joinToString(", ")}"
        )
        val json = response.text ?: throw IllegalStateException("Empty Json from model.")
        return Json.decodeFromString<RecipeSuggestion>(json)
    }

    override fun streamCookingAdvice(question: String, ingredients: List<String>): Flow<String> {
        val contextPrompt = """
            You are a concise, helpful cooking assistant.
            Available ingredients: [${ingredients.joinToString(", ")}].
            Answer clearly in 3-4 short sentences: $question
        """.trimIndent()

        return agentModel.generateContentStream(contextPrompt).mapNotNull { it.text }
    }

    override suspend fun processImageBytes(
        imageBytes: ByteArray,
        mimeType: String
    ): AgentOutcome {

        val imagePrompt = content {
            inlineData(bytes = imageBytes, mimeType = mimeType)
            text(
                "Identify all food ingredients or grocery items visible in this image or receipt." +
                        "Call the '${AgentTools.ADD_ITEM}' tool once for each distinct item you find."
            )
        }

        val response = agentModel.generateContent(imagePrompt)

        if (response.functionCalls.isEmpty()) {
            return AgentOutcome.TextReply(
                response.text ?: "Couldn't find any ingredient in the image."
            )
        }

        var detected = response.functionCalls.filter {
            it.name == AgentTools.ADD_ITEM
        }.mapNotNull {
            it.args["item"]?.jsonPrimitive?.content?.trim()
        }.filter {
            it.isNotEmpty()
        }.distinctBy {
            it.lowercase()
        }

        return if(detected.isNotEmpty()) {
            AgentOutcome.ItemsDetectedFromImage(items = detected)
        } else {
            AgentOutcome.TextReply(message = "No new items were found to add to your list.")
        }
    }
}