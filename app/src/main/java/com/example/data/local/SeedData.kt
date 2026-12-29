package com.example.data.local

object SeedData {

    fun defaultSplitDays(): List<WorkoutSplitDayEntity> = listOf(
        WorkoutSplitDayEntity(id = "day_1", dayNumber = 1, title = "Day 1 – Back & Biceps", muscleGroup = "Back & Biceps", restDay = false, sortOrder = 1),
        WorkoutSplitDayEntity(id = "day_2", dayNumber = 2, title = "Day 2 – Chest & Triceps", muscleGroup = "Chest & Triceps", restDay = false, sortOrder = 2),
        WorkoutSplitDayEntity(id = "day_3", dayNumber = 3, title = "Day 3 – Legs", muscleGroup = "Legs", restDay = false, sortOrder = 3),
        WorkoutSplitDayEntity(id = "day_4", dayNumber = 4, title = "Day 4 – Shoulders & Abs", muscleGroup = "Shoulders & Abs", restDay = false, sortOrder = 4),
        WorkoutSplitDayEntity(id = "day_5", dayNumber = 5, title = "Day 5 – Back & Biceps", muscleGroup = "Back & Biceps", restDay = false, sortOrder = 5),
        WorkoutSplitDayEntity(id = "day_6", dayNumber = 6, title = "Day 6 – Chest & Triceps", muscleGroup = "Chest & Triceps", restDay = false, sortOrder = 6),
        WorkoutSplitDayEntity(id = "day_7", dayNumber = 7, title = "Day 7 – Rest & Recovery", muscleGroup = "Recovery", restDay = true, sortOrder = 7)
    )

    private fun ex(
        id: String,
        dayId: String,
        name: String,
        group: String,
        sets: Int = 3,
        reps: Int = 10,
        loadType: String = "WEIGHTED",
        order: Int
    ) = SplitExerciseTemplateEntity(
        id = id,
        splitDayId = dayId,
        name = name,
        muscleGroup = group,
        defaultSets = sets,
        targetReps = reps,
        loadType = loadType,
        sortOrder = order
    )

