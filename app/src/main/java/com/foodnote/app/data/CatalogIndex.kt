package com.foodnote.app.data

import com.foodnote.app.model.Category
import com.foodnote.app.util.LatLng
import com.foodnote.app.util.distanceMeters

/** Photographie complète des données, recalculée à chaque changement en base. */
data class Catalog(
    val foods: List<Food>,
    val places: List<Place>,
    val offers: List<Offer>,
)

/** Un prix actuellement valable, avec son point de vente. */
data class PricePoint(val offer: Offer, val place: Place)

fun Place.latLngOrNull(): LatLng? {
    val la = latitude
    val lo = longitude
    return if (la != null && lo != null) LatLng(la, lo) else null
}

/** Calculs de lecture sur le catalogue (prix actuels, moins cher, plus proche…). */
class CatalogIndex(val catalog: Catalog) {
    private val placesById = catalog.places.associateBy { it.id }
    private val foodsById = catalog.foods.associateBy { it.id }

    /** Prix actuels : dernier relevé pour chaque (aliment, point de vente, quantité). */
    private val currentByFood: Map<Long, List<PricePoint>> = catalog.offers
        .groupBy { Triple(it.foodId, it.placeId, it.quantity) }
        .values
        .mapNotNull { list -> list.maxWithOrNull(compareBy<Offer>({ it.recordedAt }, { it.id })) }
        .mapNotNull { offer -> placesById[offer.placeId]?.let { PricePoint(offer, it) } }
        .groupBy { it.offer.foodId }

    fun food(id: Long): Food? = foodsById[id]

    fun prices(foodId: Long): List<PricePoint> = currentByFood[foodId].orEmpty()

    /** « Dès X » : le moins cher pour 1 plat, sinon le moins cher tout court. */
    fun startingPrice(foodId: Long): Double? {
        val all = prices(foodId)
        if (all.isEmpty()) return null
        val unit = all.filter { it.offer.quantity == 1 }
        return (if (unit.isNotEmpty()) unit else all).minOf { it.offer.price }
    }

    /** Le point de vente le moins cher pour chaque quantité. */
    fun cheapestByQuantity(foodId: Long): Map<Int, PricePoint> =
        prices(foodId)
            .groupBy { it.offer.quantity }
            .mapValues { (_, list) -> list.minBy { it.offer.price } }

    /** Le point de vente le moins cher pour 1 plat. */
    fun unitPoint(foodId: Long): PricePoint? = cheapestByQuantity(foodId)[1]

    /** Prix de départ dans un point de vente précis. */
    fun startingPriceAt(foodId: Long, placeId: Long): Double? {
        val here = prices(foodId).filter { it.place.id == placeId }
        if (here.isEmpty()) return null
        val unit = here.filter { it.offer.quantity == 1 }
        return (if (unit.isNotEmpty()) unit else here).minOf { it.offer.price }
    }

    /** Point de vente localisé le plus proche proposant cet aliment, avec la distance en mètres. */
    fun nearest(foodId: Long, from: LatLng?): Pair<Place, Double>? {
        if (from == null) return null
        return prices(foodId)
            .map { it.place }
            .distinctBy { it.id }
            .mapNotNull { place -> place.latLngOrNull()?.let { place to distanceMeters(from, it) } }
            .minByOrNull { it.second }
    }

    /** Aliments proposés dans un point de vente, avec leurs prix actuels par quantité. */
    fun foodsAtPlace(placeId: Long): List<Pair<Food, List<Offer>>> =
        catalog.foods.mapNotNull { food ->
            val tiers = prices(food.id)
                .filter { it.place.id == placeId }
                .map { it.offer }
                .sortedBy { it.quantity }
            if (tiers.isEmpty()) null else food to tiers
        }

    /** Catégorie la plus fréquente dans un point de vente (sert à choisir son icône sur la carte). */
    fun dominantCategory(placeId: Long): Category? =
        foodsAtPlace(placeId)
            .groupingBy { Category.from(it.first.category) }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
}
