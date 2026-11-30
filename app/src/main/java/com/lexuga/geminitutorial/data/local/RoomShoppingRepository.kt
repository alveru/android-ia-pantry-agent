package com.lexuga.geminitutorial.data.local

import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomShoppingRepository @Inject constructor(
    private val dao: ShoppingDao
) : ShoppingRepository {
    override fun observeItems(): Flow<List<String>> =
        dao.observeAll().map { entities ->
            entities.map { it.name }
        }


    override suspend fun getItems(): List<String> =
        dao.getAll().map { it.name }

    override suspend fun addItem(item: String) {
        val cleanItem = item.trim()
        if(cleanItem.isEmpty()) return

        val existing = dao.getAll().map { it.name }
        if( existing.none() { it.equals(cleanItem, ignoreCase = true)}) {
            dao.insert(ShoppingItemEntity(name = cleanItem))
        }
    }

    override suspend fun clearAll() {
        dao.clearAll()
    }


}