package com.foodnote.app.util

import java.text.Normalizer

private val diacritics = Regex("\\p{Mn}+")

/** Minuscules et sans accents, pour une recherche tolérante ("creme" trouve "Crème"). */
fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(diacritics, "")
