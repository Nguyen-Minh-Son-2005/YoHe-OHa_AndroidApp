package com.nguyenminhson.yoheoha.ui.util

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.regex.Pattern

object ValidationUtils {

    // RFC 5322 simplified email regex
    private val EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    // Time format HH:mm (00:00 - 23:59)
    private val TIME_PATTERN = Pattern.compile(
        "^([01]\\d|2[0-3]):[0-5]\\d$"
    )

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập địa chỉ Email"
            !EMAIL_PATTERN.matcher(trimmed).matches() -> "Email không đúng định dạng (ví dụ: name@gmail.com)"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Vui lòng nhập mật khẩu"
            password.length < 6 -> "Mật khẩu phải có ít nhất 6 ký tự"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirm: String): String? {
        return when {
            confirm.isEmpty() -> "Vui lòng nhập lại mật khẩu xác nhận"
            password != confirm -> "Mật khẩu xác nhận không khớp"
            else -> null
        }
    }

    fun validateNickname(nickname: String): String? {
        val trimmed = nickname.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập biệt danh / tên hiển thị"
            trimmed.length < 2 -> "Tên hiển thị phải từ 2 ký tự trở lên"
            trimmed.length > 30 -> "Tên hiển thị không được vượt quá 30 ký tự"
            else -> null
        }
    }

    // --- Onboarding / Health Metrics Validation ---

    fun calculateAge(birthDateStr: String, referenceDate: LocalDate = LocalDate.now()): Int? {
        val trimmed = birthDateStr.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val birth = LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE)
            Period.between(birth, referenceDate).years
        } catch (_: Exception) {
            null
        }
    }

    fun validateBirthDate(birthDateStr: String): String? {
        val trimmed = birthDateStr.trim()
        if (trimmed.isEmpty()) return "Vui lòng chọn ngày tháng năm sinh"
        val age = calculateAge(trimmed) ?: return "Ngày sinh không đúng định dạng"
        return when {
            age < 12 -> "Độ tuổi theo dõi phù hợp là từ 12 tuổi trở lên (Hiện tại: $age tuổi)"
            age > 100 -> "Vui lòng chọn ngày sinh thực tế (tối đa 100 tuổi)"
            else -> null
        }
    }

    fun formatDisplayDate(dateStr: String?): String {
        if (dateStr.isNullOrBlank()) return ""
        return try {
            val parsed = LocalDate.parse(dateStr.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            parsed.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } catch (_: Exception) {
            dateStr
        }
    }

    fun sanitizeDecimalInput(input: String, maxDecimals: Int = 1): String {
        val normalized = input.replace(',', '.')
        val sb = StringBuilder()
        var hasDot = false
        var decimalsAfterDot = 0
        for (ch in normalized) {
            when {
                ch.isDigit() -> {
                    if (!hasDot || decimalsAfterDot < maxDecimals) {
                        sb.append(ch)
                        if (hasDot) decimalsAfterDot++
                    }
                }
                ch == '.' && !hasDot && sb.isNotEmpty() -> {
                    hasDot = true
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    fun validateHeight(heightStr: String): String? {
        val trimmed = heightStr.trim()
        if (trimmed.isEmpty()) return "Vui lòng nhập chiều cao"
        val h = trimmed.toFloatOrNull() ?: return "Chiều cao không hợp lệ"
        return when {
            h < 50f -> "Chiều cao thực tế tối thiểu từ 50 cm"
            h > 250f -> "Chiều cao thực tế tối đa đến 250 cm"
            else -> null
        }
    }

    fun validateWeight(weightStr: String): String? {
        val trimmed = weightStr.trim()
        if (trimmed.isEmpty()) return "Vui lòng nhập cân nặng"
        val w = trimmed.toFloatOrNull() ?: return "Cân nặng không hợp lệ"
        return when {
            w < 20f -> "Cân nặng thực tế tối thiểu từ 20 kg"
            w > 300f -> "Cân nặng thực tế tối đa đến 300 kg"
            else -> null
        }
    }

    fun validateTime(timeStr: String, fieldName: String = "Thời gian"): String? {
        val trimmed = timeStr.trim()
        if (trimmed.isEmpty()) return "Vui lòng chọn $fieldName"
        return if (!TIME_PATTERN.matcher(trimmed).matches()) {
            "Định dạng giờ phải là HH:mm (ví dụ: 06:30)"
        } else null
    }

    private fun parseMinutesOfDay(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    fun calculateSleepDurationMinutes(wakeTime: String, sleepTime: String): Int? {
        if (validateTime(wakeTime) != null || validateTime(sleepTime) != null) return null
        val wakeMinutes = parseMinutesOfDay(wakeTime)
        val sleepMinutes = parseMinutesOfDay(sleepTime)
        return if (wakeMinutes >= sleepMinutes) {
            wakeMinutes - sleepMinutes
        } else {
            (1440 - sleepMinutes) + wakeMinutes
        }
    }

    // Hard validation: only block missing/invalid time, identical times, or extreme duration (<4h or >14h)
    fun validateSchedule(wakeTime: String, sleepTime: String): String? {
        val wakeErr = validateTime(wakeTime, "Giờ thức dậy")
        if (wakeErr != null) return wakeErr
        val sleepErr = validateTime(sleepTime, "Giờ đi ngủ")
        if (sleepErr != null) return sleepErr

        if (wakeTime.trim() == sleepTime.trim()) {
            return "Giờ thức dậy và giờ đi ngủ không được trùng nhau"
        }

        val durationMins = calculateSleepDurationMinutes(wakeTime, sleepTime) ?: return null
        if (durationMins < 4 * 60 || durationMins > 14 * 60) {
            return "Thời lượng ngủ cần nằm trong khoảng từ 4 đến 14 tiếng mỗi ngày"
        }
        return null
    }

    // Soft circadian advisory: guides healthy sleep habits without blocking profile save
    fun getScheduleAdvisory(wakeTime: String, sleepTime: String): String? {
        if (validateSchedule(wakeTime, sleepTime) != null) return null
        val wakeMinutes = parseMinutesOfDay(wakeTime)
        val sleepMinutes = parseMinutesOfDay(sleepTime)
        val durationMins = calculateSleepDurationMinutes(wakeTime, sleepTime) ?: return null

        val tips = mutableListOf<String>()
        if (sleepMinutes in 61..240) {
            tips.add("Giấc ngủ sâu từ 23:00 đến 01:00 giúp phục hồi tốt nhất — bạn hãy cố gắng đi ngủ trước 01:00 nhé!")
        }
        if (wakeMinutes in (7 * 60 + 31) until (20 * 60)) {
            tips.add("Thức dậy trước 07:30 sáng giúp đón ánh nắng sớm và tối ưu nhịp sinh học.")
        }
        if (durationMins < 6 * 60 || durationMins > 10 * 60) {
            tips.add("Thời lượng ngủ khuyến nghị cho đa số người trưởng thành là 7–9 tiếng mỗi ngày.")
        }
        return if (tips.isEmpty()) null else "🌿 ${tips.joinToString(" ")}"
    }

    // Asian BMI 5 levels classification (WHO WPRO & Bộ Y Tế VN)
    fun getAsianBmiClassification(bmi: Float): Pair<String, String> {
        return when {
            bmi < 18.5f -> Pair("Thiếu cân (Gầy)", "UNDERWEIGHT")
            bmi < 23.0f -> Pair("Bình thường (Cân đối)", "NORMAL")
            bmi < 25.0f -> Pair("Tiền béo phì (Thừa cân)", "OVERWEIGHT")
            bmi < 30.0f -> Pair("Béo phì Độ I", "OBESE_I")
            else -> Pair("Béo phì Độ II (Cần lưu ý)", "OBESE_II")
        }
    }

    data class HealthMetricsPreview(
        val bmi: Float,
        val bmiCategoryName: String,
        val bmiCategoryKey: String,
        val bmr: Int,
        val tdee: Int,
        val targetCalories: Int,
        val waterTargetMl: Int,
        val stepTarget: Int
    )

    fun calculateHealthMetricsPreview(
        age: Int,
        gender: String,
        heightCm: Float,
        weightKg: Float,
        activityLevel: String
    ): HealthMetricsPreview {
        val heightM = heightCm / 100f
        val rawBmi = if (heightM > 0f) weightKg / (heightM * heightM) else 22.5f
        val bmiRounded = String.format(Locale.US, "%.1f", rawBmi).toFloat()
        val (categoryName, categoryKey) = getAsianBmiClassification(bmiRounded)

        val rawBmr = if (gender == "MALE") {
            (10f * weightKg) + (6.25f * heightCm) - (5f * age) + 5f
        } else {
            (10f * weightKg) + (6.25f * heightCm) - (5f * age) - 161f
        }
        val bmrRounded = Math.round(rawBmr)

        val multiplier = when (activityLevel) {
            "SEDENTARY" -> 1.2f
            "LIGHT" -> 1.375f
            "MODERATE" -> 1.55f
            "VERY_ACTIVE" -> 1.725f
            else -> 1.2f
        }
        val tdeeRounded = Math.round(bmrRounded * multiplier)

        // Match Backend ProfileService: keep targetCalories >= BMR during caloric deficit
        val targetCalories = when (categoryKey) {
            "UNDERWEIGHT" -> tdeeRounded + 350
            "OVERWEIGHT" -> maxOf(bmrRounded, tdeeRounded - 300)
            "OBESE_I" -> maxOf(bmrRounded, tdeeRounded - 400)
            "OBESE_II" -> maxOf(bmrRounded, tdeeRounded - 500)
            else -> tdeeRounded
        }

        val water = (Math.round((weightKg * 35f) / 100f) * 100).coerceIn(1500, 3500)
        val steps = when (activityLevel) {
            "SEDENTARY" -> 6000
            "LIGHT" -> 8000
            "MODERATE" -> 10000
            "VERY_ACTIVE" -> 12000
            else -> 8000
        }

        return HealthMetricsPreview(
            bmi = bmiRounded,
            bmiCategoryName = categoryName,
            bmiCategoryKey = categoryKey,
            bmr = bmrRounded,
            tdee = tdeeRounded,
            targetCalories = targetCalories,
            waterTargetMl = water,
            stepTarget = steps
        )
    }
}
