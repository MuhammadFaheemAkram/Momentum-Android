package co.bitfuse.momentum.domain.usecase.settings

import co.bitfuse.momentum.domain.model.UserSettings
import co.bitfuse.momentum.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<UserSettings> = settingsRepository.observeSettings()
}
