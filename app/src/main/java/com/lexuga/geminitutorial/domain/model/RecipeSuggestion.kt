package com.lexuga.geminitutorial.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RecipeSuggestion(
    val title: String,
    val prepTimeMinutes: Int,
    val steps: List<String>
)