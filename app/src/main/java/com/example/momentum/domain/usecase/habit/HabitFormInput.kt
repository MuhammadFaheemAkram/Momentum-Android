package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.model.HabitFrequency

data class HabitFormInput(
    val title: String,
    val description: String,
    val category: HabitCategory,
    val frequency: HabitFrequency,
    val reminderEnabled: Boolean,
    val reminderTimeMinutes: Int?,
    val goalCount: Int,
    val colorHex: String,
    val iconName: String,
)

data class HabitValidationResult(
    val titleError: String? = null,
    val frequencyError: String? = null,
    val goalCountError: String? = null,
) {
    val isValid: Boolean
        get() = titleError == null && frequencyError == null && goalCountError == null
}
