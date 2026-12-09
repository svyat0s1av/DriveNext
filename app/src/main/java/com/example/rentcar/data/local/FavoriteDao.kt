package com.example.rentcar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites WHERE ownerId = :owner ORDER BY carId")
    suspend fun getAll(owner: String): List<FavoriteEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE ownerId = :owner AND carId = :id)")
    suspend fun contains(owner: String, id: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE ownerId = :owner AND carId = :id")
    suspend fun delete(owner: String, id: Long)
}
