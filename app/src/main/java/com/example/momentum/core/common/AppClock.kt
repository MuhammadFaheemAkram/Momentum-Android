package com.example.momentum.core.common

import javax.inject.Inject

private const val MILLIS_PER_DAY = 86_400_000L

interface AppClock {
    fun currentTimeMillis(): Long
    fun todayEpochDay(): Long = currentTimeMillis() / MILLIS_PER_DAY
}

class SystemAppClock @Inject constructor() : AppClock {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
