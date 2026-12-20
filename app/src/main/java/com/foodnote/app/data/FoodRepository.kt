package com.foodnote.app.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class FoodRepository(private val dao: FoodDao) {

    fun observeAll(): Flow<List<Food>> = dao.observeAll()

    fun observe(id: Long): Flow<Food?> = dao.observe(id)

    suspend fun get(id: Long): Food? = dao.get(id)

    suspend fun add(food: Food): Long = dao.insert(food)

    suspend fun update(food: Food) = dao.update(food)

    /** Supprime la fiche puis son image. */
    suspend fun delete(food: Food) {
        dao.delete(food)
        ImageStore.delete(food.imagePath)
    }

    companion object {
        fun from(context: Context) = FoodRepository(AppDatabase.get(context).foodDao())
    }
}
