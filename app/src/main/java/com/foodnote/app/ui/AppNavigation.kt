package com.foodnote.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.foodnote.app.ui.detail.FoodDetailScreen
import com.foodnote.app.ui.form.FoodFormScreen
import com.foodnote.app.ui.list.FoodListScreen

private const val ROUTE_LIST = "list"
private const val ROUTE_DETAIL = "detail/{id}"
private const val ROUTE_FORM = "form/{id}"
private const val NEW_FOOD_ID = -1L

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val idArg = listOf(navArgument("id") { type = NavType.LongType })

    NavHost(navController = nav, startDestination = ROUTE_LIST) {
        composable(ROUTE_LIST) {
            FoodListScreen(
                onAdd = { nav.navigate("form/$NEW_FOOD_ID") },
                onOpen = { id -> nav.navigate("detail/$id") },
            )
        }
        composable(ROUTE_DETAIL, arguments = idArg) { entry ->
            val id = entry.arguments?.getLong("id") ?: NEW_FOOD_ID
            FoodDetailScreen(
                foodId = id,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("form/$id") },
            )
        }
        composable(ROUTE_FORM, arguments = idArg) { entry ->
            val id = entry.arguments?.getLong("id") ?: NEW_FOOD_ID
            FoodFormScreen(
                foodId = id,
                onClose = { nav.popBackStack() },
            )
        }
    }
}