    fun defaultExercises(): List<SplitExerciseTemplateEntity> = listOf(
        // DAY 1 – BACK & BICEPS
        ex("d1_01", "day_1", "Lat Pulldown", "Back", 3, 12, "WEIGHTED", 1),
        ex("d1_02", "day_1", "V-Grip Lat Pulldown", "Back", 3, 12, "WEIGHTED", 2),
        ex("d1_03", "day_1", "Back Rows", "Back", 3, 10, "WEIGHTED", 3),
        ex("d1_04", "day_1", "Wide-Grip Back Rows", "Back", 3, 10, "WEIGHTED", 4),
        ex("d1_05", "day_1", "Single-Arm Lat Pulldown", "Back", 3, 12, "UNILATERAL", 5),
        ex("d1_06", "day_1", "Rear Delts", "Shoulders", 3, 15, "WEIGHTED", 6),
        ex("d1_07", "day_1", "Back Extensions", "Back", 3, 15, "BODYWEIGHT", 7),
        ex("d1_08", "day_1", "Biceps Curls", "Biceps", 3, 12, "WEIGHTED", 8),
        ex("d1_09", "day_1", "Preacher Curls", "Biceps", 3, 12, "WEIGHTED", 9),
        ex("d1_10", "day_1", "Hammer Curls", "Biceps", 3, 12, "WEIGHTED", 10),
        ex("d1_11", "day_1", "Forearm Curls", "Forearms", 3, 15, "WEIGHTED", 11),

        // DAY 2 – CHEST & TRICEPS
        ex("d2_01", "day_2", "Flat Bench Press", "Chest", 3, 10, "WEIGHTED", 1),
        ex("d2_02", "day_2", "Incline Bench Press", "Chest", 3, 10, "WEIGHTED", 2),
        ex("d2_03", "day_2", "Cable Fly Up", "Chest", 3, 12, "WEIGHTED", 3),
        ex("d2_04", "day_2", "Cable Fly Down", "Chest", 3, 12, "WEIGHTED", 4),
        ex("d2_05", "day_2", "Chest Machine Fly", "Chest", 3, 12, "WEIGHTED", 5),
        ex("d2_06", "day_2", "Single-Arm Triceps", "Triceps", 3, 12, "UNILATERAL", 6),
        ex("d2_07", "day_2", "Overhead Triceps", "Triceps", 3, 12, "WEIGHTED", 7),
        ex("d2_08", "day_2", "Reverse-Grip Triceps", "Triceps", 3, 12, "WEIGHTED", 8),
        ex("d2_09", "day_2", "Triceps Pushdown", "Triceps", 3, 12, "WEIGHTED", 9),
        ex("d2_10", "day_2", "Forearms", "Forearms", 3, 15, "WEIGHTED", 10),

        // DAY 3 – LEGS
        ex("d3_01", "day_3", "Leg Warm-up", "Legs", 2, 15, "BODYWEIGHT", 1),
        ex("d3_02", "day_3", "Squat Machine", "Legs", 3, 10, "WEIGHTED", 2),
        ex("d3_03", "day_3", "Leg Press", "Legs", 3, 12, "WEIGHTED", 3),
        ex("d3_04", "day_3", "Leg Raises", "Abs", 3, 15, "BODYWEIGHT", 4),
        ex("d3_05", "day_3", "Hamstrings", "Legs", 3, 12, "WEIGHTED", 5),
        ex("d3_06", "day_3", "Glutes", "Legs", 3, 12, "WEIGHTED", 6),
        ex("d3_07", "day_3", "Calf Raises", "Calves", 3, 15, "WEIGHTED", 7),

        // DAY 4 – SHOULDERS & ABS
        ex("d4_01", "day_4", "Lateral Raises", "Shoulders", 3, 15, "WEIGHTED", 1),
        ex("d4_02", "day_4", "Cable Lateral Raises", "Shoulders", 3, 15, "UNILATERAL", 2),
        ex("d4_03", "day_4", "Dumbbell Shoulder Press", "Shoulders", 3, 10, "WEIGHTED", 3),
        ex("d4_04", "day_4", "Arnold Press", "Shoulders", 3, 10, "WEIGHTED", 4),
        ex("d4_05", "day_4", "Front Raises", "Shoulders", 3, 12, "WEIGHTED", 5),
        ex("d4_06", "day_4", "Rear Delts", "Shoulders", 3, 15, "WEIGHTED", 6),
        ex("d4_07", "day_4", "Forearm Exercise", "Forearms", 3, 15, "WEIGHTED", 7),
        ex("d4_08", "day_4", "Ab Crunches", "Abs", 3, 20, "BODYWEIGHT", 8),
        ex("d4_09", "day_4", "Russian Twists", "Abs", 3, 20, "ADDED_WEIGHT", 9),
        ex("d4_10", "day_4", "Leg Raises", "Abs", 3, 15, "BODYWEIGHT", 10),

        // DAY 5 – BACK & BICEPS
        ex("d5_01", "day_5", "Leg Warm-up", "Legs", 2, 12, "BODYWEIGHT", 1),
        ex("d5_02", "day_5", "Pull-ups", "Back", 3, 8, "ASSISTED", 2),
        ex("d5_03", "day_5", "Cable Rows", "Back", 3, 12, "WEIGHTED", 3),
        ex("d5_04", "day_5", "Wide Cable Rows", "Back", 3, 12, "WEIGHTED", 4),
        ex("d5_05", "day_5", "Landmine Rows", "Back", 3, 10, "WEIGHTED", 5),
        ex("d5_06", "day_5", "Barbell Rows", "Back", 3, 10, "WEIGHTED", 6),
        ex("d5_07", "day_5", "Deadlift", "Back", 3, 6, "WEIGHTED", 7),
        ex("d5_08", "day_5", "Lat Pushdown", "Back", 3, 12, "WEIGHTED", 8),
        ex("d5_09", "day_5", "Serratus Exercise", "Back", 3, 15, "WEIGHTED", 9),
        ex("d5_10", "day_5", "Biceps Curls", "Biceps", 3, 12, "WEIGHTED", 10),
        ex("d5_11", "day_5", "Preacher Curls", "Biceps", 3, 12, "WEIGHTED", 11),
        ex("d5_12", "day_5", "Hammer Curls", "Biceps", 3, 12, "WEIGHTED", 12),

        // DAY 6 – CHEST & TRICEPS
        ex("d6_01", "day_6", "Dumbbell Chest Fly", "Chest", 3, 12, "WEIGHTED", 1),
        ex("d6_02", "day_6", "Incline Dumbbell Chest Press", "Chest", 3, 10, "WEIGHTED", 2),
        ex("d6_03", "day_6", "Cable Fly Up", "Chest", 3, 12, "WEIGHTED", 3),
        ex("d6_04", "day_6", "Cable Fly Down", "Chest", 3, 12, "WEIGHTED", 4),
        ex("d6_05", "day_6", "Chest Machine Fly", "Chest", 3, 12, "WEIGHTED", 5),
        ex("d6_06", "day_6", "Single-Arm Triceps", "Triceps", 3, 12, "UNILATERAL", 6),
        ex("d6_07", "day_6", "Overhead Triceps", "Triceps", 3, 12, "WEIGHTED", 7),
        ex("d6_08", "day_6", "Reverse-Grip Triceps", "Triceps", 3, 12, "WEIGHTED", 8),
        ex("d6_09", "day_6", "Triceps Pushdown", "Triceps", 3, 12, "WEIGHTED", 9),
        ex("d6_10", "day_6", "ABS", "Abs", 3, 20, "BODYWEIGHT", 10)
    )

