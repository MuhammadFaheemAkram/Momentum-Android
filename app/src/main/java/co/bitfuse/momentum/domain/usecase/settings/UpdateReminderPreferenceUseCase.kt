package co.bitfuse.momentum.domain.usecase.settings

import co.bitfuse.momentum.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateReminderPreferenceUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(minutes: Int) {
        settingsRepository.updateDefaultReminderMinutes(minutes.coerceIn(0, 23 * 60 + 59))
    }
}
