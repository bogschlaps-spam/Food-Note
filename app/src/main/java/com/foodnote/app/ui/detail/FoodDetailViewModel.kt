package com.foodnote.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.R
import com.foodnote.app.data.Food
import com.foodnote.app.data.FoodRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Found(val food: Food) : DetailState
}

class FoodDetailViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    private val _messages = Channel<Int>(Channel.BUFFERED)
    /** Identifiants de chaînes d'erreur à afficher. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    fun observe(id: Long): Flow<DetailState> =
        repository.observe(id).map { food ->
            if (food == null) DetailState.NotFound else DetailState.Found(food)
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
