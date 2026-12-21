package com.foodnote.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.R
import com.foodnote.app.data.Catalog
import com.foodnote.app.data.CatalogIndex
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.data.Offer
import com.foodnote.app.data.Place
import com.foodnote.app.data.latLngOrNull
import com.foodnote.app.util.LatLng
import com.foodnote.app.util.distanceMeters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Prix d'un aliment dans un point de vente, un relevé actuel par quantité. */
data class PlaceGroup(
    val place: Place,
    val tiers: List<Offer>,
    val distanceM: Double?,
    val note: String,
)

sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Found(
        val food: Food,
        val groups: List<PlaceGroup>,
        /** Tous les relevés de cet aliment (historique complet). */
        val history: List<Offer>,
        /** Relevés actuels qui sont les moins chers pour leur quantité (comparaison entre ≥ 2 points de vente). */
        val bestOfferIds: Set<Long>,
        val startingPrice: Double?,
    ) : DetailState
}

class FoodDetailViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** Identifiants de chaînes d'erreur à afficher. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    fun observe(id: Long): Flow<DetailState> =
        combine(repository.observeCatalog(), LocationHolder.current) { catalog, location ->
            build(catalog, location, id)
        }.flowOn(Dispatchers.Default)

    private fun build(catalog: Catalog, location: LatLng?, id: Long): DetailState {
        val food = catalog.foods.firstOrNull { it.id == id } ?: return DetailState.NotFound
        val index = CatalogIndex(catalog)
        val points = index.prices(id)

        val groups = points
            .groupBy { it.place.id }
            .values
            .map { group ->
                val place = group.first().place
                val tiers = group.map { it.offer }.sortedBy { it.quantity }
                val distance = if (location != null) {
                    place.latLngOrNull()?.let { distanceMeters(location, it) }
                } else {
                    null
                }
                PlaceGroup(
                    place = place,
                    tiers = tiers,
                    distanceM = distance,
                    note = tiers.sortedByDescending { it.recordedAt }
                        .firstOrNull { it.note.isNotBlank() }?.note.orEmpty(),
                )
            }
            .sortedBy { g -> g.tiers.firstOrNull { it.quantity == 1 }?.price ?: g.tiers.minOf { it.price } }

        val best = points
            .groupBy { it.offer.quantity }
            .values
            .flatMap { sameQuantity ->
                val prices = sameQuantity.map { it.offer.price }
                if (sameQuantity.size >= 2 && prices.distinct().size > 1) {
                    val cheapest = prices.min()
                    sameQuantity.filter { it.offer.price == cheapest }.map { it.offer.id }
                } else {
                    emptyList()
                }
            }
            .toSet()

        return DetailState.Found(
            food = food,
            groups = groups,
            history = catalog.offers.filter { it.foodId == id },
            bestOfferIds = best,
            startingPrice = index.startingPrice(id),
        )
    }

    fun toggleFavorite(food: Food) {
        viewModelScope.launch {
            try {
                repository.setFavorite(food.id, !food.favorite)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_save)
            }
        }
    }

    fun deleteOffer(offer: Offer) {
        viewModelScope.launch {
            try {
                repository.deleteOffer(offer.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_delete)
            }
        }
    }

    /** La navigation retour se fait quand la base signale que la fiche n'existe plus. */
    fun delete(food: Food) {
        viewModelScope.launch {
            try {
                repository.delete(food)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_delete)
            }
        }
    }
}
