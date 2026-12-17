package com.example.data

import com.example.data.local.GameSettings
import com.example.data.local.LevelProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SkyDashDao
import com.example.game.level.LevelCatalog
import com.example.game.model.RunnerSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(
    private val dao: SkyDashDao,
    private val settingsStore: SettingsDataStore
) {
    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { entity ->
        entity ?: PlayerProfileEntity()
    }

    val levelProgressMapFlow: Flow<Map<Int, LevelProgressEntity>> =
        dao.observeAllLevels().map { list ->
            val map = list.associateBy { it.levelNumber }.toMutableMap()
            if (!map.containsKey(1)) {
                map[1] = LevelProgressEntity(levelNumber = 1, unlocked = true)
            }
            map
        }

    val settingsFlow: Flow<GameSettings> = settingsStore.settingsFlow

    suspend fun ensureInitialized() {
        val profile = dao.getProfileOnce()
        if (profile == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val level1 = dao.getLevelOnce(1)
        if (level1 == null) {
            dao.upsertLevel(LevelProgressEntity(levelNumber = 1, unlocked = true))
        } else if (!level1.unlocked) {
            dao.upsertLevel(level1.copy(unlocked = true))
        }
    }

    suspend fun addCoinsFromAbandonedRun(coinsCollected: Int, scoreAchieved: Int) {
        if (coinsCollected <= 0 && scoreAchieved <= 0) return
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + coinsCollected.coerceAtLeast(0),
                highScore = maxOf(profile.highScore, scoreAchieved)
            )
        )
    }

    suspend fun recordLevelCompletion(
        levelNumber: Int,
        score: Int,
        coinsEarned: Int,
        starsEarned: Int
    ) {
        ensureInitialized()
        val clampedLevel = levelNumber.coerceIn(1, LevelCatalog.TOTAL_LEVELS)
        val clampedStars = starsEarned.coerceIn(1, 3)

        val existingLevel = dao.getLevelOnce(clampedLevel)
            ?: LevelProgressEntity(levelNumber = clampedLevel, unlocked = true)
        dao.upsertLevel(
            existingLevel.copy(
                unlocked = true,
                completed = true,
                stars = maxOf(existingLevel.stars, clampedStars),
                bestScore = maxOf(existingLevel.bestScore, score)
            )
        )

        val nextLevel = if (clampedLevel < LevelCatalog.TOTAL_LEVELS) clampedLevel + 1 else clampedLevel
        if (clampedLevel < LevelCatalog.TOTAL_LEVELS) {
            val nextEntity = dao.getLevelOnce(nextLevel)
            if (nextEntity == null || !nextEntity.unlocked) {
                dao.upsertLevel(
                    (nextEntity ?: LevelProgressEntity(levelNumber = nextLevel)).copy(unlocked = true)
                )
            }
        }

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val newHighestUnlocked = maxOf(profile.highestUnlockedLevel, nextLevel)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + coinsEarned.coerceAtLeast(0),
                totalScore = profile.totalScore + score.coerceAtLeast(0),
                highScore = maxOf(profile.highScore, score),
                highestUnlockedLevel = newHighestUnlocked,
                currentLevel = nextLevel
            )
        )
    }

    suspend fun selectCurrentLevel(levelNumber: Int) {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val clamped = levelNumber.coerceIn(1, LevelCatalog.TOTAL_LEVELS)
        dao.upsertProfile(profile.copy(currentLevel = clamped))
    }

    suspend fun purchaseOrEquipSkin(skin: RunnerSkin): Boolean {
        ensureInitialized()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val owned = profile.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (owned.contains(skin.id)) {
            dao.upsertProfile(profile.copy(selectedSkinId = skin.id))
            return true
        }
        if (profile.coins >= skin.priceCoins) {
            owned.add(skin.id)
            dao.upsertProfile(
                profile.copy(
                    coins = profile.coins - skin.priceCoins,
                    selectedSkinId = skin.id,
                    unlockedSkinsCsv = owned.joinToString(",")
                )
            )
            return true
        }
        return false
    }

    suspend fun resetAllProgress() {
        dao.clearAllLevels()
        dao.clearProfile()
        ensureInitialized()
    }

    suspend fun setSoundEnabled(enabled: Boolean) = settingsStore.setSoundEnabled(enabled)
    suspend fun setMusicEnabled(enabled: Boolean) = settingsStore.setMusicEnabled(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = settingsStore.setVibrationEnabled(enabled)
    suspend fun setOnScreenControls(enabled: Boolean) = settingsStore.setOnScreenControls(enabled)
    suspend fun setLanguageCode(code: String) = settingsStore.setLanguageCode(code)
}
