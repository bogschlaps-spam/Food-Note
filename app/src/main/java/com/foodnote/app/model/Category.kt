package com.foodnote.app.model

import androidx.annotation.StringRes
import com.foodnote.app.R

/** Catégories d'aliments. Le champ `name` est ce qui est stocké en base. */
enum class Category(@StringRes val labelRes: Int, val emoji: String, val colorArgb: Int) {
    PLAT(R.string.cat_plat, "🍛", 0xFFC8461A.toInt()),
    FAST_FOOD(R.string.cat_fast_food, "🍔", 0xFFE0A100.toInt()),
    BOISSON(R.string.cat_boisson, "🥤", 0xFF2A7DB5.toInt()),
    DESSERT(R.string.cat_dessert, "🍰", 0xFFC2448C.toInt()),
    SNACK(R.string.cat_snack, "🍿", 0xFF7B5EA7.toInt()),
    AUTRE(R.string.cat_autre, "🍽️", 0xFF4F7F4B.toInt());

    /** Aliments « principaux » pour les combinaisons du mode budget. */
    val isMain: Boolean get() = this == PLAT || this == FAST_FOOD || this == SNACK

    /** Accompagnements pour les combinaisons du mode budget. */
    val isSide: Boolean get() = this == BOISSON || this == DESSERT

    companion object {
        fun from(key: String): Category = entries.firstOrNull { it.name == key } ?: AUTRE
    }
}
