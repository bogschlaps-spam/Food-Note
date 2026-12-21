package com.foodnote.app.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodnote.app.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    filters: ListFilters,
    saved: List<SavedFilter>,
    hasLocation: Boolean,
    onChange: (ListFilters) -> Unit,
    onLocate: () -> Unit,
    onApplySaved: (SavedFilter) -> Unit,
    onDeleteSaved: (SavedFilter) -> Unit,
    onSaveCurrent: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var priceText by remember(filters.maxPrice) { mutableStateOf(filters.maxPrice?.toString() ?: "") }
    var naming by remember { mutableStateOf(false) }
    var nameText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.sort_by), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = filters.sort == mode,
                        onClick = { onChange(filters.copy(sort = mode)) },
                        label = {
                            Text(
                                stringResource(
                                    when (mode) {
                                        SortMode.RECENT -> R.string.sort_recent
                                        SortMode.NAME -> R.string.sort_name
                                        SortMode.PRICE -> R.string.sort_price
                                        SortMode.DISTANCE -> R.string.sort_distance
                                    },
                                ),
                            )
                        },
                    )
                }
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(9)
                    priceText = digits
                    onChange(filters.copy(maxPrice = digits.toLongOrNull()))
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.max_price)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            Text(stringResource(R.string.max_distance), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filters.maxDistanceKm == null,
                    onClick = { onChange(filters.copy(maxDistanceKm = null)) },
                    label = { Text(stringResource(R.string.distance_all)) },
                )
                listOf(1, 2, 5, 10).forEach { km ->
                    FilterChip(
                        selected = filters.maxDistanceKm == km,
                        onClick = { onChange(filters.copy(maxDistanceKm = km)) },
                        label = { Text(stringResource(R.string.distance_km, km)) },
                    )
                }
            }
            if (!hasLocation && (filters.maxDistanceKm != null || filters.sort == SortMode.DISTANCE)) {
                Text(
                    text = stringResource(R.string.location_needed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onClick = onLocate) { Text(stringResource(R.string.enable_location)) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.favorites_only), style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = filters.favoritesOnly,
                    onCheckedChange = { onChange(filters.copy(favoritesOnly = it)) },
                )
            }

            if (saved.isNotEmpty()) {
                Text(stringResource(R.string.saved_filters), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    saved.forEach { s ->
                        FilterChip(
                            selected = false,
                            onClick = { onApplySaved(s) },
                            label = { Text(s.name) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.delete_saved_filter),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onDeleteSaved(s) },
                                )
                            },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        nameText = ""
                        naming = true
                    },
                    enabled = filters.activeCount > 0 || filters.category != null,
                ) { Text(stringResource(R.string.save_filter)) }
                OutlinedButton(onClick = onReset) { Text(stringResource(R.string.reset)) }
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.done))
            }
        }
    }

    if (naming) {
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(R.string.save_filter)) },
            text = {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it.take(30) },
                    label = { Text(stringResource(R.string.filter_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameText.isNotBlank(),
                    onClick = {
                        onSaveCurrent(nameText)
                        naming = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { naming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
