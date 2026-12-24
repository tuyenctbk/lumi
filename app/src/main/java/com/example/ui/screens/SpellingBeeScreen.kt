package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundManager
import com.example.model.MascotMood
import com.example.model.VocabularyItem
import com.example.ui.components.ConfettiCanvas
import com.example.ui.components.FocusableCard
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.viewmodel.LumiViewModel

/**
 * SpellingBeeScreen
 *
 * Word Builder / Spelling Bee Game with adaptive FlowRow letter tiles,
 * dark mode Material 3 theming, and safe system-bar insets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpellingBeeScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = LocalContext.current
    val soundManager = remember { SoundManager.getInstance(context) }
    val targetLanguage by viewModel.targetLanguage.collectAsState()

    val activeCategory by viewModel.activeCategory.collectAsState()
    val sessionStartMs = remember(targetLanguage, activeCategory) { System.currentTimeMillis() }

    val gameWords: List<VocabularyItem> = remember(targetLanguage, activeCategory) {
        viewModel.currentCategoryWords.shuffled().take(8)
    }

    var currentWordIndex by remember(targetLanguage, activeCategory) { mutableIntStateOf(0) }
    val currentItem = gameWords.getOrNull(currentWordIndex) ?: gameWords.firstOrNull()

    val targetText = remember(currentItem, targetLanguage) {
        val raw = currentItem?.translations?.get(targetLanguage.code) ?: currentItem?.englishWord ?: "CAT"
        raw.substringBefore("(").trim().uppercase()
    }

    val expectedLetters = remember(targetText) {
        targetText.filter { it.isLetter() }
    }

    val availableLetters = remember(expectedLetters) {
        expectedLetters.toList().shuffled()
    }

    val selectedTileIndices = remember(expectedLetters, currentWordIndex, targetLanguage) { mutableStateListOf<Int>() }
    var isCorrect by remember(expectedLetters, currentWordIndex, targetLanguage) { mutableStateOf<Boolean?>(null) }
    var score by remember(targetLanguage, activeCategory) { mutableIntStateOf(0) }
    var confettiTrigger by remember(expectedLetters, currentWordIndex, targetLanguage) { mutableStateOf(false) }

    LaunchedEffect(currentWordIndex, currentItem, targetText) {
        selectedTileIndices.clear()
        isCorrect = null
        confettiTrigger = false
        currentItem?.let {
            viewModel.speakLumi(targetText, MascotMood.HAPPY)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompact = maxWidth < 600.dp
            val slotSize = if (expectedLetters.length > 7 && isCompact) 42.dp else 48.dp
            val tileSize = if (expectedLetters.length > 7 && isCompact) 48.dp else 54.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isCompact) 16.dp else 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FocusableCard(
                        onClick = onBack,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("spelling_bee_back_btn")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.button_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.spelling_bee_title),
                            fontSize = if (isCompact) 20.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.spelling_bee_word_counter, currentWordIndex + 1, gameWords.size),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SleekGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, SleekGold)
                    ) {
                        Text(
                            text = stringResource(R.string.game_score_pts, score),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { (currentWordIndex + 1).toFloat() / gameWords.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = SleekGold,
                    trackColor = MaterialTheme.colorScheme.outline
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Word Target Image & Emoji Card
                currentItem?.let { item ->
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = item.emoji, fontSize = if (isCompact) 56.sp else 64.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FocusableCard(
                                    onClick = {
                                        viewModel.speakLumi(targetText, MascotMood.HAPPY)
                                        soundManager.playPositiveAnswerChime()
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = stringResource(R.string.game_listen),
                                            tint = SleekOcean
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.soundPrompt.ifBlank { item.englishWord },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Wrapping Letter Input Slots
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    expectedLetters.forEachIndexed { index, _ ->
                        val tileIdx = selectedTileIndices.getOrNull(index)
                        val typedChar = tileIdx?.let { availableLetters.getOrNull(it) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (typedChar != null) SleekOcean.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                2.dp,
                                when {
                                    isCorrect == true -> SleekEmerald
                                    isCorrect == false -> SleekCoral
                                    typedChar != null -> SleekOcean
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            modifier = Modifier.size(slotSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = typedChar?.toString() ?: "_",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (typedChar != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Wrapping Scrambled Letter Tiles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableLetters.forEachIndexed { index, char ->
                        val isUsed = index in selectedTileIndices

                        FocusableCard(
                            onClick = {
                                if (!isUsed && selectedTileIndices.size < expectedLetters.length) {
                                    selectedTileIndices.add(index)
                                    soundManager.playPop()

                                    val currentAttempt = selectedTileIndices
                                        .mapNotNull { availableLetters.getOrNull(it) }
                                        .joinToString("")
                                    if (currentAttempt.length == expectedLetters.length) {
                                        if (currentAttempt.equals(expectedLetters, ignoreCase = true)) {
                                            isCorrect = true
                                            score += 20
                                            confettiTrigger = true
                                            soundManager.playPositiveAnswerChime()
                                            viewModel.speakLumi("Awesome! You spelled $targetText correctly!", MascotMood.CELEBRATING)
                                            currentItem?.let { viewModel.onAnswerGiven(it.id, true) }
                                        } else {
                                            isCorrect = false
                                            soundManager.playEncouragingOops()
                                            viewModel.speakLumi("Try again! Let's check the letters.", MascotMood.ENCOURAGING)
                                            currentItem?.let { viewModel.onAnswerGiven(it.id, false) }
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .size(tileSize)
                                .testTag("spelling_tile_$index")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (isUsed) MaterialTheme.colorScheme.surfaceVariant else SleekGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = char.toString(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUsed) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Buttons: Backspace & Reset
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            if (selectedTileIndices.isNotEmpty()) {
                                selectedTileIndices.removeAt(selectedTileIndices.size - 1)
                                isCorrect = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SleekCoral),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = stringResource(R.string.button_delete),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.button_delete), color = Color.White)
                    }

                    Button(
                        onClick = {
                            selectedTileIndices.clear()
                            isCorrect = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.button_clear),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.button_clear), color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isCorrect == true) {
                    Button(
                        onClick = {
                            if (currentWordIndex < gameWords.size - 1) {
                                currentWordIndex++
                            } else {
                                val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(5)
                                val solvedCount = (score / 20).coerceIn(0, gameWords.size)
                                viewModel.onSessionCompleted("spelling_bee", gameWords.size, solvedCount, durationSec)
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("spelling_next_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = if (currentWordIndex < gameWords.size - 1) {
                                stringResource(R.string.button_next_word)
                            } else {
                                stringResource(R.string.game_finish)
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            ConfettiCanvas(trigger = confettiTrigger)
        }
    }
}
