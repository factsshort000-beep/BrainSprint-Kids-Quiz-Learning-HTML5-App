package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.BannerAdSlot
import com.example.game.level.LevelCatalog
import com.example.game.model.RunnerSkin
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.theme.ArcadeMint
import com.example.ui.theme.DeepOutline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyNavy
import com.example.ui.theme.SkyNavyCard
import com.example.ui.theme.SkyNavyElevated
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold

@Composable
fun MainMenuScreen(
    uiState: AppUiState,
    strings: LocalizedStrings,
    onContinue: (Int) -> Unit,
    onPlayLevel1: () -> Unit,
    onOpenLevelSelect: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHowToPlay: () -> Unit
) {
    val currentLevelConfig = LevelCatalog.getLevel(uiState.profile.currentLevel)
    val selectedSkin = RunnerSkin.fromId(uiState.profile.selectedSkinId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .testTag("main_menu_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_bg),
            contentDescription = stringResource(id = R.string.cd_hero_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.36f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            SkyNavy.copy(alpha = 0.94f),
                            SkyNavy.copy(alpha = 0.68f),
                            SkyNavy.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: Branding + Stats Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SKY DASH",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            letterSpacing = 2.sp
                        ),
                        color = SoftWhite
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "500 LEVELS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBadge(
                        icon = Icons.Filled.MonetizationOn,
                        iconTint = WarmGold,
                        label = "${uiState.profile.coins}",
                        testTag = "menu_coins_badge"
                    )
                    StatBadge(
                        icon = Icons.Filled.Star,
                        iconTint = WarmGold,
                        label = "${uiState.totalStars} / 1500",
                        testTag = "menu_stars_badge"
                    )
                    StatBadge(
                        icon = Icons.Filled.EmojiEvents,
                        iconTint = ArcadeMint,
                        label = "${uiState.profile.highScore}",
                        testTag = "menu_highscore_badge"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main 2-pane landscape content
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Hero Card: Current Chapter & Continue / Play Actions
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SkyNavyElevated.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, DeepOutline),
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Surface(
                                color = currentLevelConfig.biome.accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "CH ${currentLevelConfig.chapterNumber} • ${currentLevelConfig.biome.displayName.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = currentLevelConfig.biome.accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentLevelConfig.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = SoftWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Suit: ${selectedSkin.title} • ${uiState.completedCount}/500 Cleared",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { onContinue(uiState.profile.currentLevel) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = SkyNavy
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(54.dp)
                                    .testTag("continue_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.continueLevel(uiState.profile.currentLevel),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onPlayLevel1,
                                border = BorderStroke(1.5.dp, ArcadeMint),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeMint),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(54.dp)
                                    .testTag("play_button")
                            ) {
                                Text(
                                    text = strings.play,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Right Navigation Grid (2x2 arcade cards)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuTile(
                            title = strings.levelSelect,
                            subtitle = "10 Chapters",
                            icon = Icons.Filled.GridView,
                            accent = WarmGold,
                            onClick = onOpenLevelSelect,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("level_select_button")
                        )
                        MenuTile(
                            title = strings.shop,
                            subtitle = selectedSkin.title,
                            icon = Icons.Filled.Checkroom,
                            accent = ArcadeMint,
                            onClick = onOpenShop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("shop_button")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuTile(
                            title = strings.howToPlay,
                            subtitle = "Controls & Tips",
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            accent = SkyBlue,
                            onClick = onOpenHowToPlay,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("how_to_play_button")
                        )
                        MenuTile(
                            title = strings.settings,
                            subtitle = "Audio & Controls",
                            icon = Icons.Filled.Settings,
                            accent = ElectricCyan,
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("settings_button")
                        )
                    }
                }
            }

            // Dedicated non-overlapping bottom Banner Ad slot
            BannerAdSlot(
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
fun StatBadge(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SkyNavyCard,
        border = BorderStroke(1.dp, DeepOutline),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = SoftWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SkyNavyCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SoftWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
