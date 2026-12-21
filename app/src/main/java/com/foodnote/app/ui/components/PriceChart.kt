package com.foodnote.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/** Courbe simple de l'évolution d'un prix (valeurs dans l'ordre chronologique). */
@Composable
fun PriceChart(values: List<Double>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val pad = 14.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        val min = values.min()
        val max = values.max()
        val flat = max - min < 1e-6

        fun x(i: Int): Float =
            if (values.size == 1) pad + w / 2f else pad + w * i / (values.size - 1)

        fun y(v: Double): Float =
            if (flat) pad + h / 2f else pad + h - h * ((v - min) / (max - min)).toFloat()

        drawLine(gridColor, Offset(pad, pad + h), Offset(pad + w, pad + h), strokeWidth = 1.dp.toPx())
        for (i in 0 until values.size - 1) {
            drawLine(
                color = lineColor,
                start = Offset(x(i), y(values[i])),
                end = Offset(x(i + 1), y(values[i + 1])),
                strokeWidth = 3.dp.toPx(),
            )
        }
        values.forEachIndexed { i, v ->
            drawCircle(lineColor, radius = 4.5.dp.toPx(), center = Offset(x(i), y(v)))
        }
    }
}
