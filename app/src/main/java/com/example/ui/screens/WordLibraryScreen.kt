package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.audio.SoundFxHelper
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

private enum class LibraryFilterTab {
    ALL,
    FAVORITES,
    MASTERED
}

/**
 * WordLibraryScreen
 *
 * Global vocabulary search across all 15 islands, Favorites & Mastered decks,
 * and an interactive 3D Flip Flashcard study mode backed by real Room SRS stats.
 */
@Composable
fun WordLibraryScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val favoriteWordIds by viewModel.favoriteWordIds.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    val allWords = remember { viewModel.getAllWords() }
    val masteredIds = remember(wordProgressList) {
        wordProgressList.filter { it.isMastered }.map { it.wordId }.toSet()
    }

    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(LibraryFilterTab.ALL) }
    var isFlashcardMode by remember { mutableStateOf(false) }
    var activeStudyDeck by remember { mutableStateOf<List<VocabularyItem>>(emptyList()) }
    var wordForDetail by remember { mutableStateOf<VocabularyItem?>(null) }

    androidx.activity.compose.BackHandler {
        if (isFlashcardMode) isFlashcardMode = false else onBack()
    }

    val filteredWords = remember(allWords, activeTab, searchQuery, favoriteWordIds, masteredIds, targetLanguage) {
        val base = when (activeTab) {
            LibraryFilterTab.ALL -> allWords
            LibraryFilterTab.FAVORITES -> allWords.filter { it.id in favoriteWordIds }
            LibraryFilterTab.MASTERED -> allWords.filter { it.id in masteredIds }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter { item ->
            val translated = (item.translations[targetLanguage.code] ?: "").lowercase()
            item.englishWord.lowercase().contains(q) ||
                translated.contains(q) ||
                item.phonetic.lowercase().contains(q) ||
                item.category.title.lowercase().contains(q)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("word_library_screen")
    ) {
        val isMobile = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = if (isMobile) 14.dp else 24.dp, vertical = 10.dp)
        ) {
            // Top Header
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
                        onClick = { if (isFlashcardMode) isFlashcardMode = false else onBack() },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedBorderColor = SleekPurple,
                        testTag = "word_library_back_btn"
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
                            text = stringResource(R.string.library_title),
                            style = if (isMobile) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${targetLanguage.flagEmoji} ${targetLanguage.displayName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleekPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Flashcards Mode Toggle Button
                FocusableCard(
                    onClick = {
                        if (isFlashcardMode) {
                            SoundFxHelper.playPop()
                            isFlashcardMode = false
                        } else if (filteredWords.isNotEmpty()) {
                            SoundFxHelper.playPop()
                            activeStudyDeck = filteredWords
                            isFlashcardMode = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = if (isFlashcardMode) SleekEmerald else SleekPurple,
                    unfocusedBorderColor = if (isFlashcardMode) SleekEmerald else SleekPurple,
                    focusedBorderColor = SleekGold,
                    testTag = "word_library_flashcard_toggle"
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isFlashcardMode) R.string.library_grid_mode else R.string.library_flashcard_mode
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Input
            if (!isFlashcardMode) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.library_search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.word_dialog_close)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_library_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Filter Pills (All / Favorites / Mastered)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    LibraryTabPill(
                        label = stringResource(R.string.library_tab_all, allWords.size),
                        selected = activeTab == LibraryFilterTab.ALL,
                        accent = SleekOcean,
                        testTag = "library_tab_all",
                        onClick = { activeTab = LibraryFilterTab.ALL }
                    )
                }
                item {
                    LibraryTabPill(
                        label = "❤️ ${stringResource(R.string.explore_favorites_filter, favoriteWordIds.size)}",
                        selected = activeTab == LibraryFilterTab.FAVORITES,
                        accent = SleekCoral,
                        testTag = "library_tab_favorites",
                        onClick = { activeTab = LibraryFilterTab.FAVORITES }
                    )
                }
                item {
                    LibraryTabPill(
                        label = "⭐ ${stringResource(R.string.library_tab_mastered, masteredIds.size)}",
                        selected = activeTab == LibraryFilterTab.MASTERED,
                        accent = SleekEmerald,
                        testTag = "library_tab_mastered",
                        onClick = { activeTab = LibraryFilterTab.MASTERED }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredWords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = if (activeTab == LibraryFilterTab.FAVORITES) "🤍" else "🔎",
                            fontSize = 48.sp
                        )
                        Text(
                            text = stringResource(
                                if (activeTab == LibraryFilterTab.FAVORITES) R.string.explore_favorites_empty
                                else R.string.library_empty_results
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (isFlashcardMode && activeStudyDeck.isNotEmpty()) {
                FlashcardStudyDeck(
                    deck = activeStudyDeck,
                    targetLanguage = targetLanguage,
                    favoriteWordIds = favoriteWordIds,
                    viewModel = viewModel,
                    onExitDeck = { isFlashcardMode = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isMobile) 154.dp else 196.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredWords, key = { it.id }) { item ->
                        val translated = item.translations[targetLanguage.code] ?: item.englishWord
                        val isFav = item.id in favoriteWordIds
                        val isMastered = item.id in masteredIds
                        val catColor = Color(item.category.colorHex)

                        FocusableCard(
                            onClick = {
                                viewModel.speakWord(item)
                                wordForDetail = item
                            },
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = colorScheme.surface,
                            unfocusedBorderColor = if (isMastered) SleekGold.copy(alpha = 0.6f) else colorScheme.outline,
                            focusedBorderColor = catColor,
                            testTag = "library_word_${item.id}"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isMastered) "⭐" else item.category.emoji,
                                        fontSize = 14.sp
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleFavoriteWord(item.id) },
                                        modifier = Modifier.testTag("library_fav_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = stringResource(R.string.word_dialog_favorite),
                                            tint = if (isFav) SleekCoral else colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Text(text = item.emoji, fontSize = 38.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = translated,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.englishWord,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SleekEmerald,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        wordForDetail?.let { item ->
            EnrichedWordDetailDialog(
                item = item,
                targetLanguage = targetLanguage,
                viewModel = viewModel,
                isMastered = item.id in masteredIds,
                categoryColor = Color(item.category.colorHex),
                onDismiss = { wordForDetail = null }
            )
        }
    }
}

@Composable
private fun LibraryTabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    FocusableCard(
        onClick = {
            SoundFxHelper.playPop()
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        backgroundColor = if (selected) accent else colorScheme.surface,
        unfocusedBorderColor = if (selected) accent else colorScheme.outline,
        focusedBorderColor = accent,
        testTag = testTag
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FlashcardStudyDeck(
    deck: List<VocabularyItem>,
    targetLanguage: TargetLanguage,
    favoriteWordIds: Set<String>,
    viewModel: LumiViewModel,
    onExitDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var cardIndex by remember(deck) { mutableIntStateOf(0) }
    var isFlipped by remember(deck, cardIndex) { mutableStateOf(false) }
    var knownCount by remember(deck) { mutableIntStateOf(0) }
    var isDeckComplete by remember(deck) { mutableStateOf(false) }
    var sessionStartMs by remember(deck) { mutableStateOf(System.currentTimeMillis()) }

    val safeIndex = cardIndex.coerceIn(0, (deck.size - 1).coerceAtLeast(0))
    val currentCard = deck[safeIndex]
    val translated = currentCard.translations[targetLanguage.code] ?: currentCard.englishWord
    val isFav = currentCard.id in favoriteWordIds

    LaunchedEffect(currentCard.id, isDeckComplete) {
        if (!isDeckComplete) {
            viewModel.speakWord(currentCard)
        }
    }

    val rotation by androidx.compose.runtime.key(safeIndex) {
        animateFloatAsState(
            targetValue = if (isFlipped) 180f else 0f,
            animationSpec = tween(durationMillis = 360),
            label = "flashcard_flip_$safeIndex"
        )
    }

    if (isDeckComplete) {
        Column(
            modifier = modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🎉", fontSize = 68.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.flashcard_done_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.flashcard_done_summary, knownCount, deck.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SleekEmerald
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onExitDeck,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.library_grid_mode), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        cardIndex = 0
                        knownCount = 0
                        isFlipped = false
                        sessionStartMs = System.currentTimeMillis()
                        isDeckComplete = false
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekPurple),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.ai_quest_play_again), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    fun advanceCard(knewIt: Boolean) {
        if (knewIt) knownCount++
        viewModel.onAnswerGiven(currentCard.id, knewIt)
        if (safeIndex < deck.lastIndex) {
            cardIndex = safeIndex + 1
            isFlipped = false
        } else {
            isDeckComplete = true
            val durationSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).toInt().coerceAtLeast(5)
            viewModel.onSessionCompleted("flashcards", deck.size, knownCount, durationSec)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.flashcard_counter, safeIndex + 1, deck.size),
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.flashcard_tap_to_flip),
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { (safeIndex + 1).toFloat() / deck.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = SleekPurple,
            trackColor = colorScheme.outline.copy(alpha = 0.4f)
        )

        // 3D Flippable Flashcard
        Card(
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(2.dp, if (isFlipped) SleekEmerald else SleekPurple),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .weight(1f)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable {
                    SoundFxHelper.playPop()
                    isFlipped = !isFlipped
                }
                .testTag("flashcard_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (rotation <= 90f) {
                    // Front Face: Target Language + Audio + Favorite
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SleekPurple.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${currentCard.category.emoji} ${currentCard.category.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekPurple,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleFavoriteWord(currentCard.id) },
                                modifier = Modifier.testTag("flashcard_favorite_btn")
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = stringResource(R.string.word_dialog_favorite),
                                    tint = if (isFav) SleekCoral else colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))
                        Text(text = currentCard.emoji, fontSize = 84.sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = translated,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FocusableCard(
                                onClick = { viewModel.speakWord(currentCard, slowOverride = false) },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = SleekOcean.copy(alpha = 0.16f),
                                unfocusedBorderColor = SleekOcean.copy(alpha = 0.5f),
                                focusedBorderColor = SleekOcean,
                                testTag = "flashcard_speak_normal"
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SleekOcean)
                                    Text(stringResource(R.string.word_dialog_pronounce), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                                }
                            }
                            FocusableCard(
                                onClick = { viewModel.speakWord(currentCard, slowOverride = true) },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = SleekPurple.copy(alpha = 0.14f),
                                unfocusedBorderColor = SleekPurple.copy(alpha = 0.45f),
                                focusedBorderColor = SleekPurple,
                                testTag = "flashcard_speak_slow"
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("🐢", fontSize = 16.sp)
                                    Text(stringResource(R.string.slow_speech_short), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                } else {
                    // Back Face: English Meaning + Phonetic + Sound Prompt
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                    ) {
                        Text(text = currentCard.emoji, fontSize = 60.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentCard.englishWord,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = SleekEmerald,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = translated,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        if (currentCard.phonetic.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SleekPurple.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = currentCard.phonetic,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SleekPurple,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (currentCard.soundPrompt.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentCard.soundPrompt,
                                fontSize = 13.sp,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Self-Assessment SRS Buttons (Practice Again / Got It!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { advanceCard(knewIt = false) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, SleekCoral),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("flashcard_practice_again_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = SleekCoral)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.flashcard_practice_again),
                    color = SleekCoral,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { advanceCard(knewIt = true) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .testTag("flashcard_got_it_btn")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.flashcard_got_it),
                    color = Color.White,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
