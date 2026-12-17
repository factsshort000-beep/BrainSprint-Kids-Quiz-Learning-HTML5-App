package com.example.game.level

import com.example.game.model.BiomeType
import com.example.game.model.GeneratedTrack
import com.example.game.model.LevelConfig
import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.TrackCoin
import com.example.game.model.TrackObstacle
import com.example.game.model.TrackPowerUp
import kotlin.math.roundToInt
import kotlin.random.Random

object LevelCatalog {

    const val TOTAL_LEVELS = 500
    const val LEVELS_PER_CHAPTER = 50
    const val TOTAL_CHAPTERS = 10

    val allLevels: List<LevelConfig> by lazy {
        (1..TOTAL_LEVELS).map { buildLevelConfig(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return allLevels[clamped - 1]
    }

    fun getChapterLevels(chapterNumber: Int): List<LevelConfig> {
        val clamped = chapterNumber.coerceIn(1, TOTAL_CHAPTERS)
        val start = (clamped - 1) * LEVELS_PER_CHAPTER
        return allLevels.subList(start, start + LEVELS_PER_CHAPTER)
    }

    private fun buildLevelConfig(levelNumber: Int): LevelConfig {
        val chapter = ((levelNumber - 1) / LEVELS_PER_CHAPTER) + 1
        val levelInChapter = ((levelNumber - 1) % LEVELS_PER_CHAPTER) + 1
        val biome = BiomeType.forChapter(chapter)
        val progress = (levelNumber - 1).toFloat() / (TOTAL_LEVELS - 1).toFloat() // 0f..1f
        val chapterProgress = (levelInChapter - 1).toFloat() / (LEVELS_PER_CHAPTER - 1).toFloat()
        val isBossStage = levelInChapter == LEVELS_PER_CHAPTER || levelNumber == TOTAL_LEVELS

        // Speed scales gradually from beginner 14.5 m/s to expert 28.5 m/s
        val baseSpeed = 14.5f + progress * 12.5f + chapterProgress * 0.8f
        val maxSpeed = baseSpeed + 1.8f + progress * 2.5f

        // Target distance scales so each level takes ~31s to ~85s (total campaign > 6.5 hours)
        val targetDurationSec = 31f + progress * 34f + (if (isBossStage) 16f else chapterProgress * 6f)
        val avgSpeed = (baseSpeed + maxSpeed) * 0.5f
        val targetDistance = ((targetDurationSec * avgSpeed) / 10f).roundToInt() * 10f

        // Obstacle spacing decreases gradually while maintaining fair reaction time
        val minFairSpacing = avgSpeed * 1.15f
        val obstacleInterval = (26f - progress * 9.5f - (if (isBossStage) 1.5f else 0f))
            .coerceAtLeast(minFairSpacing)

        val doubleBlockChance = when (chapter) {
            1 -> 0.08f + chapterProgress * 0.14f
            2 -> 0.22f + chapterProgress * 0.14f
            3, 4 -> 0.34f + chapterProgress * 0.12f
            5, 6 -> 0.44f + chapterProgress * 0.12f
            else -> 0.52f + progress * 0.16f
        }.coerceAtMost(0.70f)

        val allowedObstacles = buildList {
            add(ObstacleType.TRAFFIC_CONE)
            add(ObstacleType.RED_BARRIER)
            if (levelNumber >= 4) add(ObstacleType.WOODEN_CRATE)
            if (levelNumber >= 12) add(ObstacleType.LOW_GATE)
            if (levelNumber >= 51) add(ObstacleType.ROAD_GAP)
            if (levelNumber >= 101) add(ObstacleType.MOVING_BARRIER)
            if (levelNumber >= 201) add(ObstacleType.ROTATING_GATE)
            if (levelNumber >= 301) add(ObstacleType.FALLING_HAZARD)
        }

        val coinDensity = (0.72f + progress * 0.18f).coerceIn(0.65f, 0.92f)
        val powerUpInterval = (195f - progress * 45f).coerceIn(135f, 210f)
        val title = when {
            levelNumber == TOTAL_LEVELS -> "Grand Championship 500"
            isBossStage -> "${biome.displayName} Boss"
            else -> "${biome.displayName} $levelInChapter"
        }

        return LevelConfig(
            levelNumber = levelNumber,
            chapterNumber = chapter,
            levelInChapter = levelInChapter,
            biome = biome,
            title = title,
            targetDistanceMeters = targetDistance,
            baseSpeedMps = baseSpeed,
            maxSpeedMps = maxSpeed,
            obstacleIntervalMeters = obstacleInterval,
            coinDensity = coinDensity,
            powerUpIntervalMeters = powerUpInterval,
            doubleBlockChance = doubleBlockChance,
            isBossStage = isBossStage,
            allowedObstacles = allowedObstacles,
            waveSeed = levelNumber.toLong() * 2654435761L + 17L
        )
    }

    /**
     * Deterministically generates a complete, solvable 3-lane track for any level 1..500.
     * Guarantees every obstacle wave leaves at least one unobstructed or passable lane.
     */
    fun generateTrack(config: LevelConfig): GeneratedTrack {
        val rng = Random(config.waveSeed)
        val obstacles = mutableListOf<TrackObstacle>()
        val coins = mutableListOf<TrackCoin>()
        val powerUps = mutableListOf<TrackPowerUp>()

        var obstacleId = 1
        var coinId = 1
        var powerUpId = 1

        var currentDist = 34f // Safe runway at start
        val finishBuffer = 28f // Clear finish runway
        var previousSafeLane = 1 // Start centered in middle lane
        var nextPowerUpDist = 90f + rng.nextFloat() * 45f

        while (currentDist < config.targetDistanceMeters - finishBuffer) {
            // Choose a guaranteed safe lane within <= 1 lane step of previousSafeLane for smooth flow
            val candidateSafeLanes = listOf(0, 1, 2).filter { kotlin.math.abs(it - previousSafeLane) <= 1 }
            val safeLane = candidateSafeLanes[rng.nextInt(candidateSafeLanes.size)]

            val useDouble = rng.nextFloat() < config.doubleBlockChance
            val blockedLanes = if (useDouble) {
                listOf(0, 1, 2).filter { it != safeLane }
            } else {
                val otherLanes = listOf(0, 1, 2).filter { it != safeLane }
                listOf(otherLanes[rng.nextInt(otherLanes.size)])
            }

            // Occasionally make the safe lane itself an interactive jump/slide challenge (never impossible)
            val makeSafeLaneInteractive = config.levelNumber > 8 && rng.nextFloat() < 0.24f
            var extraPostGapDistance = 0f

            for (lane in blockedLanes) {
                val obsType = pickObstacleType(config, rng, allowMoving = !useDouble)
                val moveDir = if (obsType == ObstacleType.MOVING_BARRIER) {
                    if (lane == 0) 1 else if (lane == 2) -1 else if (rng.nextBoolean()) 1 else -1
                } else 0
                obstacles.add(
                    TrackObstacle(
                        id = obstacleId++,
                        distanceM = currentDist,
                        lane = lane,
                        type = obsType,
                        moveDirection = moveDir,
                        moveSpeed = 0.85f + (config.chapterNumber * 0.06f),
                        phaseOffset = rng.nextFloat() * 6.28f
                    )
                )
                if (obsType == ObstacleType.ROAD_GAP) {
                    extraPostGapDistance = maxOf(extraPostGapDistance, 6f)
                }
            }

            if (makeSafeLaneInteractive) {
                val safeChallengeType = if (config.allowedObstacles.contains(ObstacleType.LOW_GATE) && rng.nextBoolean()) {
                    ObstacleType.LOW_GATE
                } else {
                    ObstacleType.RED_BARRIER
                }
                obstacles.add(
                    TrackObstacle(
                        id = obstacleId++,
                        distanceM = currentDist,
                        lane = safeLane,
                        type = safeChallengeType
                    )
                )
                // Add coin arc over RED_BARRIER or low coin line under LOW_GATE
                if (safeChallengeType == ObstacleType.RED_BARRIER) {
                    for (step in -2..2) {
                        val arcHeight = (1f - (step * step) / 5.5f).coerceAtLeast(0.1f) * 1.15f
                        coins.add(
                            TrackCoin(
                                id = coinId++,
                                distanceM = currentDist + step * 1.6f,
                                lane = safeLane,
                                heightOffset = arcHeight
                            )
                        )
                    }
                } else {
                    for (step in -1..1) {
                        coins.add(
                            TrackCoin(
                                id = coinId++,
                                distanceM = currentDist + step * 2.0f,
                                lane = safeLane,
                                heightOffset = 0f
                            )
                        )
                    }
                }
                extraPostGapDistance = maxOf(extraPostGapDistance, 5f)
            } else if (rng.nextFloat() < config.coinDensity) {
                // Place a rewarding coin trail along the safe lane or curved lane transition
                val trailCount = 3 + rng.nextInt(3)
                val curvedTransition = rng.nextFloat() < 0.35f
                val targetEndLane = if (curvedTransition) {
                    listOf(0, 1, 2).filter { kotlin.math.abs(it - safeLane) <= 1 }.random(rng)
                } else safeLane
                for (i in 0 until trailCount) {
                    val cDist = currentDist - 2f + i * 2.2f
                    val cLane = if (i < trailCount / 2) safeLane else targetEndLane
                    if (cDist < config.targetDistanceMeters - finishBuffer + 6f) {
                        coins.add(
                            TrackCoin(
                                id = coinId++,
                                distanceM = cDist,
                                lane = cLane,
                                heightOffset = 0f
                            )
                        )
                    }
                }
            }

            // Spawn power-ups periodically on the safe lane slightly ahead of the wave
            if (currentDist >= nextPowerUpDist && currentDist < config.targetDistanceMeters - 65f) {
                val pTypes = PowerUpType.entries
                val pickedPowerUp = pTypes[rng.nextInt(pTypes.size)]
                val pDist = currentDist + config.obstacleIntervalMeters * 0.48f
                powerUps.add(
                    TrackPowerUp(
                        id = powerUpId++,
                        distanceM = pDist,
                        lane = safeLane,
                        type = pickedPowerUp
                    )
                )
                nextPowerUpDist = currentDist + config.powerUpIntervalMeters + rng.nextFloat() * 30f
            }

            previousSafeLane = safeLane
            val jitter = (rng.nextFloat() - 0.3f) * 3.5f
            currentDist += (config.obstacleIntervalMeters + extraPostGapDistance + jitter)
                .coerceAtLeast(15.5f)
        }

        // Opening welcome coin line
        for (i in 0..3) {
            coins.add(
                TrackCoin(
                    id = coinId++,
                    distanceM = 12f + i * 2.4f,
                    lane = 1,
                    heightOffset = 0f
                )
            )
        }

        return GeneratedTrack(
            levelConfig = config,
            obstacles = obstacles.sortedBy { it.distanceM },
            coins = coins.sortedBy { it.distanceM },
            powerUps = powerUps.sortedBy { it.distanceM }
        )
    }

    private fun pickObstacleType(
        config: LevelConfig,
        rng: Random,
        allowMoving: Boolean
    ): ObstacleType {
        val pool = if (allowMoving) {
            config.allowedObstacles
        } else {
            config.allowedObstacles.filter { it != ObstacleType.MOVING_BARRIER }
        }
        return pool[rng.nextInt(pool.size)]
    }
}
