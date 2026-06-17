package com.example.momentum.data.routine

data class RoutineDto(
    val id: String,
    val title: String,
    val description: String,
    val period: String,
    val items: List<RoutineItemDto>,
)

data class RoutineItemDto(
    val id: String,
    val title: String,
    val sortOrder: Int,
    val linkedHabitId: String?,
)
