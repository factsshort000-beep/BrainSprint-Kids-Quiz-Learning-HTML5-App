package com.example.game.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.game.engine.RunPhase
import com.example.game.engine.RunnerEngine
import com.example.game.model.BiomeType
import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.RunnerSkin
import com.example.game.model.TrackCoin
import com.example.game.model.TrackObstacle
import com.example.game.model.TrackPowerUp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun RunnerCanvas(
    engine: RunnerEngine,
    skin: RunnerSkin,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Compose redraws every frame smoothly
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        val w = size.width
        val h = size.height
        val biome = engine.levelConfig.biome

        // Subtle camera shake & lateral tilt
        val shakeX = if (engine.screenShake > 0f) {
            sin(engine.elapsedSec * 65f) * engine.screenShake * w * 0.012f
        } else 0f
        val shakeY = if (engine.screenShake > 0f) {
            cos(engine.elapsedSec * 52f) * engine.screenShake * h * 0.015f
        } else 0f

        val horizonY = h * 0.34f + shakeY
        val vanishX = w * 0.5f - engine.visualLaneOffset * w * 0.035f + shakeX
        val roadTopHalfW = w * 0.048f
        val roadBottomHalfW = w * 0.36f
        val playerZDist = 3.2f
        val viewRangeM = 74f

        // 1. Sky Gradient & Celestial Body
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(biome.skyTop, biome.skyHorizon),
                startY = 0f,
                endY = horizonY + 8f
            ),
            size = Size(w, horizonY + 12f)
        )
        drawCelestialAndClouds(biome, engine.distanceM, w, horizonY, vanishX)

        // 2. Parallax Distant & Near Mountain/Skyline Silhouettes
        drawParallaxMountains(biome, engine.distanceM, engine.visualLaneOffset, w, horizonY)

        // 3. Ground Plane & Perspective 3-Lane Track
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(biome.groundSide.copy(alpha = 0.92f), biome.groundSide),
                startY = horizonY,
                endY = h
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(w, h - horizonY)
        )
        drawPerspectiveRoad(
            biome = biome,
            distanceM = engine.distanceM,
            horizonY = horizonY,
            vanishX = vanishX,
            roadTopHalfW = roadTopHalfW,
            roadBottomHalfW = roadBottomHalfW,
            h = h
        )

        // 4. Side Scenery Props rushing past in perspective
        drawSideScenery(
            biome = biome,
            distanceM = engine.distanceM,
            horizonY = horizonY,
            vanishX = vanishX,
            roadTopHalfW = roadTopHalfW,
            roadBottomHalfW = roadBottomHalfW,
            h = h,
            viewRangeM = viewRangeM
        )

        // 5. Finish Line Banner when approaching target distance
        val finishRel = engine.levelConfig.targetDistanceMeters - engine.distanceM
        if (finishRel in -2f..viewRangeM) {
            val zNorm = ((finishRel + playerZDist) / viewRangeM).coerceIn(0.01f, 1.05f)
            drawFinishArch(zNorm, horizonY, vanishX, roadTopHalfW, roadBottomHalfW, h, biome)
        }

        // 6. Road Gaps drawn directly onto track surface before standing objects
        val visibleObstacles = engine.track.obstacles.filter { obs ->
            obs.id !in engine.clearedObstacleIds &&
                (obs.distanceM - engine.distanceM) in -2.5f..viewRangeM
        }.sortedByDescending { it.distanceM }

        for (obs in visibleObstacles) {
            if (obs.type == ObstacleType.ROAD_GAP) {
                val rel = obs.distanceM - engine.distanceM
                val zNorm = ((rel + playerZDist) / viewRangeM).coerceIn(0.01f, 1.0f)
                drawRoadGap(obs, zNorm, horizonY, vanishX, roadTopHalfW, roadBottomHalfW, h, biome)
            }
        }

        // 7. Collect & depth-sort Coins, PowerUps, and 3D Obstacles (far to near)
        val drawList = ArrayList<Pair<Float, () -> Unit>>(64)

        for (obs in visibleObstacles) {
            if (obs.type == ObstacleType.ROAD_GAP) continue
            val rel = obs.distanceM - engine.distanceM
            val zNorm = ((rel + playerZDist) / viewRangeM).coerceIn(0.01f, 1.0f)
            drawList.add(
                rel to {
                    drawObstacle(
                        obs = obs,
                        engine = engine,
                        zNorm = zNorm,
                        horizonY = horizonY,
                        vanishX = vanishX,
                        roadTopHalfW = roadTopHalfW,
                        roadBottomHalfW = roadBottomHalfW,
                        h = h
                    )
                }
            )
        }

        for (coin in engine.track.coins) {
            if (coin.id in engine.collectedCoinIds) continue
            val rel = coin.distanceM - engine.distanceM
            if (rel !in -1.5f..viewRangeM) continue
            val zNorm = ((rel + playerZDist) / viewRangeM).coerceIn(0.01f, 1.0f)
            drawList.add(
                rel to {
                    drawCoin(
                        coin = coin,
                        elapsed = engine.elapsedSec,
                        zNorm = zNorm,
                        horizonY = horizonY,
                        vanishX = vanishX,
                        roadTopHalfW = roadTopHalfW,
                        roadBottomHalfW = roadBottomHalfW,
                        h = h
                    )
                }
            )
        }

        for (pu in engine.track.powerUps) {
            if (pu.id in engine.collectedPowerUpIds) continue
            val rel = pu.distanceM - engine.distanceM
            if (rel !in -1.5f..viewRangeM) continue
            val zNorm = ((rel + playerZDist) / viewRangeM).coerceIn(0.01f, 1.0f)
            drawList.add(
                rel to {
                    drawPowerUp(
                        pu = pu,
                        elapsed = engine.elapsedSec,
                        zNorm = zNorm,
                        horizonY = horizonY,
                        vanishX = vanishX,
                        roadTopHalfW = roadTopHalfW,
                        roadBottomHalfW = roadBottomHalfW,
                        h = h
                    )
                }
            )
        }

        drawList.sortByDescending { it.first }
        for (item in drawList) {
            item.second.invoke()
        }

        // 8. Speed Boost / Turbo streak lines
        if (engine.speedBoostTimer > 0f && engine.phase == RunPhase.RUNNING) {
            drawTurboLines(engine.elapsedSec, w, h, horizonY, vanishX)
        }

        // 9. Player Character (centered in active gameplay zone)
        val playerZNorm = (playerZDist / viewRangeM).coerceIn(0.01f, 0.2f)
        drawPlayer(
            engine = engine,
            skin = skin,
            zNorm = playerZNorm,
            horizonY = horizonY,
            vanishX = vanishX,
            roadTopHalfW = roadTopHalfW,
            roadBottomHalfW = roadBottomHalfW,
            h = h
        )

        // 10. Foreground Particles (coin shine bursts, shield shatter, sparks)
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size * (0.5f + alpha * 0.6f),
                center = Offset(p.x * w, p.y * h)
            )
        }
    }
}

