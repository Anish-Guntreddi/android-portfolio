package dev.anish.macrolens.domain

data class Macros(
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
) {
    companion object {
        val ZERO = Macros(0.0, 0.0, 0.0, 0.0)
    }

    operator fun plus(other: Macros) = Macros(
        kcal = kcal + other.kcal,
        protein = protein + other.protein,
        carbs = carbs + other.carbs,
        fat = fat + other.fat,
    )
}
