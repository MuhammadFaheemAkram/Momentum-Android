package com.example.momentum.data.reminder

data class ReminderDto(
    val id: String,
    val habitId: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val daysOfWeek: List<Int>,
)
