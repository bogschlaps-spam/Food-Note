package com.foodnote.app.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodnote.app.R
import com.foodnote.app.data.LocationHolder
import com.foodnote.app.model.Category
import com.foodnote.app.ui.components.FoodImage
import com.foodnote.app.ui.components.HomeBottomBar
import com.foodnote.app.ui.components.HomeTab
import com.foodnote.app.ui.components.rememberLocationAction
import com.foodnote.app.util.formatDistance
import com.foodnote.app.util.formatPrice
import kotlinx.coroutines.launch

@Composable
fun FoodListScreen(
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onTab: (HomeTab) -> Unit,
    vm: FoodListViewModel = viewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val location by LocationHolder.current.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val locate = rememberLocationAction { ok ->
        if (!ok) scope.launch { snackbar.showSnackbar(context.getString(R.string.location_failed)) }
    }
    var showFilters by remember { mutableStateOf(false) }
    val filters = vm.filters

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { HomeBottomBar(HomeTab.CATALOGUE, onTab) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add)) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            )

            OutlinedTextField(
                value = filters.query,
                onValueChange = { vm.filters = vm.filters.copy(query = it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (filters.query.isNotEmpty()) {
                        IconButton(onClick = { vm.filters = vm.filters.copy(query = "") }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = filters.activeCount > 0,
                        onClick = { showFilters = true },
                        label = {
                            Text(
                                if (filters.activeCount > 0) {
                                    stringResource(R.string.filters_count, filters.activeCount)
                                } else {
                                    stringResource(R.string.filters)
                                },
                            )
                        },
                    )
                }
                item {
                    FilterChip(
                        selected = filters.category == null,
                        onClick = { vm.filters = vm.filters.copy(category = null) },
                        label = { Text(stringResource(R.string.filter_all)) },
                    )
                }
                items(Category.entries) { category ->
                    FilterChip(
                        selected = filters.category == category,
                        onClick = {
                            vm.filters = vm.filters.copy(
                                category = if (filters.category == category) null else category,
                            )
                        },
                        label = { Text("${category.emoji} ${stringResource(category.labelRes)}") },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val current = state
            when {
                current == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                current.totalCount == 0 -> EmptyState(
                    emoji = "📒",
                    title = stringResource(R.string.empty_title),
                    body = stringResource(R.string.empty_body),
                )

                current.rows.isEmpty() -> EmptyState(
                    emoji = "🔍",
                    title = stringResource(R.string.no_results_title),
                    body = stringResource(R.string.no_results_body),
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(current.rows, key = { it.food.id }) { row ->
                        FoodCard(
                            row = row,
                            onClick = { onOpen(row.food.id) },
                            onFavorite = { vm.toggleFavorite(row.food) },
                        )
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filters = filters,
            saved = vm.savedFilters,
            hasLocation = location != null,
            onChange = { vm.filters = it },
            onLocate = locate,
            onApplySaved = { vm.applySaved(it) },
            onDeleteSaved = { vm.deleteSaved(it) },
            onSaveCurrent = { vm.saveCurrentFilter(it) },
            onReset = { vm.resetFilters() },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun FoodCard(row: FoodRow, onClick: () -> Unit, onFavorite: () -> Unit) {
    val food = row.food
    val category = Category.from(food.category)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column {
            Box {
                FoodImage(
                    path = food.imagePath,
                    category = category,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    IconButton(onClick = onFavorite, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (food.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(
                                if (food.favorite) R.string.favorite_remove else R.string.favorite_add,
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${category.emoji} ${stringResource(category.labelRes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                if (row.startingPrice != null) {
                    Text(
                        text = stringResource(R.string.price_from, formatPrice(row.startingPrice)),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.no_price),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (row.distanceM != null && row.nearestPlace != null) {
                    Text(
                        text = "📍 ${row.nearestPlace} · ${formatDistance(row.distanceM)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(emoji: String, title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = emoji, fontSize = 64.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
