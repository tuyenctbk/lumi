package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundFxHelper
import com.example.R
import com.example.model.LearningCategory
import com.example.model.VocabularyItem
import com.example.ui.components.CardVisualMode
import com.example.ui.components.ConfettiCanvas
import com.example.ui.components.EnrichedWordDetailDialog
import com.example.ui.components.FocusableCard
import com.example.ui.components.FocusableVocabularyCard
import com.example.ui.components.LumiMascot
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.viewmodel.LumiViewModel

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreCategoryScreen(
    category: LearningCategory,
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit = {},
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    androidx.activity.compose.BackHandler { onBack() }
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val bilingualMode by viewModel.bilingualMode.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val favoriteWordIds by viewModel.favoriteWordIds.collectAsState()

    val words = remember(category) { viewModel.getWordsForCategory(category) }
    val masteredCount = remember(words, wordProgressList) {
        val masteredIds = wordProgressList.filter { it.isMastered }.map { it.wordId }.toSet()
        words.count { it.id in masteredIds }
    }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    val favoriteWordsInCategory = remember(words, favoriteWordIds) {
        words.filter { it.id in favoriteWordIds }
    }
    val displayedWords = if (showFavoritesOnly) favoriteWordsInCategory else words

    var selectedWord by remember { mutableStateOf<VocabularyItem?>(words.firstOrNull()) }
    var wordForDetailsDialog by remember { mutableStateOf<VocabularyItem?>(null) }
    var confettiTrigger by remember { mutableStateOf(false) }

    var visualMode by remember { mutableStateOf(CardVisualMode.EMOJI) }

    // Map to cache loaded Pixabay photos and Giphy GIFs for cards
    val photosMap = remember { mutableStateMapOf<String, String>() }
    val gifsMap = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(category, visualMode) {
        if (visualMode == CardVisualMode.REAL_PHOTO) {
            words.forEach { item ->
                if (!photosMap.containsKey(item.id)) {
                    val url = viewModel.pixabayRepository.getImageForWord(item.id)
                    if (url != null) photosMap[item.id] = url
                }
            }
        } else if (visualMode == CardVisualMode.ACTION_GIF) {
            words.forEach { item ->
                if (!gifsMap.containsKey(item.id)) {
                    val url = viewModel.giphyRepository.getGifForAction(item.id)
                    if (url != null) gifsMap[item.id] = url
                }
            }
        }
    }

    val categoryColor = Color(category.colorHex)
    val colorScheme = MaterialTheme.colorScheme

    val iconSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "category_icon_${category.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        val isMobilePortrait = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 1120.dp)
                .align(Alignment.TopCenter)
                .padding(
                    start = if (isMobilePortrait) 14.dp else 24.dp,
                    end = if (isMobilePortrait) 14.dp else 24.dp,
                    top = if (isMobilePortrait) 6.dp else 12.dp,
                    bottom = if (isMobilePortrait) 8.dp else 16.dp
                )
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FocusableCard(
                        onClick = onBack,
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedBorderColor = categoryColor,
                        testTag = "category_back_button"
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = colorScheme.onSurface
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = categoryColor.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .size(if (isMobilePortrait) 36.dp else 44.dp)
                                    .then(iconSharedModifier)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = category.emoji,
                                        fontSize = if (isMobilePortrait) 20.sp else 26.sp
                                    )
                                }
                            }
                            Text(
                                text = category.title,
                                style = if (isMobilePortrait) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = stringResource(R.string.explore_learning_in, targetLanguage.displayName),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = SleekEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Category Mastery Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.5.dp, SleekGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = stringResource(R.string.cd_mastered),
                            tint = SleekGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.explore_mastered_summary, masteredCount, words.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Visual Mode Toggle Strip (Emoji / Real Photo / Action Motion)
            val visualOptions = listOf(
                Triple(CardVisualMode.EMOJI, stringResource(R.string.explore_visual_emoji), Icons.Default.Mood),
                Triple(CardVisualMode.REAL_PHOTO, stringResource(R.string.explore_visual_photo), Icons.Default.Image),
                Triple(CardVisualMode.ACTION_GIF, stringResource(R.string.explore_visual_gif), Icons.Default.Animation)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            onStartQuiz()
                        },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = SleekEmerald,
                        unfocusedBorderColor = SleekEmerald,
                        focusedBorderColor = SleekGold,
                        testTag = "explore_quiz_island_btn"
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.explore_quiz_island),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }
                items(visualOptions) { (mode, label, icon) ->
                    VisualModeChip(
                        label = label,
                        icon = icon,
                        isSelected = visualMode == mode,
                        accentColor = categoryColor,
                        testTag = "visual_mode_${mode.name.lowercase()}",
                        onClick = {
                            SoundFxHelper.playPop()
                            visualMode = mode
                        }
                    )
                }
                item {
                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            showFavoritesOnly = !showFavoritesOnly
                        },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = if (showFavoritesOnly) Color(0xFFFF6B6B) else colorScheme.surface,
                        unfocusedBorderColor = if (showFavoritesOnly) Color(0xFFFF6B6B) else colorScheme.outline,
                        focusedBorderColor = Color(0xFFFF6B6B),
                        testTag = "explore_favorites_filter_btn"
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = if (showFavoritesOnly) "❤️" else "🤍", fontSize = 15.sp)
                            Text(
                                text = stringResource(R.string.explore_favorites_filter, favoriteWordsInCategory.size),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showFavoritesOnly) Color.White else colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (displayedWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(text = "🤍", fontSize = 44.sp)
                        Text(
                            text = stringResource(R.string.explore_favorites_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Adaptive Responsive Vocabulary Grid (2 cols on compact phones, 3-5 cols on tablets/TV)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isMobilePortrait) 152.dp else 200.dp),
                    contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isMobilePortrait) 10.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isMobilePortrait) 10.dp else 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(displayedWords, key = { it.id }) { item ->
                    val progress = wordProgressList.find { it.wordId == item.id }
                    val isMastered = progress?.isMastered == true
                    val targetWord = item.translations[targetLanguage.code] ?: item.englishWord

                    FocusableVocabularyCard(
                        item = item,
                        targetWord = targetWord,
                        isBilingual = bilingualMode,
                        isMastered = isMastered,
                        categoryColor = categoryColor,
                        visualMode = visualMode,
                        realPhotoUrl = photosMap[item.id],
                        gifUrl = gifsMap[item.id],
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isMobilePortrait) 182.dp else 224.dp),
                        onClick = {
                            selectedWord = item
                            viewModel.speakWord(item)
                            confettiTrigger = true
                            wordForDetailsDialog = item
                        },
                            onPlayRealSound = {
                                selectedWord = item
                                viewModel.playRealSoundEffect(item.id)
                            }
                        )
                    }
                }
            }
        }

    androidx.compose.runtime.LaunchedEffect(confettiTrigger) {
        if (confettiTrigger) {
            kotlinx.coroutines.delay(2200)
            confettiTrigger = false
        }
    }

    // Animated Lumi in Corner (scaled neatly on mobile)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 10.dp)
        ) {
            LumiMascot(
                mood = mascotMood,
                isSpeaking = isSpeaking,
                thoughtBubbleEmoji = mascotBubble,
                size = if (isMobilePortrait) 78.dp else 104.dp,
                onClick = {
                    selectedWord?.let {
                        wordForDetailsDialog = it
                        viewModel.speakWord(it)
                    } ?: viewModel.speakLumi("Pick a card to hear its sound!")
                }
            )
        }

        ConfettiCanvas(trigger = confettiTrigger)

        wordForDetailsDialog?.let { item ->
            EnrichedWordDetailDialog(
                item = item,
                targetLanguage = targetLanguage,
                viewModel = viewModel,
                isMastered = wordProgressList.find { it.wordId == item.id }?.isMastered == true,
                categoryColor = categoryColor,
                onDismiss = { wordForDetailsDialog = null }
            )
        }
    }
}

@Composable
private fun VisualModeChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    FocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        backgroundColor = if (isSelected) accentColor else colorScheme.surface,
        unfocusedBorderColor = if (isSelected) accentColor else colorScheme.outline,
        focusedBorderColor = accentColor,
        testTag = testTag
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else colorScheme.onSurface
            )
        }
    }
}
