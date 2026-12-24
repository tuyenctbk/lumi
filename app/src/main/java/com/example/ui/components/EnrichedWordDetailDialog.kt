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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.audio.SoundFxHelper
import com.example.R
import com.example.model.TargetLanguage
import com.example.model.VocabularyItem
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

/**
 * EnrichedWordDetailDialog
 *
 * Kid-friendly interactive vocabulary modal integrating FreeDictionary and Tatoeba services.
 * Features:
 * - Material 3 Dark/Light adaptive styling.
 * - Phonetic pronunciation guide (IPA) & part of speech.
 * - Real human audio from FreeDictionary and SpeechHelper TTS playback.
 * - Offline-graceful dictionary definition lookup.
 * - Bilingual Tatoeba example sentence pairs with tap-to-listen TTS audio and cycling.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnrichedWordDetailDialog(
    item: VocabularyItem,
    targetLanguage: TargetLanguage,
    viewModel: LumiViewModel,
    isMastered: Boolean = false,
    categoryColor: Color = SleekEmerald,
    onDismiss: () -> Unit
) {
    val enrichedDetailsMap by viewModel.enrichedWordDetails.collectAsState()
    val fetchedWords by viewModel.wordDetailsFetched.collectAsState()
    val sentencePairsMap by viewModel.wordSentencePairs.collectAsState()
    val favoriteWordIds by viewModel.favoriteWordIds.collectAsState()

    val cleanWord = item.englishWord.lowercase().trim()
    val tatoebaKey = "${cleanWord}_${targetLanguage.code}"
    val enriched = enrichedDetailsMap[cleanWord]
    val isDefinitionFetched = cleanWord in fetchedWords
    val sentencePairs = sentencePairsMap[tatoebaKey] ?: emptyList()
    val isFavorite = item.id in favoriteWordIds

    var exampleIndex by remember(cleanWord, targetLanguage) { mutableIntStateOf(0) }

    LaunchedEffect(cleanWord, targetLanguage) {
        viewModel.loadWordDetails(cleanWord)
        viewModel.loadSentencePairs(cleanWord)
    }

    val targetWord = item.translations[targetLanguage.code] ?: item.englishWord
    val colorScheme = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(2.dp, categoryColor.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .testTag("word_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Row with Category Badge, Mastery Star, and 48dp Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = categoryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = item.category.title.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = categoryColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (isMastered) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.cd_mastered),
                                tint = SleekGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleFavoriteWord(item.id) },
                            modifier = Modifier.testTag("word_detail_favorite_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isFavorite) SleekCoral.copy(alpha = 0.16f) else colorScheme.surfaceVariant,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = stringResource(R.string.word_dialog_favorite),
                                        tint = if (isFavorite) SleekCoral else colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("word_detail_close_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.surfaceVariant,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.word_dialog_close),
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Big Visual Mascot / Emoji with Radiant Aura
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = categoryColor.copy(alpha = 0.14f),
                    border = BorderStroke(2.dp, categoryColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = item.emoji, fontSize = 52.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Target Word
                Text(
                    text = targetWord,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                // English Meaning
                Text(
                    text = item.englishWord,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SleekEmerald,
                    textAlign = TextAlign.Center
                )

                // Phonetic Transcription & Part of Speech Badge
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    val phonetic = enriched?.phonetic?.ifBlank { item.phonetic } ?: item.phonetic
                    if (phonetic.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SleekPurple.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SleekPurple.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = phonetic,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SleekPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    enriched?.partOfSpeech?.let { pos ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SleekGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SleekGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = pos.lowercase(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Audio Playback Bar (Wraps cleanly on narrow screens)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            if (!enriched?.audioUrl.isNullOrBlank()) {
                                SoundFxHelper.playSoundUrl(enriched!!.audioUrl!!) {
                                    viewModel.speakWord(item)
                                }
                            } else {
                                viewModel.speakWord(item)
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = SleekEmerald.copy(alpha = 0.15f),
                        unfocusedBorderColor = SleekEmerald.copy(alpha = 0.35f),
                        focusedBorderColor = SleekEmerald,
                        testTag = "word_detail_pronounce_btn"
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.word_dialog_pronounce),
                                tint = SleekEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.word_dialog_pronounce),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }
                    }

                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            viewModel.speakWord(item, slowOverride = true)
                        },
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = SleekPurple.copy(alpha = 0.14f),
                        unfocusedBorderColor = SleekPurple.copy(alpha = 0.35f),
                        focusedBorderColor = SleekPurple,
                        testTag = "word_detail_slow_btn"
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(text = "🐢", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.slow_speech_short),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }
                    }

                    FocusableCard(
                        onClick = {
                            SoundFxHelper.playPop()
                            viewModel.playRealSoundEffect(item.id)
                        },
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = SleekOcean.copy(alpha = 0.15f),
                        unfocusedBorderColor = SleekOcean.copy(alpha = 0.35f),
                        focusedBorderColor = SleekOcean,
                        testTag = "word_detail_soundfx_btn"
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = stringResource(R.string.word_dialog_sound_fx),
                                tint = SleekOcean,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.word_dialog_sound_fx),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Dictionary Definition Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.word_dialog_dictionary_insight),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    when {
                        enriched != null -> {
                            Text(
                                text = enriched.definition,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                                lineHeight = 19.sp
                            )

                            if (enriched.example.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "\"${enriched.example}\"",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SleekOcean
                                )
                            }
                        }

                        isDefinitionFetched -> {
                            Text(
                                text = stringResource(R.string.word_dialog_definition_unavailable),
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp
                            )
                        }

                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = SleekEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.word_dialog_fetching_definition),
                                    fontSize = 12.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Bilingual Sentences Card (Tatoeba) with Sentence Audio & Example Cycling
                if (sentencePairs.isNotEmpty()) {
                    val currentPair = sentencePairs[exampleIndex % sentencePairs.size]
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(categoryColor.copy(alpha = 0.1f))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = categoryColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.word_dialog_bilingual_example,
                                        targetLanguage.displayName.substringBefore(" ")
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = categoryColor,
                                    letterSpacing = 0.6.sp
                                )
                            }

                            if (sentencePairs.size > 1) {
                                FocusableCard(
                                    onClick = {
                                        SoundFxHelper.playPop()
                                        exampleIndex = (exampleIndex + 1) % sentencePairs.size
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = colorScheme.surface,
                                    unfocusedBorderColor = categoryColor.copy(alpha = 0.4f),
                                    focusedBorderColor = categoryColor,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                    testTag = "next_example_sentence_btn"
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = categoryColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${stringResource(R.string.word_dialog_next_example)} ${(exampleIndex % sentencePairs.size) + 1}/${sentencePairs.size}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Target language sentence with speak button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentPair.translatedText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekEmerald,
                                lineHeight = 19.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    SoundFxHelper.playPop()
                                    viewModel.speakPhraseAloud(currentPair.translatedText, targetLanguage)
                                },
                                modifier = Modifier.testTag("speak_target_sentence_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.word_dialog_listen_sentence),
                                    tint = SleekEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // English source sentence with speak button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = currentPair.sourceText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    SoundFxHelper.playPop()
                                    viewModel.speakPhraseAloud(currentPair.sourceText, TargetLanguage.ENGLISH)
                                },
                                modifier = Modifier.testTag("speak_english_sentence_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.word_dialog_listen_sentence),
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Close Button
                FocusableCard(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    backgroundColor = categoryColor,
                    focusedBorderColor = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "word_detail_awesome_btn"
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.word_dialog_awesome),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
