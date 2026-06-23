package co.bitfuse.momentum.domain.usecase.settings

import co.bitfuse.momentum.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateNotificationUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(enabled: Boolean) {
        settingsRepository.updateNotifications(enabled)
    }
}
