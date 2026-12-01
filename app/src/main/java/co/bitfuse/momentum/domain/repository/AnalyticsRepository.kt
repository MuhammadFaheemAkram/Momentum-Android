package co.bitfuse.momentum.domain.repository

import co.bitfuse.momentum.domain.model.AnalyticsReport
import co.bitfuse.momentum.domain.model.ProductivitySummary
import kotlinx.coroutines.flow.Flow

/** Phase 8B: the server's dashboard and analytics (GET /dashboard, /analytics), cached for offline. */
interface AnalyticsRepository {
    fun observeProductivitySummary(): Flow<ProductivitySummary>

    fun observeAnalyticsReport(): Flow<AnalyticsReport>
}
