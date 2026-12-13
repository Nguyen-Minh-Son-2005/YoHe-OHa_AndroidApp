package com.nguyenminhson.yoheoha.ui.screens.onboarding.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun showDatePickerDialog(
    context: Context,
    initialDateStr: String,
    onDateSelected: (String) -> Unit
) {
    val initialDate = if (initialDateStr.isNotBlank()) {
        runCatching { LocalDate.parse(initialDateStr.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }
            .getOrElse { LocalDate.of(2004, 8, 15) }
    } else {
        LocalDate.of(2004, 8, 15)
    }

    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            onDateSelected(formatted)
        },
        initialDate.year,
        initialDate.monthValue - 1,
        initialDate.dayOfMonth
    ).show()
}

fun showTimePickerDialog(
    context: Context,
    initialTimeStr: String,
    onTimeSelected: (String) -> Unit
) {
    var initialHour = 6
    var initialMinute = 30
    if (initialTimeStr.contains(":")) {
        try {
            val parts = initialTimeStr.split(":")
            initialHour = parts[0].toInt()
            initialMinute = parts[1].toInt()
        } catch (_: Exception) {}
    }

    TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val formatted = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
            onTimeSelected(formatted)
        },
        initialHour,
        initialMinute,
        true
    ).show()
}
