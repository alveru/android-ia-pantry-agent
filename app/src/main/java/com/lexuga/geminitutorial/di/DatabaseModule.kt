package com.lexuga.geminitutorial.di

import android.content.Context
import com.lexuga.geminitutorial.data.local.PantryDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesPantryDatabase(@ApplicationContext context: Context) : PantryDatabase =
        PantryDatabase.getInstance(context = context)

    @Provides
    fun providesShoppingDao(database: PantryDatabase) = database.shoppingDao()

    @Provides
    fun providesIoDispatcher() : CoroutineDispatcher = Dispatchers.IO

}