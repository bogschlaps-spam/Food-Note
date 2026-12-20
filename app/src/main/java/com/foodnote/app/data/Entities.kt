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
)

/** Un point de vente (utilisé à partir de l'étape 2). */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Un aliment vendu à un point de vente à un prix donné, à une date (historique des prix). */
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
    val price: Double,
    val note: String = "",
    val recordedAt: Long = System.currentTimeMillis(),
)
