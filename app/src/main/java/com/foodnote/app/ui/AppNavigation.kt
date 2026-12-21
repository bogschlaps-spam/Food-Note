package com.foodnote.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.foodnote.app.ui.choose.ChooseScreen
import com.foodnote.app.ui.components.HomeTab
import com.foodnote.app.ui.detail.FoodDetailScreen
import com.foodnote.app.ui.form.FoodFormScreen
import com.foodnote.app.ui.list.FoodListScreen
import com.foodnote.app.ui.map.MapScreen
import com.foodnote.app.ui.map.PickLocationScreen
import com.foodnote.app.ui.offer.OfferFormScreen

private const val ROUTE_CATALOGUE = "catalogue"
private const val ROUTE_MAP = "map?placeId={placeId}"
private const val ROUTE_CHOOSE = "choose"
private const val ROUTE_DETAIL = "detail/{id}"
private const val ROUTE_FORM = "form/{id}"
private const val ROUTE_OFFER = "offer?foodId={foodId}&placeId={placeId}"
private const val ROUTE_PICK = "pick"

private const val NONE = -1L
private const val PICKED_KEY = "picked"

@Composable
fun AppNavigation() {
    val nav = rememberNavController()

    fun goTab(tab: HomeTab) {
        val route = when (tab) {
            HomeTab.CATALOGUE -> ROUTE_CATALOGUE
            HomeTab.MAP -> "map?placeId=$NONE"
            HomeTab.CHOOSE -> ROUTE_CHOOSE
        }
        nav.navigate(route) {
            popUpTo(ROUTE_CATALOGUE) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(navController = nav, startDestination = ROUTE_CATALOGUE) {
        composable(ROUTE_CATALOGUE) {
            FoodListScreen(
                onAdd = { nav.navigate("form/$NONE") },
                onOpen = { id -> nav.navigate("detail/$id") },
                onTab = { goTab(it) },
            )
        }

        composable(
            route = ROUTE_MAP,
            arguments = listOf(
                navArgument("placeId") {
                    type = NavType.LongType
                    defaultValue = NONE
                },
            ),
        ) { entry ->
            val placeId = entry.arguments?.getLong("placeId") ?: NONE
            MapScreen(
                focusPlaceId = placeId,
                onTab = { goTab(it) },
                onOpenFood = { id -> nav.navigate("detail/$id") },
                onAddFoodHere = { pid -> nav.navigate("offer?foodId=$NONE&placeId=$pid") },
            )
        }

        composable(ROUTE_CHOOSE) {
            ChooseScreen(
                onTab = { goTab(it) },
                onOpenFood = { id -> nav.navigate("detail/$id") },
                onShowOnMap = { pid -> nav.navigate("map?placeId=$pid") },
            )
        }

        composable(
            route = ROUTE_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: NONE
            FoodDetailScreen(
                foodId = id,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("form/$id") },
                onAddPrice = { nav.navigate("offer?foodId=$id&placeId=$NONE") },
                onUpdatePlace = { pid -> nav.navigate("offer?foodId=$id&placeId=$pid") },
                onShowOnMap = { pid -> nav.navigate("map?placeId=$pid") },
            )
        }

        composable(
            route = ROUTE_FORM,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: NONE
            FoodFormScreen(
                foodId = id,
                onClose = { nav.popBackStack() },
            )
        }

        composable(
            route = ROUTE_OFFER,
            arguments = listOf(
                navArgument("foodId") {
                    type = NavType.LongType
                    defaultValue = NONE
                },
                navArgument("placeId") {
                    type = NavType.LongType
                    defaultValue = NONE
                },
            ),
        ) { entry ->
            val foodId = entry.arguments?.getLong("foodId") ?: NONE
            val placeId = entry.arguments?.getLong("placeId") ?: NONE
            val picked by entry.savedStateHandle.getStateFlow(PICKED_KEY, "").collectAsStateWithLifecycle()
            OfferFormScreen(
                foodId = foodId,
                placeId = placeId,
                picked = picked,
                onPickedConsumed = { entry.savedStateHandle[PICKED_KEY] = "" },
                onPickLocation = { nav.navigate(ROUTE_PICK) },
                onClose = { nav.popBackStack() },
            )
        }

        composable(ROUTE_PICK) {
            PickLocationScreen(
                onCancel = { nav.popBackStack() },
                onPicked = { lat, lng, label ->
                    nav.previousBackStackEntry?.savedStateHandle?.set(PICKED_KEY, "$lat|$lng|$label")
                    nav.popBackStack()
                },
            )
        }
    }
}
