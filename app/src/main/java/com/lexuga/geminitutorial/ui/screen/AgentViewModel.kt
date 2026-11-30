package com.lexuga.geminitutorial.ui.screen

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lexuga.geminitutorial.data.ai.GeminiAgentService
import com.lexuga.geminitutorial.data.local.PantryDatabase
import com.lexuga.geminitutorial.data.local.RoomShoppingRepository
import com.lexuga.geminitutorial.domain.model.AgentUIState
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import com.lexuga.geminitutorial.domain.service.AgentOutcome
import com.lexuga.geminitutorial.domain.service.AgentService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AgentViewModel(
    private val repository: ShoppingRepository,
    private val agentService: AgentService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentUIState())

    val uiState: StateFlow<AgentUIState> = _uiState

    private var activeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeItems().collect { latestItems ->
                _uiState.update {
                    it.copy(shoppingList = latestItems)
                }
            }
        }
    }

    fun sendAgentPrompt(prompt: String) {
        if (prompt.isBlank()) return
        activeJob?.cancel()

        activeJob = viewModelScope.launch(context = ioDispatcher) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    pendingClearConfirmation = false,
                    responseText = "Thinking..."
                )
            }

            runCatching {
                agentService.processPrompt(prompt)
            }.onSuccess { outcome ->
                when (outcome) {
                    is AgentOutcome.ItemsAdded -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                shoppingList = repository.getItems(),
                                responseText = "Added ${outcome.count} item (s) to your list."
                            )
                        }
                    }

                    is AgentOutcome.RequestClearConfirmation -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                pendingClearConfirmation = true,
                                responseText = "Safety check: Confirm before deleting your list."
                            )
                        }
                    }

                    is AgentOutcome.TextReply -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                responseText = outcome.message
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Unexpected error",
                        responseText = ""
                    )
                }
            }
        }
    }

    fun generateRecipeCard() {
        val currentItems = _uiState.value.shoppingList
        if (currentItems.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Add some ingredients to your list first!.") }
            return
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch(context = ioDispatcher) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    suggestedRecipe = null
                )
            }

            runCatching { agentService.generateStructuredRecipe(currentItems) }
                .onSuccess { recipe ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            suggestedRecipe = recipe
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Recipe error: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun streamAdvice(question: String) {

        if (question.isBlank()) return

        val currentItems = _uiState.value.shoppingList

        activeJob?.cancel()

        activeJob = viewModelScope.launch(context = ioDispatcher) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    responseText = ""
                )
            }

            agentService.streamCookingAdvice(question, ingredients = currentItems)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Stream error: ${error.localizedMessage}"
                        )
                    }
                }.collect { chunk ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            responseText = it.responseText + chunk
                        )
                    }
                }
        }
    }

    fun confirmClearList() {
        viewModelScope.launch(context = ioDispatcher) {
            repository.clearAll()
            _uiState.update {
                it.copy(
                    shoppingList = emptyList(),
                    pendingClearConfirmation = false,
                    suggestedRecipe = null,
                    responseText = "Shopping list cleared."
                )
            }
        }
    }

    fun cancelClearList() {
        _uiState.update {
            it.copy(
                pendingClearConfirmation = false,
                responseText = "Cancelled. Your items are safe."
            )
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(
                errorMessage = null
            )
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val dao = PantryDatabase.getInstance(application).shoppingDao()
                    val repo = RoomShoppingRepository(dao)
                    val service = GeminiAgentService(repo)
                    return AgentViewModel(repo, service) as T
                }
            }
    }
}