private fun projectY(zNorm: Float, horizonY: Float, h: Float): Float {
    // Nonlinear perspective mapping: 0f at horizon -> 1f at bottom
    val p = (1f - zNorm).coerceIn(0f, 1.1f).pow(1.9f)
    return horizonY + (h - horizonY) * p
}

private fun roadHalfWidthAt(
    zNorm: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float
): Float {
    val p = (1f - zNorm).coerceIn(0f, 1.1f).pow(1.9f)
    return roadTopHalfW + (roadBottomHalfW - roadTopHalfW) * p
}

private fun DrawScope.drawCelestialAndClouds(
    biome: BiomeType,
    distanceM: Float,
    w: Float,
    horizonY: Float,
    vanishX: Float
) {
    if (biome == BiomeType.SPACE_RUN || biome == BiomeType.NEON_CITY || biome == BiomeType.LAVA_ZONE) {
        for (i in 0..24) {
            val sx = ((i * 197 + 43) % 100) / 100f * w
            val sy = ((i * 89 + 17) % 85) / 100f * horizonY
            val twinkle = 0.35f + 0.5f * abs(sin(distanceM * 0.05f + i))
            drawCircle(Color.White.copy(alpha = twinkle), radius = (1.5f + (i % 3)), center = Offset(sx, sy))
        }
    }
    // Sun / Celestial planet glow
    val orbX = vanishX + w * 0.18f
    val orbY = horizonY * 0.44f
    val orbR = hSafeMin(size) * 0.09f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(biome.accentColor.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(orbX, orbY),
            radius = orbR * 2.5f
        ),
        radius = orbR * 2.5f,
        center = Offset(orbX, orbY)
    )
    drawCircle(
        color = lerp(biome.accentColor, Color.White, 0.35f),
        radius = orbR,
        center = Offset(orbX, orbY)
    )
    // Parallax clouds
    for (i in 0..4) {
        val drift = (distanceM * 0.8f + i * 240f) % (w + 260f)
        val cx = w + 130f - drift
        val cy = horizonY * (0.24f + (i % 3) * 0.18f)
        val cw = 90f + (i % 2) * 45f
        drawRoundRect(
            color = Color.White.copy(alpha = if (biome == BiomeType.SPACE_RUN) 0.07f else 0.18f),
            topLeft = Offset(cx, cy),
            size = Size(cw, 20f),
            cornerRadius = CornerRadius(10f, 10f)
        )
    }
}

