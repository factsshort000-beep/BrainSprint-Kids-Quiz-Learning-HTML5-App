package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdManager
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.local.GameSettings
import com.example.data.local.LevelProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SkyDashDatabase
import com.example.game.model.RunnerSkin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val levelProgressMap: Map<Int, LevelProgressEntity> = mapOf(1 to LevelProgressEntity(1, unlocked = true)),
    val settings: GameSettings = GameSettings(),
    val totalStars: Int = 0,
    val completedCount: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SkyDashDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    val repository = GameRepository(database.skyDashDao(), settingsStore)
    val soundEngine = SoundEngine(application)
    val adManager = AdManager(application)

    val uiState: StateFlow<AppUiState> = combine(
        repository.profileFlow,
        repository.levelProgressMapFlow,
        repository.settingsFlow
    ) { profile, levelMap, settings ->
        soundEngine.updateSettings(
            sound = settings.soundEnabled,
            music = settings.musicEnabled,
            vibration = settings.vibrationEnabled
        )
        val totalStars = levelMap.values.sumOf { it.stars }
        val completedCount = levelMap.values.count { it.completed }
        AppUiState(
            profile = profile,
            levelProgressMap = levelMap,
            settings = settings,
            totalStars = totalStars,
            completedCount = completedCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        adManager.initialize()
    }

    fun onButtonClick() {
        soundEngine.playSfx(SoundEngine.SfxType.BUTTON)
    }

    fun selectLevel(levelNumber: Int) {
        viewModelScope.launch {
            repository.selectCurrentLevel(levelNumber)
        }
    }

    fun recordLevelWin(levelNumber: Int, score: Int, coinsEarned: Int, starsEarned: Int) {
        adManager.recordLevelCompletedForInterstitial()
        viewModelScope.launch {
            repository.recordLevelCompletion(levelNumber, score, coinsEarned, starsEarned)
        }
    }

    fun bankAbandonedRun(coinsCollected: Int, scoreAchieved: Int) {
        viewModelScope.launch {
            repository.addCoinsFromAbandonedRun(coinsCollected, scoreAchieved)
        }
    }

    fun buyOrEquipSkin(skin: RunnerSkin, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.purchaseOrEquipSkin(skin)
            if (ok) {
                soundEngine.playSfx(SoundEngine.SfxType.POWER_UP)
            }
            onResult(ok)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMusicEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun setOnScreenControls(enabled: Boolean) {
        viewModelScope.launch { repository.setOnScreenControls(enabled) }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { repository.setLanguageCode(code) }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
