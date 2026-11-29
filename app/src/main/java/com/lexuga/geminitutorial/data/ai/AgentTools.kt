package com.lexuga.geminitutorial.data.ai

import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool

object AgentTools {

    const val ADD_ITEM = "addItemToList"
    const val CLEAR_LIST = "clearShoppingList"
    const val GET_LIST = "getShoppingList"

    private val addItemTool = FunctionDeclaration(
        name = ADD_ITEM,
        description = "Adds a single item to the user's shopping list. Call one per item needed.",
        parameters = mapOf(
            "item" to Schema.string("Name of the item to add, e.g., 'Avocado'")
        )
    )

    private val clearListTool = FunctionDeclaration(
        name = CLEAR_LIST,
        description = "Deletes ALL items from the user's shopping list. Use ONLY when the user explicitly asks to clear, wipe, or empty the entire list.",
        parameters = emptyMap()
    )

    private val getListTool = FunctionDeclaration(
        name = GET_LIST,
        description = "Returns all items currently saved in the user's shopping list.",
        parameters = emptyMap()
    )

    val allTools: List<Tool> = listOf(
        Tool.functionDeclarations(
            listOf(
                addItemTool,
                clearListTool,
                getListTool
            )
        )
    )

    val recipeSuggestionSchema: Schema = Schema.obj(
        mapOf(
            "title" to Schema.string("Name of the dish."),
            "prepTimeMinutes" to Schema.string("Estimated prep time in minutes."),
            "steps" to Schema.array(Schema.string("A single concise cooking step."))
        )
    )
}