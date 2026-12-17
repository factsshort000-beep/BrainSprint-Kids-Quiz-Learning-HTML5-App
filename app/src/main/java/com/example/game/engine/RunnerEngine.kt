package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.level.LevelCatalog
import com.example.game.model.GeneratedTrack
import com.example.game.model.LevelConfig
import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.TrackCoin
import com.example.game.model.TrackObstacle
import com.example.game.model.TrackPowerUp
import kotlin.math.abs
import kotlin.math.sin

enum class RunPhase {
    RUNNING,
    PAUSED,
    CRASHED,
    FALLING,
    VICTORY
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val size: Float
)

data class EngineCallbacks(
    val onCoinCollected: (amount: Int) -> Unit = {},
    val onPowerUpCollected: (type: PowerUpType) -> Unit = {},
    val onJump: () -> Unit = {},
    val onSlide: () -> Unit = {},
    val onShieldAbsorb: () -> Unit = {},
    val onCrash: () -> Unit = {},
    val onLevelComplete: (score: Int, coinsEarned: Int, stars: Int) -> Unit = { _, _, _ -> }
)

class RunnerEngine(
    levelNumber: Int
) {
    val levelConfig: LevelConfig = LevelCatalog.getLevel(levelNumber)
    val track: GeneratedTrack = LevelCatalog.generateTrack(levelConfig)

    var phase: RunPhase = RunPhase.RUNNING
        private set

    // Player lateral state: lane 0 (left), 1 (center), 2 (right)
    var targetLane: Int = 1
        private set
    var visualLaneOffset: Float = 0f // -1f..1f
        private set

    // Player vertical physics
    var playerY: Float = 0f
        private set
    private var verticalVelocity: Float = 0f
    var slideTimer: Float = 0f
        private set
    var invulnerableTimer: Float = 0f
        private set
    var fallDepth: Float = 0f
        private set

    // Progression & stats
    var distanceM: Float = 0f
        private set
    var speedMps: Float = levelConfig.baseSpeedMps
        private set
    var runScore: Int = 0
        private set
    var coinsEarned: Int = 0
        private set
    var dodgedObstacles: Int = 0
        private set
    var elapsedSec: Float = 0f
        private set
    var reviveUsed: Boolean = false
        private set

    // Power-up timers
    var magnetTimer: Float = 0f
        private set
    var shieldTimer: Float = 0f
        private set
    var doubleCoinsTimer: Float = 0f
        private set
    var speedBoostTimer: Float = 0f
        private set

    // Collected / resolved entity IDs
    val collectedCoinIds = HashSet<Int>()
    val collectedPowerUpIds = HashSet<Int>()
    val clearedObstacleIds = HashSet<Int>()
    val dodgedObstacleIds = HashSet<Int>()

    // Visual effects
    var screenShake: Float = 0f
        private set
    var runCycle: Float = 0f
        private set
    val particles = ArrayList<Particle>(64)

    val progressFraction: Float
        get() = (distanceM / levelConfig.targetDistanceMeters).coerceIn(0f, 1f)

    val isJumping: Boolean
        get() = playerY > 0.03f

    val isSliding: Boolean
        get() = slideTimer > 0f && playerY <= 0.05f

    val hasShield: Boolean
        get() = shieldTimer > 0f

    fun switchLane(delta: Int): Boolean {
        if (phase != RunPhase.RUNNING) return false
        val next = (targetLane + delta).coerceIn(0, 2)
        if (next == targetLane) return false
        targetLane = next
        return true
    }

    fun jump(callbacks: EngineCallbacks? = null): Boolean {
        if (phase != RunPhase.RUNNING) return false
        if (playerY <= 0.06f) {
            verticalVelocity = 12.2f
            slideTimer = 0f
            callbacks?.onJump?.invoke()
            return true
        }
        return false
    }

    fun slide(callbacks: EngineCallbacks? = null): Boolean {
        if (phase != RunPhase.RUNNING) return false
        if (playerY > 0.08f) {
            // Fast-fall slam into slide!
            verticalVelocity = -22f
            slideTimer = 0.62f
            callbacks?.onSlide?.invoke()
            return true
        } else if (slideTimer <= 0.15f) {
            slideTimer = 0.65f
            callbacks?.onSlide?.invoke()
            return true
        }
        return false
    }

    fun pause() {
        if (phase == RunPhase.RUNNING) {
            phase = RunPhase.PAUSED
        }
    }

    fun resume() {
        if (phase == RunPhase.PAUSED) {
            phase = RunPhase.RUNNING
        }
    }

    fun reviveFromAd() {
        if (reviveUsed) return
        if (phase != RunPhase.CRASHED && phase != RunPhase.FALLING) return
        reviveUsed = true
        phase = RunPhase.RUNNING
        playerY = 0f
        verticalVelocity = 0f
        slideTimer = 0f
        fallDepth = 0f
        invulnerableTimer = 2.6f
        // Safely clear obstacles right around & immediately ahead of player
        for (obs in track.obstacles) {
            if (obs.distanceM in (distanceM - 4f)..(distanceM + 20f)) {
                clearedObstacleIds.add(obs.id)
            }
        }
        spawnBurst(0.5f, 0.72f, Color(0xFF63E6BE), 16)
    }

    fun step(rawDt: Float, callbacks: EngineCallbacks) {
        val dt = rawDt.coerceIn(0.001f, 0.045f)

        // Animate particles even during crash/victory
        updateParticles(dt)
        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 3.5f).coerceAtLeast(0f)
        }

        if (phase == RunPhase.FALLING) {
            fallDepth = (fallDepth + dt * 2.4f).coerceAtMost(1.8f)
            if (fallDepth >= 1.15f) {
                phase = RunPhase.CRASHED
            }
            return
        }

        if (phase != RunPhase.RUNNING) {
            if (phase == RunPhase.VICTORY) {
                runCycle += dt * 7f
            }
            return
        }

        elapsedSec += dt

        // Power-up countdowns
        if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
        if (shieldTimer > 0f) shieldTimer = (shieldTimer - dt).coerceAtLeast(0f)
        if (doubleCoinsTimer > 0f) doubleCoinsTimer = (doubleCoinsTimer - dt).coerceAtLeast(0f)
        if (speedBoostTimer > 0f) speedBoostTimer = (speedBoostTimer - dt).coerceAtLeast(0f)
        if (invulnerableTimer > 0f) invulnerableTimer = (invulnerableTimer - dt).coerceAtLeast(0f)
        if (slideTimer > 0f) slideTimer = (slideTimer - dt).coerceAtLeast(0f)

        // Smooth speed ramp + controlled boost
        val baseCurveSpeed = levelConfig.baseSpeedMps +
            (levelConfig.maxSpeedMps - levelConfig.baseSpeedMps) * progressFraction
        val boostMultiplier = if (speedBoostTimer > 0f) 1.32f else 1f
        speedMps = baseCurveSpeed * boostMultiplier

        val prevDistance = distanceM
        distanceM += speedMps * dt
        runCycle += dt * (speedMps * 0.72f)
        runScore += ((speedMps * dt) * 4.5f).toInt().coerceAtLeast(1)

        // Smooth lane interpolation
        val targetOffset = (targetLane - 1).toFloat()
        val laneDiff = targetOffset - visualLaneOffset
        visualLaneOffset += laneDiff * (dt * 14f).coerceAtMost(1f)

        // Vertical jump physics
        if (playerY > 0f || verticalVelocity > 0f) {
            playerY += verticalVelocity * dt
            verticalVelocity -= 33f * dt
            if (playerY <= 0f) {
                playerY = 0f
                verticalVelocity = 0f
            }
        }

        // Check coin pickups (including Magnet pull)
        checkCoins(prevDistance, callbacks)

        // Check power-up pickups
        checkPowerUps(prevDistance, callbacks)

        // Check obstacles & road gaps
        checkObstacles(prevDistance, callbacks)

        // Check level completion!
        if (phase == RunPhase.RUNNING && distanceM >= levelConfig.targetDistanceMeters) {
            distanceM = levelConfig.targetDistanceMeters
            phase = RunPhase.VICTORY
            val completionBonus = 250 + levelConfig.levelNumber * 5
            runScore += completionBonus
            val stars = computeEarnedStars()
            spawnBurst(0.5f, 0.55f, Color(0xFFFFD166), 26)
            callbacks.onLevelComplete(runScore, coinsEarned, stars)
        }
    }

    fun getObstacleEffectiveLaneOffset(obs: TrackObstacle): Float {
        if (obs.type != ObstacleType.MOVING_BARRIER) {
            return (obs.lane - 1).toFloat()
        }
        val osc = sin(elapsedSec * obs.moveSpeed * 2.2f + obs.phaseOffset)
        return osc.coerceIn(-1f, 1f)
    }

    fun isRotatingGateHighMode(obs: TrackObstacle): Boolean {
        val cycle = ((elapsedSec * 1.4f + obs.phaseOffset) % 2f)
        return cycle < 1f
    }

    private fun checkCoins(prevDist: Float, callbacks: EngineCallbacks) {
        val magnetActive = magnetTimer > 0f
        val pickupWindowBack = prevDist - 1.2f
        val pickupWindowFront = distanceM + if (magnetActive) 5.5f else 1.4f

        for (coin in track.coins) {
            if (coin.id in collectedCoinIds) continue
            if (coin.distanceM > pickupWindowFront) break
            if (coin.distanceM < pickupWindowBack) continue

            val coinLaneOffset = (coin.lane - 1).toFloat()
            val laneDelta = abs(coinLaneOffset - visualLaneOffset)
            val heightDelta = abs(coin.heightOffset - playerY)

            val hit = if (magnetActive) {
                laneDelta <= 2.2f && heightDelta <= 1.8f
            } else {
                laneDelta <= 0.45f && heightDelta <= 0.72f
            }

            if (hit) {
                collectedCoinIds.add(coin.id)
                val value = if (doubleCoinsTimer > 0f) 2 else 1
                coinsEarned += value
                runScore += value * 25
                spawnBurst(0.5f + visualLaneOffset * 0.14f, 0.70f, Color(0xFFFFD166), 6)
                callbacks.onCoinCollected(value)
            }
        }
    }

    private fun checkPowerUps(prevDist: Float, callbacks: EngineCallbacks) {
        for (pu in track.powerUps) {
            if (pu.id in collectedPowerUpIds) continue
            if (pu.distanceM > distanceM + 1.3f) break
            if (pu.distanceM < prevDist - 1.0f) continue

            val laneDelta = abs((pu.lane - 1).toFloat() - visualLaneOffset)
            if (laneDelta <= 0.52f && playerY <= 1.15f) {
                collectedPowerUpIds.add(pu.id)
                when (pu.type) {
                    PowerUpType.MAGNET -> magnetTimer = pu.type.durationSec
                    PowerUpType.SHIELD -> shieldTimer = pu.type.durationSec
                    PowerUpType.DOUBLE_COINS -> doubleCoinsTimer = pu.type.durationSec
                    PowerUpType.SPEED_BOOST -> {
                        speedBoostTimer = pu.type.durationSec
                        invulnerableTimer = maxOf(invulnerableTimer, pu.type.durationSec + 0.6f)
                    }
                }
                runScore += 100
                spawnBurst(0.5f + visualLaneOffset * 0.14f, 0.68f, pu.type.color, 14)
                callbacks.onPowerUpCollected(pu.type)
            }
        }
    }

    private fun checkObstacles(prevDist: Float, callbacks: EngineCallbacks) {
        for (obs in track.obstacles) {
            if (obs.id in clearedObstacleIds) continue
            if (obs.distanceM > distanceM + 1.1f) break

            if (obs.distanceM < prevDist - 1.2f) {
                if (obs.id !in dodgedObstacleIds) {
                    dodgedObstacleIds.add(obs.id)
                    dodgedObstacles++
                    runScore += 35
                }
                continue
            }

            // Check horizontal overlap in lane units
            val obsLaneOffset = getObstacleEffectiveLaneOffset(obs)
            val laneDelta = abs(obsLaneOffset - visualLaneOffset)
            if (laneDelta > 0.42f) continue

            // Check vertical/action clearance by obstacle type
            val cleared = when (obs.type) {
                ObstacleType.RED_BARRIER,
                ObstacleType.WOODEN_CRATE,
                ObstacleType.TRAFFIC_CONE,
                ObstacleType.MOVING_BARRIER -> playerY >= 0.72f
                ObstacleType.LOW_GATE -> isSliding || playerY >= 1.45f
                ObstacleType.ROAD_GAP -> playerY >= 0.25f
                ObstacleType.ROTATING_GATE -> {
                    if (isRotatingGateHighMode(obs)) isSliding else playerY >= 0.72f
                }
                ObstacleType.FALLING_HAZARD -> playerY >= 0.80f
            }

            if (cleared) continue

            // Invulnerable or Turbo Speed Boost smashes safely through!
            if (invulnerableTimer > 0f || speedBoostTimer > 0f) {
                clearedObstacleIds.add(obs.id)
                dodgedObstacles++
                runScore += 50
                spawnBurst(0.5f + visualLaneOffset * 0.14f, 0.74f, Color(0xFF42D9F5), 10)
                continue
            }

            // Shield absorbs one collision!
            if (shieldTimer > 0f && obs.type != ObstacleType.ROAD_GAP) {
                shieldTimer = 0f
                invulnerableTimer = 1.8f
                clearedObstacleIds.add(obs.id)
                screenShake = 0.6f
                spawnBurst(0.5f + visualLaneOffset * 0.14f, 0.74f, Color(0xFF63E6BE), 18)
                callbacks.onShieldAbsorb()
                continue
            }

            // Genuine collision or gap fall!
            screenShake = 1.0f
            if (obs.type == ObstacleType.ROAD_GAP) {
                phase = RunPhase.FALLING
                fallDepth = 0.05f
            } else {
                phase = RunPhase.CRASHED
                spawnBurst(0.5f + visualLaneOffset * 0.14f, 0.74f, Color(0xFFF05B64), 22)
            }
            callbacks.onCrash()
            return
        }
    }

    fun computeEarnedStars(): Int {
        val totalCoins = track.coins.size.coerceAtLeast(1)
        val coinRatio = collectedCoinIds.size.toFloat() / totalCoins.toFloat()
        return when {
            coinRatio >= 0.62f && !reviveUsed -> 3
            coinRatio >= 0.30f -> 2
            else -> 1
        }
    }

    private fun spawnBurst(nx: Float, ny: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            if (particles.size >= 60) particles.removeAt(0)
            val angle = (i.toFloat() / count) * 6.283f
            val spd = 0.18f + (i % 4) * 0.09f
            particles.add(
                Particle(
                    x = nx,
                    y = ny,
                    vx = kotlin.math.cos(angle) * spd,
                    vy = kotlin.math.sin(angle) * spd - 0.15f,
                    life = 0.55f,
                    maxLife = 0.55f,
                    color = color,
                    size = 4f + (i % 3) * 2.5f
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val nextLife = p.life - dt
            if (nextLife <= 0f) {
                iter.remove()
            } else {
                val idx = particles.indexOf(p)
                if (idx >= 0) {
                    particles[idx] = p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy + 0.55f * dt,
                        life = nextLife
                    )
                }
            }
        }
    }
}
