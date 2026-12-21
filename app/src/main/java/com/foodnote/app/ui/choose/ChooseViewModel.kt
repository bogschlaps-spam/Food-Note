package com.foodnote.app.ui.choose

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.data.CatalogIndex
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.PricePoint
import com.foodnote.app.model.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChooseMode { ROULETTE, BUDGET, NEAR }

/** Un aliment que le budget permet d'acheter, avec le moins cher pour chaque quantité accessible. */
data class Affordable(val food: Food, val options: List<PricePoint>)

/** Un plat + une boisson (ou un dessert) dont le total tient dans le budget. */
data class Combo(val main: Food, val side: Food, val mainPoint: PricePoint, val sidePoint: PricePoint) {
    val total: Double get() = mainPoint.offer.price + sidePoint.offer.price
}

class ChooseViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    val index: StateFlow<CatalogIndex?> = repository.observeCatalog()
        .map { CatalogIndex(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var mode by mutableStateOf(ChooseMode.ROULETTE)

    // Roulette
    var category by mutableStateOf<Category?>(null)
    var maxPriceText by mutableStateOf("")
    var spinning by mutableStateOf(false)
        private set
    var shownName by mutableStateOf<String?>(null)
        private set
    var resultId by mutableStateOf<Long?>(null)
        private set
    var emptyResult by mutableStateOf(false)
        private set

    // Budget
    var budgetText by mutableStateOf("")

    // Près de moi
    var radiusKm by mutableStateOf<Int?>(5)

    /** Lance la roulette : défilement des noms qui ralentit, puis tirage final. */
    fun spin() {
        if (spinning) return
        val idx = index.value ?: return
        val cat = category
        val max = maxPriceText.toLongOrNull()
        val candidates = idx.catalog.foods.filter { food ->
            (cat == null || food.category == cat.name) &&
                (max == null || (idx.startingPrice(food.id)?.let { it <= max } == true))
        }
        if (candidates.isEmpty()) {
            resultId = null
            shownName = null
            emptyResult = true
            return
        }
        emptyResult = false
        resultId = null
        viewModelScope.launch {
            spinning = true
            try {
                for (i in 0 until 16) {
                    shownName = candidates.random().name
                    delay(50L + i * i)
                }
                val winner = candidates.random()
                shownName = winner.name
                resultId = winner.id
            } finally {
                spinning = false
            }
        }
    }

    companion object {
        /** Ce que le budget permet d'acheter, du plus de plats au moins. */
        fun affordable(index: CatalogIndex, budget: Long): List<Affordable> =
            index.catalog.foods
                .mapNotNull { food ->
                    val options = index.cheapestByQuantity(food.id).values
                        .filter { it.offer.price <= budget }
                        .sortedBy { it.offer.quantity }
                    if (options.isEmpty()) null else Affordable(food, options)
                }
                .sortedWith(
                    compareByDescending<Affordable> { a -> a.options.maxOf { it.offer.quantity } }
                        .thenBy { a -> a.options.minOf { it.offer.price } },
                )

        /** Combinaisons plat + boisson/dessert (1 de chaque), les plus proches du budget d'abord. */
        fun combos(index: CatalogIndex, budget: Long): List<Combo> {
            val mains = index.catalog.foods.filter { Category.from(it.category).isMain }
            val sides = index.catalog.foods.filter { Category.from(it.category).isSide }
            val mainPoints = mains.mapNotNull { f -> index.unitPoint(f.id)?.let { f to it } }
            val sidePoints = sides.mapNotNull { f -> index.unitPoint(f.id)?.let { f to it } }
            return mainPoints
                .flatMap { (main, mp) ->
                    sidePoints.mapNotNull { (side, sp) ->
                        if (mp.offer.price + sp.offer.price <= budget) Combo(main, side, mp, sp) else null
                    }
                }
                .sortedByDescending { it.total }
                .take(20)
        }
    }
}
