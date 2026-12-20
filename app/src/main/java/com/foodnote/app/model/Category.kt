package com.foodnote.app.model

import androidx.annotation.StringRes
import com.foodnote.app.R

/** Catégories d'aliments. Le champ `name` est ce qui est stocké en base. */
enum class Category(@StringRes val labelRes: Int, val emoji: String) {
    PLAT(R.string.cat_plat, "🍛"),
    FAST_FOOD(R.string.cat_fast_food, "🍔"),
    BOISSON(R.string.cat_boisson, "🥤"),
    DESSERT(R.string.cat_dessert, "🍰"),
    SNACK(R.string.cat_snack, "🍿"),
    AUTRE(R.string.cat_autre, "🍽️");

    companion object {
        fun from(key: String): Category = entries.firstOrNull { it.name == key } ?: AUTRE
    }
}
