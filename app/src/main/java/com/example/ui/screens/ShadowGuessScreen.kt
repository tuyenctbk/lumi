package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VocabularyItem
import com.example.ui.components.ConfettiCanvas
import com.example.ui.components.FocusableCard
import com.example.ui.components.GameOverView
import com.example.ui.components.LumiMascot
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.viewmodel.LumiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShadowGuessScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()

    val allWords = remember { viewModel.getAllWords() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var currentRound by remember { mutableIntStateOf(1) }
    val totalRounds = 5
    var correctCount by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }

    var targetItem by remember { mutableStateOf(allWords.randomOrNull()) }
    var options by remember { mutableStateOf(emptyList<VocabularyItem>()) }
    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    var isRevealed by remember { mutableStateOf(false) }
    var confettiTrigger by remember { mutableStateOf(false) }

    fun nextRound() {
        val target = allWords.randomOrNull() ?: return
        targetItem = target
        val distractors = allWords.filter { it.id != target.id }.shuffled().take(2)
        options = (distractors + target).shuffled()
        selectedOptionId = null
        isRevealed = false
        confettiTrigger = false
    }

    LaunchedEffect(currentRound) {
        nextRound()
        delay(400)
        viewModel.speakLumi("Who is hiding in this mystery shadow?")
    }

    val activeTarget = targetItem
    if (activeTarget == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isMobile = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = if (isMobile) 16.dp else 24.dp,
                    end = if (isMobile) 16.dp else 24.dp,
                    top = 10.dp,
                    bottom = if (isMobile) 96.dp else 120.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusableCard(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedBorderColor = SleekEmerald,
                    modifier = Modifier.size(48.dp),
                    testTag = "shadow_back_button"
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.button_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column {
                    Text(
                        text = stringResource(R.string.game_shadow_guess_title),
                        style = if (isMobile) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.shadow_guess_round, currentRound, totalRounds),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SleekEmerald
                    )
                }
            }

            if (!isGameOver) {
                Spacer(modifier = Modifier.height(18.dp))

                // Shadow Stage
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = if (isRevealed) SleekEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, if (isRevealed) SleekEmerald else MaterialTheme.colorScheme.outline),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(if (isMobile) 124.dp else 140.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeTarget.emoji,
                            fontSize = if (isMobile) 62.sp else 70.sp,
                            modifier = Modifier.alpha(if (isRevealed) 1f else 0.18f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Full-width non-cramped options (vertical cards on narrow mobile, horizontal row on wider screens)
                if (isMobile) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        options.forEach { opt ->
                            ShadowOptionCard(
                                opt = opt,
                                targetItem = activeTarget,
                                targetLanguageCode = targetLanguage.code,
                                selectedOptionId = selectedOptionId,
                                isRevealed = isRevealed,
                                isHorizontalRow = true,
                                modifier = Modifier.fillMaxWidth(),
                                onSelect = {
                                    if (!isRevealed) {
                                        selectedOptionId = opt.id
                                        isRevealed = true
                                        val correct = opt.id == activeTarget.id
                                        viewModel.onAnswerGiven(activeTarget.id, correct)
                                        viewModel.speakWord(activeTarget)
                                        if (correct) {
                                            correctCount++
                                            confettiTrigger = true
                                        }
                                        scope.launch {
                                            delay(2000)
                                            if (currentRound < totalRounds) {
                                                currentRound++
                                            } else {
                                                isGameOver = true
                                                viewModel.onSessionCompleted("shadow_guess", totalRounds, correctCount, 40)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        options.forEach { opt ->
                            ShadowOptionCard(
                                opt = opt,
                                targetItem = activeTarget,
                                targetLanguageCode = targetLanguage.code,
                                selectedOptionId = selectedOptionId,
                                isRevealed = isRevealed,
                                isHorizontalRow = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(210.dp),
                                onSelect = {
                                    if (!isRevealed) {
                                        selectedOptionId = opt.id
                                        isRevealed = true
                                        val correct = opt.id == activeTarget.id
                                        viewModel.onAnswerGiven(activeTarget.id, correct)
                                        viewModel.speakWord(activeTarget)
                                        if (correct) {
                                            correctCount++
                                            confettiTrigger = true
                                        }
                                        scope.launch {
                                            delay(2000)
                                            if (currentRound < totalRounds) {
                                                currentRound++
                                            } else {
                                                isGameOver = true
                                                viewModel.onSessionCompleted("shadow_guess", totalRounds, correctCount, 40)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(24.dp))
                GameOverView(
                    correctCount = correctCount,
                    totalRounds = totalRounds,
                    onPlayAgain = {
                        currentRound = 1
                        correctCount = 0
                        isGameOver = false
                        nextRound()
                    },
                    onBack = onBack
                )
            }
        }

        // Mascot
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = if (isMobile) 12.dp else 24.dp, bottom = 10.dp)
        ) {
            LumiMascot(
                mood = mascotMood,
                isSpeaking = isSpeaking,
                thoughtBubbleEmoji = mascotBubble,
                size = if (isMobile) 72.dp else 108.dp,
                onClick = { viewModel.speakLumi("Match the shape to reveal the colors!") }
            )
        }

        ConfettiCanvas(trigger = confettiTrigger)
    }
}

@Composable
private fun ShadowOptionCard(
    opt: VocabularyItem,
    targetItem: VocabularyItem,
    targetLanguageCode: String,
    selectedOptionId: String?,
    isRevealed: Boolean,
    isHorizontalRow: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit
) {
    val isSelected = selectedOptionId == opt.id
    val isCorrect = opt.id == targetItem.id
    val targetWord = opt.translations[targetLanguageCode] ?: opt.englishWord

    val cardBg = when {
        isRevealed && isSelected && isCorrect -> SleekEmerald.copy(alpha = 0.2f)
        isRevealed && isSelected && !isCorrect -> SleekCoral.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderCol = when {
        isRevealed && isSelected && isCorrect -> SleekEmerald
        isRevealed && isSelected && !isCorrect -> SleekCoral
        else -> SleekEmerald
    }
    val unfocusedBorderCol = when {
        isRevealed && isSelected && isCorrect -> SleekEmerald
        isRevealed && isSelected && !isCorrect -> SleekCoral
        else -> MaterialTheme.colorScheme.outline
    }

    FocusableCard(
        onClick = onSelect,
        shape = RoundedCornerShape(24.dp),
        backgroundColor = cardBg,
        unfocusedBorderColor = unfocusedBorderCol,
        focusedBorderColor = borderCol,
        focusedScale = 1.06f,
        elevation = 4.dp,
        modifier = modifier.testTag("shadow_option_${opt.id}")
    ) {
        if (isHorizontalRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(opt.colorHex).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(opt.colorHex).copy(alpha = 0.3f)),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = opt.emoji, fontSize = 34.sp)
                    }
                }
                Text(
                    text = if (isRevealed) targetWord else opt.englishWord,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(opt.colorHex).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(opt.colorHex).copy(alpha = 0.3f)),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = opt.emoji, fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRevealed) targetWord else opt.englishWord,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
