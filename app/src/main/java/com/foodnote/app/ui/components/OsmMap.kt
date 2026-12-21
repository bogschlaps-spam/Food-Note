package com.foodnote.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.foodnote.app.util.LatLng
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/** Point de départ par défaut (Abidjan) quand rien d'autre n'est connu. */
val DEFAULT_MAP_POINT = LatLng(5.3600, -4.0083)

data class MapMarker(
    val id: Long,
    val point: LatLng,
    val title: String,
    val emoji: String,
    val color: Int,
)

/** Changer [token] déclenche un déplacement animé de la caméra. */
data class MapCamera(val point: LatLng, val zoom: Double, val token: Int)

private val iconCache = HashMap<String, Drawable>()

/** Repère en forme de goutte : couleur de la catégorie + emoji au centre. */
private fun pinIcon(context: Context, emoji: String, color: Int): Drawable =
    iconCache.getOrPut("$emoji/$color") {
        val resources = context.applicationContext.resources
        val density = resources.displayMetrics.density
        val w = (40 * density).toInt()
        val h = (52 * density).toInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w / 2f
        val r = w / 2f - 2 * density

        paint.style = Paint.Style.FILL
        paint.color = color
        val tip = Path().apply {
            moveTo(cx - r * 0.62f, cx + r * 0.78f)
            lineTo(cx, h - density)
            lineTo(cx + r * 0.62f, cx + r * 0.78f)
            close()
        }
        canvas.drawPath(tip, paint)
        canvas.drawCircle(cx, cx, r, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cx, r * 0.78f, paint)

        paint.color = Color.BLACK
        paint.textSize = r * 1.0f
        paint.textAlign = Paint.Align.CENTER
        val metrics = paint.fontMetrics
        canvas.drawText(emoji, cx, cx - (metrics.ascent + metrics.descent) / 2f, paint)

        BitmapDrawable(resources, bitmap)
    }

/** Point bleu « tu es ici ». */
private fun meIcon(context: Context): Drawable =
    iconCache.getOrPut("me") {
        val resources = context.applicationContext.resources
        val density = resources.displayMetrics.density
        val size = (28 * density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = Color.parseColor("#1E88E5")
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 4 * density, paint)
        BitmapDrawable(resources, bitmap)
    }

/**
 * Carte OpenStreetMap (osmdroid) : gratuite, sans clé d'API.
 * Tuiles mises en cache sur le téléphone, donc les zones déjà vues restent disponibles hors ligne.
 */
@Composable
fun OsmMap(
    markers: List<MapMarker>,
    camera: MapCamera,
    myLocation: LatLng?,
    pin: LatLng?,
    onMarkerClick: (Long) -> Unit,
    onTap: (LatLng) -> Unit,
    onLongPress: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            controller.setZoom(camera.zoom)
            controller.setCenter(GeoPoint(camera.point.lat, camera.point.lng))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Touchers et appuis longs sur la carte (les repères reçoivent leurs propres touchers en premier).
    DisposableEffect(mapView) {
        val overlay = MapEventsOverlay(
            object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    currentOnTap(LatLng(p.latitude, p.longitude))
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean {
                    currentOnLongPress(LatLng(p.latitude, p.longitude))
                    return true
                }
            },
        )
        mapView.overlays.add(0, overlay)
        onDispose { mapView.overlays.remove(overlay) }
    }

    // Repères : reconstruits seulement quand leurs données changent.
    LaunchedEffect(markers, myLocation, pin) {
        val keep = mapView.overlays.filterIsInstance<MapEventsOverlay>()
        mapView.overlays.clear()
        mapView.overlays.addAll(keep)

        markers.forEach { m ->
            val marker = Marker(mapView)
            marker.position = GeoPoint(m.point.lat, m.point.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.icon = pinIcon(context, m.emoji, m.color)
            marker.title = m.title
            marker.setOnMarkerClickListener(
                Marker.OnMarkerClickListener { _, _ ->
                    currentOnMarkerClick(m.id)
                    true
                },
            )
            mapView.overlays.add(marker)
        }

        if (pin != null) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(pin.lat, pin.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.icon = pinIcon(context, "📍", Color.parseColor("#37474F"))
            marker.setOnMarkerClickListener(Marker.OnMarkerClickListener { _, _ -> true })
            mapView.overlays.add(marker)
        }

        if (myLocation != null) {
            val marker = Marker(mapView)
            marker.position = GeoPoint(myLocation.lat, myLocation.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            marker.icon = meIcon(context)
            marker.setOnMarkerClickListener(Marker.OnMarkerClickListener { _, _ -> true })
            mapView.overlays.add(marker)
        }
        mapView.invalidate()
    }

    LaunchedEffect(camera.token) {
        mapView.controller.animateTo(GeoPoint(camera.point.lat, camera.point.lng), camera.zoom, 500L)
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
