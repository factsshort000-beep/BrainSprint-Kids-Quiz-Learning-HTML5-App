package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ads.AdManager
import com.example.ads.findActivity
import com.example.audio.SoundEngine
import com.example.game.engine.EngineCallbacks
import com.example.game.engine.RunPhase
import com.example.game.engine.RunnerEngine
import com.example.game.level.LevelCatalog
import com.example.game.model.PowerUpType
import com.example.game.model.RunnerSkin
import com.example.game.render.RunnerCanvas
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.theme.ArcadeMint
import com.example.ui.theme.DeepOutline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObstacleRed
import com.example.ui.theme.SkyNavy
import com.example.ui.theme.SkyNavyCard
import com.example.ui.theme.SkyNavyElevated
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import kotlin.math.abs

@Composable
fun GameplayScreen(
    initialLevelNumber: Int,
    uiState: AppUiState,
    strings: LocalizedStrings,
    soundEngine: SoundEngine,
    adManager: AdManager,
    onRecordLevelWin: (level: Int, score: Int, coins: Int, stars: Int) -> Unit,
    onBankAbandonedRun: (coins: Int, score: Int) -> Unit,
    onToggleOnScreenControls: (Boolean) -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 28.dp.toPx() }
    val focusRequester = remember { FocusRequester() }

    var activeLevel by remember(initialLevelNumber) { mutableIntStateOf(initialLevelNumber) }
    var runInstance by remember { mutableIntStateOf(0) }
    val engine = remember(activeLevel, runInstance) { RunnerEngine(activeLevel) }

    var frameTick by remember { mutableLongStateOf(0L) }
    var uiPhase by remember(engine) { mutableStateOf(RunPhase.RUNNING) }
    var earnedStars by remember(engine) { mutableIntStateOf(0) }
    var adFeedbackMsg by remember(engine) { mutableStateOf<String?>(null) }

    val skin = RunnerSkin.fromId(uiState.profile.selectedSkinId)

    val callbacks = remember(engine, soundEngine) {
        EngineCallbacks(
            onCoinCollected = {
                soundEngine.playSfx(SoundEngine.SfxType.COIN)
            },
            onPowerUpCollected = {
                soundEngine.playSfx(SoundEngine.SfxType.POWER_UP)
                soundEngine.vibrate(25L)
            },
            onJump = {
                soundEngine.playSfx(SoundEngine.SfxType.JUMP)
            },
            onSlide = {
                soundEngine.playSfx(SoundEngine.SfxType.SLIDE)
            },
            onShieldAbsorb = {
                soundEngine.playSfx(SoundEngine.SfxType.SHIELD_BREAK)
                soundEngine.vibrate(65L)
            },
            onCrash = {
                soundEngine.playSfx(SoundEngine.SfxType.COLLISION)
                soundEngine.vibrate(120L)
            },
            onLevelComplete = { score, coins, stars ->
                earnedStars = stars
                soundEngine.playSfx(SoundEngine.SfxType.LEVEL_COMPLETE)
                soundEngine.vibrate(80L)
                onRecordLevelWin(engine.levelConfig.levelNumber, score, coins, stars)
            }
        )
    }

    // Start biome music for current level
    LaunchedEffect(activeLevel, runInstance) {
        val biome = engine.levelConfig.biome
        soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
        focusRequester.requestFocus()
    }

    // Pause automatically on app backgrounding
    DisposableEffect(lifecycleOwner, engine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                if (engine.phase == RunPhase.RUNNING) {
                    engine.pause()
                    uiPhase = RunPhase.PAUSED
                }
                soundEngine.pauseMusic()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                if (engine.phase == RunPhase.RUNNING) {
                    val biome = engine.levelConfig.biome
                    soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundEngine.pauseMusic()
        }
    }

    // 60 FPS Delta-Time Simulation Loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    lastNanos = frameNanos
                    engine.step(dt, callbacks)
                    if (uiPhase != engine.phase) {
                        uiPhase = engine.phase
                        if (uiPhase == RunPhase.CRASHED || uiPhase == RunPhase.VICTORY) {
                            soundEngine.pauseMusic()
                        }
                    }
                    frameTick++
                }
            }
        }
    }

    BackHandler {
        when (engine.phase) {
            RunPhase.RUNNING -> {
                engine.pause()
                uiPhase = RunPhase.PAUSED
                soundEngine.pauseMusic()
            }
            RunPhase.PAUSED -> {
                engine.resume()
                uiPhase = RunPhase.RUNNING
                val biome = engine.levelConfig.biome
                soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
            }
            else -> {
                if (engine.phase == RunPhase.CRASHED || engine.phase == RunPhase.FALLING) {
                    onBankAbandonedRun(engine.coinsEarned, engine.runScore)
                }
                adManager.maybeShowInterstitialAtBreak(activity) {
                    onExitToMenu()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft, Key.A -> {
                        engine.switchLane(-1)
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        engine.switchLane(1)
                        true
                    }
                    Key.DirectionUp, Key.W, Key.Spacebar -> {
                        engine.jump(callbacks)
                        true
                    }
                    Key.DirectionDown, Key.S -> {
                        engine.slide(callbacks)
                        true
                    }
                    Key.P, Key.Escape -> {
                        if (engine.phase == RunPhase.RUNNING) {
                            engine.pause()
                            uiPhase = RunPhase.PAUSED
                            soundEngine.pauseMusic()
                        } else if (engine.phase == RunPhase.PAUSED) {
                            engine.resume()
                            uiPhase = RunPhase.RUNNING
                            val biome = engine.levelConfig.biome
                            soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
                        }
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(engine) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalDx = 0f
                    var totalDy = 0f
                    var lastPos = down.position
                    var gestureHandled = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val delta = change.position - lastPos
                        lastPos = change.position
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!gestureHandled && (abs(totalDx) >= swipeThresholdPx || abs(totalDy) >= swipeThresholdPx)) {
                            gestureHandled = true
                            if (abs(totalDx) > abs(totalDy)) {
                                if (totalDx < 0f) engine.switchLane(-1) else engine.switchLane(1)
                            } else {
                                if (totalDy < 0f) engine.jump(callbacks) else engine.slide(callbacks)
                            }
                            change.consume()
                        }
                    }
                }
            }
            .testTag("gameplay_screen")
    ) {
        // 2.5D Perspective Runner Canvas
        RunnerCanvas(
            engine = engine,
            skin = skin,
            frameTick = frameTick,
            modifier = Modifier.fillMaxSize()
        )

        // Clean Gameplay HUD inside safeDrawing insets
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Level & Progress Bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SkyNavy.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, DeepOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${strings.levelLabel(engine.levelConfig.levelNumber)} • ${engine.levelConfig.biome.displayName.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = engine.levelConfig.biome.accentColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${engine.distanceM.toInt()}m / ${engine.levelConfig.targetDistanceMeters.toInt()}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { engine.progressFraction },
                            color = ArcadeMint,
                            trackColor = SkyNavyElevated,
                            modifier = Modifier
                                .width(210.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                // Active Power-Up Timers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (engine.magnetTimer > 0f) {
                        PowerUpHudChip(PowerUpType.MAGNET, engine.magnetTimer)
                    }
                    if (engine.shieldTimer > 0f) {
                        PowerUpHudChip(PowerUpType.SHIELD, engine.shieldTimer)
                    }
                    if (engine.doubleCoinsTimer > 0f) {
                        PowerUpHudChip(PowerUpType.DOUBLE_COINS, engine.doubleCoinsTimer)
                    }
                    if (engine.speedBoostTimer > 0f) {
                        PowerUpHudChip(PowerUpType.SPEED_BOOST, engine.speedBoostTimer)
                    }
                }

                // Score, Coins & Pause Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkyNavy.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, DeepOutline)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = strings.coins,
                                tint = WarmGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${engine.coinsEarned}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmGold
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "${engine.runScore}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftWhite
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SkyNavy.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = {
                                if (engine.phase == RunPhase.RUNNING) {
                                    engine.pause()
                                    uiPhase = RunPhase.PAUSED
                                    soundEngine.pauseMusic()
                                }
                            },
                            modifier = Modifier.testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = strings.paused,
                                tint = SoftWhite
                            )
                        }
                    }
                }
            }

            // Accessibility Large On-Screen Controls (when toggled on)
            if (uiState.settings.showOnScreenControls && uiPhase == RunPhase.RUNNING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArcadePadButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            label = "Left",
                            onClick = { engine.switchLane(-1) },
                            testTag = "pad_left"
                        )
                        ArcadePadButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            label = "Right",
                            onClick = { engine.switchLane(1) },
                            testTag = "pad_right"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArcadePadButton(
                            icon = Icons.Filled.KeyboardArrowDown,
                            label = "Slide",
                            onClick = { engine.slide(callbacks) },
                            testTag = "pad_slide"
                        )
                        ArcadePadButton(
                            icon = Icons.Filled.KeyboardArrowUp,
                            label = "Jump",
                            onClick = { engine.jump(callbacks) },
                            testTag = "pad_jump"
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(1.dp))
            }
        }

        // PAUSE OVERLAY
        if (uiPhase == RunPhase.PAUSED) {
            GameOverlayModal(title = strings.paused, accent = ElectricCyan) {
                Text(
                    text = "${strings.levelLabel(engine.levelConfig.levelNumber)} • ${engine.levelConfig.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            engine.resume()
                            uiPhase = RunPhase.RUNNING
                            val biome = engine.levelConfig.biome
                            soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeMint, contentColor = SkyNavy),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("resume_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.resume)
                    }
                    OutlinedButton(
                        onClick = { runInstance++ },
                        border = BorderStroke(1.5.dp, ElectricCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pause_restart_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.restart, color = ElectricCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            onBankAbandonedRun(engine.coinsEarned, engine.runScore)
                            adManager.maybeShowInterstitialAtBreak(activity) {
                                onExitToMenu()
                            }
                        },
                        border = BorderStroke(1.5.dp, MutedSlate),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pause_menu_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = SoftWhite)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.mainMenu, color = SoftWhite)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onToggleOnScreenControls(!uiState.settings.showOnScreenControls) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (uiState.settings.showOnScreenControls) "Hide Touch Buttons" else "Show Touch Buttons",
                        color = WarmGold
                    )
                }
            }
        }

        // GAME OVER OVERLAY
        if (uiPhase == RunPhase.CRASHED) {
            GameOverlayModal(title = strings.gameOver, accent = ObstacleRed) {
                Text(
                    text = "Distance: ${engine.distanceM.toInt()}m / ${engine.levelConfig.targetDistanceMeters.toInt()}m • Coins: +${engine.coinsEarned}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
                if (adFeedbackMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = adFeedbackMsg!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGold
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (!engine.reviveUsed) {
                    Button(
                        onClick = {
                            adManager.showRewardedForRevive(
                                activity = activity,
                                onRewardEarned = {
                                    adFeedbackMsg = null
                                    engine.reviveFromAd()
                                    uiPhase = RunPhase.RUNNING
                                    val biome = engine.levelConfig.biome
                                    soundEngine.startMusic(biome.musicTempoBpm, biome.musicRootMidi)
                                },
                                onDismissedWithoutReward = {
                                    adFeedbackMsg = "Watch the full ad to revive."
                                },
                                onUnavailable = {
                                    adFeedbackMsg = strings.adNotReady
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = SkyNavy),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("watch_ad_revive_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.watchAdToRevive, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { runInstance++ },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = SkyNavy),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gameover_retry_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.retry)
                    }
                    OutlinedButton(
                        onClick = {
                            onBankAbandonedRun(engine.coinsEarned, engine.runScore)
                            adManager.maybeShowInterstitialAtBreak(activity) {
                                onExitToMenu()
                            }
                        },
                        border = BorderStroke(1.5.dp, MutedSlate),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("gameover_menu_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = SoftWhite)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.mainMenu, color = SoftWhite)
                    }
                }
            }
        }

        // LEVEL COMPLETE / 500-LEVEL VICTORY OVERLAY
        if (uiPhase == RunPhase.VICTORY) {
            val isFinal500 = engine.levelConfig.levelNumber == LevelCatalog.TOTAL_LEVELS
            GameOverlayModal(
                title = if (isFinal500) strings.grandVictoryTitle else strings.levelComplete,
                accent = WarmGold
            ) {
                if (isFinal500) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Championship Trophy",
                        tint = WarmGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.grandVictoryBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArcadeMint
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s <= earnedStars) WarmGold else DeepOutline,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Score: ${engine.runScore}   •   Coins Earned: +${engine.coinsEarned}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftWhite
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isFinal500) {
                        Button(
                            onClick = {
                                adManager.maybeShowInterstitialAtBreak(activity) {
                                    activeLevel = (activeLevel + 1).coerceAtMost(LevelCatalog.TOTAL_LEVELS)
                                    runInstance++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeMint, contentColor = SkyNavy),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("next_level_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.nextLevel)
                        }
                    }
                    OutlinedButton(
                        onClick = { runInstance++ },
                        border = BorderStroke(1.5.dp, ElectricCyan),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("victory_replay_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.restart, color = ElectricCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            adManager.maybeShowInterstitialAtBreak(activity) {
                                onExitToMenu()
                            }
                        },
                        border = BorderStroke(1.5.dp, MutedSlate),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("victory_menu_button")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = SoftWhite)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.mainMenu, color = SoftWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerUpHudChip(type: PowerUpType, remainingSec: Float) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SkyNavy.copy(alpha = 0.84f),
        border = BorderStroke(1.5.dp, type.color)
    ) {
        Text(
            text = "${type.label} ${remainingSec.toInt() + 1}s",
            style = MaterialTheme.typography.labelSmall,
            color = type.color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ArcadePadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = SkyNavy.copy(alpha = 0.68f),
        border = BorderStroke(2.dp, ElectricCyan.copy(alpha = 0.78f)),
        modifier = Modifier
            .size(62.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SoftWhite,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun GameOverlayModal(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SkyNavyCard,
            border = BorderStroke(2.dp, accent),
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}
