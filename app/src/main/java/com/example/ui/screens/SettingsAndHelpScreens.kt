package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    strings: LocalizedStrings,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleTouchButtons: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("settings_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.back,
                    tint = SoftWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.settings,
                style = MaterialTheme.typography.headlineMedium,
                color = SoftWhite
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left column: Audio, Haptics & Accessibility Controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingToggleRow(
                    icon = Icons.Filled.VolumeUp,
                    title = strings.soundSfx,
                    checked = uiState.settings.soundEnabled,
                    onCheckedChange = onToggleSound,
                    testTag = "toggle_sound"
                )
                SettingToggleRow(
                    icon = Icons.Filled.MusicNote,
                    title = strings.music,
                    checked = uiState.settings.musicEnabled,
                    onCheckedChange = onToggleMusic,
                    testTag = "toggle_music"
                )
                SettingToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = strings.vibration,
                    checked = uiState.settings.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    testTag = "toggle_vibration"
                )
                SettingToggleRow(
                    icon = Icons.Filled.Gamepad,
                    title = strings.touchButtons,
                    checked = uiState.settings.showOnScreenControls,
                    onCheckedChange = onToggleTouchButtons,
                    testTag = "toggle_touch_buttons"
                )
            }

            // Right column: Language + Reset Progress
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkyNavyCard,
                    border = BorderStroke(1.dp, DeepOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.language,
                                style = MaterialTheme.typography.titleMedium,
                                color = SoftWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("en" to "English", "es" to "Español", "fr" to "Français").forEach { (code, label) ->
                                val selected = uiState.settings.languageCode == code
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectLanguage(code) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan,
                                        selectedLabelColor = SkyNavy,
                                        containerColor = SkyNavyElevated,
                                        labelColor = SoftWhite
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("lang_$code")
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkyNavyCard,
                    border = BorderStroke(1.dp, ObstacleRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.resetProgress,
                                style = MaterialTheme.typography.titleMedium,
                                color = SoftWhite
                            )
                            Text(
                                text = "Erase levels, stars, coins & skins",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { showResetDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ObstacleRed,
                                contentColor = SoftWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_progress_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("RESET")
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = SkyNavyElevated,
            title = {
                Text(strings.resetConfirmTitle, color = SoftWhite)
            },
            text = {
                Text(strings.resetConfirmBody, color = MutedSlate)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObstacleRed,
                        contentColor = SoftWhite
                    ),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text(strings.confirmReset)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("cancel_reset_button")
                ) {
                    Text(strings.cancel, color = ElectricCyan)
                }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SkyNavyCard,
        border = BorderStroke(1.dp, DeepOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ElectricCyan)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftWhite
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SkyNavy,
                    checkedTrackColor = ArcadeMint
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
fun HowToPlayScreen(
    strings: LocalizedStrings,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("how_to_play_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("help_back")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.back,
                    tint = SoftWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.howToPlay,
                style = MaterialTheme.typography.headlineMedium,
                color = SoftWhite
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HelpCard(
                icon = Icons.Filled.Swipe,
                accent = ElectricCyan,
                title = "Controls",
                lines = listOf(
                    "Swipe Left / Right: Change lane",
                    "Swipe Up: Jump over barriers & gaps",
                    "Swipe Down: Slide under low gates",
                    "Keyboard: Arrow keys / WASD / Space",
                    "Accessibility: Toggle touch pads in Settings"
                ),
                modifier = Modifier.weight(1f)
            )
            HelpCard(
                icon = Icons.Filled.Shield,
                accent = ObstacleRed,
                title = "Obstacles",
                lines = listOf(
                    "Red Barriers & Crates: Jump or switch lane",
                    "Cyan Low Gates: Slide underneath!",
                    "Road Gaps: Jump across or stay on solid lane",
                    "Moving & Rotating Gates: Time your lane/jump",
                    "Falling Hazards: Dodge red ground target rings"
                ),
                modifier = Modifier.weight(1f)
            )
            HelpCard(
                icon = Icons.Filled.Bolt,
                accent = WarmGold,
                title = "Power-Ups & Stars",
                lines = listOf(
                    "Magnet: Pulls nearby coins across lanes",
                    "Shield: Blocks 1 obstacle crash safely",
                    "2x Coins: Doubles coin rewards",
                    "Turbo Boost: High-speed safe surge",
                    "Earn up to 3 Stars across all 500 levels!"
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HelpCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    lines: List<String>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SkyNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = SoftWhite)
            }
            lines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }
        }
    }
}
