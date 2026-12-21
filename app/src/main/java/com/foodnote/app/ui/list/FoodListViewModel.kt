package com.foodnote.app.ui.list

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.data.Catalog
import com.foodnote.app.data.CatalogIndex
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.model.Category
import com.foodnote.app.util.LatLng
import com.foodnote.app.util.normalizedForSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortMode { RECENT, NAME, PRICE, DISTANCE }

data class ListFilters(
    val query: String = "",
    val category: Category? = null,
    val maxPrice: Long? = null,
    val maxDistanceKm: Int? = null,
    val favoritesOnly: Boolean = false,
    val sort: SortMode = SortMode.RECENT,
) {
    /** Nombre de filtres actifs dans la feuille « Filtres » (la catégorie a ses propres pastilles). */
    val activeCount: Int
        get() = (if (maxPrice != null) 1 else 0) +
            (if (maxDistanceKm != null) 1 else 0) +
            (if (favoritesOnly) 1 else 0) +
            (if (sort != SortMode.RECENT) 1 else 0)
}

data class FoodRow(
    val food: Food,
    val startingPrice: Double?,
    val nearestPlace: String?,
    val distanceM: Double?,
)

data class ListState(
    val totalCount: Int,
    val rows: List<FoodRow>,
)

class FoodListViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)
    private val savedStore = SavedFilterStore(app)

    var filters by mutableStateOf(ListFilters())

    var savedFilters by mutableStateOf(savedStore.load())
        private set

    /** `null` tant que la base n'a pas répondu. */
    val state: StateFlow<ListState?> = combine(
        repository.observeCatalog(),
        snapshotFlow { filters },
        LocationHolder.current,
    ) { catalog, f, location -> compute(catalog, f, location) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun compute(catalog: Catalog, f: ListFilters, location: LatLng?): ListState {
        val index = CatalogIndex(catalog)
        val needle = f.query.trim().normalizedForSearch()
        val categoryKey = f.category?.name
        val useDistance = f.maxDistanceKm != null && location != null

        var rows = catalog.foods
            .filter { food ->
                (categoryKey == null || food.category == categoryKey) &&
                    (!f.favoritesOnly || food.favorite) &&
                    (
                        needle.isEmpty() ||
                            food.name.normalizedForSearch().contains(needle) ||
                            food.description.normalizedForSearch().contains(needle)
                        )
            }
            .map { food ->
                val nearest = index.nearest(food.id, location)
                FoodRow(
                    food = food,
                    startingPrice = index.startingPrice(food.id),
                    nearestPlace = nearest?.first?.name,
                    distanceM = nearest?.second,
                )
            }
            .filter { row ->
                val max = f.maxPrice
                max == null || (row.startingPrice != null && row.startingPrice <= max.toDouble())
            }
            .filter { row ->
                val km = f.maxDistanceKm
                !useDistance || km == null || (row.distanceM != null && row.distanceM <= km * 1000.0)
            }

        rows = when (f.sort) {
            SortMode.RECENT -> rows.sortedByDescending { it.food.createdAt }
            SortMode.NAME -> rows.sortedBy { it.food.name.normalizedForSearch() }
            SortMode.PRICE -> rows.sortedWith(
                compareBy<FoodRow>({ it.startingPrice == null }, { it.startingPrice }),
            )
            SortMode.DISTANCE -> rows.sortedWith(
                compareBy<FoodRow>({ it.distanceM == null }, { it.distanceM }),
            )
        }
        return ListState(totalCount = catalog.foods.size, rows = rows)
    }

    fun toggleFavorite(food: Food) {
        viewModelScope.launch {
            try {
                repository.setFavorite(food.id, !food.favorite)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Échec rare ; l'état affiché reste celui de la base.
            }
        }
    }

    fun resetFilters() {
        filters = ListFilters(query = filters.query)
    }

    fun saveCurrentFilter(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val f = filters
        val entry = SavedFilter(
            name = trimmed,
            category = f.category?.name,
            maxPrice = f.maxPrice,
            maxDistanceKm = f.maxDistanceKm,
            favoritesOnly = f.favoritesOnly,
        )
        savedFilters = savedFilters.filterNot { it.name.equals(trimmed, ignoreCase = true) } + entry
        savedStore.save(savedFilters)
    }

    fun applySaved(saved: SavedFilter) {
        filters = filters.copy(
            category = saved.category?.let { Category.from(it) },
            maxPrice = saved.maxPrice,
            maxDistanceKm = saved.maxDistanceKm,
            favoritesOnly = saved.favoritesOnly,
        )
    }

    fun deleteSaved(saved: SavedFilter) {
        savedFilters = savedFilters.filterNot { it == saved }
        savedStore.save(savedFilters)
    }
}
