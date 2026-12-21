package com.foodnote.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lng: Double)

/** Distance à vol d'oiseau en mètres (formule de haversine). */
fun distanceMeters(a: LatLng, b: LatLng): Double {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLng = Math.toRadians(b.lng - a.lng)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).pow(2)
    return 2 * earthRadius * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

fun formatDistance(meters: Double): String =
    if (meters < 1000) "${(meters / 10).roundToInt() * 10} m"
    else String.format(Locale.FRANCE, "%.1f km", meters / 1000)

fun formatPrice(price: Double): String {
    val symbols = DecimalFormatSymbols(Locale.FRANCE).apply { groupingSeparator = '\u00A0' }
    return DecimalFormat("#,##0", symbols).format(price) + " FCFA"
}

fun quantityLabel(quantity: Int): String = if (quantity == 1) "1 plat" else "$quantity plats"

fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.FRENCH).format(Date(millis))
