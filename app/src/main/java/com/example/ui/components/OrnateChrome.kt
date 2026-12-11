package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.NavyButton
import com.example.ui.theme.NavyButtonLight
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SapphireCore
import com.example.ui.theme.SapphireLight
import com.example.ui.theme.TempleBurgundy
import com.example.ui.theme.TempleMahogany
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory

@Composable
fun OrnateGoldCard(
    modifier: Modifier = Modifier,
    backgroundColor: Brush = Brush.verticalGradient(
        colors = listOf(TempleMahogany, TempleBurgundy)
    ),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(BrightGold, AntiqueGold, BrightGold)),
                shape = RoundedCornerShape(18.dp)
            ),
        content = content
    )
}

@Composable
fun OrnateNavyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .shadow(6.dp, shape)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (enabled) listOf(NavyButtonLight, NavyButton) else listOf(Color(0xFF282E3A), Color(0xFF1A1E26))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(BrightGold, AntiqueGold, BrightGold)),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            if (text.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        if (text.isNotEmpty()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextIvory else TextIvory.copy(alpha = 0.5f),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun OrnateGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (enabled) listOf(BrightGold, RoyalGold, AntiqueGold) else listOf(Color(0xFF554A33), Color(0xFF3E3524))
                )
            )
            .border(width = 1.5.dp, color = Color.White.copy(alpha = 0.6f), shape = shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            if (text.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        if (text.isNotEmpty()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TempleNight,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun JewelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .clip(RoundedCornerShape(50))
            .background(TempleBurgundy)
            .border(
                width = 2.dp,
                brush = Brush.horizontalGradient(listOf(BronzeBorder, BrightGold, BronzeBorder)),
                shape = RoundedCornerShape(50)
            )
            .padding(3.dp)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(SapphireCore, SapphireLight, BrightGold)
                        )
                    )
            )
        }
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    starSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..3) {
            Icon(
                imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (i <= stars) "Earned star $i" else "Empty star $i",
                tint = if (i <= stars) RoyalGold else TextIvory.copy(alpha = 0.35f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun CircularGoldIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    size: Dp = 52.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .size(size)
            .minimumInteractiveComponentSize()
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(NavyButtonLight, NavyButton)
                )
            )
            .border(
                width = 2.5.dp,
                brush = Brush.linearGradient(listOf(BrightGold, AntiqueGold, BrightGold)),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}
