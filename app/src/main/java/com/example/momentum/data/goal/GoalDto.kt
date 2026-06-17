package com.example.momentum.data.goal

data class GoalDto(
    val id: String,
    val title: String,
    val description: String,
    val period: String,
    val targetCount: Int,
    val currentCount: Int,
    val dueDateEpochDay: Long?,
    val completed: Boolean,
)
