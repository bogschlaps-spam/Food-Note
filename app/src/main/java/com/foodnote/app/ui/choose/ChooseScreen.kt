package com.foodnote.app.ui.choose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodnote.app.R
import com.foodnote.app.data.CatalogIndex
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.model.Category
import com.foodnote.app.ui.components.FoodImage
import com.foodnote.app.ui.components.FoodListRow
import com.foodnote.app.ui.components.HomeBottomBar
import com.foodnote.app.ui.components.HomeTab
import com.foodnote.app.ui.components.rememberLocationAction
import com.foodnote.app.util.LatLng
import com.foodnote.app.util.formatDistance
import com.foodnote.app.util.formatPrice
import com.foodnote.app.util.quantityLabel
import kotlinx.coroutines.launch

@Composable
fun ChooseScreen(
    onTab: (HomeTab) -> Unit,
    onOpenFood: (Long) -> Unit,
    onShowOnMap: (Long) -> Unit,
    vm: ChooseViewModel = viewModel(),
) {
    val index by vm.index.collectAsStateWithLifecycle()
    val location by LocationHolder.current.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val locate = rememberLocationAction { ok ->
        if (!ok) scope.launch { snackbar.showSnackbar(context.getString(R.string.location_failed)) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { HomeBottomBar(HomeTab.CHOOSE, onTab) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            Text(
                text = stringResource(R.string.choose_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
            )
            TabRow(
                selectedTabIndex = vm.mode.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                ChooseMode.entries.forEach { mode ->
                    Tab(
                        selected = vm.mode == mode,
                        onClick = { vm.mode = mode },
                        text = {
                            Text(
                                stringResource(
                                    when (mode) {
                                        ChooseMode.ROULETTE -> R.string.mode_roulette
                                        ChooseMode.BUDGET -> R.string.mode_budget
                                        ChooseMode.NEAR -> R.string.mode_near
                                    },
                                ),
                            )
                        },
                    )
                }
            }

            when (vm.mode) {
                ChooseMode.ROULETTE -> RoulettePanel(vm, index, location, onOpenFood)
                ChooseMode.BUDGET -> BudgetPanel(vm, index, onOpenFood)
                ChooseMode.NEAR -> NearPanel(vm, index, location, locate, onOpenFood, onShowOnMap)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoulettePanel(
    vm: ChooseViewModel,
    index: CatalogIndex?,
    location: LatLng?,
    onOpenFood: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.roulette_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = vm.category == null,
                onClick = { vm.category = null },
                label = { Text(stringResource(R.string.filter_all)) },
            )
            Category.entries.forEach { c ->
                FilterChip(
                    selected = vm.category == c,
                    onClick = { vm.category = if (vm.category == c) null else c },
                    label = { Text("${c.emoji} ${stringResource(c.labelRes)}") },
                )
            }
        }
        OutlinedTextField(
            value = vm.maxPriceText,
            onValueChange = { vm.maxPriceText = it.filter { ch -> ch.isDigit() }.take(9) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.max_price)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(
            onClick = { vm.spin() },
            enabled = !vm.spinning && index != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                stringResource(
                    if (vm.resultId != null) R.string.roulette_again else R.string.roulette_spin,
                ),
            )
        }

        val food = vm.resultId?.let { index?.food(it) }
        when {
            vm.spinning -> Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🎲", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = vm.shownName.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            food != null && index != null -> {
                val category = Category.from(food.category)
                val start = index.startingPrice(food.id)
                val nearest = index.nearest(food.id, location)
                val cheapest = index.unitPoint(food.id)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                ) {
                    Column {
                        FoodImage(
                            path = food.imagePath,
                            category = category,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                        )
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(food.name, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${category.emoji} ${stringResource(category.labelRes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (start != null) {
                                Text(
                                    text = buildString {
                                        append(stringResource(R.string.price_from, formatPrice(start)))
                                        if (cheapest != null && cheapest.offer.price == start) {
                                            append(" · ")
                                            append(stringResource(R.string.at_place, cheapest.place.name))
                                        }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (nearest != null) {
                                Text(
                                    text = "📍 ${nearest.first.name} · ${formatDistance(nearest.second)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { onOpenFood(food.id) }) {
                                Text(stringResource(R.string.open_card))
                            }
                        }
                    }
                }
            }

            vm.emptyResult -> Text(
                text = stringResource(R.string.roulette_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun BudgetPanel(vm: ChooseViewModel, index: CatalogIndex?, onOpenFood: (Long) -> Unit) {
    val budget = vm.budgetText.toLongOrNull()
    val affordable = remember(index, budget) {
        if (index != null && budget != null && budget > 0) ChooseViewModel.affordable(index, budget) else emptyList()
    }
    val combos = remember(index, budget) {
        if (index != null && budget != null && budget > 0) ChooseViewModel.combos(index, budget) else emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = vm.budgetText,
                onValueChange = { vm.budgetText = it.filter { ch -> ch.isDigit() }.take(9) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.budget_label)) },
                suffix = { Text("FCFA") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        if (budget == null || budget <= 0) {
            item {
                Text(
                    text = stringResource(R.string.budget_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (affordable.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.budget_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            if (combos.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.budget_combos),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                items(combos, key = { "c${it.main.id}-${it.side.id}" }) { combo ->
                    Card(
                        onClick = { onOpenFood(combo.main.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = "${combo.main.name} + ${combo.side.name}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${formatPrice(combo.total)} · ${combo.mainPoint.place.name}" +
                                    if (combo.mainPoint.place.id != combo.sidePoint.place.id) {
                                        " / ${combo.sidePoint.place.name}"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.budget_you_can),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(affordable, key = { "a${it.food.id}" }) { item ->
                FoodListRow(
                    food = item.food,
                    details = item.options.joinToString("\n") {
                        "${quantityLabel(it.offer.quantity)} · ${formatPrice(it.offer.price)} · ${it.place.name}"
                    },
                    onClick = { onOpenFood(item.food.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NearPanel(
    vm: ChooseViewModel,
    index: CatalogIndex?,
    location: LatLng?,
    onLocate: () -> Unit,
    onOpenFood: (Long) -> Unit,
    onShowOnMap: (Long) -> Unit,
) {
    val radius = vm.radiusKm
    val rows = remember(index, location, radius) {
        if (index == null || location == null) {
            emptyList()
        } else {
            index.catalog.foods
                .mapNotNull { food ->
                    val nearest = index.nearest(food.id, location) ?: return@mapNotNull null
                    if (radius != null && nearest.second > radius * 1000.0) return@mapNotNull null
                    Triple(food, nearest.first, nearest.second)
                }
                .sortedBy { it.third }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.near_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (location == null) {
            Text(
                text = stringResource(R.string.location_needed),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onLocate) { Text(stringResource(R.string.enable_location)) }
            return@Column
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1, 2, 5, 10, null).forEach { km ->
                FilterChip(
                    selected = radius == km,
                    onClick = { vm.radiusKm = km },
                    label = {
                        Text(
                            if (km == null) {
                                stringResource(R.string.distance_all)
                            } else {
                                stringResource(R.string.distance_km, km)
                            },
                        )
                    },
                )
            }
        }

        if (rows.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.near_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rows, key = { it.first.id }) { (food, place, distance) ->
                    val price = index?.startingPriceAt(food.id, place.id)
                    FoodListRow(
                        food = food,
                        details = buildString {
                            append(place.name)
                            append(" · ")
                            append(formatDistance(distance))
                            if (price != null) {
                                append("\n")
                                append(stringResource(R.string.price_from, formatPrice(price)))
                            }
                        },
                        onClick = { onOpenFood(food.id) },
                        trailing = {
                            IconButton(onClick = { onShowOnMap(place.id) }) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = stringResource(R.string.see_on_map),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
