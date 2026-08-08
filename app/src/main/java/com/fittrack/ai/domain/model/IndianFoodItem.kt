package com.fittrack.ai.domain.model

data class IndianFoodItem(
    val name: String,
    val serving: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

val sampleFoods = listOf(
    IndianFoodItem("Roti / Chapati (1 medium)", "1 pc (40g)", 104, 3, 18, 3),
    IndianFoodItem("Plain Rice", "1 bowl (150g)", 195, 4, 43, 0),
    IndianFoodItem("Dal Tadka", "1 bowl (150g)", 150, 7, 20, 5),
    IndianFoodItem("Paneer Tikka / Curry", "100g", 265, 18, 6, 19),
    IndianFoodItem("Chicken Curry", "150g", 240, 26, 4, 13),
    IndianFoodItem("Egg Whole (Boiled)", "1 egg", 78, 6, 1, 5),
    IndianFoodItem("Curd / Dahi", "1 bowl (100g)", 98, 4, 5, 4),
    IndianFoodItem("Poha", "1 plate (150g)", 180, 3, 33, 4),
    IndianFoodItem("Idli", "2 pcs", 130, 4, 28, 0),
    IndianFoodItem("Masala Dosa", "1 pc", 250, 5, 40, 8),
    IndianFoodItem("Oats Meal with Milk", "1 bowl", 220, 10, 34, 4),
    IndianFoodItem("Soy Chunks Curry", "100g", 170, 25, 12, 1)
)
