package com.example.momentum.domain.usecase.settings

import com.example.momentum.domain.model.UserSettings
import com.example.momentum.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<UserSettings> = settingsRepository.observeSettings()
}
