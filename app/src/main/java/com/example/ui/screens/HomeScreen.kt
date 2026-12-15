package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.UnityBannerAdView
import com.example.data.GameMode
import com.example.data.JewelLevels
import com.example.data.LevelProgress
import com.example.data.UserProfile
import com.example.game.GemType
import com.example.game.SpecialType
import com.example.ui.components.CircularGoldIconButton
import com.example.ui.components.GemCanvas
import com.example.ui.components.OrnateGoldButton
import com.example.ui.components.OrnateGoldCard
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldCore
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SapphireCore
import com.example.ui.theme.TempleBurgundy
import com.example.ui.theme.TempleCard
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TempleSlate
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    profile: UserProfile?,
    levelProgress: List<LevelProgress>,
    displayNameFallback: String,
    isAdSdkReady: Boolean = false,
    onPlayGame: (GameMode, Int) -> Unit,
    onOpenLevels: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeLevel = (profile?.highestUnlockedLevel ?: 1).coerceIn(1, JewelLevels.TOTAL_LEVELS)
    val totalStars = levelProgress.sumOf { it.stars }
    val numFmt = NumberFormat.getNumberInstance(Locale.US)
    val playerName = profile?.displayName?.ifBlank { displayNameFallback } ?: displayNameFallback

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TempleNight)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_temple_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.42f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TempleNight.copy(alpha = 0.72f),
                            TempleNight.copy(alpha = 0.45f),
                            TempleNight.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                // Top Player Bar
                OrnateGoldCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(BrightGold, AntiqueGold))
                                )
                                .border(2.dp, TextIvory, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = playerName.firstOrNull()?.uppercase() ?: "J",
                                style = MaterialTheme.typography.titleLarge,
                                color = TempleNight,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Stage $activeLevel • ${numFmt.format(profile?.coins ?: 50)} Coins • $totalStars★",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIvory.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        CircularGoldIconButton(
                            onClick = onOpenSettings,
                            testTag = "home_settings_button",
                            size = 46.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.home_settings),
                                tint = BrightGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Hero Quest Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(TempleSlate)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(BrightGold, AntiqueGold, BrightGold)),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_jewel_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.45f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(TempleNight.copy(alpha = 0.35f), TempleNight.copy(alpha = 0.92f))
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(34.dp)) {
                                GemCanvas(gemType = GemType.RUBY, specialType = SpecialType.FLAME)
                            }
                            Box(modifier = Modifier.size(38.dp)) {
                                GemCanvas(gemType = GemType.SAPPHIRE, specialType = SpecialType.STAR)
                            }
                            Box(modifier = Modifier.size(34.dp)) {
                                GemCanvas(gemType = GemType.TOPAZ, specialType = SpecialType.HYPERCUBE)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "JEWEL QUEST",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrightGold
                        )

                        val levelDef = JewelLevels.forLevel(activeLevel)
                        Text(
                            text = "Stage $activeLevel: ${levelDef.title} • Goal ${numFmt.format(levelDef.targetScore)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextIvory.copy(alpha = 0.9f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        OrnateGoldButton(
                            text = "${stringResource(R.string.home_play_classic)} (Lv $activeLevel)",
                            onClick = { onPlayGame(GameMode.CLASSIC, activeLevel) },
                            testTag = "play_classic_button",
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = TempleNight
                                )
                            }
                        )
                    }
                }

                // Game Modes Section
                Text(
                    text = "Game Modes",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                ModeCard(
                    title = GameMode.CLASSIC.title,
                    subtitle = GameMode.CLASSIC.subtitle,
                    badge = "Best: ${numFmt.format(profile?.bestClassicScore ?: 0)}",
                    accent = RoyalGold,
                    icon = Icons.Rounded.AutoAwesome,
                    testTag = "mode_classic_card",
                    onClick = { onPlayGame(GameMode.CLASSIC, activeLevel) }
                )

                ModeCard(
                    title = GameMode.BLITZ.title,
                    subtitle = GameMode.BLITZ.subtitle,
                    badge = "Best: ${numFmt.format(profile?.bestBlitzScore ?: 0)}",
                    accent = SapphireCore,
                    icon = Icons.Rounded.Bolt,
                    testTag = "mode_blitz_card",
                    onClick = { onPlayGame(GameMode.BLITZ, 1) }
                )

                ModeCard(
                    title = GameMode.ZEN.title,
                    subtitle = GameMode.ZEN.subtitle,
                    badge = "Best: ${numFmt.format(profile?.bestZenScore ?: 0)}",
                    accent = EmeraldCore,
                    icon = Icons.Rounded.Spa,
                    testTag = "mode_zen_card",
                    onClick = { onPlayGame(GameMode.ZEN, 1) }
                )

                // Secondary Pages Grid
                Text(
                    text = "Temple Pages",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrightGold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubTile(
                        title = stringResource(R.string.home_levels),
                        subtitle = "${numFmt.format(totalStars)} / ${numFmt.format(JewelLevels.MAX_STARS)} ★",
                        icon = Icons.Rounded.Map,
                        testTag = "hub_levels_button",
                        onClick = onOpenLevels,
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = stringResource(R.string.home_stats),
                        subtitle = "${numFmt.format(profile?.totalGemsCleared ?: 0)} Gems",
                        icon = Icons.Rounded.EmojiEvents,
                        testTag = "hub_stats_button",
                        onClick = onOpenStats,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubTile(
                        title = stringResource(R.string.home_guide),
                        subtitle = "Relics & Rules",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        testTag = "hub_guide_button",
                        onClick = onOpenGuide,
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = stringResource(R.string.home_settings),
                        subtitle = "Audio & Profile",
                        icon = Icons.Rounded.Settings,
                        testTag = "hub_settings_button",
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                }
            }
            UnityBannerAdView(isSdkInitialized = isAdSdkReady)
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(TempleCard.copy(alpha = 0.94f))
            .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextIvory
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(TempleBurgundy)
                .border(1.dp, AntiqueGold, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = BrightGold
            )
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(TempleCard.copy(alpha = 0.92f))
            .border(1.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = RoyalGold,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextIvory,
            maxLines = 1
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            maxLines = 1
        )
    }
}
