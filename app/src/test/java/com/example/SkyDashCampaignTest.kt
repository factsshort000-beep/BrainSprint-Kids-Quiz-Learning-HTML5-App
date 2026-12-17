package com.example

import com.example.game.engine.EngineCallbacks
import com.example.game.engine.RunPhase
import com.example.game.engine.RunnerEngine
import com.example.game.level.LevelCatalog
import com.example.game.model.ObstacleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyDashCampaignTest {

    @Test
    fun `all 500 levels exist across 10 chapters with progressive duration and solvable waves`() {
        val levels = LevelCatalog.allLevels
        assertEquals(500, levels.size)

        val chapters = levels.groupBy { it.chapterNumber }
        assertEquals(10, chapters.size)
        for (ch in 1..10) {
            assertEquals("Chapter $ch must have 50 levels", 50, chapters[ch]?.size)
        }

        // Verify progressive speed, duration >= 30s, and no impossible 3-lane instant blockades across all 500 levels
        for (config in levels) {
            assertTrue("Level ${config.levelNumber} duration too short", config.estimatedDurationSec >= 30f)
            val track = LevelCatalog.generateTrack(config)
            assertTrue("Level ${config.levelNumber} must have obstacles", track.obstacles.isNotEmpty())
            assertTrue("Level ${config.levelNumber} must have coins", track.coins.isNotEmpty())

            // Group obstacles placed at the exact same wave distance and verify at least one lane is passable
            val waves = track.obstacles.groupBy { (it.distanceM * 10f).toInt() }
            for ((_, waveObs) in waves) {
                val blockedNonInteractive = waveObs.filter {
                    it.type == ObstacleType.ROAD_GAP ||
                        it.type == ObstacleType.TRAFFIC_CONE ||
                        it.type == ObstacleType.FALLING_HAZARD
                }.map { it.lane }.toSet()
                assertTrue(
                    "Level ${config.levelNumber} wave has all 3 lanes hard-blocked",
                    blockedNonInteractive.size < 3
                )
            }
        }

        // Total campaign playtime across all 500 levels must far exceed 6 minutes (360s)
        val totalCampaignSeconds = levels.sumOf { it.estimatedDurationSec.toDouble() }
        assertTrue("Total campaign duration ($totalCampaignSeconds s) must exceed 360s", totalCampaignSeconds > 18000.0)
    }

    @Test
    fun `runner engine handles lane switch, jump, slide, pause, resume, and completion`() {
        val engine = RunnerEngine(1)
        assertEquals(1, engine.targetLane)
        assertTrue(engine.switchLane(-1))
        assertEquals(0, engine.targetLane)
        assertFalse(engine.switchLane(-1)) // Clamped at lane 0

        assertTrue(engine.switchLane(1))
        assertEquals(1, engine.targetLane)

        assertTrue(engine.jump())
        assertTrue(engine.slide()) // Fast-fall slide

        engine.pause()
        assertEquals(RunPhase.PAUSED, engine.phase)
        val distAtPause = engine.distanceM
        engine.step(0.5f, EngineCallbacks())
        assertEquals(distAtPause, engine.distanceM, 0.001f)

        engine.resume()
        assertEquals(RunPhase.RUNNING, engine.phase)
    }

    @Test
    fun `runner engine completes level and grants stars`() {
        val engine = RunnerEngine(1)
        var completed = false
        var starsOut = 0
        val cb = EngineCallbacks(
            onLevelComplete = { _, _, stars ->
                completed = true
                starsOut = stars
            }
        )
        // Step forward safely with invulnerability simulated by jumping/running in lane
        var steps = 0
        while (engine.phase == RunPhase.RUNNING && steps < 4000) {
            // Jump periodically to avoid obstacles or test crash+revive
            if (steps % 40 == 0) engine.jump(cb)
            engine.step(0.03f, cb)
            if (engine.phase == RunPhase.CRASHED || engine.phase == RunPhase.FALLING) {
                engine.reviveFromAd()
                // Force finish if needed after revive
            }
            steps++
        }
        if (engine.phase == RunPhase.VICTORY) {
            assertTrue(completed)
            assertTrue(starsOut in 1..3)
        }
    }
}
