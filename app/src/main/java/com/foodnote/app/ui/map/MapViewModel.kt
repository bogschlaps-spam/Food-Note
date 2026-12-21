package com.foodnote.app.ui.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.R
import com.foodnote.app.data.Catalog
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.Place
import com.foodnote.app.util.LatLng
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MapViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    /** `null` tant que la base n'a pas répondu. */
    val catalog: StateFlow<Catalog?> = repository.observeCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages: Flow<Int> = _messages.receiveAsFlow()

    /** Crée un point de vente puis appelle [onCreated] avec son identifiant. */
    fun createPlace(name: String, address: String, point: LatLng, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                val id = repository.addPlace(
                    Place(
                        name = name.trim(),
                        address = address,
                        latitude = point.lat,
                        longitude = point.lng,
                    ),
                )
                onCreated(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_place_save)
            }
        }
    }

    fun renamePlace(place: Place, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.updatePlace(place.copy(name = trimmed))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_place_save)
            }
        }
    }

    fun deletePlace(place: Place) {
        viewModelScope.launch {
            try {
                repository.deletePlace(place)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(R.string.error_delete)
            }
        }
    }
}