    fun defaultFoods(): List<FoodItemEntity> = listOf(
        FoodItemEntity("food_chicken_breast", "", "Chicken Breast (Cooked)", "Protein", 100.0, "g", 165.0, 31.0, 0.0, 3.6, 0.0, favorite = true),
        FoodItemEntity("food_eggs_whole", "", "Whole Egg", "Protein", 1.0, "egg", 72.0, 6.3, 0.4, 4.8, 0.0, favorite = true),
        FoodItemEntity("food_egg_whites", "", "Egg Whites", "Protein", 1.0, "white", 17.0, 3.6, 0.2, 0.1, 0.0, favorite = true),
        FoodItemEntity("food_paneer", "", "Paneer (Low Fat / Homemade)", "Protein", 100.0, "g", 265.0, 18.3, 3.6, 20.8, 0.0, estimated = true, favorite = true),
        FoodItemEntity("food_tofu", "", "Tofu (Firm)", "Protein", 100.0, "g", 144.0, 17.3, 2.8, 8.7, 2.3),
        FoodItemEntity("food_whey", "", "Whey Protein Isolate", "Supplement", 1.0, "scoop", 120.0, 24.0, 2.5, 1.2, 0.5, favorite = true),
        FoodItemEntity("food_oats", "", "Rolled Oats", "Carbs", 100.0, "g", 389.0, 16.9, 66.3, 6.9, 10.6, favorite = true),
        FoodItemEntity("food_white_rice", "", "White Rice (Cooked)", "Carbs", 100.0, "g", 130.0, 2.7, 28.2, 0.3, 0.4, favorite = true),
        FoodItemEntity("food_brown_rice", "", "Brown Rice (Cooked)", "Carbs", 100.0, "g", 112.0, 2.6, 23.5, 0.9, 1.8),
        FoodItemEntity("food_chapati", "", "Wheat Chapati / Roti", "Carbs", 1.0, "roti", 104.0, 3.1, 18.0, 2.2, 2.5, estimated = true, favorite = true),
        FoodItemEntity("food_dal", "", "Cooked Dal (Lentils)", "Protein", 100.0, "g", 116.0, 7.6, 20.1, 0.4, 5.2, estimated = true),
        FoodItemEntity("food_rajma", "", "Rajma / Kidney Beans (Cooked)", "Carbs", 100.0, "g", 127.0, 8.7, 22.8, 0.5, 6.4),
        FoodItemEntity("food_chana", "", "Chickpeas / Chana (Cooked)", "Carbs", 100.0, "g", 164.0, 8.9, 27.4, 2.6, 7.6),
        FoodItemEntity("food_soya_chunks", "", "Soya Chunks (Dry)", "Protein", 100.0, "g", 345.0, 52.0, 33.0, 0.5, 13.0),
        FoodItemEntity("food_banana", "", "Banana", "Fruit", 1.0, "medium", 105.0, 1.3, 27.0, 0.4, 3.1, favorite = true),
        FoodItemEntity("food_apple", "", "Apple", "Fruit", 1.0, "medium", 95.0, 0.5, 25.0, 0.3, 4.4),
        FoodItemEntity("food_peanut_butter", "", "Peanut Butter (Unsweetened)", "Fats", 1.0, "tbsp", 94.0, 4.0, 3.1, 8.0, 1.0, favorite = true),
        FoodItemEntity("food_almonds", "", "Almonds", "Fats", 100.0, "g", 579.0, 21.2, 21.6, 49.9, 12.5),
        FoodItemEntity("food_milk_toned", "", "Toned Milk", "Dairy", 100.0, "ml", 58.0, 3.1, 4.8, 3.0, 0.0),
        FoodItemEntity("food_curd", "", "Curd / Dahi (Plain)", "Dairy", 100.0, "g", 61.0, 3.5, 4.7, 3.3, 0.0, estimated = true),
        FoodItemEntity("food_greek_yogurt", "", "Greek Yogurt (Plain)", "Dairy", 100.0, "g", 59.0, 10.0, 3.6, 0.4, 0.0),
        FoodItemEntity("food_sweet_potato", "", "Sweet Potato (Boiled)", "Carbs", 100.0, "g", 86.0, 1.6, 20.1, 0.1, 3.0),
        FoodItemEntity("food_salmon", "", "Salmon (Cooked)", "Protein", 100.0, "g", 208.0, 20.4, 0.0, 13.4, 0.0),
        FoodItemEntity("food_fish_rohu", "", "Fish Fillet (Grilled)", "Protein", 100.0, "g", 136.0, 23.0, 0.0, 4.2, 0.0, estimated = true),
        FoodItemEntity("food_broccoli", "", "Broccoli (Steamed)", "Veggies", 100.0, "g", 35.0, 2.4, 7.2, 0.4, 3.3),
        FoodItemEntity("food_spinach", "", "Spinach / Palak", "Veggies", 100.0, "g", 23.0, 2.9, 3.6, 0.4, 2.2),
        FoodItemEntity("food_sprouts", "", "Moong Sprouts", "Veggies", 100.0, "g", 30.0, 3.0, 5.9, 0.2, 1.8),
        FoodItemEntity("food_olive_oil", "", "Extra Virgin Olive Oil", "Fats", 1.0, "tbsp", 119.0, 0.0, 0.0, 13.5, 0.0),
        FoodItemEntity("food_poha", "", "Poha (Cooked)", "Carbs", 100.0, "g", 130.0, 2.5, 25.0, 2.3, 1.5, estimated = true),
        FoodItemEntity("food_idli", "", "Idli (Steamed)", "Carbs", 1.0, "idli", 58.0, 2.0, 12.0, 0.4, 0.8, estimated = true),
        FoodItemEntity("food_black_coffee", "", "Black Coffee", "Beverage", 1.0, "cup", 5.0, 0.3, 0.0, 0.0, 0.0)
    )

