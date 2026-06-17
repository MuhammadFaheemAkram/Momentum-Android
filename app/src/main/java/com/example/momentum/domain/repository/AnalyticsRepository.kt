package com.example.momentum.domain.repository

import com.example.momentum.domain.model.ProductivitySummary
import kotlinx.coroutines.flow.Flow

interface AnalyticsRepository {
    fun observeProductivitySummary(): Flow<ProductivitySummary>
}
