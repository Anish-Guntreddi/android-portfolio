package dev.anish.macrolens.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedFoodDao {

    @Query("SELECT barcode FROM saved_foods")
    fun observeAll(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_foods WHERE barcode = :barcode)")
    suspend fun isSaved(barcode: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: SavedFoodEntity)

    @Query("DELETE FROM saved_foods WHERE barcode = :barcode")
    suspend fun remove(barcode: String)
}
