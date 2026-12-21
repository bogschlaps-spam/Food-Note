package com.foodnote.app.ui.offer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodnote.app.R
import com.foodnote.app.model.Category
import com.foodnote.app.ui.components.rememberLocationAction
import kotlinx.coroutines.launch

private const val NEW_PLACE_KEY = -1L

private data class Choice(val key: Long, val label: String, val sub: String = "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferFormScreen(
    foodId: Long,
    placeId: Long,
    picked: String,
    onPickedConsumed: () -> Unit,
    onPickLocation: () -> Unit,
    onClose: () -> Unit,
    vm: OfferFormViewModel = viewModel(),
) {
    LaunchedEffect(foodId, placeId) { vm.init(foodId, placeId) }
    LaunchedEffect(picked) {
        if (picked.isNotEmpty()) {
            vm.applyPicked(picked)
            onPickedConsumed()
        }
    }

    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showFoodDialog by remember { mutableStateOf(false) }
    var showPlaceDialog by remember { mutableStateOf(false) }

    val locate = rememberLocationAction { ok ->
        if (ok) {
            if (!vm.useMyPosition()) {
                scope.launch { snackbar.showSnackbar(context.getString(R.string.location_failed)) }
            }
        } else {
            scope.launch { snackbar.showSnackbar(context.getString(R.string.location_failed)) }
        }
    }

    val foods = catalog?.foods.orEmpty().sortedBy { it.name.lowercase() }
    val places = catalog?.places.orEmpty()
    val selectedFood = foods.firstOrNull { it.id == vm.foodId }
    val selectedPlace = places.firstOrNull { it.id == vm.placeId }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.offer_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Aliment
            PickerRow(
                label = stringResource(R.string.field_food),
                value = selectedFood?.let { "${Category.from(it.category).emoji} ${it.name}" }
                    ?: stringResource(R.string.choose_food),
                enabled = !vm.foodLocked,
                onClick = { showFoodDialog = true },
            )
            if (catalog != null && foods.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_foods),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Point de vente
            PickerRow(
                label = stringResource(R.string.field_place),
                value = when {
                    vm.creatingPlace -> stringResource(R.string.new_place)
                    selectedPlace != null -> selectedPlace.name
                    else -> stringResource(R.string.choose_place)
                },
                enabled = !vm.placeLocked,
                onClick = { showPlaceDialog = true },
            )

            if (vm.creatingPlace) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = vm.newName,
                            onValueChange = { vm.newName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.place_name)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        )
                        Text(
                            text = stringResource(R.string.place_location),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onPickLocation) {
                                Text(stringResource(R.string.pick_on_map))
                            }
                            OutlinedButton(onClick = locate) {
                                Text(stringResource(R.string.use_my_position))
                            }
                        }
                        Text(
                            text = if (vm.newPoint != null) {
                                stringResource(R.string.location_set)
                            } else {
                                stringResource(R.string.location_none)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (vm.newAddress.isNotBlank()) {
                            Text(
                                text = vm.newAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }

            // Prix par quantité
            Text(
                text = stringResource(R.string.prices_section),
                style = MaterialTheme.typography.titleSmall,
            )
            vm.tiers.forEachIndexed { index, row ->
                key(row.id) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = row.quantity,
                            onValueChange = { raw ->
                                vm.tiers[index] = row.copy(quantity = raw.filter { it.isDigit() }.take(2))
                            },
                            modifier = Modifier.width(88.dp),
                            label = { Text(stringResource(R.string.qty)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        OutlinedTextField(
                            value = row.price,
                            onValueChange = { raw ->
                                vm.tiers[index] = row.copy(price = raw.filter { it.isDigit() }.take(9))
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(R.string.price_fcfa)) },
                            suffix = { Text("FCFA") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        if (vm.tiers.size > 1) {
                            IconButton(onClick = { vm.removeTier(index) }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.remove))
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { vm.addTier() }) {
                Text(stringResource(R.string.add_quantity))
            }

            OutlinedTextField(
                value = vm.note,
                onValueChange = { vm.note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.note_optional)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            vm.error?.let {
                Text(
                    text = stringResource(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = { vm.save(onDone = onClose) },
                enabled = !vm.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }

    if (showFoodDialog) {
        ChoiceDialog(
            title = stringResource(R.string.choose_food),
            choices = foods.map { Choice(it.id, "${Category.from(it.category).emoji} ${it.name}") },
            extraLabel = null,
            onExtra = {},
            onPick = {
                showFoodDialog = false
                vm.selectFood(it)
            },
            onDismiss = { showFoodDialog = false },
        )
    }

    if (showPlaceDialog) {
        ChoiceDialog(
            title = stringResource(R.string.choose_place),
            choices = places.map { Choice(it.id, it.name, it.address) },
            extraLabel = "➕ ${stringResource(R.string.new_place)}",
            onExtra = {
                showPlaceDialog = false
                vm.startNewPlace()
            },
            onPick = {
                showPlaceDialog = false
                vm.selectPlace(it)
            },
            onDismiss = { showPlaceDialog = false },
        )
    }
}

@Composable
private fun PickerRow(label: String, value: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = value, style = MaterialTheme.typography.bodyLarge)
            }
            if (enabled) Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    choices: List<Choice>,
    extraLabel: String?,
    onExtra: () -> Unit,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                if (extraLabel != null) {
                    item {
                        TextButton(onClick = onExtra, modifier = Modifier.fillMaxWidth()) {
                            Text(extraLabel, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                items(choices, key = { it.key }) { choice ->
                    TextButton(onClick = { onPick(choice.key) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(choice.label)
                            if (choice.sub.isNotBlank()) {
                                Text(
                                    text = choice.sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
