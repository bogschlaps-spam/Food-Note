package com.foodnote.app.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodnote.app.R
import com.foodnote.app.data.Offer
import com.foodnote.app.model.Category
import com.foodnote.app.ui.components.FoodImage
import com.foodnote.app.ui.components.PriceChart
import com.foodnote.app.util.formatDate
import com.foodnote.app.util.formatDistance
import com.foodnote.app.util.formatPrice
import com.foodnote.app.util.quantityLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    foodId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddPrice: () -> Unit,
    onUpdatePlace: (Long) -> Unit,
    onShowOnMap: (Long) -> Unit,
    vm: FoodDetailViewModel = viewModel(),
) {
    val state by remember(foodId) { vm.observe(foodId) }
        .collectAsStateWithLifecycle(initialValue = DetailState.Loading)
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    /** (point de vente, quantité) dont on affiche l'historique. */
    var historyKey by remember { mutableStateOf<Pair<Long, Int>?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(context.getString(it)) }
    }
    // Fiche supprimée (ici ou ailleurs) ou introuvable : on revient en arrière.
    LaunchedEffect(state) {
        if (state is DetailState.NotFound) onBack()
    }

    val current = state

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (current is DetailState.Found) {
                        IconButton(onClick = { vm.toggleFavorite(current.food) }) {
                            Icon(
                                imageVector = if (current.food.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (current.food.favorite) R.string.favorite_remove else R.string.favorite_add,
                                ),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (current) {
            is DetailState.Found -> {
                val food = current.food
                val category = Category.from(food.category)
                Column(
                    Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    FoodImage(
                        path = food.imagePath,
                        category = category,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(20.dp)),
                    )
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(text = food.name, style = MaterialTheme.typography.headlineMedium)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "${category.emoji} ${stringResource(category.labelRes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Text(
                            text = food.description.ifBlank { stringResource(R.string.no_description) },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (food.description.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = stringResource(R.string.added_on, formatDate(food.createdAt)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalDivider()

                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.prices_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Button(onClick = onAddPrice) { Text(stringResource(R.string.add_price)) }
                        }

                        if (current.groups.isEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        stringResource(R.string.no_prices_title),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        stringResource(R.string.no_prices_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            current.groups.forEach { group ->
                                PlaceCard(
                                    group = group,
                                    bestOfferIds = current.bestOfferIds,
                                    onTierClick = { quantity -> historyKey = group.place.id to quantity },
                                    onUpdate = { onUpdatePlace(group.place.id) },
                                    onShowOnMap = { onShowOnMap(group.place.id) },
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }

                val key = historyKey
                if (key != null) {
                    val placeName = current.groups.firstOrNull { it.place.id == key.first }?.place?.name.orEmpty()
                    HistoryDialog(
                        placeName = placeName,
                        quantity = key.second,
                        records = current.history
                            .filter { it.placeId == key.first && it.quantity == key.second }
                            .sortedBy { it.recordedAt },
                        onDelete = { vm.deleteOffer(it) },
                        onDismiss = { historyKey = null },
                    )
                }

                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text(stringResource(R.string.delete_title)) },
                        text = { Text(stringResource(R.string.delete_body)) },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmDelete = false
                                vm.delete(food)
                            }) { Text(stringResource(R.string.delete)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        },
                    )
                }
            }

            else -> Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        }
    }
}

@Composable
private fun PlaceCard(
    group: PlaceGroup,
    bestOfferIds: Set<Long>,
    onTierClick: (Int) -> Unit,
    onUpdate: () -> Unit,
    onShowOnMap: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = group.place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val sub = listOfNotNull(
                        group.distanceM?.let { formatDistance(it) },
                        group.place.address.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
                if (group.place.latitude != null) {
                    IconButton(onClick = onShowOnMap) {
                        Icon(Icons.Default.LocationOn, contentDescription = stringResource(R.string.see_on_map))
                    }
                }
                IconButton(onClick = onUpdate) {
                    Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.update_price))
                }
            }

            group.tiers.forEach { offer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTierClick(offer.quantity) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = quantityLabel(offer.quantity),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (offer.id in bestOfferIds) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.cheapest),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = formatPrice(offer.price),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (group.note.isNotBlank()) {
                Text(
                    text = group.note,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryDialog(
    placeName: String,
    quantity: Int,
    records: List<Offer>,
    onDelete: (Offer) -> Unit,
    onDismiss: () -> Unit,
) {
    // Plus aucun relevé (tous supprimés) : on ferme.
    LaunchedEffect(records.isEmpty()) {
        if (records.isEmpty()) onDismiss()
    }
    if (records.isEmpty()) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringResource(R.string.history_title))
                Text(
                    text = "$placeName · ${quantityLabel(quantity)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceChart(
                    values = records.map { it.price },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                )
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(records.reversed(), key = { it.id }) { record ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = formatPrice(record.price),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = formatDate(record.recordedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDelete(record) }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.history_delete),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}
