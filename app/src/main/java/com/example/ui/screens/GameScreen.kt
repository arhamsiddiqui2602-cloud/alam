package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ads.UnityBannerAdView
import com.example.data.GameMode
import com.example.game.GridPos
import com.example.game.Match3Engine
import com.example.game.SpecialType
import com.example.game.SwipeDirection
import com.example.ui.components.CircularGoldIconButton
import com.example.ui.components.GemCanvas
import com.example.ui.components.JewelProgressBar
import com.example.ui.components.OrnateGoldButton
import com.example.ui.components.OrnateGoldCard
import com.example.ui.components.OrnateNavyButton
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.NavyButton
import com.example.ui.theme.NavyButtonLight
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TempleBoardDark
import com.example.ui.theme.TempleBoardLight
import com.example.ui.theme.TempleBurgundy
import com.example.ui.theme.TempleMahogany
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted
import com.example.viewmodel.GameUiState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    state: GameUiState,
    soundEnabled: Boolean,
    isAdLoading: Boolean = false,
    isAdSdkReady: Boolean = false,
    onToggleSound: () -> Unit,
    onCellTapped: (GridPos) -> Unit,
    onSwipe: (GridPos, SwipeDirection) -> Unit,
    onHintClicked: () -> Unit,
    onShuffleClicked: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onFinishZen: () -> Unit,
    onOpenGuide: () -> Unit,
    onExitToHome: () -> Unit
) {
    BackHandler {
        if (state.isLevelComplete || state.isGameOver) {
            onExitToHome()
        } else {
            onTogglePause()
        }
    }

    val numFmt = NumberFormat.getNumberInstance(Locale.US)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TempleNight)
    ) {
        // Ancient Jungle Temple Background
        Image(
            painter = painterResource(id = R.drawable.img_temple_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TempleNight.copy(alpha = 0.25f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Controls & Ornate Score Header (matches screenshot top chrome)
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularGoldIconButton(
                        onClick = onToggleSound,
                        testTag = "game_sound_button",
                        size = 48.dp
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Mute sound" else "Unmute sound",
                            tint = BrightGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Center mini emblem badge like screenshot's top dome
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            .background(Brush.verticalGradient(listOf(NavyButtonLight, NavyButton)))
                            .border(
                                1.5.dp,
                                Brush.horizontalGradient(listOf(AntiqueGold, BrightGold, AntiqueGold)),
                                RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = state.mode.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightGold
                        )
                    }

                    CircularGoldIconButton(
                        onClick = onTogglePause,
                        testTag = "game_pause_button",
                        size = 48.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause game",
                            tint = BrightGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Ornate Burgundy-and-Gold Score + Level Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(TempleMahogany, TempleBurgundy)))
                        .border(
                            width = 2.dp,
                            brush = Brush.horizontalGradient(listOf(BronzeBorder, BrightGold, BronzeBorder)),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = numFmt.format(state.score),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextIvory,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("game_score_text")
                    )

                    Text(
                        text = when (state.mode) {
                            GameMode.CLASSIC -> "Level ${state.level.number}"
                            GameMode.BLITZ -> "${state.timeRemainingSec}s"
                            GameMode.ZEN -> "Zen Mode"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("game_level_text")
                    )
                }
            }

            // Center 8x8 Jewel Grid Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .aspectRatio(1f)
                        .shadow(16.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(TempleBoardDark)
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(listOf(BrightGold, BronzeBorder, BrightGold)),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(4.dp)
                ) {
                    val boardPx = constraints.maxWidth.toFloat()
                    val cellPx = boardPx / Match3Engine.BOARD_SIZE

                    // 8x8 Checkerboard + Interactive Gems
                    Column(modifier = Modifier.fillMaxSize()) {
                        state.board.forEachIndexed { r, rowList ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                rowList.forEachIndexed { c, cell ->
                                    val pos = GridPos(r, c)
                                    val isDark = (r + c) % 2 == 0
                                    val isSelected = state.selectedPos == pos
                                    val isHinted = pos in state.hintPositions

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(if (isDark) TempleBoardDark else TempleBoardLight)
                                            .testTag("gem_cell_${r}_${c}")
                                            .pointerInput(pos, cell.id, state.isAnimating, state.isPaused, state.isAdPaused, state.isLevelComplete, state.isGameOver) {
                                                var dragAccumX = 0f
                                                var dragAccumY = 0f
                                                var swipeTriggered = false
                                                detectDragGestures(
                                                    onDragStart = {
                                                        dragAccumX = 0f
                                                        dragAccumY = 0f
                                                        swipeTriggered = false
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        if (!swipeTriggered && !state.isAnimating && !state.isPaused && !state.isAdPaused && !state.isLevelComplete && !state.isGameOver) {
                                                            dragAccumX += dragAmount.x
                                                            dragAccumY += dragAmount.y
                                                            val threshold = cellPx * 0.35f
                                                            if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                                                                swipeTriggered = true
                                                                val dir = if (abs(dragAccumX) > abs(dragAccumY)) {
                                                                    if (dragAccumX > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
                                                                } else {
                                                                    if (dragAccumY > 0) SwipeDirection.DOWN else SwipeDirection.UP
                                                                }
                                                                onSwipe(pos, dir)
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                            .clickable { onCellTapped(pos) }
                                            .padding(1.dp)
                                    ) {
                                        GemCanvas(
                                            gemType = cell.type,
                                            specialType = cell.special,
                                            isSelected = isSelected,
                                            isHinted = isHinted,
                                            isMatched = cell.isMatched
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Explosion Rings Overlay
                    if (state.explosions.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            state.explosions.forEach { fx ->
                                val cx = (fx.col + 0.5f) * cellPx
                                val cy = (fx.row + 0.5f) * cellPx
                                when (fx.special) {
                                    SpecialType.FLAME -> {
                                        drawCircle(
                                            color = Color(0xCCFF8C1A),
                                            radius = cellPx * 1.75f,
                                            center = Offset(cx, cy),
                                            style = Stroke(width = 6f)
                                        )
                                    }
                                    SpecialType.STAR -> {
                                        drawLine(
                                            color = Color(0xEE80EAFF),
                                            start = Offset(0f, cy),
                                            end = Offset(size.width, cy),
                                            strokeWidth = 10f
                                        )
                                        drawLine(
                                            color = Color(0xEE80EAFF),
                                            start = Offset(cx, 0f),
                                            end = Offset(cx, size.height),
                                            strokeWidth = 10f
                                        )
                                    }
                                    SpecialType.HYPERCUBE -> {
                                        drawCircle(
                                            color = BrightGold,
                                            radius = cellPx * 3.5f,
                                            center = Offset(cx, cy),
                                            style = Stroke(width = 8f)
                                        )
                                    }
                                    SpecialType.NONE -> Unit
                                }
                            }
                        }
                    }

                    // Floating Score Popups (just like "100" in screenshot)
                    val cellDp = with(LocalDensity.current) { cellPx.toDp() }
                    state.floatingScores.forEach { popup ->
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (popup.col * cellPx).roundToInt(),
                                        y = (popup.row * cellPx - cellPx * 0.25f).roundToInt()
                                    )
                                }
                                .width(cellDp)
                                .padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = popup.text,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = BrightGold,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Combo / Shuffle Floating Banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.bannerMessage != null,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .shadow(10.dp, RoundedCornerShape(24.dp))
                                .clip(RoundedCornerShape(24.dp))
                                .background(TempleBurgundy.copy(alpha = 0.94f))
                                .border(2.dp, BrightGold, RoundedCornerShape(24.dp))
                                .padding(horizontal = 22.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = state.bannerMessage ?: "",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Progress Bar + HINT/SHUFFLE + Ornate Arch Menu Button (matches screenshot!)
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val progress = when (state.mode) {
                    GameMode.CLASSIC -> state.score.toFloat() / state.level.targetScore.coerceAtLeast(1)
                    GameMode.BLITZ -> state.timeRemainingSec / 90f
                    GameMode.ZEN -> ((state.score % 2000) / 2000f)
                }

                JewelProgressBar(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrnateNavyButton(
                        text = if (isAdLoading) stringResource(R.string.game_ad_loading) else "${stringResource(R.string.game_shuffle)} • AD",
                        onClick = onShuffleClicked,
                        testTag = "game_shuffle_button",
                        enabled = !state.isAnimating && !isAdLoading,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    OrnateNavyButton(
                        text = if (isAdLoading) stringResource(R.string.game_ad_loading) else "${stringResource(R.string.game_hint)} • AD",
                        onClick = onHintClicked,
                        testTag = "game_hint_button",
                        enabled = !state.isAnimating && !isAdLoading,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = BrightGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Ornate golden bottom arch with center circular menu button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        val arch = Path().apply {
                            moveTo(0f, size.height)
                            quadraticTo(size.width * 0.25f, 0f, size.width * 0.5f, 0f)
                            quadraticTo(size.width * 0.75f, 0f, size.width, size.height)
                            close()
                        }
                        drawPath(
                            arch,
                            brush = Brush.verticalGradient(listOf(BrightGold, AntiqueGold, TempleBurgundy))
                        )
                        drawPath(arch, color = BrightGold, style = Stroke(width = 3f))
                    }

                    CircularGoldIconButton(
                        onClick = onTogglePause,
                        testTag = "game_bottom_menu_button",
                        size = 54.dp,
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Open game menu",
                            tint = TextIvory,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                UnityBannerAdView(isSdkInitialized = isAdSdkReady)
            }
        }
    }

    // Pause / Game Menu Modal
    if (state.isPaused && !state.isAdPaused && !state.isLevelComplete && !state.isGameOver) {
        Dialog(onDismissRequest = onTogglePause) {
            OrnateGoldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.game_paused),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrightGold
                    )
                    Text(
                        text = "${state.mode.title} • Score ${numFmt.format(state.score)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OrnateGoldButton(
                        text = "Resume Quest",
                        onClick = onTogglePause,
                        testTag = "pause_resume_button",
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = TempleNight) }
                    )
                    OrnateNavyButton(
                        text = "Restart Stage",
                        onClick = onRestart,
                        testTag = "pause_restart_button",
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = BrightGold) }
                    )
                    if (state.mode == GameMode.ZEN) {
                        OrnateNavyButton(
                            text = "Save & Finish Zen Run",
                            onClick = onFinishZen,
                            testTag = "pause_finish_zen_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OrnateNavyButton(
                        text = "Gem & Relic Guide",
                        onClick = onOpenGuide,
                        testTag = "pause_guide_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OrnateNavyButton(
                        text = "Exit to Home",
                        onClick = onExitToHome,
                        testTag = "pause_exit_button",
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = BrightGold) }
                    )
                }
            }
        }
    }

    // Level Complete Victory Modal
    if (state.isLevelComplete) {
        Dialog(onDismissRequest = {}) {
            OrnateGoldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.game_level_complete),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrightGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Stage ${state.level.number}: ${state.level.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIvory
                    )

                    StarRatingRow(stars = state.starsEarned, starSize = 38.dp)

                    Text(
                        text = "Score: ${numFmt.format(state.score)}  •  +${state.coinsEarned} Coins",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold
                    )
                    Text(
                        text = "Gems Cleared: ${state.gemsCleared}  •  Max Combo: x${state.maxCombo}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (state.level.number < com.example.data.JewelLevels.TOTAL_LEVELS) {
                        OrnateGoldButton(
                            text = "Next Stage (Level ${state.level.number + 1})",
                            onClick = onNextLevel,
                            testTag = "victory_next_level_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OrnateNavyButton(
                        text = "Replay Stage",
                        onClick = onRestart,
                        testTag = "victory_replay_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OrnateNavyButton(
                        text = "Back to Home",
                        onClick = onExitToHome,
                        testTag = "victory_home_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Blitz / Zen Summary Modal
    if (state.isGameOver) {
        Dialog(onDismissRequest = {}) {
            OrnateGoldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (state.mode == GameMode.BLITZ) stringResource(R.string.game_times_up) else "Zen Run Saved",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrightGold
                    )
                    if (state.starsEarned > 0) {
                        StarRatingRow(stars = state.starsEarned, starSize = 34.dp)
                    }
                    Text(
                        text = "Final Score: ${numFmt.format(state.score)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextIvory
                    )
                    Text(
                        text = "+${state.coinsEarned} Coins  •  ${state.gemsCleared} Gems  •  Max x${state.maxCombo}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoyalGold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OrnateGoldButton(
                        text = "Play Again",
                        onClick = onRestart,
                        testTag = "gameover_replay_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OrnateNavyButton(
                        text = "Back to Home",
                        onClick = onExitToHome,
                        testTag = "gameover_home_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
