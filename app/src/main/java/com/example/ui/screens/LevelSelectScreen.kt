package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.BannerAdSlot
import com.example.game.level.LevelCatalog
import com.example.game.model.BiomeType
import com.example.i18n.LocalizedStrings
import com.example.ui.AppUiState
import com.example.ui.theme.ArcadeMint
import com.example.ui.theme.DeepOutline
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SkyNavy
import com.example.ui.theme.SkyNavyCard
import com.example.ui.theme.SkyNavyElevated
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold

@Composable
fun LevelSelectScreen(
    uiState: AppUiState,
    strings: LocalizedStrings,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    val initialChapter = ((uiState.profile.currentLevel - 1) / 50 + 1).coerceIn(1, 10)
    var selectedChapter by rememberSaveable { mutableIntStateOf(initialChapter) }
    val chapterBiome = BiomeType.forChapter(selectedChapter)
    val chapterLevels = LevelCatalog.getChapterLevels(selectedChapter)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("level_select_screen")
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("level_select_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = SoftWhite
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "${strings.levelSelect} • CH $selectedChapter: ${chapterBiome.displayName.uppercase()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = SoftWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chapterBiome.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = chapterBiome.accentColor
                    )
                }
            }

            StatBadge(
                icon = Icons.Filled.Star,
                iconTint = WarmGold,
                label = "${uiState.totalStars} / 1500",
                testTag = "level_select_stars"
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Chapter Selector Tabs (1..10)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(BiomeType.entries) { biome ->
                val isSelected = biome.chapterIndex == selectedChapter
                val startLvl = (biome.chapterIndex - 1) * 50 + 1
                val endLvl = biome.chapterIndex * 50
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedChapter = biome.chapterIndex },
                    label = {
                        Text(
                            text = "Ch ${biome.chapterIndex} ($startLvl-$endLvl)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = biome.accentColor,
                        selectedLabelColor = SkyNavy,
                        containerColor = SkyNavyElevated,
                        labelColor = MutedSlate
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chapter_tab_${biome.chapterIndex}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 50 Levels Grid for selected chapter
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 86.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(chapterLevels, key = { it.levelNumber }) { config ->
                val progress = uiState.levelProgressMap[config.levelNumber]
                val isUnlocked = config.levelNumber == 1 ||
                    config.levelNumber <= uiState.profile.highestUnlockedLevel ||
                    (progress?.unlocked == true)
                val isCompleted = progress?.completed == true
                val stars = progress?.stars ?: 0

                val borderColor = when {
                    isCompleted -> ArcadeMint.copy(alpha = 0.7f)
                    isUnlocked -> chapterBiome.accentColor
                    else -> DeepOutline.copy(alpha = 0.6f)
                }

                Surface(
                    onClick = {
                        if (isUnlocked) onSelectLevel(config.levelNumber)
                    },
                    enabled = isUnlocked,
                    shape = RoundedCornerShape(14.dp),
                    color = if (isUnlocked) SkyNavyCard else SkyNavyElevated.copy(alpha = 0.55f),
                    border = BorderStroke(1.2.dp, borderColor),
                    modifier = Modifier
                        .height(74.dp)
                        .testTag("level_node_${config.levelNumber}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (config.isBossStage && isUnlocked) {
                                Text(
                                    text = "BOSS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmGold
                                )
                            }
                            Text(
                                text = "${config.levelNumber}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isUnlocked) SoftWhite else MutedSlate.copy(alpha = 0.55f)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = MutedSlate.copy(alpha = 0.55f),
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (s in 1..3) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = if (s <= stars) WarmGold else DeepOutline,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        BannerAdSlot()
    }
}