private fun hSafeMin(size: Size): Float = minOf(size.width, size.height)

private fun DrawScope.drawParallaxMountains(
    biome: BiomeType,
    distanceM: Float,
    laneOffset: Float,
    w: Float,
    horizonY: Float
) {
    // Far layer
    val farShift = -laneOffset * w * 0.015f
    val farPath = Path().apply {
        moveTo(0f, horizonY + 4f)
        val peaks = 7
        for (i in 0..peaks) {
            val px = (i.toFloat() / peaks) * w + farShift
            val peakH = if (i % 2 == 0) horizonY * 0.42f else horizonY * 0.2f
            lineTo(px, horizonY - peakH)
        }
        lineTo(w, horizonY + 4f)
        close()
    }
    drawPath(farPath, color = biome.mountainFar)

    // Near layer (buildings for Neon City, spires/hills for others)
    val nearShift = -laneOffset * w * 0.025f - (distanceM * 0.35f) % 120f
    if (biome == BiomeType.NEON_CITY) {
        var bx = nearShift - 120f
        var idx = 0
        while (bx < w + 120f) {
            val bh = 38f + ((idx * 37) % 78)
            val bw = 44f + ((idx * 19) % 24)
            drawRect(
                color = biome.mountainNear,
                topLeft = Offset(bx, horizonY - bh),
                size = Size(bw, bh + 4f)
            )
            drawRect(
                color = biome.accentColor.copy(alpha = 0.45f),
                topLeft = Offset(bx + 6f, horizonY - bh + 8f),
                size = Size(bw - 12f, 4f)
            )
            bx += bw + 14f
            idx++
        }
    } else {
        val nearPath = Path().apply {
            moveTo(0f, horizonY + 4f)
            val count = 10
            for (i in 0..count) {
                val px = (i.toFloat() / count) * w + (nearShift * 0.15f)
                val py = horizonY - (18f + ((i * 41) % 52))
                lineTo(px, py)
            }
            lineTo(w, horizonY + 4f)
            close()
        }
        drawPath(nearPath, color = biome.mountainNear)
    }
}

