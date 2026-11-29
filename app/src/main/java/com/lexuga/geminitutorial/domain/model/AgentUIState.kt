package com.lexuga.geminitutorial.domain.model

data class AgentUIState(
    val shoppingList: List<String> = emptyList(),
    val responseText: String = "",
    val suggestedRecipe: RecipeSuggestion? = null,
    val isLoading: Boolean = false,
    val pendingClearConfirmation: Boolean = false,
    val errorMessage: String? = null
)