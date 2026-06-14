package dev.anish.macrolens.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MacroMathTest {

    private val nutella = Food(
        barcode = "3017624010701",
        name = "Nutella",
        brand = "Ferrero",
        kcalPer100g = 539.0,
        proteinPer100g = 6.3,
        carbsPer100g = 57.5,
        fatPer100g = 30.9,
        servingGrams = 15.0,
    )

    @Test
    fun portionMacros_nutella15g_kcal() {
        val portion = LoggedPortion(nutella, 15.0)
        val macros = MacroMath.portionMacros(portion)
        assertEquals(80.85, macros.kcal, 0.01)
    }

    @Test
    fun portionMacros_nutella15g_protein() {
        val portion = LoggedPortion(nutella, 15.0)
        val macros = MacroMath.portionMacros(portion)
        assertEquals(0.945, macros.protein, 0.001)
    }

    @Test
    fun portionMacros_nutella15g_carbs() {
        val portion = LoggedPortion(nutella, 15.0)
        val macros = MacroMath.portionMacros(portion)
        assertEquals(8.625, macros.carbs, 0.001)
    }

    @Test
    fun portionMacros_nutella15g_fat() {
        val portion = LoggedPortion(nutella, 15.0)
        val macros = MacroMath.portionMacros(portion)
        assertEquals(4.635, macros.fat, 0.001)
    }

    @Test
    fun dayTotals_sumsTwoPortions() {
        val p1 = LoggedPortion(nutella, 15.0)
        val p2 = LoggedPortion(nutella, 30.0)
        val totals = MacroMath.dayTotals(listOf(p1, p2))
        assertEquals(80.85 + 161.70, totals.kcal, 0.01)
        assertEquals(0.945 + 1.89, totals.protein, 0.01)
        assertEquals(8.625 + 17.25, totals.carbs, 0.01)
        assertEquals(4.635 + 9.27, totals.fat, 0.01)
    }

    @Test
    fun goalProgress_halfGoal_returns0_5() {
        val totals = Macros(50.0, 50.0, 50.0, 50.0)
        val goals  = Macros(100.0, 100.0, 100.0, 100.0)
        val progress = MacroMath.goalProgress(totals, goals)
        assertEquals(0.5, progress.kcalFraction, 0.001)
        assertEquals(0.5, progress.proteinFraction, 0.001)
        assertEquals(0.5, progress.carbsFraction, 0.001)
        assertEquals(0.5, progress.fatFraction, 0.001)
    }

    @Test
    fun goalProgress_zeroGoal_returns0() {
        val totals = Macros(50.0, 50.0, 50.0, 50.0)
        val goals  = Macros(0.0, 0.0, 0.0, 0.0)
        val progress = MacroMath.goalProgress(totals, goals)
        assertEquals(0.0, progress.kcalFraction, 0.001)
        assertEquals(0.0, progress.proteinFraction, 0.001)
        assertEquals(0.0, progress.carbsFraction, 0.001)
        assertEquals(0.0, progress.fatFraction, 0.001)
    }

    @Test
    fun weeklySeries_exactlySevenEntries() {
        val today = LocalDate.of(2024, 1, 7)
        val byDay = mapOf(today to Macros(500.0, 50.0, 100.0, 20.0))
        val series = MacroMath.weeklySeries(byDay, today)
        assertEquals(7, series.size)
    }

    @Test
    fun weeklySeries_orderedOldestToNewest() {
        val today = LocalDate.of(2024, 1, 7)
        val series = MacroMath.weeklySeries(emptyMap(), today)
        assertEquals(today.minusDays(6), series[0].first)
        assertEquals(today, series[6].first)
    }

    @Test
    fun weeklySeries_missingDaysFilledWithZero() {
        val today = LocalDate.of(2024, 1, 7)
        val series = MacroMath.weeklySeries(emptyMap(), today)
        series.forEach { (_, macros) ->
            assertEquals(0.0, macros.kcal, 0.0)
        }
    }

    @Test
    fun weeklySeries_presentDayUsesActualData() {
        val today = LocalDate.of(2024, 1, 7)
        val data = Macros(500.0, 50.0, 100.0, 20.0)
        val byDay = mapOf(today to data)
        val series = MacroMath.weeklySeries(byDay, today)
        val todayEntry = series.last()
        assertEquals(today, todayEntry.first)
        assertEquals(500.0, todayEntry.second.kcal, 0.0)
    }
}
