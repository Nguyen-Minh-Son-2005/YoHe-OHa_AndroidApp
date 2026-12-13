package com.nguyenminhson.yoheoha.data.model

import com.google.gson.annotations.SerializedName

enum class HealthMode(
    val apiValue: String,
    val label: String,
    val description: String
) {
    HEALTHY_NEUTRAL(
        apiValue = "HEALTHY_NEUTRAL",
        label = "Sống lành mạnh",
        description = "Cân bằng năng lượng theo TDEE, giữ nhịp sinh học ổn định"
    ),
    WEIGHT_LOSS(
        apiValue = "WEIGHT_LOSS",
        label = "Giảm cân an toàn",
        description = "Thâm hụt nhẹ ~400 kcal, ưu tiên bữa tối sớm & cardio"
    ),
    WEIGHT_GAIN(
        apiValue = "WEIGHT_GAIN",
        label = "Tăng cân lành mạnh",
        description = "Dư nhẹ ~350 kcal, kết hợp tập sức mạnh & ăn đủ chất"
    ),
    GYM(
        apiValue = "GYM",
        label = "Tập Gym / Tăng cơ",
        description = "Ưu tiên đạm cao, thêm bữa phụ phục hồi & lịch tập 55p"
    );

    companion object {
        fun fromApi(value: String?): HealthMode {
            val normalized = if (value == "FAT_LOSS") "WEIGHT_LOSS" else value
            return entries.firstOrNull { it.apiValue == normalized } ?: HEALTHY_NEUTRAL
        }
    }
}

data class UserPreferencesDto(
    @SerializedName("workDays") val workDays: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    @SerializedName("dailyBudgetVnd") val dailyBudgetVnd: Int? = null,
    @SerializedName("allergies") val allergies: List<String> = emptyList(),
    @SerializedName("isVegetarian") val isVegetarian: Boolean = false,
    @SerializedName("canCook") val canCook: Boolean = true,
    @SerializedName("hasChronicCondition") val hasChronicCondition: Boolean = false,
    @SerializedName("chronicNote") val chronicNote: String? = null,
    @SerializedName("skipLunchNap") val skipLunchNap: Boolean = false
)

data class CalorieSplitDto(
    @SerializedName("breakfast") val breakfast: Int = 0,
    @SerializedName("lunch") val lunch: Int = 0,
    @SerializedName("dinner") val dinner: Int = 0,
    @SerializedName("snack") val snack: Int = 0
)

data class ProfileRequest(
    @SerializedName("age") val age: Int,
    @SerializedName("birthDate") val birthDate: String? = null, // YYYY-MM-DD
    @SerializedName("gender") val gender: String, // MALE, FEMALE, OTHER
    @SerializedName("heightCm") val heightCm: Float,
    @SerializedName("weightKg") val weightKg: Float,
    @SerializedName("activityLevel") val activityLevel: String, // SEDENTARY, LIGHT, MODERATE, VERY_ACTIVE
    @SerializedName("wakeTime") val wakeTime: String, // HH:mm
    @SerializedName("sleepTime") val sleepTime: String, // HH:mm
    @SerializedName("workStartTime") val workStartTime: String? = null,
    @SerializedName("workEndTime") val workEndTime: String? = null,
    @SerializedName("healthMode") val healthMode: String? = null,
    @SerializedName("preferences") val preferences: UserPreferencesDto? = null
)

data class ProfileDto(
    @SerializedName("id") val id: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("age") val age: Int,
    @SerializedName("birthDate") val birthDate: String?,
    @SerializedName("gender") val gender: String,
    @SerializedName("heightCm") val heightCm: Float,
    @SerializedName("weightKg") val weightKg: Float,
    @SerializedName("activityLevel") val activityLevel: String,
    @SerializedName("healthMode") val healthMode: String = "HEALTHY_NEUTRAL",
    @SerializedName("recommendedHealthMode") val recommendedHealthMode: String? = null,
    @SerializedName("medicalWarning") val medicalWarning: String? = null,
    @SerializedName("wakeTime") val wakeTime: String,
    @SerializedName("sleepTime") val sleepTime: String,
    @SerializedName("workStartTime") val workStartTime: String?,
    @SerializedName("workEndTime") val workEndTime: String?,
    @SerializedName("bmi") val bmi: Float,
    @SerializedName("bmiCategory") val bmiCategory: String?,
    @SerializedName("bmr") val bmr: Float,
    @SerializedName("tdee") val tdee: Float,
    @SerializedName("targetCalories") val targetCalories: Int?,
    @SerializedName("calorieSplit") val calorieSplit: CalorieSplitDto? = null,
    @SerializedName("targetWaterMl") val waterTargetMl: Int,
    @SerializedName("targetSteps") val stepTarget: Int,
    @SerializedName("preferences") val preferences: UserPreferencesDto? = null
)

data class ProfileResponse(
    @SerializedName("profile") val profile: ProfileDto? = null,
    @SerializedName("user") val user: UserDto? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("userId") val userId: String? = null,
    @SerializedName("age") val age: Int? = null,
    @SerializedName("birthDate") val birthDate: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("heightCm") val heightCm: Float? = null,
    @SerializedName("weightKg") val weightKg: Float? = null,
    @SerializedName("activityLevel") val activityLevel: String? = null,
    @SerializedName("healthMode") val healthMode: String? = null,
    @SerializedName("recommendedHealthMode") val recommendedHealthMode: String? = null,
    @SerializedName("medicalWarning") val medicalWarning: String? = null,
    @SerializedName("wakeTime") val wakeTime: String? = null,
    @SerializedName("sleepTime") val sleepTime: String? = null,
    @SerializedName("workStartTime") val workStartTime: String? = null,
    @SerializedName("workEndTime") val workEndTime: String? = null,
    @SerializedName("bmi") val bmi: Float? = null,
    @SerializedName("bmiCategory") val bmiCategory: String? = null,
    @SerializedName("bmr") val bmr: Float? = null,
    @SerializedName("tdee") val tdee: Float? = null,
    @SerializedName("targetCalories") val targetCalories: Int? = null,
    @SerializedName("calorieSplit") val calorieSplit: CalorieSplitDto? = null,
    @SerializedName("targetWaterMl") val waterTargetMl: Int? = null,
    @SerializedName("targetSteps") val stepTarget: Int? = null,
    @SerializedName("preferences") val preferences: UserPreferencesDto? = null
) {
    fun getResolvedProfile(): ProfileDto? {
        if (profile != null) return profile
        if (id != null && userId != null && age != null && gender != null && heightCm != null && weightKg != null) {
            return ProfileDto(
                id = id,
                userId = userId,
                age = age,
                birthDate = birthDate,
                gender = gender,
                heightCm = heightCm,
                weightKg = weightKg,
                activityLevel = activityLevel ?: "SEDENTARY",
                healthMode = healthMode ?: "HEALTHY_NEUTRAL",
                recommendedHealthMode = recommendedHealthMode,
                medicalWarning = medicalWarning,
                wakeTime = wakeTime ?: "06:30",
                sleepTime = sleepTime ?: "23:00",
                workStartTime = workStartTime,
                workEndTime = workEndTime,
                bmi = bmi ?: 0f,
                bmiCategory = bmiCategory,
                bmr = bmr ?: 0f,
                tdee = tdee ?: 0f,
                targetCalories = targetCalories,
                calorieSplit = calorieSplit,
                waterTargetMl = waterTargetMl ?: 2000,
                stepTarget = stepTarget ?: 8000,
                preferences = preferences
            )
        }
        return null
    }
}
