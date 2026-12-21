package com.foodnote.app.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class FoodRepository(db: AppDatabase) {
    private val foodDao = db.foodDao()
    private val placeDao = db.placeDao()
    private val offerDao = db.offerDao()

    /** Toutes les données d'un coup ; se met à jour dès qu'une table change. */
    fun observeCatalog(): Flow<Catalog> = combine(
        foodDao.observeAll(),
        placeDao.observeAll(),
        offerDao.observeAll(),
    ) { foods, places, offers -> Catalog(foods, places, offers) }

    fun observe(id: Long): Flow<Food?> = foodDao.observe(id)

    suspend fun get(id: Long): Food? = foodDao.get(id)

    suspend fun add(food: Food): Long = foodDao.insert(food)

    suspend fun update(food: Food) = foodDao.update(food)

    suspend fun setFavorite(id: Long, favorite: Boolean) = foodDao.setFavorite(id, favorite)

    /** Supprime la fiche (et ses prix, en cascade) puis son image. */
    suspend fun delete(food: Food) {
        foodDao.delete(food)
        ImageStore.delete(food.imagePath)
    }

    suspend fun addPlace(place: Place): Long = placeDao.insert(place)

    suspend fun updatePlace(place: Place) = placeDao.update(place)

    /** Supprime le point de vente et tous les prix qui lui sont associés. */
    suspend fun deletePlace(place: Place) = placeDao.delete(place)

    suspend fun offersFor(foodId: Long, placeId: Long): List<Offer> = offerDao.forPair(foodId, placeId)

    suspend fun saveOffers(offers: List<Offer>) = offerDao.insertAll(offers)

    suspend fun deleteOffer(id: Long) = offerDao.deleteById(id)

    companion object {
        fun from(context: Context) = FoodRepository(AppDatabase.get(context))
    }
}
