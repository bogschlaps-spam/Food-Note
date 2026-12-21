package com.foodnote.app.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodnote.app.R
import com.foodnote.app.data.CatalogIndex
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.data.Offer
import com.foodnote.app.data.Place
import com.foodnote.app.data.latLngOrNull
import com.foodnote.app.model.Category
import com.foodnote.app.ui.components.DEFAULT_MAP_POINT
import com.foodnote.app.ui.components.HomeBottomBar
import com.foodnote.app.ui.components.HomeTab
import com.foodnote.app.ui.components.MapCamera
import com.foodnote.app.ui.components.MapMarker
import com.foodnote.app.ui.components.MapSearchBox
import com.foodnote.app.ui.components.MapSearchState
import com.foodnote.app.ui.components.OsmMap
import com.foodnote.app.ui.components.rememberLocationAction
import com.foodnote.app.util.LatLng
import com.foodnote.app.util.formatPrice
import com.foodnote.app.util.quantityLabel
import kotlinx.coroutines.launch

private const val NEUTRAL_COLOR = 0xFF7A6A60.toInt()

/** Emplacement choisi sur la carte, en attente d'un nom. */
private data class PendingPlace(val point: LatLng, val name: String, val address: String)

@Composable
fun MapScreen(
    focusPlaceId: Long,
    onTab: (HomeTab) -> Unit,
    onOpenFood: (Long) -> Unit,
    onAddFoodHere: (Long) -> Unit,
    vm: MapViewModel = viewModel(),
) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val location by LocationHolder.current.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val search = remember { MapSearchState() }

    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pending by remember { mutableStateOf<PendingPlace?>(null) }
    var camera by remember { mutableStateOf(MapCamera(DEFAULT_MAP_POINT, 12.0, 0)) }
    var initialised by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    val showMessage: (Int) -> Unit = { res ->
        scope.launch { snackbar.showSnackbar(context.getString(res)) }
    }

    LaunchedEffect(Unit) { vm.messages.collect { showMessage(it) } }

    val locate = rememberLocationAction { ok ->
        val here = LocationHolder.current.value
        if (ok && here != null) {
            camera = MapCamera(here, 16.0, camera.token + 1)
        } else {
            showMessage(R.string.location_failed)
        }
    }

    val index = remember(catalog) { catalog?.let { CatalogIndex(it) } }
    val markers = remember(index) { index?.let { buildMarkers(it) }.orEmpty() }
    val selectedPlace = index?.let { idx -> idx.catalog.places.firstOrNull { it.id == selectedId } }

    // Cadrage initial, une fois les données chargées.
    LaunchedEffect(catalog != null) {
        val data = catalog ?: return@LaunchedEffect
        if (initialised) return@LaunchedEffect
        initialised = true
        val focus = data.places.firstOrNull { it.id == focusPlaceId }
        if (focus != null) selectedId = focus.id
        val here = location
        val located = data.places.mapNotNull { it.latLngOrNull() }
        camera = when {
            focus?.latLngOrNull() != null -> MapCamera(focus.latLngOrNull()!!, 17.0, camera.token + 1)
            here != null -> MapCamera(here, 15.0, camera.token + 1)
            located.isNotEmpty() -> MapCamera(
                LatLng(located.map { it.lat }.average(), located.map { it.lng }.average()),
                13.0,
                camera.token + 1,
            )
            else -> camera
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { HomeBottomBar(HomeTab.MAP, onTab) },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            OsmMap(
                markers = markers,
                camera = camera,
                myLocation = location,
                pin = pending?.point,
                onMarkerClick = { id ->
                    selectedId = id
                    pending = null
                    search.clearResults()
                },
                onTap = {
                    selectedId = null
                    pending = null
                    search.clearResults()
                },
                onLongPress = { point ->
                    selectedId = null
                    search.clearResults()
                    pending = PendingPlace(point, "", "")
                },
                modifier = Modifier.fillMaxSize(),
            )

            MapSearchBox(
                state = search,
                onSearch = { search.run(scope, showMessage) },
                onPick = { result ->
                    camera = MapCamera(result.point, 17.0, camera.token + 1)
                    selectedId = null
                    pending = PendingPlace(
                        point = result.point,
                        name = result.label.substringBefore(",").trim().take(40),
                        address = result.label,
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
            )

            SmallFloatingActionButton(
                onClick = locate,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = stringResource(R.string.my_position))
            }

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                val p = pending
                if (p != null) {
                    NewPlaceCard(
                        pending = p,
                        onCreate = { name ->
                            vm.createPlace(name, p.address, p.point) { id ->
                                pending = null
                                selectedId = id
                            }
                        },
                        onCancel = { pending = null },
                    )
                } else if (selectedPlace != null && index != null) {
                    PlaceCard(
                        place = selectedPlace,
                        foods = index.foodsAtPlace(selectedPlace.id),
                        onOpenFood = onOpenFood,
                        onAddFood = { onAddFoodHere(selectedPlace.id) },
                        onRename = { renaming = true },
                        onDelete = { deleting = true },
                        onClose = { selectedId = null },
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = stringResource(R.string.map_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }

    if (renaming && selectedPlace != null) {
        var text by remember(selectedPlace.id) { mutableStateOf(selectedPlace.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(stringResource(R.string.rename_place_title)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        vm.renamePlace(selectedPlace, text)
                        renaming = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (deleting && selectedPlace != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.delete_place_title)) },
            text = { Text(stringResource(R.string.delete_place_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deletePlace(selectedPlace)
                    selectedId = null
                    deleting = false
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Un repère par point de vente localisé ; icône et couleur = catégorie dominante. */
private fun buildMarkers(index: CatalogIndex): List<MapMarker> =
    index.catalog.places.mapNotNull { place ->
        val point = place.latLngOrNull() ?: return@mapNotNull null
        val category = index.dominantCategory(place.id)
        MapMarker(
            id = place.id,
            point = point,
            title = place.name,
            emoji = category?.emoji ?: "📍",
            color = category?.colorArgb ?: NEUTRAL_COLOR,
        )
    }

@Composable
private fun NewPlaceCard(
    pending: PendingPlace,
    onCreate: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember(pending) { mutableStateOf(pending.name) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.new_place_here),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.place_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onCreate(name) }, enabled = name.isNotBlank()) {
                    Text(stringResource(R.string.create))
                }
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
private fun PlaceCard(
    place: Place,
    foods: List<Pair<com.foodnote.app.data.Food, List<Offer>>>,
    onOpenFood: (Long) -> Unit,
    onAddFood: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (place.address.isNotBlank()) {
                        Text(
                            text = place.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rename)) },
                            onClick = {
                                menu = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete)) },
                            onClick = {
                                menu = false
                                onDelete()
                            },
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                }
            }

            if (foods.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_food_here),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 0.dp),
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(foods, key = { it.first.id }) { (food, tiers) ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenFood(food.id) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                text = "${Category.from(food.category).emoji} ${food.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = tiers.joinToString("  ·  ") {
                                    "${quantityLabel(it.quantity)} ${formatPrice(it.price)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }

            OutlinedButton(
                onClick = onAddFood,
                modifier = Modifier.padding(top = 8.dp, end = 8.dp),
            ) { Text(stringResource(R.string.add_food_here)) }
        }
    }
}
