package com.foodnote.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.foodnote.app.data.LocationHelper
import com.foodnote.app.ui.AppNavigation
import com.foodnote.app.ui.theme.FoodNoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Thème clair uniquement : icônes sombres dans les barres système.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            FoodNoteTheme {
                AppNavigation()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Si la permission de localisation est déjà accordée, on rafraîchit la position.
        LocationHelper.refreshIfPermitted(this)
    }
}