private fun DrawScope.drawPerspectiveRoad(
    biome: BiomeType,
    distanceM: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float
) {
    // Road shadow & base trapezoid
    val roadPath = Path().apply {
        moveTo(vanishX - roadTopHalfW, horizonY)
        lineTo(vanishX + roadTopHalfW, horizonY)
        lineTo(vanishX + roadBottomHalfW, h)
        lineTo(vanishX - roadBottomHalfW, h)
        close()
    }
    drawPath(
        path = roadPath,
        brush = Brush.verticalGradient(
            colors = listOf(biome.trackSurface, biome.trackHighlight),
            startY = horizonY,
            endY = h
        )
    )

    // Side curbs
    val leftCurb = Path().apply {
        moveTo(vanishX - roadTopHalfW * 1.12f, horizonY)
        lineTo(vanishX - roadTopHalfW, horizonY)
        lineTo(vanishX - roadBottomHalfW, h)
        lineTo(vanishX - roadBottomHalfW * 1.09f, h)
        close()
    }
    val rightCurb = Path().apply {
        moveTo(vanishX + roadTopHalfW, horizonY)
        lineTo(vanishX + roadTopHalfW * 1.12f, horizonY)
        lineTo(vanishX + roadBottomHalfW * 1.09f, h)
        lineTo(vanishX + roadBottomHalfW, h)
        close()
    }
    drawPath(leftCurb, color = biome.curbColor)
    drawPath(rightCurb, color = biome.curbColor)

    // Moving horizontal perspective stripes & dashed lane separators
    val stripeSpacing = 6f
    val offsetM = distanceM % stripeSpacing
    var d = stripeSpacing - offsetM
    while (d < 74f) {
        val zNorm = (d / 74f).coerceIn(0.01f, 1f)
        val y = projectY(zNorm, horizonY, h)
        val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
        val scale = (1f - zNorm).coerceIn(0.08f, 1f)

        // Subtle cross-road floor grid marking
        drawLine(
            color = Color.White.copy(alpha = 0.09f * scale),
            start = Offset(vanishX - hw, y),
            end = Offset(vanishX + hw, y),
            strokeWidth = (2.5f * scale).coerceAtLeast(1f)
        )

        // Dashed lane separator ticks at -1/3 and +1/3 of road width
        val nextZ = ((d + 2.6f) / 74f).coerceIn(0.01f, 1f)
        val y2 = projectY(nextZ, horizonY, h)
        val hw2 = roadHalfWidthAt(nextZ, roadTopHalfW, roadBottomHalfW)
        for (div in listOf(-1f / 3f, 1f / 3f)) {
            drawLine(
                color = biome.laneLine.copy(alpha = 0.78f * scale),
                start = Offset(vanishX + hw * div, y),
                end = Offset(vanishX + hw2 * div, y2),
                strokeWidth = (4.5f * scale).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }
        d += stripeSpacing
    }
}

private fun DrawScope.drawSideScenery(
    biome: BiomeType,
    distanceM: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float,
    viewRangeM: Float
) {
    val propStep = 9f
    val startIdx = (distanceM / propStep).toInt()
    val endIdx = ((distanceM + viewRangeM) / propStep).toInt()
    for (idx in endIdx downTo startIdx) {
        val propDist = idx * propStep
        val rel = propDist - distanceM
        if (rel < -1f) continue
        val zNorm = ((rel + 3.2f) / viewRangeM).coerceIn(0.02f, 1f)
        val y = projectY(zNorm, horizonY, h)
        val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
        val scale = (1f - zNorm).pow(1.4f).coerceIn(0.08f, 1.1f)

        for (side in listOf(-1f, 1f)) {
            val px = vanishX + side * (hw * 1.38f + 22f * scale)
            when (biome) {
                BiomeType.GREEN_VALLEY, BiomeType.JUNGLE_RUINS -> {
                    val trunkH = 38f * scale
                    val canopyR = 26f * scale
                    drawRect(
                        color = Color(0xFF5D4037),
                        topLeft = Offset(px - 5f * scale, y - trunkH),
                        size = Size(10f * scale, trunkH)
                    )
                    drawCircle(
                        color = if (biome == BiomeType.GREEN_VALLEY) Color(0xFF34B86E) else Color(0xFF1D8A5A),
                        radius = canopyR,
                        center = Offset(px, y - trunkH - canopyR * 0.4f)
                    )
                }
                BiomeType.NEON_CITY, BiomeType.SPACE_RUN -> {
                    val postH = 62f * scale
                    drawRect(
                        color = Color(0xFF1B2E4D),
                        topLeft = Offset(px - 5f * scale, y - postH),
                        size = Size(10f * scale, postH)
                    )
                    drawCircle(
                        color = biome.accentColor,
                        radius = 10f * scale,
                        center = Offset(px, y - postH)
                    )
                }
                BiomeType.DESERT_HIGHWAY, BiomeType.SUNSET_CANYON -> {
                    val cH = 44f * scale
                    drawRoundRect(
                        color = Color(0xFF3B8C5E),
                        topLeft = Offset(px - 6f * scale, y - cH),
                        size = Size(12f * scale, cH),
                        cornerRadius = CornerRadius(6f * scale)
                    )
                }
                BiomeType.SNOW_MOUNTAIN, BiomeType.CLOUD_BRIDGES -> {
                    val treeH = 54f * scale
                    val p = Path().apply {
                        moveTo(px, y - treeH)
                        lineTo(px - 22f * scale, y)
                        lineTo(px + 22f * scale, y)
                        close()
                    }
                    drawPath(p, color = Color(0xFF356B8C))
                    val cap = Path().apply {
                        moveTo(px, y - treeH)
                        lineTo(px - 10f * scale, y - treeH * 0.55f)
                        lineTo(px + 10f * scale, y - treeH * 0.55f)
                        close()
                    }
                    drawPath(cap, color = Color.White)
                }
                BiomeType.LAVA_ZONE, BiomeType.SKY_TEMPLE -> {
                    val colH = 58f * scale
                    drawRect(
                        color = if (biome == BiomeType.LAVA_ZONE) Color(0xFF3B1A1F) else Color(0xFF4F5485),
                        topLeft = Offset(px - 9f * scale, y - colH),
                        size = Size(18f * scale, colH)
                    )
                    drawRect(
                        color = biome.accentColor,
                        topLeft = Offset(px - 12f * scale, y - colH),
                        size = Size(24f * scale, 8f * scale)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFinishArch(
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float,
    biome: BiomeType
) {
    val y = projectY(zNorm, horizonY, h)
    val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val scale = (1f - zNorm).pow(1.4f).coerceIn(0.15f, 1.2f)
    val archH = 120f * scale

    // Pillars
    drawRect(Color(0xFFFFD166), Offset(vanishX - hw - 10f * scale, y - archH), Size(14f * scale, archH))
    drawRect(Color(0xFFFFD166), Offset(vanishX + hw - 4f * scale, y - archH), Size(14f * scale, archH))

    // Checkered overhead banner
    val bannerH = 26f * scale
    drawRoundRect(
        color = biome.accentColor,
        topLeft = Offset(vanishX - hw - 10f * scale, y - archH - bannerH * 0.5f),
        size = Size(hw * 2 + 20f * scale, bannerH),
        cornerRadius = CornerRadius(6f * scale)
    )
    val cells = 12
    val cellW = (hw * 2f) / cells
    for (c in 0 until cells) {
        drawRect(
            color = if (c % 2 == 0) Color.White else Color(0xFF101A2B),
            topLeft = Offset(vanishX - hw + c * cellW, y - archH - bannerH * 0.3f),
            size = Size(cellW, bannerH * 0.6f)
        )
    }
}

private fun DrawScope.drawRoadGap(
    obs: TrackObstacle,
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float,
    biome: BiomeType
) {
    val zBack = (zNorm + 0.045f).coerceAtMost(1.0f)
    val yFront = projectY(zNorm, horizonY, h)
    val yBack = projectY(zBack, horizonY, h)
    val hwFront = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val hwBack = roadHalfWidthAt(zBack, roadTopHalfW, roadBottomHalfW)

    val laneNorm = (obs.lane - 1) * (2f / 3f)
    val laneHalf = 1f / 3f * 0.92f
    val gapPath = Path().apply {
        moveTo(vanishX + hwBack * (laneNorm - laneHalf), yBack)
        lineTo(vanishX + hwBack * (laneNorm + laneHalf), yBack)
        lineTo(vanishX + hwFront * (laneNorm + laneHalf), yFront)
        lineTo(vanishX + hwFront * (laneNorm - laneHalf), yFront)
        close()
    }
    val pitColor = if (biome == BiomeType.LAVA_ZONE) Color(0xFFFF5E3A) else Color(0xFF060B14)
    drawPath(gapPath, color = pitColor)
    drawPath(gapPath, color = Color(0xFFF05B64).copy(alpha = 0.7f), style = Stroke(width = 2.5f))
}

private fun DrawScope.drawObstacle(
    obs: TrackObstacle,
    engine: RunnerEngine,
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float
) {
    val y = projectY(zNorm, horizonY, h)
    val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val scale = (1f - zNorm).pow(1.6f).coerceIn(0.10f, 1.15f)
    val laneOffset = engine.getObstacleEffectiveLaneOffset(obs)
    val cx = vanishX + laneOffset * (hw * 0.66f)
    val laneW = hw * 0.52f

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(cx - laneW * 0.45f, y - 6f * scale),
        size = Size(laneW * 0.9f, 12f * scale)
    )

    when (obs.type) {
        ObstacleType.RED_BARRIER -> {
            val bh = 44f * scale
            drawRoundRect(
                color = Color(0xFFF05B64),
                topLeft = Offset(cx - laneW * 0.48f, y - bh),
                size = Size(laneW * 0.96f, bh),
                cornerRadius = CornerRadius(8f * scale)
            )
            // White warning stripes + jump chevron
            drawRect(
                color = Color.White,
                topLeft = Offset(cx - laneW * 0.42f, y - bh * 0.72f),
                size = Size(laneW * 0.84f, bh * 0.22f)
            )
            drawRoundRect(
                color = Color(0xFF101A2B),
                topLeft = Offset(cx - laneW * 0.48f, y - bh),
                size = Size(laneW * 0.96f, bh),
                cornerRadius = CornerRadius(8f * scale),
                style = Stroke(width = 2.5f * scale)
            )
        }
        ObstacleType.WOODEN_CRATE -> {
            val sizeBox = laneW * 0.88f
            val bh = sizeBox * 0.82f
            drawRoundRect(
                color = Color(0xFFD98A3C),
                topLeft = Offset(cx - sizeBox * 0.5f, y - bh),
                size = Size(sizeBox, bh),
                cornerRadius = CornerRadius(6f * scale)
            )
            drawRect(
                color = Color(0xFF8C4E1B),
                topLeft = Offset(cx - sizeBox * 0.42f, y - bh * 0.88f),
                size = Size(sizeBox * 0.84f, bh * 0.76f),
                style = Stroke(width = 3f * scale)
            )
            drawLine(
                color = Color(0xFF8C4E1B),
                start = Offset(cx - sizeBox * 0.4f, y - bh * 0.85f),
                end = Offset(cx + sizeBox * 0.4f, y - bh * 0.12f),
                strokeWidth = 3f * scale
            )
        }
        ObstacleType.TRAFFIC_CONE -> {
            val ch = 48f * scale
            val conePath = Path().apply {
                moveTo(cx, y - ch)
                lineTo(cx - laneW * 0.34f, y)
                lineTo(cx + laneW * 0.34f, y)
                close()
            }
            drawPath(conePath, color = Color(0xFFFF7A3D))
            drawRect(
                color = Color.White,
                topLeft = Offset(cx - laneW * 0.16f, y - ch * 0.55f),
                size = Size(laneW * 0.32f, ch * 0.18f)
            )
        }
        ObstacleType.LOW_GATE -> {
            // Overhead beam with open space underneath -> SLIDE!
            val totalH = 92f * scale
            val barH = 38f * scale
            // Side support poles
            drawRect(Color(0xFFA7B8D0), Offset(cx - laneW * 0.48f, y - totalH), Size(7f * scale, totalH))
            drawRect(Color(0xFFA7B8D0), Offset(cx + laneW * 0.48f - 7f * scale, y - totalH), Size(7f * scale, totalH))
            // Overhead warning gate
            drawRoundRect(
                color = Color(0xFF42D9F5),
                topLeft = Offset(cx - laneW * 0.52f, y - totalH),
                size = Size(laneW * 1.04f, barH),
                cornerRadius = CornerRadius(6f * scale)
            )
            drawRect(
                color = Color(0xFF101A2B),
                topLeft = Offset(cx - laneW * 0.42f, y - totalH + barH * 0.25f),
                size = Size(laneW * 0.84f, barH * 0.5f)
            )
            // Downward slide arrow indicator
            val arrowY = y - totalH + barH * 0.72f
            val arrow = Path().apply {
                moveTo(cx - 10f * scale, arrowY - 10f * scale)
                lineTo(cx + 10f * scale, arrowY - 10f * scale)
                lineTo(cx, arrowY + 2f * scale)
                close()
            }
            drawPath(arrow, color = Color(0xFFFFD166))
        }
        ObstacleType.MOVING_BARRIER -> {
            val bh = 48f * scale
            drawRoundRect(
                color = Color(0xFFF05B64),
                topLeft = Offset(cx - laneW * 0.45f, y - bh),
                size = Size(laneW * 0.9f, bh),
                cornerRadius = CornerRadius(10f * scale)
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = 9f * scale,
                center = Offset(cx, y - bh * 0.5f)
            )
        }
        ObstacleType.ROTATING_GATE -> {
            val highMode = engine.isRotatingGateHighMode(obs)
            val totalH = 92f * scale
            drawRect(Color(0xFFFFD166), Offset(cx - 5f * scale, y - totalH), Size(10f * scale, totalH))
            val barY = if (highMode) y - totalH else y - 44f * scale
            drawRoundRect(
                color = if (highMode) Color(0xFF42D9F5) else Color(0xFFF05B64),
                topLeft = Offset(cx - laneW * 0.5f, barY),
                size = Size(laneW, 38f * scale),
                cornerRadius = CornerRadius(8f * scale)
            )
        }
        ObstacleType.FALLING_HAZARD -> {
            val distAhead = (obs.distanceM - engine.distanceM).coerceAtLeast(0f)
            val dropFraction = (1f - (distAhead / 26f)).coerceIn(0f, 1f)
            val dropHeight = (1f - dropFraction) * 140f * scale
            // Pulsing landing ring
            drawOval(
                color = Color(0xFFF05B64).copy(alpha = 0.55f),
                topLeft = Offset(cx - laneW * 0.4f, y - 9f * scale),
                size = Size(laneW * 0.8f, 18f * scale),
                style = Stroke(width = 3f * scale)
            )
            // Meteor / boulder
            val radius = 22f * scale
            drawCircle(
                color = Color(0xFF7A353B),
                radius = radius,
                center = Offset(cx, y - radius - dropHeight)
            )
            drawCircle(
                color = Color(0xFFF05B64),
                radius = radius * 0.6f,
                center = Offset(cx - 4f * scale, y - radius - dropHeight - 4f * scale)
            )
        }
        ObstacleType.ROAD_GAP -> Unit
    }
}

private fun DrawScope.drawCoin(
    coin: TrackCoin,
    elapsed: Float,
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float
) {
    val yGround = projectY(zNorm, horizonY, h)
    val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val scale = (1f - zNorm).pow(1.5f).coerceIn(0.10f, 1.1f)
    val cx = vanishX + (coin.lane - 1) * (hw * 0.66f)
    val bob = sin(elapsed * 5.5f + coin.id * 0.6f) * 5f * scale
    val cy = yGround - (26f + coin.heightOffset * 48f) * scale + bob

    val spinWidth = (0.35f + 0.65f * abs(cos(elapsed * 4.5f + coin.id * 0.4f)))
    val r = 16f * scale

    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(cx - r * 0.7f, yGround - 3f * scale),
        size = Size(r * 1.4f, 6f * scale)
    )
    // Gold coin body
    drawOval(
        color = Color(0xFFFFD166),
        topLeft = Offset(cx - r * spinWidth, cy - r),
        size = Size(r * 2f * spinWidth, r * 2f)
    )
    drawOval(
        color = Color(0xFFFFF3C4),
        topLeft = Offset(cx - r * 0.55f * spinWidth, cy - r * 0.55f),
        size = Size(r * 1.1f * spinWidth, r * 1.1f)
    )
}

private fun DrawScope.drawPowerUp(
    pu: TrackPowerUp,
    elapsed: Float,
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float
) {
    val yGround = projectY(zNorm, horizonY, h)
    val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val scale = (1f - zNorm).pow(1.5f).coerceIn(0.12f, 1.15f)
    val cx = vanishX + (pu.lane - 1) * (hw * 0.66f)
    val cy = yGround - 34f * scale + sin(elapsed * 4f) * 6f * scale
    val r = 21f * scale

    // Outer glow ring
    drawCircle(
        color = pu.type.color.copy(alpha = 0.30f),
        radius = r * 1.45f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = pu.type.color,
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = r * 0.45f,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawTurboLines(
    elapsed: Float,
    w: Float,
    h: Float,
    horizonY: Float,
    vanishX: Float
) {
    for (i in 0..10) {
        val angle = (i.toFloat() / 11f) * PI.toFloat() * 2f
        val pulse = ((elapsed * 4f + i * 0.3f) % 1f)
        val r1 = 80f + pulse * w * 0.3f
        val r2 = r1 + 90f
        val sx = vanishX + cos(angle) * r1
        val sy = horizonY + sin(angle) * r1 * 0.55f
        val ex = vanishX + cos(angle) * r2
        val ey = horizonY + sin(angle) * r2 * 0.55f
        if (ey > horizonY * 0.3f && ey < h) {
            drawLine(
                color = Color(0xFF42D9F5).copy(alpha = (1f - pulse) * 0.5f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 3f
            )
        }
    }
}

private fun DrawScope.drawPlayer(
    engine: RunnerEngine,
    skin: RunnerSkin,
    zNorm: Float,
    horizonY: Float,
    vanishX: Float,
    roadTopHalfW: Float,
    roadBottomHalfW: Float,
    h: Float
) {
    val groundY = projectY(zNorm, horizonY, h)
    val hw = roadHalfWidthAt(zNorm, roadTopHalfW, roadBottomHalfW)
    val cx = vanishX + engine.visualLaneOffset * (hw * 0.66f)

    // Blink briefly when invulnerable
    if (engine.invulnerableTimer > 0f && ((engine.elapsedSec * 18f).toInt() % 2 == 0)) {
        return
    }

    val jumpPx = engine.playerY * h * 0.145f
    val fallPx = engine.fallDepth * h * 0.28f
    val footY = groundY - jumpPx + fallPx

    // Ground shadow shrinks smoothly during jump
    val shadowScale = (1f - engine.playerY * 0.35f).coerceIn(0.35f, 1f)
    if (engine.phase != RunPhase.FALLING) {
        drawOval(
            color = Color.Black.copy(alpha = 0.42f * shadowScale),
            topLeft = Offset(cx - 28f * shadowScale, groundY - 7f),
            size = Size(56f * shadowScale, 14f * shadowScale)
        )
    }

    val slideCompression = if (engine.isSliding) 0.52f else 1f
    val bodyH = 68f * slideCompression
    val stride = if (engine.isJumping || engine.isSliding) 0f else sin(engine.runCycle) * 14f

    // Magnet aura ring
    if (engine.magnetTimer > 0f) {
        drawCircle(
            color = PowerUpType.MAGNET.color.copy(alpha = 0.35f),
            radius = 52f,
            center = Offset(cx, footY - bodyH * 0.6f),
            style = Stroke(width = 3f)
        )
    }

    // Shield bubble
    if (engine.hasShield) {
        drawCircle(
            color = PowerUpType.SHIELD.color.copy(alpha = 0.20f),
            radius = 58f,
            center = Offset(cx, footY - bodyH * 0.6f)
        )
        drawCircle(
            color = PowerUpType.SHIELD.color,
            radius = 58f,
            center = Offset(cx, footY - bodyH * 0.6f),
            style = Stroke(width = 3.5f)
        )
    }

    // Legs
    drawLine(
        color = skin.secondaryColor,
        start = Offset(cx - 9f, footY - bodyH * 0.4f),
        end = Offset(cx - 12f - stride * 0.45f, footY - stride.coerceAtLeast(0f) * 0.5f),
        strokeWidth = 10f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = skin.secondaryColor,
        start = Offset(cx + 9f, footY - bodyH * 0.4f),
        end = Offset(cx + 12f + stride * 0.45f, footY - (-stride).coerceAtLeast(0f) * 0.5f),
        strokeWidth = 10f,
        cap = StrokeCap.Round
    )

    // Torso
    val torsoTop = footY - bodyH
    drawRoundRect(
        color = skin.primaryColor,
        topLeft = Offset(cx - 18f, torsoTop + 14f * slideCompression),
        size = Size(36f, bodyH * 0.58f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    // Backpack / jetpack accent
    drawRoundRect(
        color = skin.trailColor.copy(alpha = 0.85f),
        topLeft = Offset(cx - 10f, torsoTop + 20f * slideCompression),
        size = Size(20f, 16f * slideCompression),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Arms
    drawLine(
        color = skin.primaryColor,
        start = Offset(cx - 18f, torsoTop + 22f * slideCompression),
        end = Offset(cx - 26f, torsoTop + 38f * slideCompression + stride * 0.5f),
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = skin.primaryColor,
        start = Offset(cx + 18f, torsoTop + 22f * slideCompression),
        end = Offset(cx + 26f, torsoTop + 38f * slideCompression - stride * 0.5f),
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )

    // Helmet & Visor
    val headCenterY = torsoTop + 6f
    drawCircle(
        color = skin.primaryColor,
        radius = 16f,
        center = Offset(cx, headCenterY)
    )
    drawRoundRect(
        color = skin.visorColor,
        topLeft = Offset(cx - 10f, headCenterY - 5f),
        size = Size(20f, 9f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}
