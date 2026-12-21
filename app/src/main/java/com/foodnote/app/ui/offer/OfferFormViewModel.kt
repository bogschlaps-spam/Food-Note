package com.foodnote.app.ui.offer

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodnote.app.R
import com.foodnote.app.data.Catalog
import com.foodnote.app.data.FoodRepository
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.data.Offer
import com.foodnote.app.data.Place
import com.foodnote.app.util.LatLng
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Une ligne « quantité → prix » du formulaire. */
data class TierRow(val id: Int, val quantity: String, val price: String)

class OfferFormViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = FoodRepository.from(app)

    val catalog: StateFlow<Catalog?> = repository.observeCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var foodId by mutableStateOf<Long?>(null)
        private set
    var placeId by mutableStateOf<Long?>(null)
        private set
    var foodLocked by mutableStateOf(false)
        private set
    var placeLocked by mutableStateOf(false)
        private set

    var creatingPlace by mutableStateOf(false)
        private set
    var newName by mutableStateOf("")
    var newPoint by mutableStateOf<LatLng?>(null)
        private set
    var newAddress by mutableStateOf("")
        private set

    val tiers = mutableStateListOf(TierRow(0, "1", ""))
    var note by mutableStateOf("")

    var saving by mutableStateOf(false)
        private set

    /** Identifiant d'une chaîne d'erreur à afficher, ou null. */
    var error by mutableStateOf<Int?>(null)
        private set

    private var nextRowId = 1
    private var initialised = false

    /** Appelé une fois à l'ouverture ; un identifiant négatif signifie « à choisir ». */
    fun init(initialFoodId: Long, initialPlaceId: Long) {
        if (initialised) return
        initialised = true
        if (initialFoodId >= 0) {
            foodId = initialFoodId
            foodLocked = true
        }
        if (initialPlaceId >= 0) {
            placeId = initialPlaceId
            placeLocked = true
        }
        reloadTiers()
    }

    fun selectFood(id: Long) {
        foodId = id
        error = null
        reloadTiers()
    }

    fun selectPlace(id: Long) {
        placeId = id
        creatingPlace = false
        error = null
        reloadTiers()
    }

    fun startNewPlace() {
        creatingPlace = true
        placeId = null
        error = null
        resetTiers(emptyList())
    }

    fun cancelNewPlace() {
        creatingPlace = false
    }

    fun useMyPosition(): Boolean {
        val point = LocationHolder.current.value ?: return false
        newPoint = point
        newAddress = ""
        return true
    }

    /** Résultat de l'écran « choisir sur la carte » : "latitude|longitude|libellé". */
    fun applyPicked(raw: String) {
        val parts = raw.split("|", limit = 3)
        val lat = parts.getOrNull(0)?.toDoubleOrNull()
        val lng = parts.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lng != null) {
            newPoint = LatLng(lat, lng)
            newAddress = parts.getOrElse(2) { "" }
            if (newName.isBlank() && newAddress.isNotBlank()) {
                newName = newAddress.substringBefore(",").trim().take(40)
            }
        }
    }

    // --- Lignes de prix ---

    fun addTier() {
        val maxQuantity = tiers.mapNotNull { it.quantity.toIntOrNull() }.maxOrNull() ?: 0
        tiers.add(TierRow(nextRowId++, (maxQuantity + 1).coerceAtMost(99).toString(), ""))
    }

    fun removeTier(index: Int) {
        if (tiers.size > 1 && index in tiers.indices) tiers.removeAt(index)
    }

    private fun resetTiers(rows: List<Pair<Int, Long>>) {
        tiers.clear()
        if (rows.isEmpty()) {
            tiers.add(TierRow(nextRowId++, "1", ""))
        } else {
            rows.forEach { (quantity, price) ->
                tiers.add(TierRow(nextRowId++, quantity.toString(), price.toString()))
            }
        }
    }

    /** Pré-remplit avec les prix actuels quand l'aliment et le point de vente existent déjà. */
    private fun reloadTiers() {
        val f = foodId
        val p = placeId
        if (f == null || p == null) {
            resetTiers(emptyList())
            return
        }
        viewModelScope.launch {
            try {
                val current = repository.offersFor(f, p)
                    .groupBy { it.quantity }
                    .map { (quantity, list) ->
                        quantity to list.maxWith(compareBy<Offer>({ it.recordedAt }, { it.id })).price.toLong()
                    }
                    .sortedBy { it.first }
                // Une sélection plus récente a pu changer entre-temps.
                if (foodId == f && placeId == p) resetTiers(current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                resetTiers(emptyList())
            }
        }
    }

    // --- Enregistrement ---

    fun save(onDone: () -> Unit) {
        if (saving) return
        val fId = foodId
        if (fId == null) {
            error = R.string.error_food_required
            return
        }
        if (creatingPlace) {
            if (newName.isBlank()) {
                error = R.string.error_place_name
                return
            }
        } else if (placeId == null) {
            error = R.string.error_place_required
            return
        }

        val filled = tiers.filter { it.price.isNotBlank() }
        val parsed = filled.map { (it.quantity.toIntOrNull() ?: 0) to (it.price.toLongOrNull() ?: 0L) }
        if (parsed.isEmpty() || parsed.any { it.first < 1 || it.second < 1 }) {
            error = R.string.error_price_required
            return
        }
        if (parsed.map { it.first }.distinct().size != parsed.size) {
            error = R.string.error_qty_duplicate
            return
        }

        error = null
        saving = true
        viewModelScope.launch {
            try {
                val targetPlaceId = if (creatingPlace) {
                    repository.addPlace(
                        Place(
                            name = newName.trim(),
                            address = newAddress,
                            latitude = newPoint?.lat,
                            longitude = newPoint?.lng,
                        ),
                    )
                } else {
                    placeId ?: return@launch
                }

                // On n'ajoute un relevé que si le prix a changé : l'historique reste utile.
                val latestByQuantity = repository.offersFor(fId, targetPlaceId)
                    .groupBy { it.quantity }
                    .mapValues { (_, list) -> list.maxWith(compareBy<Offer>({ it.recordedAt }, { it.id })) }
                val now = System.currentTimeMillis()
                val toInsert = parsed
                    .filter { (quantity, price) -> latestByQuantity[quantity]?.price != price.toDouble() }
                    .map { (quantity, price) ->
                        Offer(
                            foodId = fId,
                            placeId = targetPlaceId,
                            quantity = quantity,
                            price = price.toDouble(),
                            note = note.trim(),
                            recordedAt = now,
                        )
                    }
                if (toInsert.isNotEmpty()) repository.saveOffers(toInsert)
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = R.string.error_save
            } finally {
                saving = false
            }
        }
    }
}
