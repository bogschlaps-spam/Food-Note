package com.foodnote.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Une fiche du catalogue alimentaire. */
@Entity(tableName = "foods")
data class Food(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Nom de la valeur de [com.foodnote.app.model.Category]. */
    val category: String,
    val description: String = "",
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false,
)

/** Un point de vente. L'emplacement est facultatif. */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Un relevé de prix : [quantity] plat(s) vendu(s) [price] FCFA à un point de vente, à une date.
 * Chaque mise à jour crée un nouveau relevé, ce qui constitue l'historique des prix.
 */
@Entity(
    tableName = "offers",
    foreignKeys = [
        ForeignKey(
            entity = Food::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Place::class,
            parentColumns = ["id"],
            childColumns = ["placeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("foodId"), Index("placeId")],
)
data class Offer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodId: Long,
    val placeId: Long,
    val quantity: Int = 1,
    val price: Double,
    val note: String = "",
    val recordedAt: Long = System.currentTimeMillis(),
)
