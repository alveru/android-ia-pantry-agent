package com.lexuga.geminitutorial.domain.repository

import com.lexuga.geminitutorial.data.local.ShoppingItemEntity
import kotlinx.coroutines.flow.Flow

interface ShoppingRepository {
    fun observeItems(): Flow<List<String>>
    suspend fun getItems(): List<String>
    suspend fun addItem(item: String)
    suspend fun clearAll()
}