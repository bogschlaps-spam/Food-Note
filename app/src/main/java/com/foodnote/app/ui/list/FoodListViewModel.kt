package com.foodnote.app.ui.list

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.model.Category
import com.foodnote.app.util.normalizedForSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class ListState(
    /** Nombre total de fiches, avant filtres. */
    val totalCount: Int,
    val items: List<Food>,
)

class FoodListViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    var query by mutableStateOf("")
    var selectedCategory by mutableStateOf<Category?>(null)

    /** `null` tant que la base n'a pas répondu. */
    val state: StateFlow<ListState?> = combine(
        repository.observeAll(),
        snapshotFlow { query },
        snapshotFlow { selectedCategory },
    ) { all, q, category ->
        val needle = q.trim().normalizedForSearch()
        val filtered = all.filter { food ->
            (category == null || food.category == category.name) &&
                (
                    needle.isEmpty() ||
                        food.name.normalizedForSearch().contains(needle) ||
                        food.description.normalizedForSearch().contains(needle)
                    )
        }
        ListState(totalCount = all.size, items = filtered)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
