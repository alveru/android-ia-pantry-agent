package com.lexuga.geminitutorial.domain.model

data class ScannedImageReview(
    val imageBytes: ByteArray,
    val detectedItems: List<String>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ScannedImageReview

        if (!imageBytes.contentEquals(other.imageBytes)) return false
        if (detectedItems != other.detectedItems) return false

        return true
    }

    override fun hashCode(): Int {
        var result = imageBytes.contentHashCode()
        result = 31 * result + detectedItems.hashCode()
        return result
    }
}

data class AgentUIState(
    val shoppingList: List<String> = emptyList(),
    val responseText: String = "",
    val suggestedRecipe: RecipeSuggestion? = null,
    val isLoading: Boolean = false,
    val pendingClearConfirmation: Boolean = false,
    val scannedImageReview: ScannedImageReview? = null,
    val selectedProvider: AiProvider = AiProvider.GEMINI,
    val errorMessage: String? = null
)