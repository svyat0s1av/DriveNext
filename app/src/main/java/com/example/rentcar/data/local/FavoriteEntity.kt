package com.example.rentcar.data.local

import androidx.room.Entity

@Entity(tableName = "favorites", primaryKeys = ["ownerId", "carId"])
data class FavoriteEntity(val ownerId: String, val carId: Long, val carJson: String)
