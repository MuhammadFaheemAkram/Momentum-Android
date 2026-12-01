package co.bitfuse.momentum.domain.usecase.analytics

import co.bitfuse.momentum.domain.model.AnalyticsReport
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Phase 8B: the report is the server's GET /analytics (+ the badges), cached.
 * 8A computed it here from local habits and check-ins with v1's rules.
 */
class ObserveAnalyticsUseCase @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
) {
    operator fun invoke(): Flow<AnalyticsReport> = analyticsRepository.observeAnalyticsReport()
}
