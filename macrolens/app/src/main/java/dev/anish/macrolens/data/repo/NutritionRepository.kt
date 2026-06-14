package dev.anish.macrolens.data.repo

import dev.anish.macrolens.data.api.FoodRemoteSource
import dev.anish.macrolens.data.db.FoodDao
import dev.anish.macrolens.data.db.FoodEntity
import dev.anish.macrolens.data.db.GoalsDao
import dev.anish.macrolens.data.db.GoalsEntity
import dev.anish.macrolens.data.db.LogEntryDao
import dev.anish.macrolens.data.db.LogEntryEntity
import dev.anish.macrolens.data.db.SavedFoodDao
import dev.anish.macrolens.data.db.SavedFoodEntity
import dev.anish.macrolens.domain.Food
import dev.anish.macrolens.domain.LoggedPortion
import dev.anish.macrolens.domain.Macros
import dev.anish.macrolens.domain.MacroMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionRepository @Inject constructor(
    private val foodDao: FoodDao,
    private val logEntryDao: LogEntryDao,
    private val goalsDao: GoalsDao,
    private val savedFoodDao: SavedFoodDao,
    private val remoteSource: FoodRemoteSource,
) {

    // ── Food lookup ───────────────────────────────────────────────────────────

    suspend fun lookupFood(barcode: String): Food? {
        val cached = foodDao.getByBarcode(barcode)
        if (cached != null) return cached.toDomain()

        val remote = remoteSource.fetch(barcode) ?: return null
        foodDao.upsert(remote.toEntity())
        return remote
    }

    // ── Log entries ───────────────────────────────────────────────────────────

    suspend fun log(foodBarcode: String, grams: Double, meal: String, date: LocalDate): Long {
        return logEntryDao.insert(
            LogEntryEntity(
                foodBarcode  = foodBarcode,
                dateEpochDay = date.toEpochDay(),
                grams        = grams,
                meal         = meal,
                createdAt    = System.currentTimeMillis(),
            )
        )
    }

    suspend fun editEntryGrams(entryId: Long, grams: Double) {
        logEntryDao.updateGrams(entryId, grams)
    }

    suspend fun deleteEntry(entryId: Long) {
        logEntryDao.deleteById(entryId)
    }

    // ── Flows for UI ──────────────────────────────────────────────────────────

    fun dayEntries(date: LocalDate): Flow<List<LogEntryWithFood>> =
        logEntryDao.observeDay(date.toEpochDay())
            .map { list ->
                list.map { ewf ->
                    LogEntryWithFood(
                        entry = ewf.entry,
                        food  = ewf.food.toDomain(),
                    )
                }
            }

    fun weekMacros(today: LocalDate): Flow<Map<LocalDate, Macros>> {
        val fromDay = today.minusDays(6).toEpochDay()
        val toDay   = today.toEpochDay()
        return logEntryDao.observeWeekRange(fromDay, toDay)
            .map { entries ->
                entries
                    .groupBy { LocalDate.ofEpochDay(it.entry.dateEpochDay) }
                    .mapValues { (_, dayEntries) ->
                        val portions = dayEntries.map { ewf ->
                            LoggedPortion(ewf.food.toDomain(), ewf.entry.grams)
                        }
                        MacroMath.dayTotals(portions)
                    }
            }
    }

    fun goals(): Flow<Macros> =
        goalsDao.observe()
            .map { entity ->
                val g = entity ?: GoalsEntity()
                Macros(g.kcal, g.protein, g.carbs, g.fat)
            }

    suspend fun setGoals(kcal: Double, protein: Double, carbs: Double, fat: Double) {
        goalsDao.upsert(GoalsEntity(kcal = kcal, protein = protein, carbs = carbs, fat = fat))
    }

    // ── Favorites ─────────────────────────────────────────────────────────────

    suspend fun toggleFavorite(barcode: String) {
        if (savedFoodDao.isSaved(barcode)) {
            savedFoodDao.remove(barcode)
        } else {
            savedFoodDao.save(SavedFoodEntity(barcode))
        }
    }

    fun favorites(): Flow<List<Food>> {
        return savedFoodDao.observeAll()
            .map { barcodes ->
                barcodes.mapNotNull { barcode ->
                    foodDao.getByBarcode(barcode)?.toDomain()
                }
            }
    }

    // ── Food search ──────────────────────────────────────────────────────────

    suspend fun searchFoods(query: String): List<Food> =
        (if (query.isBlank()) foodDao.getAll() else foodDao.searchByName(query))
            .map { it.toDomain() }

    // ── Manual food create ────────────────────────────────────────────────────

    suspend fun createManualFood(
        name: String,
        kcalPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
    ): Food {
        val barcode = "manual-${UUID.randomUUID()}"
        val food = Food(
            barcode        = barcode,
            name           = name,
            brand          = null,
            kcalPer100g    = kcalPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g   = carbsPer100g,
            fatPer100g     = fatPer100g,
            servingGrams   = null,
        )
        foodDao.upsert(food.toEntity())
        return food
    }

    // ── Seed ──────────────────────────────────────────────────────────────────

    suspend fun seedIfEmpty() {
        val existing = goalsDao.get()
        if (existing != null) return  // already seeded

        // Default goals
        goalsDao.upsert(GoalsEntity())

        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)

        // 3 cached foods
        val nutella = FoodEntity(
            barcode        = "3017624010701",
            name           = "Nutella",
            brand          = "Ferrero",
            kcalPer100g    = 539.0,
            proteinPer100g = 6.3,
            carbsPer100g   = 57.5,
            fatPer100g     = 30.9,
            servingGrams   = 15.0,
            cachedAt       = now,
        )
        val banana = FoodEntity(
            barcode        = "0011110891334",
            name           = "Banana",
            brand          = "Chiquita",
            kcalPer100g    = 89.0,
            proteinPer100g = 1.1,
            carbsPer100g   = 23.0,
            fatPer100g     = 0.3,
            servingGrams   = 118.0,
            cachedAt       = now,
        )
        val oats = FoodEntity(
            barcode        = "0016000275287",
            name           = "Rolled Oats",
            brand          = "Quaker",
            kcalPer100g    = 379.0,
            proteinPer100g = 13.0,
            carbsPer100g   = 68.0,
            fatPer100g     = 7.0,
            servingGrams   = 40.0,
            cachedAt       = now,
        )
        foodDao.upsertAll(listOf(nutella, banana, oats))

        // 4 log entries: today x2, yesterday x2
        logEntryDao.insert(LogEntryEntity(foodBarcode = "3017624010701", dateEpochDay = today.toEpochDay(),     grams = 15.0, meal = "BREAKFAST", createdAt = now))
        logEntryDao.insert(LogEntryEntity(foodBarcode = "0011110891334", dateEpochDay = today.toEpochDay(),     grams = 120.0, meal = "SNACK",    createdAt = now))
        logEntryDao.insert(LogEntryEntity(foodBarcode = "0016000275287", dateEpochDay = yesterday.toEpochDay(), grams = 40.0, meal = "BREAKFAST", createdAt = now))
        logEntryDao.insert(LogEntryEntity(foodBarcode = "3017624010701", dateEpochDay = yesterday.toEpochDay(), grams = 30.0, meal = "SNACK",     createdAt = now))

        // 1 favorite
        savedFoodDao.save(SavedFoodEntity("3017624010701"))
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private fun FoodEntity.toDomain() = Food(
        barcode        = barcode,
        name           = name,
        brand          = brand,
        kcalPer100g    = kcalPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g   = carbsPer100g,
        fatPer100g     = fatPer100g,
        servingGrams   = servingGrams,
    )

    private fun Food.toEntity() = FoodEntity(
        barcode        = barcode,
        name           = name,
        brand          = brand,
        kcalPer100g    = kcalPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g   = carbsPer100g,
        fatPer100g     = fatPer100g,
        servingGrams   = servingGrams,
        cachedAt       = System.currentTimeMillis(),
    )
}

// ── Domain model for day entries (used by UI layer) ───────────────────────────

data class LogEntryWithFood(
    val entry: dev.anish.macrolens.data.db.LogEntryEntity,
    val food: Food,
)
