package com.lexuga.geminitutorial.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lexuga.geminitutorial.domain.model.AgentUIState
import com.lexuga.geminitutorial.domain.model.AiProvider
import com.lexuga.geminitutorial.domain.model.ScannedImageReview
import com.lexuga.geminitutorial.ui.components.RecipeCard
import com.lexuga.geminitutorial.ui.components.SafetyConfirmationCard
import com.lexuga.geminitutorial.ui.components.ScannedItemsDialog
import com.lexuga.geminitutorial.ui.theme.GeminiTutorialTheme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AgentScreen(
    state: AgentUIState,
    onSendAgentPrompt: (String) -> Unit,
    onGenerateRecipe: () -> Unit,
    onStreamAdvice: (String) -> Unit,
    onConfirmClear: () -> Unit,
    onCancelClear: () -> Unit,
    onImageSelected: (ByteArray) -> Unit,
    onConfirmScannedItems: (List<String>) -> Unit,
    onCancelScannedReview: () -> Unit,
    onSelectProvider: (provider: AiProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    var promptInput by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Add chicken, rice, and avocado",
        "What is on my list?",
        "Clear my entire list"
    )

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { stream ->
                stream.readBytes()
            }?.let { bytes ->
                onImageSelected.invoke(bytes)
            }
        }
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraUri?.let { uri ->
                context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes()
                }?.let { imageBytes ->
                    onImageSelected(imageBytes)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text("Smart Pantry AI Agent")
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            SingleChoiceSegmentedButtonRow() {
                AiProvider.entries.forEachIndexed { index, provider ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = AiProvider.entries.size),
                        onClick = { onSelectProvider.invoke(provider) },
                        selected = provider == state.selectedProvider
                    ) {
                        Text(text = provider.displayName)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isLoading,
                    onClick = {
                        val imagesDir = File(context.cacheDir, "images")
                            .apply { mkdir() }
                        val photoFile = File.createTempFile("scan_", ".jpg", imagesDir)
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            photoFile
                        )
                        tempCameraUri = uri
                        cameraLauncher.launch(uri)
                    }) {
                    Text("📸 camera")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isLoading,
                    onClick = {
                        photoPickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
                ) {
                    Text("🖼️ Gallery")
                }
            }

            // Quick-tap demo chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickPrompts.forEach { sample ->
                    AssistChip(
                        onClick = {
                            promptInput = sample
                            onSendAgentPrompt(sample)
                        },
                        enabled = !state.isLoading,
                        label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
                value = promptInput,
                onValueChange = { promptInput = it },
                label = { Text("Command or question for Gemini") },
                singleLine = false,
                maxLines = 3
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isLoading && promptInput.isNotBlank(),
                    onClick = { onSendAgentPrompt(promptInput) }
                ) {
                    Text("Run Agent")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isLoading && promptInput.isNotBlank(),
                    onClick = { onStreamAdvice(promptInput) }
                ) {
                    Text("Stream Advice")
                }
            }

            // Human-in-the-Loop Safety Card
            if (state.pendingClearConfirmation) {
                SafetyConfirmationCard(
                    itemCount = state.shoppingList.size,
                    onConfirm = onConfirmClear,
                    onCancel = onCancelClear
                )
            }

            // Error Banner
            state.errorMessage?.let { error ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = error,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Agent / Streamed Text Response
            if (state.responseText.isNotBlank()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.responseText,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Persisted Shopping List Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Saved List (${state.shoppingList.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (state.shoppingList.isEmpty()) {
                        Text(
                            text = "No items yet. Ask the agent to add ingredients!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.shoppingList.forEach { item ->
                            Text(text = "• $item", style = MaterialTheme.typography.bodyMedium)
                        }

                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            enabled = !state.isLoading,
                            onClick = onGenerateRecipe
                        ) {
                            Text("Generate Structured Recipe Card")
                        }
                    }
                }
            }

            // Structured JSON Recipe Output Card
            state.suggestedRecipe?.let { recipe ->
                RecipeCard(recipe = recipe)
            }
        }

        state.scannedImageReview?.let {
            ScannedItemsDialog(
                review = state.scannedImageReview,
                onConfirm = onConfirmScannedItems,
                onDismiss = onCancelScannedReview
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AgentScreenPreview() {
    GeminiTutorialTheme {
        AgentScreen(
            state = AgentUIState(
                shoppingList = listOf("Chicken Breast", "Potatoes", "Avocado"),
                responseText = "Added 3 item(s) to your list."
            ),
            onSendAgentPrompt = {},
            onGenerateRecipe = {},
            onStreamAdvice = {},
            onConfirmClear = {},
            onCancelClear = {},
            onImageSelected = {},
            onConfirmScannedItems = {},
            onCancelScannedReview = {},
            onSelectProvider = {}
        )
    }
}