    fun defaultRegimes(): List<DietRegimeEntity> = listOf(
        DietRegimeEntity(
            id = "regime_daily",
            name = "My Daily Diet",
            modeLabel = "Lean Bulk",
            description = "Balanced high-protein bodybuilding routine with Indian & global staples.",
            targetCalories = 2650,
            targetProteinG = 175,
            targetCarbsG = 310,
            targetFatG = 72,
            targetFiberG = 32
        ),
        DietRegimeEntity(
            id = "regime_cut",
            name = "Cutting Phase",
            modeLabel = "Cut",
            description = "Higher protein ratio with moderate carbs for fat loss while preserving muscle.",
            targetCalories = 2050,
            targetProteinG = 180,
            targetCarbsG = 190,
            targetFatG = 58,
            targetFiberG = 34
        ),
        DietRegimeEntity(
            id = "regime_veg",
            name = "High-Protein Veg",
            modeLabel = "Custom",
            description = "Vegetarian protein plan built on paneer, whey, soya chunks, dal, and curd.",
            targetCalories = 2500,
            targetProteinG = 155,
            targetCarbsG = 300,
            targetFatG = 70,
            targetFiberG = 38
        )
    )

    fun defaultMealSlots(): List<MealSlotTemplateEntity> = listOf(
        MealSlotTemplateEntity("slot_pre", "", "regime_daily", "Pre-Workout", "06:30", 1),
        MealSlotTemplateEntity("slot_bf", "", "regime_daily", "Breakfast", "08:30", 2),
        MealSlotTemplateEntity("slot_lunch", "", "regime_daily", "Lunch", "13:00", 3),
        MealSlotTemplateEntity("slot_snack", "", "regime_daily", "Evening Snacks", "16:30", 4),
        MealSlotTemplateEntity("slot_post", "", "regime_daily", "Post-Workout", "18:30", 5),
        MealSlotTemplateEntity("slot_dinner", "", "regime_daily", "Dinner", "20:30", 6),
        MealSlotTemplateEntity("slot_extra", "", "regime_daily", "Extra", "", 7),

        // Cutting regime slots
        MealSlotTemplateEntity("slot_cut_bf", "", "regime_cut", "Breakfast", "08:30", 1),
        MealSlotTemplateEntity("slot_cut_lunch", "", "regime_cut", "Lunch", "13:00", 2),
        MealSlotTemplateEntity("slot_cut_post", "", "regime_cut", "Post-Workout", "18:00", 3),
        MealSlotTemplateEntity("slot_cut_dinner", "", "regime_cut", "Dinner", "20:30", 4),

        // Veg regime slots
        MealSlotTemplateEntity("slot_veg_bf", "", "regime_veg", "Breakfast", "08:30", 1),
        MealSlotTemplateEntity("slot_veg_lunch", "", "regime_veg", "Lunch", "13:00", 2),
        MealSlotTemplateEntity("slot_veg_snack", "", "regime_veg", "Evening Snacks", "17:00", 3),
        MealSlotTemplateEntity("slot_veg_dinner", "", "regime_veg", "Dinner", "20:30", 4)
    )

