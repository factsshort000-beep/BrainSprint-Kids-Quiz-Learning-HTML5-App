package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.model.RunnerSkin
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
fun ShopScreen(
    uiState: AppUiState,
    strings: LocalizedStrings,
    onBuyOrEquip: (RunnerSkin, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val ownedSet = remember(uiState.profile.unlockedSkinsCsv) {
        uiState.profile.unlockedSkinsCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("shop_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("shop_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = SoftWhite
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = strings.shop,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftWhite
                    )
                    Text(
                        text = statusMessage ?: "Cosmetic suits only — skill rules the track!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (statusMessage != null) WarmGold else MutedSlate
                    )
                }
            }

            StatBadge(
                icon = Icons.Filled.MonetizationOn,
                iconTint = WarmGold,
                label = "${uiState.profile.coins}",
                testTag = "shop_coins_badge"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RunnerSkin.entries.forEach { skin ->
                val isOwned = ownedSet.contains(skin.id)
                val isEquipped = uiState.profile.selectedSkinId == skin.id
                val canAfford = uiState.profile.coins >= skin.priceCoins

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SkyNavyCard,
                    border = BorderStroke(
                        width = if (isEquipped) 2.dp else 1.dp,
                        color = if (isEquipped) ArcadeMint else DeepOutline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("skin_card_${skin.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = skin.secondaryColor,
                                border = BorderStroke(3.dp, skin.primaryColor),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsRun,
                                        contentDescription = skin.title,
                                        tint = skin.primaryColor,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = skin.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = SoftWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = skin.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                onBuyOrEquip(skin) { ok ->
                                    statusMessage = if (ok) {
                                        "${skin.title} equipped!"
                                    } else {
                                        "Need ${skin.priceCoins} coins to unlock ${skin.title}"
                                    }
                                }
                            },
                            enabled = !isEquipped && (isOwned || canAfford),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isEquipped -> ArcadeMint.copy(alpha = 0.25f)
                                    isOwned -> ElectricCyan
                                    canAfford -> WarmGold
                                    else -> SkyNavyElevated
                                },
                                contentColor = when {
                                    isEquipped -> ArcadeMint
                                    isOwned || canAfford -> SkyNavy
                                    else -> ObstacleRed
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skin_action_${skin.id}")
                        ) {
                            if (isEquipped) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.equipped, style = MaterialTheme.typography.labelLarge)
                            } else if (isOwned) {
                                Text(strings.equip, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${skin.priceCoins}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
