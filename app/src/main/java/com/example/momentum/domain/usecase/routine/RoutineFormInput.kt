package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.RoutinePeriod

data class RoutineFormInput(
    val title: String,
    val description: String,
    val period: RoutinePeriod,
    val items: List<String>,
)

data class RoutineValidationResult(
    val titleError: String? = null,
    val itemsError: String? = null,
) {
    val isValid: Boolean
        get() = titleError == null && itemsError == null
}