    fun defaultSlotFoods(): List<MealSlotFoodEntity> = listOf(
        // Pre-Workout
        MealSlotFoodEntity("msf_1", "", "slot_pre", "food_banana", "Banana", 1.0, "medium", 105.0, 1.3, 27.0, 0.4, 3.1),
        MealSlotFoodEntity("msf_2", "", "slot_pre", "food_black_coffee", "Black Coffee", 1.0, "cup", 5.0, 0.3, 0.0, 0.0, 0.0),
        // Breakfast
        MealSlotFoodEntity("msf_3", "", "slot_bf", "food_oats", "Rolled Oats", 80.0, "g", 3.89, 0.169, 0.663, 0.069, 0.106),
        MealSlotFoodEntity("msf_4", "", "slot_bf", "food_whey", "Whey Protein Isolate", 1.0, "scoop", 120.0, 24.0, 2.5, 1.2, 0.5),
        MealSlotFoodEntity("msf_5", "", "slot_bf", "food_egg_whites", "Egg Whites", 4.0, "white", 17.0, 3.6, 0.2, 0.1, 0.0),
        // Lunch
        MealSlotFoodEntity("msf_6", "", "slot_lunch", "food_chicken_breast", "Chicken Breast (Cooked)", 180.0, "g", 1.65, 0.31, 0.0, 0.036, 0.0),
        MealSlotFoodEntity("msf_7", "", "slot_lunch", "food_white_rice", "White Rice (Cooked)", 220.0, "g", 1.30, 0.027, 0.282, 0.003, 0.004),
        MealSlotFoodEntity("msf_8", "", "slot_lunch", "food_curd", "Curd / Dahi (Plain)", 150.0, "g", 0.61, 0.035, 0.047, 0.033, 0.0, estimated = true),
        // Evening Snacks
        MealSlotFoodEntity("msf_9", "", "slot_snack", "food_peanut_butter", "Peanut Butter (Unsweetened)", 1.5, "tbsp", 94.0, 4.0, 3.1, 8.0, 1.0),
        MealSlotFoodEntity("msf_10", "", "slot_snack", "food_chapati", "Wheat Chapati / Roti", 2.0, "roti", 104.0, 3.1, 18.0, 2.2, 2.5, estimated = true),
        // Post-Workout
        MealSlotFoodEntity("msf_11", "", "slot_post", "food_whey", "Whey Protein Isolate", 1.0, "scoop", 120.0, 24.0, 2.5, 1.2, 0.5),
        MealSlotFoodEntity("msf_12", "", "slot_post", "food_banana", "Banana", 1.0, "medium", 105.0, 1.3, 27.0, 0.4, 3.1),
        // Dinner
        MealSlotFoodEntity("msf_13", "", "slot_dinner", "food_paneer", "Paneer (Low Fat / Homemade)", 120.0, "g", 2.65, 0.183, 0.036, 0.208, 0.0, estimated = true),
        MealSlotFoodEntity("msf_14", "", "slot_dinner", "food_chapati", "Wheat Chapati / Roti", 2.0, "roti", 104.0, 3.1, 18.0, 2.2, 2.5, estimated = true),
        MealSlotFoodEntity("msf_15", "", "slot_dinner", "food_dal", "Cooked Dal (Lentils)", 150.0, "g", 1.16, 0.076, 0.201, 0.004, 0.052, estimated = true),

        // Cutting regime foods
        MealSlotFoodEntity("msf_c1", "", "slot_cut_bf", "food_egg_whites", "Egg Whites", 5.0, "white", 17.0, 3.6, 0.2, 0.1, 0.0),
        MealSlotFoodEntity("msf_c2", "", "slot_cut_bf", "food_oats", "Rolled Oats", 50.0, "g", 3.89, 0.169, 0.663, 0.069, 0.106),
        MealSlotFoodEntity("msf_c3", "", "slot_cut_lunch", "food_chicken_breast", "Chicken Breast (Cooked)", 200.0, "g", 1.65, 0.31, 0.0, 0.036, 0.0),
        MealSlotFoodEntity("msf_c4", "", "slot_cut_lunch", "food_brown_rice", "Brown Rice (Cooked)", 150.0, "g", 1.12, 0.026, 0.235, 0.009, 0.018),
        MealSlotFoodEntity("msf_c5", "", "slot_cut_post", "food_whey", "Whey Protein Isolate", 1.5, "scoop", 120.0, 24.0, 2.5, 1.2, 0.5),
        MealSlotFoodEntity("msf_c6", "", "slot_cut_dinner", "food_fish_rohu", "Fish Fillet (Grilled)", 200.0, "g", 1.36, 0.23, 0.0, 0.042, 0.0, estimated = true),

        // Veg regime foods
        MealSlotFoodEntity("msf_v1", "", "slot_veg_bf", "food_oats", "Rolled Oats", 80.0, "g", 3.89, 0.169, 0.663, 0.069, 0.106),
        MealSlotFoodEntity("msf_v2", "", "slot_veg_bf", "food_whey", "Whey Protein Isolate", 1.0, "scoop", 120.0, 24.0, 2.5, 1.2, 0.5),
        MealSlotFoodEntity("msf_v3", "", "slot_veg_lunch", "food_soya_chunks", "Soya Chunks (Dry)", 50.0, "g", 3.45, 0.52, 0.33, 0.005, 0.13),
        MealSlotFoodEntity("msf_v4", "", "slot_veg_lunch", "food_white_rice", "White Rice (Cooked)", 200.0, "g", 1.30, 0.027, 0.282, 0.003, 0.004),
        MealSlotFoodEntity("msf_v5", "", "slot_veg_snack", "food_greek_yogurt", "Greek Yogurt (Plain)", 150.0, "g", 0.59, 0.10, 0.036, 0.004, 0.0),
        MealSlotFoodEntity("msf_v6", "", "slot_veg_dinner", "food_paneer", "Paneer (Low Fat / Homemade)", 150.0, "g", 2.65, 0.183, 0.036, 0.208, 0.0, estimated = true)
    )
}
