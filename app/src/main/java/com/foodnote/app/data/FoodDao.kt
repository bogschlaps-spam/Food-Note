package com.foodnote.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Food>>

    @Query("SELECT * FROM foods WHERE id = :id")
    fun observe(id: Long): Flow<Food?>

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun get(id: Long): Food?

    @Insert
    suspend fun insert(food: Food): Long

    @Update
    suspend fun update(food: Food)

    @Delete
    suspend fun delete(food: Food)

    @Query("UPDATE foods SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)
}

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Place>>

    @Insert
    suspend fun insert(place: Place): Long

    @Update
    suspend fun update(place: Place)

    @Delete
    suspend fun delete(place: Place)
}

@Dao
interface OfferDao {
    @Query("SELECT * FROM offers")
    fun observeAll(): Flow<List<Offer>>

    @Query("SELECT * FROM offers WHERE foodId = :foodId AND placeId = :placeId")
    suspend fun forPair(foodId: Long, placeId: Long): List<Offer>

    @Insert
    suspend fun insertAll(offers: List<Offer>)

    @Query("DELETE FROM offers WHERE id = :id")
    suspend fun deleteById(id: Long)
}
