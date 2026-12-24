package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundManager
import com.example.data.api.OpenApiLessonRepository
import com.example.model.MascotMood
import com.example.model.TargetLanguage
import com.example.model.VocabularyItem
import com.example.ui.components.EnrichedWordDetailDialog
import com.example.ui.components.FocusableCard
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel
import kotlinx.coroutines.launch

/**
 * AiQuestGeneratorScreen
 *
 * Free Open-API Dynamic Quest Creator powered by Datamuse + Wikidata + Free Dictionary.
 * Generates translated multilingual vocabulary packs and includes an Instant Mini-Quiz mode!
 */
@Composable
fun AiQuestGeneratorScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val soundManager = remember { SoundManager.getInstance(context) }
    val openApiRepo = remember { OpenApiLessonRepository() }
    val scope = rememberCoroutineScope()
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val savedQuestPacks by viewModel.savedQuestPacks.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    var topicInput by remember { mutableStateOf("Dinosaurs") }
    var activePackTopic by remember { mutableStateOf("Dinosaurs") }
    var isLoading by remember { mutableStateOf(false) }
    var generatedWords by remember { mutableStateOf<List<VocabularyItem>>(emptyList()) }
    var wordForDetail by remember { mutableStateOf<VocabularyItem?>(null) }

    // Instant Mini-Quiz state
    var isQuizMode by remember { mutableStateOf(false) }
    var quizIndex by remember { mutableIntStateOf(0) }
    var quizCorrectCount by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isAnswered by remember { mutableStateOf(false) }
    var quizFinished by remember { mutableStateOf(false) }
    var quizStartMs by remember { mutableStateOf(0L) }
    var quizRoundSeed by remember { mutableIntStateOf(0) }

    androidx.activity.compose.BackHandler {
        if (isQuizMode) {
            isQuizMode = false
        } else {
            onBack()
        }
    }

    val presetTopics = listOf(
        "Dinosaurs 🦖",
        "Ocean Creatures 🐬",
        "Music Instruments 🎷",
        "Sports & Games ⚽",
        "Superheroes 🦸",
        "Weather & Sky 🌧️"
    )

    LaunchedEffect(Unit) {
        viewModel.speakLumi("Type any topic to create a multilingual Quest!", MascotMood.HAPPY)
    }

    LaunchedEffect(targetLanguage, generatedWords) {
        if (isQuizMode) {
            quizIndex = 0
            quizCorrectCount = 0
            selectedOption = null
            isAnswered = false
            quizFinished = false
        }
    }

    val quizQuestions = remember(generatedWords, targetLanguage, quizRoundSeed) {
        if (generatedWords.size < 2) emptyList()
        else generatedWords.shuffled().map { target ->
            val targetTrans = target.translations[targetLanguage.code] ?: target.englishWord
            val distractors = (generatedWords + viewModel.allVocabulary)
                .filter { it.id != target.id }
                .map { it.translations[targetLanguage.code] ?: it.englishWord }
                .distinct()
                .filter { it != targetTrans }
                .shuffled()
                .take(3)
            Triple(target, targetTrans, (distractors + targetTrans).shuffled())
        }
    }

    fun startMiniQuiz() {
        if (generatedWords.size < 2) return
        quizRoundSeed++
        quizIndex = 0
        quizCorrectCount = 0
        selectedOption = null
        isAnswered = false
        quizFinished = false
        quizStartMs = System.currentTimeMillis()
        isQuizMode = true
        soundManager.playPop()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FocusableCard(
                    onClick = {
                        if (isQuizMode) isQuizMode = false else onBack()
                    },
                    shape = CircleShape,
                    backgroundColor = colorScheme.surface,
                    unfocusedBorderColor = colorScheme.outline,
                    focusedBorderColor = SleekPurple,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_quest_back_btn")
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colorScheme.onSurface
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.ai_quest_title),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${targetLanguage.flagEmoji} ${targetLanguage.displayName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekPurple
                    )
                }

                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isQuizMode && quizQuestions.isNotEmpty()) {
                QuestMiniQuizView(
                    questions = quizQuestions,
                    targetLanguage = targetLanguage,
                    currentIndex = quizIndex,
                    correctCount = quizCorrectCount,
                    selectedOption = selectedOption,
                    isAnswered = isAnswered,
                    quizFinished = quizFinished,
                    onSpeak = { item -> viewModel.speakWord(item) },
                    onSelectOption = { option, isRight ->
                        if (!isAnswered) {
                            selectedOption = option
                            isAnswered = true
                            if (isRight) {
                                quizCorrectCount++
                                soundManager.playPositiveAnswerChime()
                                viewModel.speakLumi("Awesome!", MascotMood.CELEBRATING)
                            } else {
                                soundManager.playEncouragingOops()
                                viewModel.speakLumi("Nice try!", MascotMood.ENCOURAGING)
                            }
                        }
                    },
                    onNext = {
                        if (quizIndex < quizQuestions.lastIndex) {
                            quizIndex++
                            selectedOption = null
                            isAnswered = false
                        } else {
                            quizFinished = true
                            val durationSec = ((System.currentTimeMillis() - quizStartMs) / 1000L).toInt().coerceAtLeast(5)
                            viewModel.onSessionCompleted("ai_quest", quizQuestions.size, quizCorrectCount, durationSec)
                        }
                    },
                    onPlayAgain = { startMiniQuiz() },
                    onBackToCards = { isQuizMode = false }
                )
            } else {
                // Topic Input Box
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text(stringResource(R.string.ai_quest_input_label)) },
                    placeholder = { Text(stringResource(R.string.ai_quest_input_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_quest_topic_input"),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Preset Topic Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(presetTopics) { topicChip ->
                        FocusableCard(
                            onClick = {
                                soundManager.playPop()
                                topicInput = topicChip.substringBefore(" ").trim()
                            },
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = SleekPurple.copy(alpha = 0.14f),
                            unfocusedBorderColor = SleekPurple.copy(alpha = 0.4f),
                            focusedBorderColor = SleekPurple,
                            testTag = "ai_preset_${topicChip.substringBefore(" ").lowercase()}"
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = topicChip,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Saved Custom Quest Packs Row (Offline-Ready Local Library)
                if (savedQuestPacks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_quest_saved_packs, savedQuestPacks.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(savedQuestPacks, key = { it.id }) { pack ->
                            FocusableCard(
                                onClick = {
                                    soundManager.playPop()
                                    topicInput = pack.topic
                                    activePackTopic = pack.topic
                                    generatedWords = pack.words
                                },
                                shape = RoundedCornerShape(18.dp),
                                backgroundColor = colorScheme.surface,
                                unfocusedBorderColor = SleekEmerald.copy(alpha = 0.5f),
                                focusedBorderColor = SleekEmerald,
                                testTag = "saved_pack_${pack.id}"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = pack.emoji, fontSize = 16.sp)
                                    Text(
                                        text = "${pack.topic} (${pack.words.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteQuestPack(pack.id) },
                                        modifier = Modifier.testTag("delete_pack_${pack.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.ai_quest_delete_pack),
                                            tint = SleekCoral,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Generate Button
                Button(
                    onClick = {
                        val requestedTopic = topicInput.trim()
                        if (requestedTopic.isNotBlank() && !isLoading) {
                            isLoading = true
                            soundManager.playPop()
                            scope.launch {
                                try {
                                    val items = openApiRepo.generateCustomAiLesson(requestedTopic)
                                    activePackTopic = requestedTopic
                                    generatedWords = items
                                    soundManager.playPositiveAnswerChime()
                                    viewModel.speakLumi("Generated ${items.size} words for $requestedTopic!", MascotMood.CELEBRATING)
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ai_quest_generate_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekPurple),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.ai_quest_building), color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.ai_quest_generate_btn), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Results Header + Save Pack + Instant Mini-Quiz CTA
                if (generatedWords.isNotEmpty()) {
                    val isCurrentSaved = savedQuestPacks.any {
                        it.topic.equals(activePackTopic.trim(), ignoreCase = true)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ai_quest_items_count, generatedWords.size),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        FocusableCard(
                            onClick = {
                                viewModel.saveQuestPack(activePackTopic.ifBlank { topicInput }, generatedWords)
                            },
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = if (isCurrentSaved) SleekOcean.copy(alpha = 0.16f) else colorScheme.surface,
                            unfocusedBorderColor = SleekOcean,
                            focusedBorderColor = SleekGold,
                            testTag = "ai_quest_save_pack_btn"
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCurrentSaved) Icons.Default.BookmarkAdded else Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = SleekOcean,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isCurrentSaved) R.string.ai_quest_saved_pack else R.string.ai_quest_save_pack
                                    ),
                                    color = SleekOcean,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        FocusableCard(
                            onClick = { startMiniQuiz() },
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = SleekEmerald,
                            unfocusedBorderColor = SleekEmerald,
                            focusedBorderColor = SleekGold,
                            testTag = "ai_quest_play_quiz_btn"
                        ) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.ai_quest_play_quiz),
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(generatedWords, key = { it.id }) { item ->
                            val wordTrans = item.translations[targetLanguage.code] ?: item.englishWord
                            FocusableCard(
                                onClick = {
                                    viewModel.speakWord(item)
                                    soundManager.playPositiveAnswerChime()
                                },
                                shape = RoundedCornerShape(18.dp),
                                backgroundColor = colorScheme.surface,
                                unfocusedBorderColor = colorScheme.outline,
                                focusedBorderColor = SleekPurple,
                                testTag = "ai_word_card_${item.id}"
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    IconButton(
                                        onClick = { wordForDetail = item },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .testTag("ai_word_info_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = item.englishWord,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(text = item.emoji, fontSize = 36.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = wordTrans,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.englishWord,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        wordForDetail?.let { item ->
            EnrichedWordDetailDialog(
                item = item,
                targetLanguage = targetLanguage,
                viewModel = viewModel,
                isMastered = false,
                categoryColor = SleekPurple,
                onDismiss = { wordForDetail = null }
            )
        }
    }
}

@Composable
private fun QuestMiniQuizView(
    questions: List<Triple<VocabularyItem, String, List<String>>>,
    targetLanguage: TargetLanguage,
    currentIndex: Int,
    correctCount: Int,
    selectedOption: String?,
    isAnswered: Boolean,
    quizFinished: Boolean,
    onSpeak: (VocabularyItem) -> Unit,
    onSelectOption: (String, Boolean) -> Unit,
    onNext: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackToCards: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    if (quizFinished) {
        val accuracy = ((correctCount * 100) / questions.size.coerceAtLeast(1)).coerceIn(0, 100)
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.5.dp, SleekGold),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🏆", fontSize = 60.sp)
                Text(
                    text = stringResource(R.string.ai_quest_quiz_done_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.ai_quest_quiz_score, correctCount, questions.size),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SleekEmerald
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SleekGold.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🎯 $accuracy%  •  +${correctCount * 15} ★",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = SleekGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ai_quest_quiz_replay_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_quest_play_again), color = Color.White, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onBackToCards,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ai_quest_back_to_cards_btn")
                ) {
                    Text(stringResource(R.string.ai_quest_back_to_cards), fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val (targetItem, correctAnswer, options) = questions[currentIndex.coerceIn(0, questions.lastIndex)]

    LaunchedEffect(currentIndex) {
        onSpeak(targetItem)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = SleekEmerald,
            trackColor = colorScheme.outline
        )

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.5.dp, colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = targetItem.emoji, fontSize = 54.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = targetItem.englishWord,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.quiz_choose_translation, targetLanguage.displayName),
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                FocusableCard(
                    onClick = { onSpeak(targetItem) },
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = SleekOcean.copy(alpha = 0.14f),
                    unfocusedBorderColor = SleekOcean.copy(alpha = 0.4f),
                    focusedBorderColor = SleekOcean,
                    testTag = "ai_quest_quiz_audio_btn"
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = SleekOcean, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.quiz_listen_audio), fontWeight = FontWeight.Bold, color = SleekOcean, fontSize = 13.sp)
                    }
                }
            }
        }

        options.forEachIndexed { idx, opt ->
            val isRight = opt == correctAnswer
            val isPicked = opt == selectedOption
            val bg = when {
                !isAnswered -> colorScheme.surface
                isRight -> SleekEmerald.copy(alpha = 0.2f)
                isPicked -> SleekCoral.copy(alpha = 0.2f)
                else -> colorScheme.surface
            }
            val border = when {
                !isAnswered -> colorScheme.outline
                isRight -> SleekEmerald
                isPicked -> SleekCoral
                else -> colorScheme.outline
            }
            FocusableCard(
                onClick = { onSelectOption(opt, isRight) },
                shape = RoundedCornerShape(16.dp),
                backgroundColor = bg,
                unfocusedBorderColor = border,
                focusedBorderColor = SleekGold,
                testTag = "ai_quest_quiz_option_$idx"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = opt,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    if (isAnswered) {
                        if (isRight) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SleekEmerald)
                        else if (isPicked) Icon(Icons.Default.Close, contentDescription = null, tint = SleekCoral)
                    }
                }
            }
        }

        Button(
            onClick = onNext,
            enabled = isAnswered,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("ai_quest_quiz_next_btn")
        ) {
            Text(
                text = if (currentIndex < questions.lastIndex) {
                    stringResource(R.string.quiz_next_question)
                } else {
                    stringResource(R.string.quiz_see_results)
                },
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
