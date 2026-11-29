package com.lexuga.geminitutorial.data.local

import android.annotation.SuppressLint
import android.content.Context
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

class LocalShoppingRepository(context: Context) : ShoppingRepository {

    private val prefs = context.getSharedPreferences("agent_memory", Context.MODE_PRIVATE)
    private val items = mutableListOf<String>()

    init {
        val savedJson = prefs.getString("saved_list", null)
        savedJson?.let {
            runCatching {
                items.addAll(Json.decodeFromString<List<String>>(savedJson))
            }
        }
    }

    override fun getItems(): List<String> = items.toList()

    override fun addItem(item: String) {
        val cleanItem = item.trim()
        if (cleanItem.isNotEmpty() && items.none() { it.equals(cleanItem, ignoreCase = true) }) {
            items.add(cleanItem)
        }
    }

    override fun clearAll() {
        items.clear()
        saveToDisk()
    }

    @SuppressLint("CommitPrefEdits")
    private fun saveToDisk() {
        val jsonString = Json.encodeToString(
            ListSerializer(serializer<String>()),
            items.toList()
        )
        prefs.edit().putString("saved_list", jsonString)
    }

}