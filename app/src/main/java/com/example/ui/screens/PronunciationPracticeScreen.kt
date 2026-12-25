package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.model.MascotMood
import com.example.model.VocabularyItem
import com.example.ui.components.FocusableCard
import com.example.ui.components.LumiLottieReaction
import com.example.ui.theme.SleekBackground
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekCoralDark
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.theme.SleekSurface
import com.example.ui.theme.SleekSurfaceBorder
import com.example.ui.theme.SleekTextDark
import com.example.ui.theme.SleekTextMuted
import com.example.ui.viewmodel.LumiViewModel

/**
 * PronunciationPracticeScreen
 *
 * Practice target language vocabulary pronunciation using Android SpeechRecognizer.
 * Features:
 * - Dynamic microphone permission request flow via Compose ActivityResultLauncher.
 * - Speech-to-Text listening with visual ripple animation.
 * - Pronunciation accuracy comparison with target word translations.
 * - Lumi Mascot reactions based on speaking performance.
 */
@Composable
fun PronunciationPracticeScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onFinishLesson: (score: Int, wordsCount: Int) -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = LocalContext.current
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val activeCategory by viewModel.activeCategory.collectAsState()
    val enrichedDetailsMap by viewModel.enrichedWordDetails.collectAsState()
    val sessionStartMs = remember { System.currentTimeMillis() }

    // Pick 5 vocabulary items stably for practice
    val practiceItems: List<VocabularyItem> = remember(activeCategory, targetLanguage) {
        viewModel.currentCategoryWords.shuffled().take(5)
    }

    var currentIndex by remember(activeCategory, targetLanguage) { mutableIntStateOf(0) }
    val currentItem = practiceItems.getOrNull(currentIndex) ?: practiceItems.firstOrNull()
    val targetTranslation: String = currentItem?.translations?.get(targetLanguage.code)
        ?: currentItem?.englishWord
        ?: "Hello"

    val cleanCurrentWord = currentItem?.englishWord?.lowercase()?.trim() ?: ""
    val enriched = enrichedDetailsMap[cleanCurrentWord]

    LaunchedEffect(cleanCurrentWord) {
        if (cleanCurrentWord.isNotBlank()) {
            viewModel.loadWordDetails(cleanCurrentWord)
        }
    }

    // Speech recognition states
    var isListening by remember(activeCategory, targetLanguage) { mutableStateOf(false) }
    var spokenText by remember(activeCategory, targetLanguage) { mutableStateOf("") }
    var isCorrect by remember(activeCategory, targetLanguage) { mutableStateOf<Boolean?>(null) }
    var score by remember(activeCategory, targetLanguage) { mutableIntStateOf(0) }

    // Microphone Permission Check (re-checked on ON_RESUME after returning from system settings)
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            viewModel.speakLumi("I need microphone access to hear your awesome pronunciation!", MascotMood.ENCOURAGING)
        }
    }

    // SpeechRecognizer lifecycle
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startListening() {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        if (speechRecognizer == null) {
            viewModel.speakLumi("Speech recognition is unavailable on this device, but let's practice listening!", MascotMood.ENCOURAGING)
            return
        }

        if (isListening) {
            try { speechRecognizer.cancel() } catch (_: Exception) {}
            isListening = false
            return
        }

        val capturedItem = currentItem
        val capturedTarget = targetTranslation
        spokenText = "Listening..."
        isListening = true
        isCorrect = null

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, targetLanguage.code)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say $capturedTarget")
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                spokenText = "Try speaking closer to mic"
                viewModel.speakLumi("Give it another try! You can do it!", MascotMood.ENCOURAGING)
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                // Ignore stale recognition callback if user already advanced to another word
                if (currentItem?.id != capturedItem?.id) return
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val heard = matches?.firstOrNull()?.trim() ?: ""
                spokenText = heard

                val matched = heard.isNotBlank() && (
                    heard.equals(capturedTarget, ignoreCase = true) ||
                        heard.contains(capturedTarget, ignoreCase = true) ||
                        capturedTarget.contains(heard, ignoreCase = true)
                )

                isCorrect = matched
                capturedItem?.let { item ->
                    viewModel.onAnswerGiven(item.id, matched)
                }

                if (matched) {
                    score += 20
                    viewModel.speakLumi("Spot on! Outstanding pronunciation!", MascotMood.HAPPY)
                } else {
                    viewModel.speakLumi("Good try! Let me demonstrate the sound once more.", MascotMood.ENCOURAGING)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            speechRecognizer.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            spokenText = "Speech engine error"
        }
    }

    // Pulse animation while mic is active (deferred to graphicsLayer phase)
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScaleState = pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pronunciation_practice_screen"),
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
                    testTag = "pronunciation_back_button"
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
                        text = stringResource(R.string.pronunciation_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.spelling_bee_word_counter, currentIndex + 1, practiceItems.size),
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

            // Target Vocabulary Card
            currentItem?.let { item ->
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = item.emoji, fontSize = 62.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = targetTranslation,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = item.englishWord,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )

                        val phonetic = enriched?.phonetic?.ifBlank { item.phonetic } ?: item.phonetic
                        if (phonetic.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = com.example.ui.theme.SleekPurple.copy(alpha = 0.16f),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Text(
                                    text = phonetic,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = com.example.ui.theme.SleekPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Audio Playback
                        FocusableCard(
                            onClick = {
                                if (!enriched?.audioUrl.isNullOrBlank()) {
                                    com.example.audio.SoundFxHelper.playSoundUrl(enriched.audioUrl!!) {
                                        viewModel.speakLumi(targetTranslation, MascotMood.HAPPY)
                                    }
                                } else {
                                    viewModel.speakLumi(targetTranslation, MascotMood.HAPPY)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            backgroundColor = SleekOcean.copy(alpha = 0.14f),
                            unfocusedBorderColor = SleekOcean.copy(alpha = 0.35f),
                            focusedBorderColor = SleekOcean,
                            testTag = "listen_native_audio_button"
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    stringResource(R.string.quiz_listen_audio),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // Mascot Companion Reaction
            LumiLottieReaction(
                isCorrect = isCorrect,
                streakCount = if (isCorrect == true) 1 else 0,
                size = 104.dp,
                customSpeech = when {
                    isListening -> stringResource(R.string.pronunciation_listening)
                    isCorrect == true -> stringResource(R.string.pronunciation_spot_on)
                    isCorrect == false -> stringResource(R.string.pronunciation_almost)
                    else -> stringResource(R.string.pronunciation_tap_mic)
                }
            )

            // Spoken Transcription & Mic Trigger
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (spokenText.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCorrect == true) SleekEmerald.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isCorrect == true) SleekEmerald else MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = stringResource(R.string.pronunciation_you_said, spokenText),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect == true) SleekEmerald else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                if (!hasMicPermission) {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekCoral),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("grant_mic_permission_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.MicOff, contentDescription = null)
                            Text(stringResource(R.string.permission_mic), fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Surface(
                        onClick = { startListening() },
                        shape = CircleShape,
                        color = if (isListening) SleekCoral else SleekEmerald,
                        border = BorderStroke(3.dp, if (isListening) SleekCoralDark else SleekEmeraldDark),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(76.dp)
                            .graphicsLayer {
                                val s = micScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .testTag("mic_record_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(R.string.pronunciation_tap_mic),
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }

            // Next Word or Finish
            Button(
                onClick = {
                    if (isListening) {
                        try { speechRecognizer?.cancel() } catch (_: Exception) {}
                        isListening = false
                    }
                    if (currentIndex < practiceItems.lastIndex) {
                        currentIndex++
                        spokenText = ""
                        isCorrect = null
                    } else {
                        val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(5)
                        val correctCount = (score / 20).coerceIn(0, practiceItems.size)
                        viewModel.onSessionCompleted("pronunciation", practiceItems.size, correctCount, durationSec)
                        onFinishLesson(score, practiceItems.size)
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SleekOcean),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pronunciation_next_button")
            ) {
                Text(
                    text = if (currentIndex < practiceItems.lastIndex) {
                        stringResource(R.string.button_next_word)
                    } else {
                        stringResource(R.string.pronunciation_finish)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
