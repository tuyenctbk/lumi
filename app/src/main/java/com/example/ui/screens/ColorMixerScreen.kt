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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatColorFill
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LearningCategory
import com.example.ui.components.ConfettiCanvas
import com.example.ui.components.FocusableCard
import com.example.ui.components.GameOverView
import com.example.ui.components.LumiMascot
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekGold
import com.example.ui.viewmodel.LumiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorMixerScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()

    val colorWords = remember { viewModel.getWordsForCategory(LearningCategory.COLORS) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var currentRound by remember { mutableIntStateOf(1) }
    val totalRounds = 4
    var correctCount by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }

    var targetColorItem by remember { mutableStateOf(colorWords.firstOrNull()) }
    var options by remember { mutableStateOf(colorWords.shuffled()) }
    var paintedColor by remember { mutableStateOf<Color?>(null) }
    var confettiTrigger by remember { mutableStateOf(false) }

    fun nextRound() {
        val target = colorWords.randomOrNull() ?: return
        targetColorItem = target
        options = colorWords.shuffled()
        paintedColor = null
        confettiTrigger = false
    }

    LaunchedEffect(currentRound) {
        nextRound()
        val item = targetColorItem ?: return@LaunchedEffect
        delay(400)
        val targetWord = item.translations[targetLanguage.code] ?: item.englishWord
        viewModel.speakLumi("Paint the easel $targetWord!")
        delay(1200)
        viewModel.speakWord(item)
    }

    val activeColorTarget = targetColorItem
    if (activeColorTarget == null) {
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
                .widthIn(max = 860.dp)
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
                    focusedBorderColor = SleekCoral,
                    modifier = Modifier.size(48.dp),
                    testTag = "color_mixer_back_button"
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
                        text = stringResource(R.string.game_color_mixer_title),
                        style = if (isMobile) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.shadow_guess_round, currentRound, totalRounds),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SleekCoral
                    )
                }
            }

            if (!isGameOver) {
                Spacer(modifier = Modifier.height(16.dp))

                val targetText = activeColorTarget.translations[targetLanguage.code] ?: activeColorTarget.englishWord
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = paintedColor ?: MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, if (paintedColor != null) Color.Transparent else MaterialTheme.colorScheme.outline),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(if (isMobile) 132.dp else 150.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FormatColorFill,
                            contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.cd_color_splash),
                            tint = if (paintedColor != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(66.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.color_mixer_pick_bucket, targetText),
                    fontSize = if (isMobile) 20.sp else 22.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                )

                // Wrapping adaptive paint buckets (2 per row on compact phones, up to 4 on wide screens)
                val maxPerRow = if (isMobile) 2 else 4
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = maxPerRow
                ) {
                    options.forEach { opt ->
                        val targetWord = opt.translations[targetLanguage.code] ?: opt.englishWord
                        val isCorrect = opt.id == activeColorTarget.id

                        FocusableCard(
                            onClick = {
                                if (paintedColor == null) {
                                    val chosenColor = Color(opt.colorHex)
                                    paintedColor = chosenColor
                                    viewModel.onAnswerGiven(activeColorTarget.id, isCorrect)
                                    if (isCorrect) {
                                        correctCount++
                                        confettiTrigger = true
                                    }

                                    scope.launch {
                                        delay(2000)
                                        if (currentRound < totalRounds) {
                                            currentRound++
                                        } else {
                                            isGameOver = true
                                            viewModel.onSessionCompleted("color_mixer", totalRounds, correctCount, 30)
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            backgroundColor = Color(opt.colorHex),
                            unfocusedBorderColor = Color(opt.colorHex),
                            focusedBorderColor = SleekGold,
                            focusedScale = 1.08f,
                            elevation = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isMobile) 128.dp else 156.dp)
                                .testTag("color_bucket_${opt.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = "🪣", fontSize = if (isMobile) 36.sp else 42.sp)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = targetWord,
                                        fontSize = if (isMobile) 16.sp else 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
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
                onClick = { viewModel.speakWord(activeColorTarget) }
            )
        }

        ConfettiCanvas(trigger = confettiTrigger)
    }
}
