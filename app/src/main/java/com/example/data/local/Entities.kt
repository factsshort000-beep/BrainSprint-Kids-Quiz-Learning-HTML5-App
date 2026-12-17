package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.game.model.RunnerSkin

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 0,
    val totalScore: Long = 0L,
    val highScore: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val currentLevel: Int = 1,
    val selectedSkinId: String = RunnerSkin.AERO_STRIKER.id,
    val unlockedSkinsCsv: String = RunnerSkin.AERO_STRIKER.id
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val unlocked: Boolean = false,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestScore: Int = 0
)
