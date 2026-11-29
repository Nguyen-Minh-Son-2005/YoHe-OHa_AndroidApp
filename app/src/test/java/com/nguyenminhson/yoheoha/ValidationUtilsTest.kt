package com.nguyenminhson.yoheoha.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun validateEmail_rejectsInvalidAndAcceptsValid() {
        assertNotNull(ValidationUtils.validateEmail(""))
        assertNotNull(ValidationUtils.validateEmail("bad-email"))
        assertNull(ValidationUtils.validateEmail("user@example.com"))
    }

    @Test
    fun getAsianBmiClassification_matchesWhoWproBoundaries() {
        assertEquals("UNDERWEIGHT", ValidationUtils.getAsianBmiClassification(18.4f).second)
        assertEquals("NORMAL", ValidationUtils.getAsianBmiClassification(18.5f).second)
        assertEquals("NORMAL", ValidationUtils.getAsianBmiClassification(22.9f).second)
        assertEquals("OVERWEIGHT", ValidationUtils.getAsianBmiClassification(23.0f).second)
        assertEquals("OBESE_I", ValidationUtils.getAsianBmiClassification(25.0f).second)
        assertEquals("OBESE_II", ValidationUtils.getAsianBmiClassification(30.0f).second)
    }

    @Test
    fun validateSchedule_enforcesHealthyCircadianWindows() {
        assertNull(ValidationUtils.validateSchedule("06:30", "22:30"))
        assertNotNull(ValidationUtils.validateSchedule("08:30", "22:30"))
        assertNotNull(ValidationUtils.validateSchedule("06:30", "02:30"))
        assertNotNull(ValidationUtils.validateSchedule("06:30", "06:30"))
    }

    @Test
    fun calculateHealthMetricsPreview_matchesBackendBmrFloorAndHydration35Ml() {
        val obese = ValidationUtils.calculateHealthMetricsPreview(
            age = 45,
            gender = "FEMALE",
            heightCm = 155f,
            weightKg = 90f,
            activityLevel = "SEDENTARY"
        )
        assertEquals(37.5f, obese.bmi, 0.01f)
        assertEquals("OBESE_II", obese.bmiCategoryKey)
        assertEquals(1483, obese.bmr)
        assertEquals(1483, obese.targetCalories) // clamped to BMR instead of 1280
        assertEquals(3200, obese.waterTargetMl) // 90 * 35 = 3150 -> 3200 ml

        val standard = ValidationUtils.calculateHealthMetricsPreview(
            age = 22,
            gender = "MALE",
            heightCm = 170f,
            weightKg = 60f,
            activityLevel = "LIGHT"
        )
        assertEquals(2100, standard.waterTargetMl) // 60 * 35 = 2100 ml
    }
}
