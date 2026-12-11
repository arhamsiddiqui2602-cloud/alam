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
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameMode
import com.example.data.GameRun
import com.example.data.UserProfile
import com.example.ui.components.OrnateGoldCard
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TempleCard
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import java.text.NumberFormat
import java.util.Locale

@Composable
fun StatsScreen(
    profile: UserProfile?,
    gameRuns: List<GameRun>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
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
                            modifier = Modifier.testTag("stats_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Hall of Fame & Stats",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatBox("Classic Best", numFmt.format(profile?.bestClassicScore ?: 0), Modifier.weight(1f))
                            StatBox("Blitz Best", numFmt.format(profile?.bestBlitzScore ?: 0), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatBox("Zen Best", numFmt.format(profile?.bestZenScore ?: 0), Modifier.weight(1f))
                            StatBox("Max Combo", "x${profile?.bestCombo ?: 0}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatBox("Total Gems", numFmt.format(profile?.totalGemsCleared ?: 0), Modifier.weight(1f))
                            StatBox("Career Score", numFmt.format(profile?.totalScore ?: 0), Modifier.weight(1f))
                        }
                    }

                    item {
                        Text(
                            text = "Recent Cloud Runs",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (gameRuns.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(TempleCard.copy(alpha = 0.9f))
                                    .border(1.dp, AntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No completed runs yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextIvory
                                )
                                Text(
                                    text = "Finish a Classic stage, Blitz round, or Zen session to log your record here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                    } else {
                        items(gameRuns, key = { it.id }) { run ->
                            val mode = GameMode.fromRaw(run.mode)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TempleCard.copy(alpha = 0.92f))
                                    .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (mode == GameMode.CLASSIC) "${mode.title} • Lv ${run.levelNumber}" else mode.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrightGold
                                    )
                                    Text(
                                        text = "${run.gemsCleared} gems • Max x${run.maxCombo} • ${run.specialGemsCreated} relics",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = numFmt.format(run.score),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextIvory,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (run.starsEarned > 0) {
                                        StarRatingRow(stars = run.starsEarned.toInt(), starSize = 15.dp)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(TempleCard.copy(alpha = 0.92f))
            .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = BrightGold,
            fontWeight = FontWeight.Bold
        )
    }
}
