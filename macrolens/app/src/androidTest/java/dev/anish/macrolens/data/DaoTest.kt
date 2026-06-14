package dev.anish.macrolens.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.anish.macrolens.data.db.FoodEntity
import dev.anish.macrolens.data.db.GoalsEntity
import dev.anish.macrolens.data.db.LogEntryEntity
import dev.anish.macrolens.data.db.MacroLensDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaoTest {

    private lateinit var db: MacroLensDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MacroLensDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun foodCache_upsertOverwrites() = runBlocking {
        val dao = db.foodDao()
        val original = FoodEntity("bar1", "Apple", null, 52.0, 0.3, 14.0, 0.2, null, 1000L)
        dao.upsert(original)

        val updated = original.copy(name = "Green Apple", kcalPer100g = 55.0)
        dao.upsert(updated)

        val result = dao.getByBarcode("bar1")
        assertNotNull(result)
        assertEquals("Green Apple", result!!.name)
        assertEquals(55.0, result.kcalPer100g, 0.001)
    }

    @Test
    fun dayQuery_returnsOnlyThatDay() = runBlocking {
        val foodDao = db.foodDao()
        val logDao  = db.logEntryDao()

        foodDao.upsert(FoodEntity("bar2", "Banana", null, 89.0, 1.1, 23.0, 0.3, null, 1000L))

        val day1 = 19000L
        val day2 = 19001L

        logDao.insert(LogEntryEntity(foodBarcode = "bar2", dateEpochDay = day1, grams = 100.0, meal = "BREAKFAST", createdAt = 1000L))
        logDao.insert(LogEntryEntity(foodBarcode = "bar2", dateEpochDay = day2, grams = 200.0, meal = "LUNCH",     createdAt = 2000L))

        val results = logDao.observeDay(day1).first()
        assertEquals(1, results.size)
        assertEquals(100.0, results[0].entry.grams, 0.001)
        assertEquals(day1, results[0].entry.dateEpochDay)
    }

    @Test
    fun goals_upsertSingleRow() = runBlocking {
        val dao = db.goalsDao()

        dao.upsert(GoalsEntity(kcal = 2000.0, protein = 150.0, carbs = 250.0, fat = 70.0))
        dao.upsert(GoalsEntity(kcal = 2500.0, protein = 180.0, carbs = 300.0, fat = 80.0))

        val result = dao.get()
        assertNotNull(result)
        assertEquals(2500.0, result!!.kcal, 0.001)
        assertEquals(180.0, result.protein, 0.001)
        // Verify only 1 row exists (id=1)
        assertEquals(1, result.id)
    }
}
