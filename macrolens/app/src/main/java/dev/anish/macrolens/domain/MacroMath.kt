package dev.anish.macrolens.domain

import java.time.LocalDate

object MacroMath {

    fun portionMacros(p: LoggedPortion): Macros {
        val factor = p.grams / 100.0
        return Macros(
            kcal    = p.food.kcalPer100g    * factor,
            protein = p.food.proteinPer100g * factor,
            carbs   = p.food.carbsPer100g   * factor,
            fat     = p.food.fatPer100g     * factor,
        )
    }

    fun dayTotals(portions: List<LoggedPortion>): Macros =
        portions.fold(Macros.ZERO) { acc, p -> acc + portionMacros(p) }

    fun goalProgress(totals: Macros, goals: Macros): MacroProgress = MacroProgress(
        kcalFraction    = if (goals.kcal    == 0.0) 0.0 else totals.kcal    / goals.kcal,
        proteinFraction = if (goals.protein == 0.0) 0.0 else totals.protein / goals.protein,
        carbsFraction   = if (goals.carbs   == 0.0) 0.0 else totals.carbs   / goals.carbs,
        fatFraction     = if (goals.fat     == 0.0) 0.0 else totals.fat     / goals.fat,
    )

    fun weeklySeries(
        byDay: Map<LocalDate, Macros>,
        today: LocalDate,
    ): List<Pair<LocalDate, Macros>> {
        return (6 downTo 0).map { daysAgo ->
            val date = today.minusDays(daysAgo.toLong())
            date to (byDay[date] ?: Macros.ZERO)
        }
    }
}
