package com.lexuga.geminitutorial.domain.repository

interface ShoppingRepository {
    fun getItems(): List<String>
    fun addItem(item: String)
    fun clearAll()
}