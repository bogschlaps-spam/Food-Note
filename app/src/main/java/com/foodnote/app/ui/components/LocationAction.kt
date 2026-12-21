package com.foodnote.app.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.foodnote.app.data.LocationHelper

/**
 * Retourne une action « trouver ma position » : demande la permission si besoin,
 * puis met à jour la position. [onResult] reçoit `true` si une position est disponible.
 */
@Composable
fun rememberLocationAction(onResult: (Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            LocationHelper.fetch(context) { callback(it) }
        } else {
            callback(false)
        }
    }
    return remember(launcher) {
        val action: () -> Unit = {
            if (LocationHelper.hasPermission(context)) {
                LocationHelper.fetch(context) { callback(it) }
            } else {
                launcher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }
        }
        action
    }
}
