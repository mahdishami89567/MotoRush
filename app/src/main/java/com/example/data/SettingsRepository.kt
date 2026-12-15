package com.example.data

class SettingsRepository(private val dataStore: PlayerDataStore) {
    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        dataStore.updateProgress { progress ->
            progress.copy(settings = transform(progress.settings))
        }
    }
}
