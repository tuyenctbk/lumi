package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.launch
import com.example.audio.SoundFxHelper
import com.example.data.repository.VocabularyRepository.Sm2Quality
import com.example.model.VocabularyItem
import com.example.ui.components.FocusableCard
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

/**
 * SmartReviewScreen
 *
 * Daily SM-2 spaced repetition review deck:
 * - Surfaces due and missed vocabulary words first (supplemented with fresh words if queue is short).
 * - Shows a tactile flip card with native pronunciation (normal & slow speed).
 * - Lets learners rate recall with Again / Good / Easy, displaying real computed SM-2 intervals.
 * - Re-queues "Again" cards inside the same session until recalled.
 */
@Composable
fun SmartReviewScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onSessionFinished: (score: Int, total: Int, accuracy: Int) -> Unit = { _, _, _ -> }
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val dueWords by viewModel.dueReviewWords.collectAsState()

    val deck = remember { mutableStateListOf<VocabularyItem>() }
    var isDeckLoading by remember { mutableStateOf(true) }
    var initialDeckSize by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var attemptedCount by remember { mutableIntStateOf(0) }
    var completedCount by remember { mutableIntStateOf(0) }
    var easyOrGoodCount by remember { mutableIntStateOf(0) }
    var reQueuedCount by remember { mutableIntStateOf(0) }
    var isSessionComplete by remember { mutableStateOf(false) }
    var sessionStartMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isAdvancing by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val loaded = viewModel.loadSmartReviewSessionDeck(maxCards = 10)
        deck.clear()
        deck.addAll(loaded)
        initialDeckSize = deck.size
        isDeckLoading = false
        isSessionComplete = deck.isEmpty()
        sessionStartMs = System.currentTimeMillis()
    }

    DisposableEffect(Unit) {
        viewModel.setGameActive(true)
        onDispose { viewModel.setGameActive(false) }
    }

    val currentWord = deck.getOrNull(currentIndex)
    val intervalPreview = remember(currentWord?.id, wordProgressList) {
        currentWord?.let { viewModel.previewSm2Intervals(it.id) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colorScheme.background, colorScheme.surfaceVariant.copy(alpha = 0.35f))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        SoundFxHelper.playPop()
                        onBack()
                    },
                    modifier = Modifier.testTag("smart_review_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.button_back),
                        tint = colorScheme.onBackground
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.smart_review_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.smart_review_due_subtitle,
                            dueWords.size,
                            targetLanguage.displayName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SleekEmerald.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (initialDeckSize > 0) "${completedCount.coerceAtMost(initialDeckSize)}/$initialDeckSize" else "0/0",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SleekEmerald
                    )
                }
            }

            // Progress Bar
            val progressFraction = if (initialDeckSize > 0) {
                (completedCount.toFloat() / initialDeckSize.toFloat()).coerceIn(0f, 1f)
            } else 1f
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SleekEmerald,
                trackColor = colorScheme.outline.copy(alpha = 0.35f)
            )

            if (isDeckLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = SleekEmerald)
                }
            } else if (isSessionComplete || currentWord == null) {
                SmartReviewCompleteCard(
                    reviewedCount = attemptedCount,
                    recalledCount = easyOrGoodCount,
                    onPracticeMore = {
                        scope.launch {
                            isDeckLoading = true
                            val nextDeck = viewModel.loadSmartReviewSessionDeck(maxCards = 10)
                            deck.clear()
                            deck.addAll(nextDeck)
                            initialDeckSize = deck.size
                            currentIndex = 0
                            attemptedCount = 0
                            completedCount = 0
                            easyOrGoodCount = 0
                            reQueuedCount = 0
                            sessionStartMs = System.currentTimeMillis()
                            isDeckLoading = false
                            isSessionComplete = deck.isEmpty()
                        }
                    },
                    onDone = onBack
                )
            } else {
                key(currentWord.id, currentIndex) {
                    var isFlipped by remember { mutableStateOf(false) }
                    val rotation by animateFloatAsState(
                        targetValue = if (isFlipped) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "smart_review_flip"
                    )
                    val targetWord = currentWord.translations[targetLanguage.code] ?: currentWord.englishWord

                    LaunchedEffect(currentWord.id) {
                        isAdvancing = false
                        viewModel.speakWord(currentWord)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Flashcard Surface
                        FocusableCard(
                            onClick = {
                                SoundFxHelper.playPop()
                                isFlipped = !isFlipped
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 270.dp)
                                .graphicsLayer {
                                    rotationY = rotation
                                    cameraDistance = 12f * density
                                },
                            shape = RoundedCornerShape(28.dp),
                            backgroundColor = colorScheme.surface,
                            unfocusedBorderColor = if (isFlipped) SleekEmerald else colorScheme.outline,
                            focusedBorderColor = SleekOcean,
                            testTag = "smart_review_card"
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 270.dp)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (rotation <= 90f) {
                                    // Front face: Target language word + emoji + audio prompt
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SleekPurple.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = targetLanguage.flagEmoji + " " + targetLanguage.displayName,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekPurple
                                            )
                                        }
                                        Text(text = currentWord.emoji, fontSize = 72.sp)
                                        Text(
                                            text = targetWord,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Black,
                                            color = colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        if (currentWord.phonetic.isNotBlank()) {
                                            Text(
                                                text = "/${currentWord.phonetic}/",
                                                fontSize = 14.sp,
                                                color = colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.smart_review_tap_to_reveal),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SleekOcean
                                        )
                                    }
                                } else {
                                    // Back face: Meaning + English translation
                                    Column(
                                        modifier = Modifier.graphicsLayer { rotationY = 180f },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SleekEmerald.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.smart_review_meaning_badge),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekEmerald
                                            )
                                        }
                                        Text(text = currentWord.emoji, fontSize = 64.sp)
                                        Text(
                                            text = currentWord.englishWord,
                                            fontSize = 32.sp,
                                            fontWeight = FontWeight.Black,
                                            color = colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = targetWord,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekEmerald,
                                            textAlign = TextAlign.Center
                                        )
                                        if (currentWord.soundPrompt.isNotBlank()) {
                                            Text(
                                                text = currentWord.soundPrompt,
                                                fontSize = 13.sp,
                                                color = colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Audio Controls Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.speakWord(currentWord, slowOverride = false) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_review_listen_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.smart_review_listen),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.smart_review_listen),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { viewModel.speakWord(currentWord, slowOverride = true) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_review_slow_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SlowMotionVideo,
                                    contentDescription = stringResource(R.string.smart_review_slow),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.smart_review_slow),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Rating Area (Reveal Answer CTA before flip, SM-2 buttons after flip)
                        if (!isFlipped) {
                            Button(
                                onClick = {
                                    SoundFxHelper.playPop()
                                    isFlipped = true
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SleekOcean),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("smart_review_reveal_btn")
                            ) {
                                Text(
                                    text = stringResource(R.string.smart_review_show_answer),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.smart_review_how_was_it),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                fun submitRating(quality: Sm2Quality) {
                                    if (isAdvancing) return
                                    isAdvancing = true
                                    viewModel.recordSm2Review(currentWord.id, quality)
                                    attemptedCount++
                                    if (quality == Sm2Quality.AGAIN) {
                                        if (reQueuedCount < 3) {
                                            deck.add(currentWord)
                                            reQueuedCount++
                                        }
                                    } else {
                                        completedCount++
                                        easyOrGoodCount++
                                    }

                                    val nextIdx = currentIndex + 1
                                    if (nextIdx >= deck.size) {
                                        val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(1)
                                        val totalAttempted = attemptedCount.coerceAtLeast(1)
                                        val accuracyFloat = (easyOrGoodCount.toFloat() / totalAttempted).coerceIn(0f, 1f)
                                        viewModel.onSessionCompleted(
                                            gameType = "smart_review",
                                            practicedCount = totalAttempted,
                                            correctCount = easyOrGoodCount,
                                            durationSeconds = durationSec
                                        )
                                        onSessionFinished(easyOrGoodCount * 15, attemptedCount, (accuracyFloat * 100).toInt())
                                        isSessionComplete = true
                                    } else {
                                        currentIndex = nextIdx
                                    }
                                }

                                Sm2RatingButton(
                                    label = stringResource(R.string.sm2_again),
                                    intervalLabel = stringResource(R.string.sm2_interval_soon),
                                    accentColor = SleekCoral,
                                    testTag = "sm2_btn_again",
                                    modifier = Modifier.weight(1f),
                                    onClick = { submitRating(Sm2Quality.AGAIN) }
                                )
                                Sm2RatingButton(
                                    label = stringResource(R.string.sm2_good),
                                    intervalLabel = stringResource(R.string.sm2_interval_days, intervalPreview?.goodDays ?: 1),
                                    accentColor = SleekOcean,
                                    testTag = "sm2_btn_good",
                                    modifier = Modifier.weight(1f),
                                    onClick = { submitRating(Sm2Quality.GOOD) }
                                )
                                Sm2RatingButton(
                                    label = stringResource(R.string.sm2_easy),
                                    intervalLabel = stringResource(R.string.sm2_interval_days, intervalPreview?.easyDays ?: 4),
                                    accentColor = SleekEmerald,
                                    testTag = "sm2_btn_easy",
                                    modifier = Modifier.weight(1f),
                                    onClick = { submitRating(Sm2Quality.EASY) }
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
private fun Sm2RatingButton(
    label: String,
    intervalLabel: String,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        backgroundColor = accentColor.copy(alpha = 0.16f),
        unfocusedBorderColor = accentColor,
        focusedBorderColor = SleekGold,
        modifier = modifier,
        testTag = testTag
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = intervalLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartReviewCompleteCard(
    reviewedCount: Int,
    recalledCount: Int,
    onPracticeMore: () -> Unit,
    onDone: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.5.dp, SleekEmerald.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .testTag("smart_review_complete_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SleekEmerald.copy(alpha = 0.16f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SleekEmerald,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.smart_review_done_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (reviewedCount > 0) {
                    stringResource(R.string.smart_review_done_summary, recalledCount, reviewedCount)
                } else {
                    stringResource(R.string.smart_review_all_caught_up)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onPracticeMore,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("smart_review_practice_more_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.smart_review_practice_more),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekEmeraldDark),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("smart_review_finish_btn")
                ) {
                    Text(
                        text = stringResource(R.string.button_done),
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}
