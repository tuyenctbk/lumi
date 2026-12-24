package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.audio.SoundFxHelper
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore

val KID_AVATAR_CHOICES = listOf("🦊", "🐼", "🦄", "🦁", "🐸", "🐰", "🦉", "🦖")

/**
 * MinimalWelcomeProgressCard
 *
 * Calm, single-surface Home hero combining Kid Profile greeting, Today's Goal progress bar,
 * and collapsible Daily Quests (automatically highlights ready-to-claim star rewards).
 */
@Composable
fun MinimalWelcomeProgressCard(
    childName: String,
    childAvatar: String,
    todayLessons: Int,
    todayWords: Int,
    claimedIds: Set<String>,
    onEditProfile: () -> Unit,
    onClaimQuest: (questId: String, bonusStars: Int) -> Unit,
    onViewAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayName = childName.ifBlank { stringResource(R.string.home_kid_default_name) }
    val targetLessons = 3
    val progress = (todayLessons.toFloat() / targetLessons.toFloat()).coerceIn(0f, 1f)

    val quests = listOf(
        DailyQuestTask("daily_q_lesson_1", "🎯", R.string.daily_quest_lesson_1, todayLessons.coerceAtMost(1), 1, 15, SleekEmerald),
        DailyQuestTask("daily_q_words_5", "📚", R.string.daily_quest_words_5, todayWords.coerceAtMost(5), 5, 20, SleekOcean),
        DailyQuestTask("daily_q_lesson_2", "🚀", R.string.daily_quest_lesson_2, todayLessons.coerceAtMost(2), 2, 25, SleekCoral)
    )
    val claimedCount = quests.count { it.id in claimedIds }
    val readyQuest = quests.firstOrNull { it.id !in claimedIds && it.current >= it.target }
    var questsExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.5.dp, colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_welcome_progress_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Avatar + Greeting (tap to edit) + Clean Progress Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusableCard(
                    onClick = {
                        SoundFxHelper.playPop()
                        onEditProfile()
                    },
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = SleekPurple,
                    modifier = Modifier.weight(1f),
                    testTag = "home_kid_profile_card"
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SleekPurple.copy(alpha = 0.16f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = childAvatar, fontSize = 20.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_kid_greeting, displayName),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.home_today_goal_short, todayLessons.coerceAtMost(targetLessons), targetLessons),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Expand/Collapse Daily Quests Pill (or instant Claim CTA if a quest is ready!)
                if (readyQuest != null) {
                    FocusableCard(
                        onClick = { onClaimQuest(readyQuest.id, readyQuest.rewardStars) },
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = SleekGold,
                        unfocusedBorderColor = SleekGoldDark,
                        focusedBorderColor = SleekEmerald,
                        testTag = "claim_${readyQuest.id}"
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.daily_quest_claim, readyQuest.rewardStars),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            questsExpanded = !questsExpanded
                        },
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.6f),
                        focusedBorderColor = SleekEmerald,
                        testTag = "home_toggle_quests_btn"
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "🎯 $claimedCount/${quests.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (questsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = stringResource(R.string.daily_quests_title),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Calm Daily Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SleekEmerald,
                trackColor = colorScheme.outline.copy(alpha = 0.35f)
            )

            // Expandable Daily Quests Drawer (hidden by default to keep Home calm & minimal)
            AnimatedVisibility(visible = questsExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    quests.forEach { task ->
                        val isClaimed = task.id in claimedIds
                        val isReady = !isClaimed && task.current >= task.target
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isClaimed) SleekEmerald.copy(alpha = 0.10f)
                                    else colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = task.emoji, fontSize = 18.sp)
                            Text(
                                text = stringResource(task.titleRes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            when {
                                isClaimed -> Text(
                                    text = "✓",
                                    fontWeight = FontWeight.Black,
                                    color = SleekEmerald
                                )
                                isReady -> FocusableCard(
                                    onClick = { onClaimQuest(task.id, task.rewardStars) },
                                    shape = RoundedCornerShape(10.dp),
                                    backgroundColor = SleekGold,
                                    unfocusedBorderColor = SleekGoldDark,
                                    focusedBorderColor = SleekEmerald,
                                    testTag = "claim_expanded_${task.id}"
                                ) {
                                    Box(
                                        modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+${task.rewardStars} ★",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color.White
                                        )
                                    }
                                }
                                else -> Text(
                                    text = "${task.current}/${task.target}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FocusableCard(
                            onClick = onViewAnalytics,
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = SleekOcean,
                            testTag = "home_view_stats_link"
                        ) {
                            Box(
                                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.home_view_progress_link),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekOcean
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KidProfileGreetingBar(
    childName: String,
    childAvatar: String,
    isSlowSpeech: Boolean,
    onEditProfile: () -> Unit,
    onToggleSlowSpeech: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val displayName = childName.ifBlank { stringResource(R.string.home_kid_default_name) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FocusableCard(
            onClick = {
                SoundFxHelper.playPop()
                onEditProfile()
            },
            shape = RoundedCornerShape(20.dp),
            backgroundColor = colorScheme.surface,
            unfocusedBorderColor = colorScheme.outline,
            focusedBorderColor = SleekPurple,
            modifier = Modifier.weight(1f),
            testTag = "home_kid_profile_card"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SleekPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, SleekPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = childAvatar, fontSize = 22.sp)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_kid_greeting, displayName),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.home_kid_customize),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.kid_profile_title),
                    tint = SleekPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Quick Slow Speech Mode Toggle Pill (48dp+ touch target)
        FocusableCard(
            onClick = {
                SoundFxHelper.playPop()
                onToggleSlowSpeech()
            },
            shape = RoundedCornerShape(20.dp),
            backgroundColor = if (isSlowSpeech) SleekOcean.copy(alpha = 0.18f) else colorScheme.surface,
            unfocusedBorderColor = if (isSlowSpeech) SleekOcean else colorScheme.outline,
            focusedBorderColor = SleekOcean,
            testTag = "home_slow_speech_pill"
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = "🐢", fontSize = 18.sp)
                Text(
                    text = stringResource(R.string.slow_speech_short),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSlowSpeech) SleekOcean else colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KidProfileDialog(
    currentName: String,
    currentAvatar: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var selectedAvatar by remember(currentAvatar) { mutableStateOf(currentAvatar.ifBlank { "🦊" }) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.5.dp, SleekPurple.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("kid_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SleekPurple.copy(alpha = 0.16f),
                    border = BorderStroke(2.dp, SleekPurple),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = selectedAvatar, fontSize = 38.sp)
                    }
                }

                Text(
                    text = stringResource(R.string.kid_profile_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.kid_profile_pick_avatar),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KID_AVATAR_CHOICES.forEachIndexed { idx, avatar ->
                        val isSelected = avatar == selectedAvatar
                        FocusableCard(
                            onClick = {
                                SoundFxHelper.playPop()
                                selectedAvatar = avatar
                            },
                            shape = CircleShape,
                            backgroundColor = if (isSelected) SleekPurple.copy(alpha = 0.22f) else colorScheme.surfaceVariant,
                            unfocusedBorderColor = if (isSelected) SleekPurple else colorScheme.outline,
                            focusedBorderColor = SleekGold,
                            testTag = "kid_avatar_choice_$idx"
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = avatar, fontSize = 26.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 24) nameInput = it },
                    label = { Text(stringResource(R.string.kid_profile_name_label)) },
                    placeholder = { Text(stringResource(R.string.kid_profile_name_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kid_profile_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kid_profile_cancel_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.button_cancel),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            SoundFxHelper.playCorrectChime()
                            onSave(nameInput, selectedAvatar)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekPurple),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kid_profile_save_btn")
                    ) {
                        Text(
                            text = stringResource(R.string.kid_profile_save),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class DailyQuestTask(
    val id: String,
    val emoji: String,
    val titleRes: Int,
    val current: Int,
    val target: Int,
    val rewardStars: Int,
    val accentColor: Color
)

@Composable
fun DailyQuestChecklistCard(
    todayLessons: Int,
    todayWords: Int,
    claimedIds: Set<String>,
    onClaimQuest: (questId: String, bonusStars: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val tasks = listOf(
        DailyQuestTask(
            id = "daily_q_lesson_1",
            emoji = "🎯",
            titleRes = R.string.daily_quest_lesson_1,
            current = todayLessons.coerceAtMost(1),
            target = 1,
            rewardStars = 15,
            accentColor = SleekEmerald
        ),
        DailyQuestTask(
            id = "daily_q_words_5",
            emoji = "📚",
            titleRes = R.string.daily_quest_words_5,
            current = todayWords.coerceAtMost(5),
            target = 5,
            rewardStars = 20,
            accentColor = SleekOcean
        ),
        DailyQuestTask(
            id = "daily_q_lesson_2",
            emoji = "🚀",
            titleRes = R.string.daily_quest_lesson_2,
            current = todayLessons.coerceAtMost(2),
            target = 2,
            rewardStars = 25,
            accentColor = SleekCoral
        )
    )

    val completedCount = tasks.count { it.id in claimedIds }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.5.dp, colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_quests_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🗓️", fontSize = 20.sp)
                    Column {
                        Text(
                            text = stringResource(R.string.daily_quests_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.daily_quests_subtitle),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SleekGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SleekGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$completedCount / ${tasks.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SleekGoldDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            tasks.forEach { task ->
                val isClaimed = task.id in claimedIds
                val isReadyToClaim = !isClaimed && task.current >= task.target
                val progress = (task.current.toFloat() / task.target.toFloat()).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isClaimed) SleekEmerald.copy(alpha = 0.10f)
                            else colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = task.emoji, fontSize = 22.sp)

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(task.titleRes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${task.current}/${task.target}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (isClaimed) SleekEmerald else task.accentColor,
                            trackColor = colorScheme.outline.copy(alpha = 0.35f)
                        )
                    }

                    when {
                        isClaimed -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = stringResource(R.string.daily_quest_claimed),
                                    tint = SleekEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.daily_quest_claimed),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekEmeraldDark
                                )
                            }
                        }

                        isReadyToClaim -> {
                            FocusableCard(
                                onClick = { onClaimQuest(task.id, task.rewardStars) },
                                shape = RoundedCornerShape(14.dp),
                                backgroundColor = SleekGold,
                                unfocusedBorderColor = SleekGoldDark,
                                focusedBorderColor = SleekEmerald,
                                testTag = "claim_${task.id}"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.daily_quest_claim, task.rewardStars),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SleekGold.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "+${task.rewardStars} ★",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekGoldDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
