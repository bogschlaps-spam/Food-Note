package com.foodnote.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.foodnote.app.R

enum class HomeTab(val emoji: String, @StringRes val labelRes: Int) {
    CATALOGUE("📒", R.string.tab_catalogue),
    MAP("🗺️", R.string.tab_map),
    CHOOSE("🎲", R.string.tab_choose),
}

@Composable
fun HomeBottomBar(selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        HomeTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { if (tab != selected) onSelect(tab) },
                icon = { Text(text = tab.emoji, fontSize = 22.sp) },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
