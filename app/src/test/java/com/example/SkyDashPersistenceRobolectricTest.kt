package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameRepository
import com.example.data.local.SettingsDataStore
import com.example.data.local.SkyDashDatabase
import com.example.game.model.RunnerSkin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SkyDashPersistenceRobolectricTest {

    private lateinit var db: SkyDashDatabase
    private lateinit var repository: GameRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SkyDashDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GameRepository(db.skyDashDao(), SettingsDataStore(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `level completion saves coins, stars, and unlocks next level`() = runBlocking {
        repository.ensureInitialized()
        repository.recordLevelCompletion(levelNumber = 1, score = 1250, coinsEarned = 300, starsEarned = 3)

        val profile = repository.profileFlow.first()
        assertEquals(300, profile.coins)
        assertEquals(1250, profile.highScore)
        assertEquals(2, profile.highestUnlockedLevel)
        assertEquals(2, profile.currentLevel)

        val levels = repository.levelProgressMapFlow.first()
        assertTrue(levels[1]?.completed == true)
        assertEquals(3, levels[1]?.stars)
        assertTrue(levels[2]?.unlocked == true)

        // Purchase Solar Flare skin (250 coins)
        val bought = repository.purchaseOrEquipSkin(RunnerSkin.SOLAR_FLARE)
        assertTrue(bought)
        val updatedProfile = repository.profileFlow.first()
        assertEquals(50, updatedProfile.coins)
        assertEquals(RunnerSkin.SOLAR_FLARE.id, updatedProfile.selectedSkinId)

        // Reset progress clears back to level 1 and 0 coins
        repository.resetAllProgress()
        val resetProfile = repository.profileFlow.first()
        assertEquals(0, resetProfile.coins)
        assertEquals(1, resetProfile.highestUnlockedLevel)
        val resetLevels = repository.levelProgressMapFlow.first()
        assertFalse(resetLevels[1]?.completed == true)
    }
}
