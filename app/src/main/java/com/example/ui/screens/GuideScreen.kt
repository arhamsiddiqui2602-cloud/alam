package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GemType
import com.example.game.SpecialType
import com.example.ui.components.GemCanvas
import com.example.ui.components.OrnateGoldCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.TempleCard
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted

@Composable
fun GuideScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TempleNight)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_temple_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.25f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 560.dp)) {
                Spacer(modifier = Modifier.height(10.dp))

                OrnateGoldCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("guide_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Gem & Relic Encyclopedia",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "Power Relics",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold
                        )
                    }

                    items(
                        listOf(
                            Triple(GemType.RUBY, SpecialType.FLAME, SpecialType.FLAME.title to SpecialType.FLAME.description),
                            Triple(GemType.SAPPHIRE, SpecialType.STAR, SpecialType.STAR.title to SpecialType.STAR.description),
                            Triple(GemType.TOPAZ, SpecialType.HYPERCUBE, SpecialType.HYPERCUBE.title to SpecialType.HYPERCUBE.description)
                        )
                    ) { (gem, spec, info) ->
                        GuideCard(
                            gemType = gem,
                            specialType = spec,
                            title = info.first,
                            description = info.second
                        )
                    }

                    item {
                        Text(
                            text = "How to Play",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(TempleCard.copy(alpha = 0.92f))
                                .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "• Swipe any gem up, down, left, or right — or tap two adjacent gems to swap.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory
                            )
                            Text(
                                text = "• Chain cascades multiply your score (x2, x3, x4+) and award +2s in Blitz mode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory
                            )
                            Text(
                                text = "• Tap HINT anytime to highlight the highest-scoring available move.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Temple Jewels",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(GemType.entries) { gem ->
                        GuideCard(
                            gemType = gem,
                            specialType = SpecialType.NONE,
                            title = gem.displayName,
                            description = "Base clear value: 50 pts per gem (scales with cascade multiplier)."
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun GuideCard(
    gemType: GemType,
    specialType: SpecialType,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TempleCard.copy(alpha = 0.92f))
            .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            GemCanvas(gemType = gemType, specialType = specialType)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BrightGold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
    }
}
