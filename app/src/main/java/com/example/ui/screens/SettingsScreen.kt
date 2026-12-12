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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.OrnateGoldCard
import com.example.ui.components.OrnateNavyButton
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TempleCard
import com.example.ui.theme.TempleNight
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextMuted

@Composable
fun SettingsScreen(
    displayName: String,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onSaveDisplayName: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var nameInput by remember(displayName) { mutableStateOf(displayName) }
    var savedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(savedNotice) {
        if (savedNotice) {
            kotlinx.coroutines.delay(1800L)
            savedNotice = false
        }
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = BrightGold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Settings & Profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold
                        )
                    }
                }

                // Audio & Haptics Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(TempleCard.copy(alpha = 0.94f))
                        .border(1.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Gameplay Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = RoyalGold
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Crystal Sound Effects",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextIvory
                            )
                            Text(
                                text = "Chimes, combos, and power blasts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = onToggleSound,
                            modifier = Modifier.testTag("settings_sound_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TempleNight,
                                checkedTrackColor = RoyalGold
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = RoyalGold
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Haptic Feedback",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextIvory
                            )
                            Text(
                                text = "Tactile pulse on gem matches",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            modifier = Modifier.testTag("settings_haptics_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TempleNight,
                                checkedTrackColor = RoyalGold
                            )
                        )
                    }
                }

                // Local Player Profile Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(TempleCard.copy(alpha = 0.94f))
                        .border(1.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = RoyalGold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Player Profile",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                    }

                    Text(
                        text = "Your levels, stars, coins, and high scores are automatically saved on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(30) },
                        label = { Text("Explorer Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrightGold,
                            unfocusedBorderColor = AntiqueGold.copy(alpha = 0.6f),
                            focusedLabelColor = BrightGold,
                            unfocusedLabelColor = TextMuted,
                            focusedTextColor = TextIvory,
                            unfocusedTextColor = TextIvory
                        )
                    )

                    OrnateNavyButton(
                        text = if (savedNotice) "Name Saved" else "Save Explorer Name",
                        onClick = {
                            onSaveDisplayName(nameInput)
                            savedNotice = true
                        },
                        testTag = "settings_save_name_button",
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = if (savedNotice) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = SuccessGreen
                                )
                            }
                        } else null
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
