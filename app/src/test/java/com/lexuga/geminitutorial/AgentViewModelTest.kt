package com.lexuga.geminitutorial

import com.lexuga.geminitutorial.data.ai.GeminiAgentService
import com.lexuga.geminitutorial.domain.model.RecipeSuggestion
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import com.lexuga.geminitutorial.domain.service.AgentOutcome
import com.lexuga.geminitutorial.domain.service.AgentService
import com.lexuga.geminitutorial.ui.screen.AgentViewModel
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Test

class AgentViewModelTest {

    private class FakeShoppingRepository(
        initialItems: List<String> = emptyList()
    ) : ShoppingRepository {
        private val items = initialItems.toMutableList()
        override fun getItems() = items.toMutableList()
        override fun addItem(item: String) { items.add(item) }
        override fun clearAll() { items.clear() }
    }

    private class FakeAgentService : AgentService {
        override suspend fun processPrompt(prompt: String): AgentOutcome =
            AgentOutcome.TextReply("Fake reply")

        override suspend fun generateStructuredRecipe(ingredients: List<String>): RecipeSuggestion =
            RecipeSuggestion("Test Dish", 10, listOf("Step 1"))

        override fun streamCookingAdvice(question: String, ingredients: List<String>): Flow<String> =
            emptyFlow()
    }

    @Test
    fun confirmClearList_emptiesRepositoryAndResetsConfirmationFlag() {
        val fakeRepo = FakeShoppingRepository(listOf("Chicken", "Potatoes", "Avocado"))
        val viewModel = AgentViewModel(fakeRepo, FakeAgentService())

        viewModel.confirmClearList()

        assertTrue(viewModel.uiState.value.shoppingList.isEmpty())
        assertFalse(viewModel.uiState.value.pendingClearConfirmation)
        assertEquals("Shopping list cleared.", viewModel.uiState.value.responseText)
    }


    @Test
    fun cancelClearList_preservesExistingItems() {
        val fakeRepo = FakeShoppingRepository(listOf("Eggs", "Beans"))
        val viewModel = AgentViewModel(fakeRepo, FakeAgentService())

        viewModel.cancelClearList()

        assertEquals(listOf("Eggs", "Beans"), viewModel.uiState.value.shoppingList)
        assertFalse(viewModel.uiState.value.pendingClearConfirmation)
    }

}