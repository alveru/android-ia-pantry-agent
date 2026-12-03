package com.lexuga.geminitutorial

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lexuga.geminitutorial.ui.screen.AgentScreen
import com.lexuga.geminitutorial.ui.screen.AgentViewModel
import com.lexuga.geminitutorial.ui.theme.GeminiTutorialTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeminiTutorialTheme {
                //Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                val viewModel: AgentViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsState()

                AgentScreen(
                    state = state,
                    onSendAgentPrompt = viewModel::sendAgentPrompt,
                    onGenerateRecipe = viewModel::generateRecipeCard,
                    onStreamAdvice = viewModel::streamAdvice,
                    onConfirmClear = viewModel::confirmClearList,
                    onCancelClear = viewModel::cancelClearList,
                    onImageSelected = viewModel::scanImageBytes,
                    onConfirmScannedItems = viewModel::confirmScannedItems,
                    onCancelScannedReview = viewModel::cancelScannedImage,
                    onSelectProvider = viewModel::selectProvider
                )

            }
        }
    }
}