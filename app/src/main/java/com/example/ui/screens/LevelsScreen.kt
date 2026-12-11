package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.JewelLevels
import com.example.data.LevelDefinition
import com.example.data.LevelProgress
import com.example.ui.components.OrnateGoldCard
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldCore
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RubyCore
import com.example.ui.theme.SapphireCore
import com.example.ui.theme.TempleCard
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LevelsScreen(
    highestUnlockedLevel: Int,
    levelProgress: List<LevelProgress>,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val progressMap = levelProgress.associateBy { it.levelNumber.toInt() }
    val numFmt = NumberFormat.getNumberInstance(Locale.US)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TempleNight)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_temple_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.30f,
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
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("levels_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Temple Level Map",
                                style = MaterialTheme.typography.titleLarge,
                                color = BrightGold
                            )
                            Text(
                                text = "Unlocked up to Stage $highestUnlockedLevel of 15",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(JewelLevels.all, key = { it.number }) { level ->
                        val unlocked = level.number <= highestUnlockedLevel
                        val prog = progressMap[level.number]
                        LevelRowCard(
                            level = level,
                            unlocked = unlocked,
                            stars = prog?.stars?.toInt() ?: 0,
                            bestScore = prog?.bestScore?.toInt() ?: 0,
                            numFmt = numFmt,
                            onClick = { if (unlocked) onSelectLevel(level.number) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun LevelRowCard(
    level: LevelDefinition,
    unlocked: Boolean,
    stars: Int,
    bestScore: Int,
    numFmt: NumberFormat,
    onClick: () -> Unit
) {
    val chapterColor = when (level.chapter) {
        "Emerald Ruins" -> EmeraldCore
        "Sapphire Sanctum" -> SapphireCore
        else -> RubyCore
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_card_${level.number}")
            .minimumInteractiveComponentSize()
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (unlocked) TempleCard.copy(alpha = 0.94f) else TempleNight.copy(alpha = 0.85f)
            )
            .border(
                width = 1.5.dp,
                color = if (unlocked) chapterColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = unlocked, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (unlocked) {
                        Brush.radialGradient(listOf(BrightGold, AntiqueGold))
                    } else {
                        Brush.radialGradient(listOf(Color(0xFF2B3140), Color(0xFF1A1E28)))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (unlocked) {
                Text(
                    text = "${level.number}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TempleNight,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = level.chapter.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) chapterColor else TextMuted
            )
            Text(
                text = level.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (unlocked) TextIvory else TextMuted
            )
            Text(
                text = if (bestScore > 0) {
                    "Goal ${numFmt.format(level.targetScore)} • Best ${numFmt.format(bestScore)}"
                } else {
                    "Goal ${numFmt.format(level.targetScore)} pts"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            StarRatingRow(stars = stars, starSize = 18.dp)
            if (unlocked) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold
                    )
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
