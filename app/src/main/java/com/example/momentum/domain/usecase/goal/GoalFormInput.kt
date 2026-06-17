package com.example.momentum.domain.usecase.goal

import com.example.momentum.domain.model.GoalPeriod

data class GoalFormInput(
    val title: String,
    val description: String,
    val period: GoalPeriod,
    val targetCount: Int,
)

data class GoalValidationResult(
    val titleError: String? = null,
    val targetCountError: String? = null,
) {
    val isValid: Boolean
        get() = titleError == null && targetCountError == null
}
