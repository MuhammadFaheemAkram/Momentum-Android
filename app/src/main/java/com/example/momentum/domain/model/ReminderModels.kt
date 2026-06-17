package com.example.momentum.domain.model

data class Reminder(
    val id: String,
    val habitId: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val daysOfWeek: Set<Int>,
)
