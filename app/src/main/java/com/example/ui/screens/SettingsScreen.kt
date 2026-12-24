package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TargetLanguage
import com.example.ui.components.FocusableCard
import com.example.ui.components.KidProfileDialog
import com.example.ui.components.ParentalGate
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

/**
 * SettingsScreen
 *
 * Single consolidated home for all Lumi app preferences:
 * - Parental Gate lock/unlock (actually gates parent-protected settings!)
 * - Dark Theme & Sound Effects (immediate comfort controls)
 * - Offline Voice Mode, Daily Practice Goal, Daily Streak Reminders, Active Target Language (parent-gated)
 * - Cross-link card to Parent Analytics & QR Mirror Dashboard
 */
@Composable
fun SettingsScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onOpenParentDashboard: () -> Unit = {}
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = LocalContext.current
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val ttsOfflineMode by viewModel.ttsOfflineMode.collectAsState()
    val userPreferences by viewModel.userPreferences.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isSlowSpeech by viewModel.isSlowSpeechMode.collectAsState()
    val childName by viewModel.childName.collectAsState()
    val childAvatar by viewModel.childAvatar.collectAsState()
    val isDailyReminderEnabled by viewModel.isDailyReminderEnabled.collectAsState()
    val isParentUnlocked by viewModel.isParentModeUnlocked.collectAsState()

    var showParentGateModal by remember { mutableStateOf(false) }
    var showKidProfileDialog by remember { mutableStateOf(false) }
    var pendingParentAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun runParentProtected(action: () -> Unit) {
        if (isParentUnlocked) {
            action()
        } else {
            pendingParentAction = action
            showParentGateModal = true
        }
    }

    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("settings_screen")
    ) {
        val isMobile = maxWidth < 600.dp

        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isMobile) 14.dp else 24.dp,
                end = if (isMobile) 14.dp else 24.dp,
                top = 8.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Adaptive Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        FocusableCard(
                            onClick = onBack,
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = colorScheme.surface,
                            unfocusedBorderColor = colorScheme.outline,
                            focusedBorderColor = SleekEmerald,
                            testTag = "settings_back_button"
                        ) {
                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = if (isMobile) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.settings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Parental Lock / Unlock Pill
                    FocusableCard(
                        onClick = {
                            if (isParentUnlocked) {
                                viewModel.lockParentMode()
                            } else {
                                pendingParentAction = null
                                showParentGateModal = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = if (isParentUnlocked) SleekEmerald else SleekGold,
                        unfocusedBorderColor = if (isParentUnlocked) SleekEmeraldDark else SleekGoldDark,
                        focusedBorderColor = SleekOcean,
                        testTag = "settings_parent_gate_button"
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isParentUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isParentUnlocked) R.string.settings_parent_lock else R.string.settings_parent_unlock
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Parental Verification Status Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isParentUnlocked) {
                            SleekEmerald.copy(alpha = 0.14f)
                        } else {
                            SleekGold.copy(alpha = 0.16f)
                        }
                    ),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (isParentUnlocked) SleekEmerald else SleekGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isParentUnlocked) SleekEmerald else SleekGold,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (isParentUnlocked) R.string.settings_gate_unlocked_title else R.string.settings_gate_locked_title
                                    ),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        if (isParentUnlocked) R.string.settings_gate_unlocked_desc else R.string.settings_gate_locked_desc
                                    ),
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
                                )
                            }
                        }

                        if (!isParentUnlocked) {
                            FocusableCard(
                                onClick = {
                                    pendingParentAction = null
                                    showParentGateModal = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = SleekGold,
                                unfocusedBorderColor = SleekGoldDark,
                                focusedBorderColor = SleekOcean,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "solve_gate_challenge_button"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_solve_challenge),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Dark Theme Toggle (Always Accessible)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDarkMode) SleekPurple.copy(alpha = 0.16f) else SleekGold.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                        contentDescription = null,
                                        tint = if (isDarkMode) SleekPurple else SleekGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = stringResource(R.string.settings_dark_theme_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        if (isDarkMode) R.string.settings_dark_theme_on else R.string.settings_dark_theme_off
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SleekPurple,
                                uncheckedThumbColor = colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("settings_toggle_theme")
                        )
                    }
                }
            }

            // Section 2: Interactive Sound Effects Toggle (Always Accessible)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (userPreferences.isSoundEnabled) SleekGold.copy(alpha = 0.16f) else colorScheme.surfaceVariant,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(if (userPreferences.isSoundEnabled) "🔔" else "🔕", fontSize = 20.sp)
                                }
                            }

                            Column {
                                Text(
                                    text = stringResource(R.string.settings_sound_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        if (userPreferences.isSoundEnabled) R.string.settings_sound_on else R.string.settings_sound_off
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = userPreferences.isSoundEnabled,
                            onCheckedChange = { enabled -> viewModel.setSoundEffectsEnabled(enabled) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SleekGoldDark,
                                uncheckedThumbColor = colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("settings_sound_toggle_switch")
                        )
                    }
                }
            }

            // Section 2B: Slow Speech Mode Toggle (Always Accessible)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSlowSpeech) SleekOcean.copy(alpha = 0.16f) else colorScheme.surfaceVariant,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("🐢", fontSize = 22.sp)
                                }
                            }

                            Column {
                                Text(
                                    text = stringResource(R.string.settings_slow_speech_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        if (isSlowSpeech) R.string.settings_slow_speech_on else R.string.settings_slow_speech_off
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = isSlowSpeech,
                            onCheckedChange = { enabled -> viewModel.setSlowSpeechMode(enabled) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SleekOcean,
                                uncheckedThumbColor = colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("settings_slow_speech_switch")
                        )
                    }
                }
            }

            // Section 2C: Kid Profile Customization Card
            item {
                FocusableCard(
                    onClick = { showKidProfileDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = colorScheme.surface,
                    unfocusedBorderColor = colorScheme.outline,
                    focusedBorderColor = SleekPurple,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_kid_profile_card"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekPurple.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(childAvatar, fontSize = 24.sp)
                                }
                            }

                            Column {
                                Text(
                                    text = stringResource(R.string.kid_profile_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = childName.ifBlank { stringResource(R.string.home_kid_default_name) },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SleekPurple
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 3: Offline Text-To-Speech Mode (Parent-Gated)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (ttsOfflineMode) SleekEmerald.copy(alpha = 0.16f) else SleekOcean.copy(alpha = 0.16f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (ttsOfflineMode) Icons.Default.WifiOff else Icons.Default.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = if (ttsOfflineMode) SleekEmerald else SleekOcean,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_tts_title),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface
                                        )
                                        if (!isParentUnlocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = SleekGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(
                                            if (ttsOfflineMode) R.string.settings_tts_on_desc else R.string.settings_tts_off_desc
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (ttsOfflineMode) SleekEmerald else colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Switch(
                                checked = ttsOfflineMode,
                                onCheckedChange = { runParentProtected { viewModel.toggleTtsOfflineMode() } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SleekEmeraldDark,
                                    uncheckedThumbColor = colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("settings_toggle_tts_offline")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.settings_tts_detail),
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            // Section 4: Daily Practice Goal (Parent-Gated)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekCoral.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("🎯", fontSize = 20.sp)
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_daily_goal_title),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                    if (!isParentUnlocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = SleekGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(
                                        R.string.settings_daily_goal_target,
                                        userPreferences.dailyGoalMinutes
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SleekCoral
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(5, 10, 15, 20).forEach { mins ->
                                val isSelected = userPreferences.dailyGoalMinutes == mins
                                FocusableCard(
                                    onClick = { runParentProtected { viewModel.setDailyGoalMinutes(mins) } },
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (isSelected) SleekCoral else colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    unfocusedBorderColor = if (isSelected) SleekCoral else colorScheme.outline,
                                    focusedBorderColor = SleekGold,
                                    modifier = Modifier.weight(1f),
                                    testTag = "goal_option_$mins"
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) Color.White else colorScheme.onSurface,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Daily Streak Reminders (Moved from ParentDashboard, Parent-Gated)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDailyReminderEnabled) SleekCoral.copy(alpha = 0.16f) else colorScheme.surfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isDailyReminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            contentDescription = null,
                                            tint = if (isDailyReminderEnabled) SleekCoral else colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_reminders_title),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface
                                        )
                                        if (!isParentUnlocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = SleekGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(
                                            if (isDailyReminderEnabled) R.string.settings_reminders_on else R.string.settings_reminders_off
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDailyReminderEnabled) SleekCoral else colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Switch(
                                checked = isDailyReminderEnabled,
                                onCheckedChange = { runParentProtected { viewModel.toggleDailyReminder(context) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SleekCoral,
                                    uncheckedThumbColor = colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.testTag("settings_reminders_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.settings_reminders_desc),
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp,
                                modifier = Modifier.weight(1f)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            FocusableCard(
                                onClick = { runParentProtected { viewModel.testDailyReminder(context) } },
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = SleekCoral.copy(alpha = 0.15f),
                                unfocusedBorderColor = SleekCoral.copy(alpha = 0.4f),
                                focusedBorderColor = SleekCoral,
                                testTag = "test_daily_reminder_button"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_reminders_test),
                                        fontWeight = FontWeight.Bold,
                                        color = SleekCoral,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 6: Active Target Curriculum Language (Parent-Gated)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = SleekEmerald
                            )
                            Text(
                                text = stringResource(R.string.settings_language_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            if (!isParentUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = SleekGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_language_desc),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(TargetLanguage.entries.toList()) { lang ->
                                val isSelected = lang == targetLanguage
                                FocusableCard(
                                    onClick = { runParentProtected { viewModel.setLanguage(lang) } },
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = if (isSelected) SleekEmerald else colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    unfocusedBorderColor = if (isSelected) SleekEmeraldDark else colorScheme.outline,
                                    focusedBorderColor = SleekGold,
                                    testTag = "settings_lang_${lang.code}"
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = lang.flagEmoji, fontSize = 18.sp)
                                        Text(
                                            text = lang.displayName,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else colorScheme.onSurface,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 7: Parent Analytics & QR Mirror Shortcut (Replaces duplicated QR canvas)
            item {
                FocusableCard(
                    onClick = { runParentProtected { onOpenParentDashboard() } },
                    shape = RoundedCornerShape(24.dp),
                    backgroundColor = colorScheme.surface,
                    unfocusedBorderColor = SleekGold.copy(alpha = 0.55f),
                    focusedBorderColor = SleekGold,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_open_parent_dashboard_card"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekGold.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode,
                                        contentDescription = null,
                                        tint = SleekGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_open_parent_dashboard),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_open_parent_dashboard_desc),
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = SleekGold
                        )
                    }
                }
            }
        }

        // Parental Gate Challenge Dialog
        if (showParentGateModal) {
            ParentalGate(
                onDismiss = {
                    showParentGateModal = false
                    pendingParentAction = null
                },
                onSuccess = {
                    showParentGateModal = false
                    viewModel.unlockParentMode()
                    val action = pendingParentAction
                    pendingParentAction = null
                    action?.invoke()
                }
            )
        }

        if (showKidProfileDialog) {
            KidProfileDialog(
                currentName = childName,
                currentAvatar = childAvatar,
                onDismiss = { showKidProfileDialog = false },
                onSave = { newName, newAvatar ->
                    viewModel.setChildProfile(newName, newAvatar)
                    showKidProfileDialog = false
                }
            )
        }
    }
}
