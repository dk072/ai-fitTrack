package com.fittrack.ai.domain.calculator

import kotlin.math.roundToInt

object NutritionCalculator {
    /**
     * Calculate Body Mass Index (BMI).
     * @param weightKg weight in kilograms
     * @param heightCm height in centimeters
     * @return BMI value rounded to one decimal place
     */
    fun calculateBMI(weightKg: Float, heightCm: Float): Float {
        if (heightCm <= 0) return 0f
        val heightM = heightCm / 100f
        val bmi = weightKg / (heightM * heightM)
        return (bmi * 10).roundToInt() / 10f
    }

    /**
     * Mifflin‑St Jeor BMR calculation.
     * @param weightKg weight in kilograms
     * @param heightCm height in centimeters
     * @param age years
     * @param gender "Male" or "Female"
     * @return BMR in kcal/day
     */
    fun calculateBMR(weightKg: Float, heightCm: Float, age: Int, gender: String): Int {
        val s = if (gender.lowercase() == "male") 5 else -161
        val bmr = (10 * weightKg) + (6.25f * heightCm) - (5 * age) + s
        return bmr.roundToInt()
    }

    /**
     * Total Daily Energy Expenditure (TDEE).
     * Multiplies BMR with an activity factor.
     */
    fun calculateTDEE(bmr: Int, activityLevel: String): Int {
        val factor = when (activityLevel.lowercase()) {
            "sedentary" -> 1.2f
            "lightly active" -> 1.375f
            "moderately active" -> 1.55f
            "very active" -> 1.725f
            "extremely active" -> 1.9f
            else -> 1.2f
        }
        return (bmr * factor).roundToInt()
    }

    /**
     * Macro targets based on total calories.
     * Protein: 20‑30% (default 25%)
     * Fat: 20‑35% (default 25%)
     * Carbs: remaining calories
     */
    data class MacroTargets(
        val proteinG: Int,
        val carbsG: Int,
        val fatG: Int
    )

    fun calculateMacros(totalCalories: Int, proteinPct: Int = 25, fatPct: Int = 25): MacroTargets {
        val proteinCal = totalCalories * proteinPct / 100
        val fatCal = totalCalories * fatPct / 100
        val carbsCal = totalCalories - proteinCal - fatCal
        return MacroTargets(
            proteinG = (proteinCal / 4.0).roundToInt(),
            carbsG = (carbsCal / 4.0).roundToInt(),
            fatG = (fatCal / 9.0).roundToInt()
        )
    }
}
