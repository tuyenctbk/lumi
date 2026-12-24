package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MascotMood
import com.example.model.VocabularyItem
import com.example.ui.components.FocusableCard
import com.example.ui.components.LumiLottieReaction
import com.example.ui.theme.SleekBackground
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.theme.SleekSurface
import com.example.ui.theme.SleekSurfaceBorder
import com.example.ui.theme.SleekTextDark
import com.example.ui.theme.SleekTextMuted
import com.example.ui.viewmodel.LumiViewModel

enum class QuizDifficulty(val title: String, val timeLimit: Int, val distractorCount: Int) {
    EASY("Easy", 30, 2),
    MEDIUM("Medium", 15, 3),
    HARD("Hard", 10, 4)
}

/**
 * QuizQuestion Model
 */
data class QuizQuestion(
    val targetItem: VocabularyItem,
    val targetTranslation: String,
    val options: List<String>,
    val correctAnswer: String
)

/**
 * QuizScreen
 *
 * Multiple-choice vocabulary game fetching terms from the Room database / repository.
 * Tracks user score, streak combos, and records answer metrics in Room DB.
 */
@Composable
fun QuizScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onFinishQuiz: (score: Int, total: Int) -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val soundManager = remember { com.example.audio.SoundManager.getInstance(context) }
    
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val activeCategory by viewModel.activeCategory.collectAsState()

    val currentCategory = activeCategory
    var selectedDifficulty by remember { mutableStateOf<QuizDifficulty>(QuizDifficulty.EASY) }
    var useAllWords by remember(currentCategory) { mutableStateOf(currentCategory == null) }
    val sessionStartMs = remember { System.currentTimeMillis() }

    // Generate multiple-choice questions stably (never re-shuffled when wordProgress updates mid-quiz)
    val questions: List<QuizQuestion> = remember(currentCategory, useAllWords, targetLanguage, selectedDifficulty) {
        val primaryItems: List<VocabularyItem> = if (!useAllWords && currentCategory != null) {
            viewModel.getWordsForCategory(currentCategory)
        } else {
            viewModel.allVocabulary
        }
        val allVocab = viewModel.allVocabulary
        val pool = primaryItems.shuffled().take(10)

        pool.map { targetItem ->
            val targetTrans = targetItem.translations[targetLanguage.code] ?: targetItem.englishWord
            val distractorCount = selectedDifficulty.distractorCount
            val distractorPool = if (primaryItems.size > distractorCount) primaryItems else allVocab
            val wrongDistractors = distractorPool
                .filter { it.id != targetItem.id }
                .shuffled()
                .map { it.translations[targetLanguage.code] ?: it.englishWord }
                .distinct()
                .filter { it != targetTrans }
                .take(distractorCount)
            val optionsList = (wrongDistractors + targetTrans).shuffled()

            QuizQuestion(
                targetItem = targetItem,
                targetTranslation = targetTrans,
                options = optionsList,
                correctAnswer = targetTrans
            )
        }
    }

    var currentIndex by remember(currentCategory, useAllWords, targetLanguage, selectedDifficulty) { mutableIntStateOf(0) }
    val currentQuestion = questions.getOrNull(currentIndex) ?: questions.firstOrNull()

    var selectedOption by remember(currentCategory, useAllWords, targetLanguage, selectedDifficulty) { mutableStateOf<String?>(null) }
    var isAnswered by remember(currentCategory, useAllWords, targetLanguage, selectedDifficulty) { mutableStateOf(false) }
    var score by remember(currentCategory, useAllWords, targetLanguage, selectedDifficulty) { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(selectedDifficulty.timeLimit) }

    // Timer logic
    LaunchedEffect(currentIndex, isAnswered, selectedDifficulty) {
        timeLeft = selectedDifficulty?.timeLimit ?: 15
        while (timeLeft > 0 && !isAnswered) {
            kotlinx.coroutines.delay(1000)
            timeLeft--
        }
        if (timeLeft == 0 && !isAnswered) {
            isAnswered = true
            soundManager.playEncouragingOops()
            currentQuestion?.targetItem?.let {
                viewModel.speakPromptThenWord("Time's up! The right word is", it, MascotMood.ENCOURAGING)
                viewModel.onAnswerGiven(it.id, false)
            }
        }
    }

    // TTS voice prompt when question changes
    LaunchedEffect(currentIndex, currentQuestion) {
        currentQuestion?.let { q ->
            viewModel.speakWord(q.targetItem)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("quiz_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FocusableCard(
                        onClick = onBack,
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedBorderColor = SleekEmerald,
                        modifier = Modifier.size(48.dp),
                        testTag = "quiz_back_button"
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.button_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.quiz_vocabulary_quiz),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.quiz_question_counter, currentIndex + 1, questions.size),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SleekGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "★ $score XP",
                            fontWeight = FontWeight.Black,
                            color = SleekGoldDark,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { ((currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = SleekEmerald,
                    trackColor = MaterialTheme.colorScheme.outline
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⏱️ $timeLeft s",
                        fontWeight = FontWeight.Bold,
                        color = if (timeLeft <= 5) SleekCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp
                    )

                    if (currentCategory != null) {
                        FocusableCard(
                            onClick = { useAllWords = !useAllWords },
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = if (!useAllWords) SleekEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = if (!useAllWords) SleekEmerald else MaterialTheme.colorScheme.outline,
                            focusedBorderColor = SleekGold,
                            testTag = "quiz_scope_toggle"
                        ) {
                            Text(
                                text = if (!useAllWords) {
                                    "${currentCategory.emoji} ${stringResource(R.string.quiz_island_mode, currentCategory.title)}"
                                } else {
                                    "🌍 ${stringResource(R.string.quiz_all_words)}"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!useAllWords) SleekEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Question Display Card
            currentQuestion?.let { q ->
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = q.targetItem.emoji, fontSize = 58.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = q.targetItem.englishWord,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.quiz_choose_translation, targetLanguage.displayName),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        FocusableCard(
                            onClick = { viewModel.speakWord(q.targetItem) },
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = SleekOcean.copy(alpha = 0.14f),
                            unfocusedBorderColor = SleekOcean.copy(alpha = 0.35f),
                            focusedBorderColor = SleekOcean,
                            testTag = "quiz_audio_prompt_button"
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    stringResource(R.string.quiz_listen_audio),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Multiple Choice Options
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    q.options.forEachIndexed { optIndex, optionText ->
                        val isCorrectOption = optionText == q.correctAnswer
                        val isSelected = selectedOption == optionText

                        val cardBg = when {
                            !isAnswered -> MaterialTheme.colorScheme.surface
                            isCorrectOption -> SleekEmerald.copy(alpha = 0.2f)
                            isSelected -> SleekCoral.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        val borderColor = when {
                            !isAnswered -> MaterialTheme.colorScheme.outline
                            isCorrectOption -> SleekEmerald
                            isSelected -> SleekCoral
                            else -> MaterialTheme.colorScheme.outline
                        }

                        FocusableCard(
                            onClick = {
                                if (!isAnswered) {
                                    selectedOption = optionText
                                    isAnswered = true
                                    val correct = optionText == q.correctAnswer
                                    if (correct) {
                                        score += 20
                                        soundManager.playPositiveAnswerChime()
                                        viewModel.speakLumi("Correct! High five!", MascotMood.HAPPY)
                                    } else {
                                        soundManager.playEncouragingOops()
                                        viewModel.speakPromptThenWord("Almost! The right word is", q.targetItem, MascotMood.ENCOURAGING)
                                    }
                                    viewModel.onAnswerGiven(q.targetItem.id, correct)
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            backgroundColor = cardBg,
                            unfocusedBorderColor = borderColor,
                            focusedBorderColor = SleekGold,
                            testTag = "quiz_option_$optIndex"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = optionText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (isAnswered) {
                                    if (isCorrectOption) {
                                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SleekEmerald)
                                    } else if (isSelected) {
                                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = SleekCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mascot Companion & Next Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val isAnswerCorrect = if (isAnswered) (selectedOption == currentQuestion?.correctAnswer) else null
                LumiLottieReaction(
                    isCorrect = isAnswerCorrect,
                    streakCount = if (isAnswerCorrect == true) (score / 20) else 0,
                    size = 90.dp,
                    customSpeech = when {
                        !isAnswered -> stringResource(R.string.lumi_speech_tap_answer)
                        isAnswerCorrect == true -> stringResource(R.string.lumi_speech_great_job)
                        else -> stringResource(R.string.lumi_speech_keep_practicing)
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (currentIndex < questions.lastIndex) {
                            currentIndex++
                            selectedOption = null
                            isAnswered = false
                        } else {
                            val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(5)
                            val correctCount = (score / 20).coerceIn(0, questions.size)
                            val gameKey = if (!useAllWords && currentCategory != null) "quiz_${currentCategory.id}" else "quiz"
                            viewModel.onSessionCompleted(gameKey, questions.size, correctCount, durationSec)
                            onFinishQuiz(score, questions.size)
                        }
                    },
                    enabled = isAnswered,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quiz_next_button")
                ) {
                    Text(
                        text = if (currentIndex < questions.lastIndex) stringResource(R.string.quiz_next_question) else stringResource(R.string.quiz_see_results),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
