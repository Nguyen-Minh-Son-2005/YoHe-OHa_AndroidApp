package com.nguyenminhson.yoheoha.data.model

import com.google.gson.annotations.SerializedName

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
    @SerializedName("workEndTime") val workEndTime: String? = null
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
    @SerializedName("wakeTime") val wakeTime: String,
    @SerializedName("sleepTime") val sleepTime: String,
    @SerializedName("workStartTime") val workStartTime: String?,
    @SerializedName("workEndTime") val workEndTime: String?,
    @SerializedName("bmi") val bmi: Float,
    @SerializedName("bmiCategory") val bmiCategory: String?,
    @SerializedName("bmr") val bmr: Float,
    @SerializedName("tdee") val tdee: Float,
    @SerializedName("targetCalories") val targetCalories: Int?,
    @SerializedName("targetWaterMl") val waterTargetMl: Int,
    @SerializedName("targetSteps") val stepTarget: Int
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
    @SerializedName("wakeTime") val wakeTime: String? = null,
    @SerializedName("sleepTime") val sleepTime: String? = null,
    @SerializedName("workStartTime") val workStartTime: String? = null,
    @SerializedName("workEndTime") val workEndTime: String? = null,
    @SerializedName("bmi") val bmi: Float? = null,
    @SerializedName("bmiCategory") val bmiCategory: String? = null,
    @SerializedName("bmr") val bmr: Float? = null,
    @SerializedName("tdee") val tdee: Float? = null,
    @SerializedName("targetCalories") val targetCalories: Int? = null,
    @SerializedName("targetWaterMl") val waterTargetMl: Int? = null,
    @SerializedName("targetSteps") val stepTarget: Int? = null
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
                wakeTime = wakeTime ?: "06:30",
                sleepTime = sleepTime ?: "23:00",
                workStartTime = workStartTime,
                workEndTime = workEndTime,
                bmi = bmi ?: 0f,
                bmiCategory = bmiCategory,
                bmr = bmr ?: 0f,
                tdee = tdee ?: 0f,
                targetCalories = targetCalories,
                waterTargetMl = waterTargetMl ?: 2000,
                stepTarget = stepTarget ?: 8000
            )
        }
        return null
    }
}
