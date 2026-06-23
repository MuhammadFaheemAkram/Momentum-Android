package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.ProductivitySummary
import kotlinx.coroutines.flow.Flow

interface AnalyticsRepository {
    fun observeProductivitySummary(): Flow<ProductivitySummary>
}
