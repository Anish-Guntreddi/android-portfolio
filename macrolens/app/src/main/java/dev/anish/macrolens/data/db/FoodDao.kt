package dev.anish.macrolens.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FoodDao {

    @Query("SELECT * FROM foods WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): FoodEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(foods: List<FoodEntity>)

    @Query("SELECT * FROM foods WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%' ORDER BY name ASC")
    suspend fun searchByName(query: String): List<FoodEntity>

    @Query("SELECT * FROM foods ORDER BY name ASC")
    suspend fun getAll(): List<FoodEntity>
}
