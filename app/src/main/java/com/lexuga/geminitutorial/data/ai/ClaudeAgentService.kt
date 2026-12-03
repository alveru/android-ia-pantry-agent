package com.lexuga.geminitutorial.data.ai

import android.util.Base64
import com.lexuga.geminitutorial.BuildConfig
import com.lexuga.geminitutorial.domain.model.RecipeSuggestion
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import com.lexuga.geminitutorial.domain.service.AgentOutcome
import com.lexuga.geminitutorial.domain.service.AgentService
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

class ClaudeAgentService @Inject constructor(
    private val repository: ShoppingRepository
) : AgentService {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(jsonParser)
        }
    }

    private val endpoint = "https://anthropic.com"
    private val modelName = "claude-sonnet-4-5"

    private val claudeTools = buildJsonArray {
        add(buildJsonObject {
            put("name", AgentTools.ADD_ITEM)
            put("description", "Adds a single item to the user's shopping list. Call once per item.")
            put("input_schema", buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("item", buildJsonObject { put("type", "string") })
                })
                put("required", buildJsonArray { add(JsonPrimitive("item")) })
            })
        })
        add(buildJsonObject {
            put("name", AgentTools.CLEAR_LIST)
            put("description", "Deletes ALL items from the shopping list.")
            put("input_schema", buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {})
            })
        })
        add(buildJsonObject {
            put("name", AgentTools.GET_LIST)
            put("description", "Returns all items currently saved in the user's shopping list.")
            put("input_schema", buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {})
            })
        })
    }

    override suspend fun processPrompt(prompt: String): AgentOutcome {
        if (BuildConfig.CLAUDE_API_KEY.isBlank()) {
            return AgentOutcome.TextReply(
                "⚠️ CLAUDE_API_KEY no configurada en local.properties. Agrégala para usar Claude o cambia al tab Gemini."
            )
        }

        val initialMessages = buildJsonArray {
            add(buildJsonObject {
                put("role", "user")
                put("content", prompt)
            })
        }

        val responseJson = callClaudeApi(messages = initialMessages, includeTools = true)
        val contentBlocks = responseJson["content"]?.jsonArray ?: return AgentOutcome.TextReply("Sin respuesta de Claude.")

        val toolUses = contentBlocks.filter { it.jsonObject["type"]?.jsonPrimitive?.content == "tool_use" }
        if (toolUses.isEmpty()) {
            val text = contentBlocks.firstOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "text" }
                ?.jsonObject?.get("text")?.jsonPrimitive?.content ?: "Listo."
            return AgentOutcome.TextReply(text)
        }

        val toolResults = mutableListOf<JsonObject>()
        var addedCount = 0

        for (block in toolUses) {
            val obj = block.jsonObject
            val toolId = obj["id"]?.jsonPrimitive?.content ?: continue
            val name = obj["name"]?.jsonPrimitive?.content ?: continue
            val input = obj["input"]?.jsonObject

            when (name) {
                AgentTools.ADD_ITEM -> {
                    val item = input?.get("item")?.jsonPrimitive?.content
                    if (!item.isNullOrBlank()) {
                        repository.addItem(item)
                        addedCount++
                    }
                }
                AgentTools.CLEAR_LIST -> return AgentOutcome.RequestClearConfirmation
                AgentTools.GET_LIST -> {
                    val current = repository.getItems()
                    val summary = if (current.isEmpty()) "La lista está vacía." else current.joinToString(", ")
                    toolResults.add(buildJsonObject {
                        put("type", "tool_result")
                        put("tool_use_id", toolId)
                        put("content", summary)
                    })
                }
            }
        }

        // Ciclo de 2 vías si Claude pidió leer la lista
        if (toolResults.isNotEmpty()) {
            val followUpMessages = buildJsonArray {
                add(initialMessages[0])
                add(buildJsonObject {
                    put("role", "assistant")
                    put("content", contentBlocks)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", JsonArray(toolResults))
                })
            }
            val secondResponse = callClaudeApi(messages = followUpMessages, includeTools = false)
            val finalText = secondResponse["content"]?.jsonArray
                ?.firstOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "text" }
                ?.jsonObject?.get("text")?.jsonPrimitive?.content ?: "Listo."
            return AgentOutcome.TextReply(finalText)
        }

        return if (addedCount > 0) AgentOutcome.ItemsAdded(addedCount) else AgentOutcome.TextReply("Procesado con Claude.")
    }

    override suspend fun processImageBytes(imageBytes: ByteArray, mimeType: String): AgentOutcome {
        if (BuildConfig.CLAUDE_API_KEY.isBlank()) {
            return AgentOutcome.TextReply("⚠️ CLAUDE_API_KEY no configurada en local.properties.")
        }

        val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", "user")
                put("content", buildJsonArray {
                    add(buildJsonObject {
                        put("type", "image")
                        put("source", buildJsonObject {
                            put("type", "base64")
                            put("media_type", mimeType)
                            put("data", base64Image)
                        })
                    })
                    add(buildJsonObject {
                        put("type", "text")
                        put("text", "Identify all food items in this image and call '${AgentTools.ADD_ITEM}' once per item.")
                    })
                })
            })
        }

        val responseJson = callClaudeApi(messages = messages, includeTools = true)
        val detected = responseJson["content"]?.jsonArray
            ?.filter { it.jsonObject["type"]?.jsonPrimitive?.content == "tool_use" && it.jsonObject["name"]?.jsonPrimitive?.content == AgentTools.ADD_ITEM }
            ?.mapNotNull { it.jsonObject["input"]?.jsonObject?.get("item")?.jsonPrimitive?.content?.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinctBy { it.lowercase() }
            .orEmpty()

        return if (detected.isNotEmpty()) {
            AgentOutcome.ItemsDetectedFromImage(detected)
        } else {
            AgentOutcome.TextReply("Claude no detectó ingredientes claros en la imagen.")
        }
    }

    override suspend fun generateStructuredRecipe(ingredients: List<String>): RecipeSuggestion {
        if (BuildConfig.CLAUDE_API_KEY.isBlank()) {
            throw IllegalStateException("Configura CLAUDE_API_KEY en local.properties para generar recetas con Claude.")
        }

        val prompt = """
            Return ONLY valid raw JSON (no markdown fences) matching:
            {"title": "string", "prepTimeMinutes": 15, "steps": ["step 1", "step 2"]}
            Create a simple healthy recipe using: ${ingredients.joinToString(", ")}
        """.trimIndent()

        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", "user")
                put("content", prompt)
            })
        }

        val responseJson = callClaudeApi(messages = messages, includeTools = false)
        val rawText = responseJson["content"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
            ?.removeSurrounding("```json", "```")
            ?.trim()
            ?: throw IllegalStateException("Respuesta vacía de Claude")

        return jsonParser.decodeFromString<RecipeSuggestion>(rawText)
    }

    override fun streamCookingAdvice(question: String, ingredients: List<String>): Flow<String> = flow {
        if (BuildConfig.CLAUDE_API_KEY.isBlank()) {
            emit("⚠️ Configura CLAUDE_API_KEY en local.properties para usar Claude.")
            return@flow
        }
        val prompt = "You are a concise cooking assistant. Ingredients: [${ingredients.joinToString(", ")}]. Answer in 3 short sentences: $question"
        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", "user")
                put("content", prompt)
            })
        }
        val responseJson = callClaudeApi(messages = messages, includeTools = false)
        val text = responseJson["content"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content ?: ""
        emit(text)
    }

    private suspend fun callClaudeApi(messages: JsonArray, includeTools: Boolean): JsonObject {
        val bodyPayload = buildJsonObject {
            put("model", modelName)
            put("max_tokens", 1024)
            put("messages", messages)
            if (includeTools) put("tools", claudeTools)
        }

        val rawResponse = client.post(endpoint) {
            contentType(ContentType.Application.Json)
            header("x-api-key", BuildConfig.CLAUDE_API_KEY)
            header("anthropic-version", "2023-06-01")
            setBody(bodyPayload.toString())
        }.bodyAsText()
        return jsonParser.parseToJsonElement(rawResponse).jsonObject
    }
}
