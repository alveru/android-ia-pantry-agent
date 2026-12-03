package com.lexuga.geminitutorial.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexuga.geminitutorial.domain.model.ScannedImageReview

@Composable
fun ScannedItemsDialog(
    review: ScannedImageReview,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    // Decodificamos los bytes a ImageBitmap solo una vez para la vista previa
    val imageBitmap = remember(review.imageBytes) {
        BitmapFactory.decodeByteArray(review.imageBytes, 0, review.imageBytes.size)?.asImageBitmap()
    }

    // Todos los ítems inician seleccionados (true) para que el usuario solo desmarque lo que no quiera
    val checkedStates = remember(review.detectedItems) {
        mutableStateMapOf<String, Boolean>().apply {
            review.detectedItems.forEach { put(it, true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ingredientes Detectados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                imageBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "Imagen escaneada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Text(
                    text = "Selecciona los artículos que deseas guardar:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                review.detectedItems.forEach { item ->
                    val isChecked = checkedStates[item] ?: true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checkedStates[item] = !isChecked },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedStates[item] = it }
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            val selected = review.detectedItems.filter { checkedStates[it] == true }
            Button(
                onClick = { onConfirm(selected) },
                enabled = selected.isNotEmpty()
            ) {
                Text("Agregar (${selected.size})")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
