package com.foodnote.app

import android.app.Application
import org.osmdroid.config.Configuration
import java.io.File

class FoodNoteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Configuration de la carte : les tuiles sont gardées dans le cache privé de l'appli,
        // donc aucune permission de stockage n'est nécessaire.
        val config = Configuration.getInstance()
        config.load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))
        config.userAgentValue = packageName
        val base = File(cacheDir, "osmdroid").apply { mkdirs() }
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
        config.tileFileSystemCacheMaxBytes = 80L * 1024 * 1024
        config.tileFileSystemCacheTrimBytes = 60L * 1024 * 1024
    }
}
