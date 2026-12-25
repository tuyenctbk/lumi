package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundFxHelper
import com.example.model.LearningCategory
import com.example.model.MascotMood
import androidx.annotation.StringRes
import com.example.ui.components.FocusableCard
import com.example.ui.components.GlobalLoadingWrapper
import com.example.ui.components.SiblingProfileManagerDialog
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMilestoneCelebrationDialog
import com.example.ui.components.LumiQuestModal
import com.example.ui.components.MinimalWelcomeProgressCard
import com.example.ui.components.TopBarHeader
import com.example.ui.components.TvFocusableCard
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekCoralDark
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

enum class GameCategoryFilter {
    FEATURED,
    LISTEN_SPEAK,
    WORDS_QUIZ,
    ARCADE_FUN,
    ALL
}

data class GameShowItem(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val color: Color,
    val colorDark: Color,
    val badge: String,
    val filterCategory: GameCategoryFilter = GameCategoryFilter.ARCADE_FUN,
    val isFeatured: Boolean = false
)

@Composable
fun HomeScreen(
    viewModel: LumiViewModel,
    onNavigateCategory: (LearningCategory) -> Unit,
    onNavigateGame: (String) -> Unit,
    onNavigateParentHub: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onNavigateWorldMap: () -> Unit = { onNavigateGame("world_map") },
    onNavigateParentQrSync: () -> Unit = { onNavigateGame("parent_qr_sync") }
) {
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val points by viewModel.points.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val dailyStats by viewModel.dailyStats.collectAsState()
    val todayLessonsCompleted by viewModel.todayLessonsCompleted.collectAsState()
    val todayWordsPracticed by viewModel.todayWordsPracticed.collectAsState()
    val childName by viewModel.childName.collectAsState()
    val childAvatar by viewModel.childAvatar.collectAsState()
    val kidProfiles by viewModel.kidProfiles.collectAsState()
    val activeProfileId by viewModel.activeProfileId.collectAsState()
    val dueReviewWords by viewModel.dueReviewWords.collectAsState()
    val claimedDailyQuestIds by viewModel.claimedDailyQuestIds.collectAsState()
    val favoriteWordIds by viewModel.favoriteWordIds.collectAsState()
    val activeMilestone by viewModel.activeMilestone.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()

    val activeBreakQuest by viewModel.activePhysicalBreak.collectAsState()
    val isBreakVisible by viewModel.isPhysicalBreakVisible.collectAsState()
    val missedWords by viewModel.missedWords.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var selectedGameFilter by remember { mutableStateOf(GameCategoryFilter.FEATURED) }
    var showKidProfileDialog by remember { mutableStateOf(false) }

    val masteryByCategory = remember(wordProgressList) {
        val masteredIds = wordProgressList.filter { it.isMastered }.map { it.wordId }.toSet()
        LearningCategory.entries.associateWith { category ->
            val words = viewModel.getWordsForCategory(category)
            Pair(words.count { it.id in masteredIds }, words.size)
        }
    }

    val gameShows = remember {
        listOf(
            GameShowItem(
                id = "quiz",
                titleRes = R.string.game_title_quiz,
                subtitleRes = R.string.game_sub_quiz,
                icon = Icons.Default.AutoAwesome,
                color = SleekEmerald,
                colorDark = SleekEmeraldDark,
                badge = "🔥",
                filterCategory = GameCategoryFilter.WORDS_QUIZ,
                isFeatured = true
            ),
            GameShowItem(
                id = "find_it",
                titleRes = R.string.game_title_find_it,
                subtitleRes = R.string.game_sub_find_it,
                icon = Icons.Default.Hearing,
                color = SleekOcean,
                colorDark = SleekOceanDark,
                badge = "🔎",
                filterCategory = GameCategoryFilter.LISTEN_SPEAK,
                isFeatured = true
            ),
            GameShowItem(
                id = "memory_match",
                titleRes = R.string.game_title_memory_match,
                subtitleRes = R.string.game_sub_memory_match,
                icon = Icons.Default.Visibility,
                color = SleekPurple,
                colorDark = Color(0xFF5B1AA8),
                badge = "🎴",
                filterCategory = GameCategoryFilter.WORDS_QUIZ,
                isFeatured = true
            ),
            GameShowItem(
                id = "spelling_bee",
                titleRes = R.string.game_title_spelling_bee,
                subtitleRes = R.string.game_sub_spelling_bee,
                icon = Icons.Default.AutoAwesome,
                color = SleekGold,
                colorDark = SleekGoldDark,
                badge = "🐝",
                filterCategory = GameCategoryFilter.WORDS_QUIZ,
                isFeatured = true
            ),
            GameShowItem(
                id = "ai_quest",
                titleRes = R.string.game_title_ai_quest,
                subtitleRes = R.string.game_sub_ai_quest,
                icon = Icons.Default.AutoAwesome,
                color = SleekCoral,
                colorDark = SleekCoralDark,
                badge = "✨",
                filterCategory = GameCategoryFilter.WORDS_QUIZ,
                isFeatured = true
            ),
            GameShowItem(
                id = "sound_match",
                titleRes = R.string.game_title_sound_match,
                subtitleRes = R.string.game_sub_sound_match,
                icon = Icons.Default.Hearing,
                color = SleekEmerald,
                colorDark = SleekEmeraldDark,
                badge = "🎵",
                filterCategory = GameCategoryFilter.LISTEN_SPEAK
            ),
            GameShowItem(
                id = "pronunciation",
                titleRes = R.string.game_title_pronunciation,
                subtitleRes = R.string.game_sub_pronunciation,
                icon = Icons.Default.RecordVoiceOver,
                color = SleekOcean,
                colorDark = SleekOceanDark,
                badge = "🎤",
                filterCategory = GameCategoryFilter.LISTEN_SPEAK
            ),
            GameShowItem(
                id = "movement_quest",
                titleRes = R.string.game_title_movement_quest,
                subtitleRes = R.string.game_sub_movement_quest,
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                color = SleekEmerald,
                colorDark = SleekEmeraldDark,
                badge = "🏃",
                filterCategory = GameCategoryFilter.LISTEN_SPEAK
            ),
            GameShowItem(
                id = "word_sorter",
                titleRes = R.string.game_title_word_sorter,
                subtitleRes = R.string.game_sub_word_sorter,
                icon = Icons.Default.AutoAwesome,
                color = SleekOcean,
                colorDark = SleekOceanDark,
                badge = "🚂",
                filterCategory = GameCategoryFilter.WORDS_QUIZ
            ),
            GameShowItem(
                id = "balloon_pop",
                titleRes = R.string.game_title_balloon_pop,
                subtitleRes = R.string.game_sub_balloon_pop,
                icon = Icons.Default.AutoAwesome,
                color = SleekCoral,
                colorDark = SleekCoralDark,
                badge = "🎈",
                filterCategory = GameCategoryFilter.ARCADE_FUN,
                isFeatured = true
            ),
            GameShowItem(
                id = "mystery_spotlight",
                titleRes = R.string.game_title_mystery_spotlight,
                subtitleRes = R.string.game_sub_mystery_spotlight,
                icon = Icons.Default.Search,
                color = SleekGold,
                colorDark = Color(0xFFD99B16),
                badge = "🔦",
                filterCategory = GameCategoryFilter.ARCADE_FUN
            ),
            GameShowItem(
                id = "shadow_guess",
                titleRes = R.string.game_title_shadow_guess,
                subtitleRes = R.string.game_sub_shadow_guess,
                icon = Icons.Default.Visibility,
                color = SleekPurple,
                colorDark = Color(0xFF5B1AA8),
                badge = "👤",
                filterCategory = GameCategoryFilter.ARCADE_FUN
            ),
            GameShowItem(
                id = "color_mixer",
                titleRes = R.string.game_title_color_mixer,
                subtitleRes = R.string.game_sub_color_mixer,
                icon = Icons.Default.Palette,
                color = SleekCoral,
                colorDark = SleekCoralDark,
                badge = "🎨",
                filterCategory = GameCategoryFilter.ARCADE_FUN
            ),
            GameShowItem(
                id = "star_catcher",
                titleRes = R.string.game_title_star_catcher,
                subtitleRes = R.string.game_sub_star_catcher,
                icon = Icons.Default.Star,
                color = SleekGold,
                colorDark = SleekGoldDark,
                badge = "⭐",
                filterCategory = GameCategoryFilter.ARCADE_FUN
            )
        )
    }

    val filteredGames = remember(selectedGameFilter, gameShows) {
        when (selectedGameFilter) {
            GameCategoryFilter.FEATURED -> gameShows.filter { it.isFeatured }
            GameCategoryFilter.ALL -> gameShows
            else -> gameShows.filter { it.filterCategory == selectedGameFilter }
        }
    }

    val colorScheme = MaterialTheme.colorScheme

    GlobalLoadingWrapper(
        isLoading = isLoading,
        errorMessage = errorMessage,
        onRetry = { viewModel.reloadContent() }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
        ) {
            val isMobile = maxWidth < 600.dp
            val context = LocalContext.current
            val isTv = remember(context, maxWidth) {
                com.example.ui.util.isAndroidTvDevice(context) || maxWidth >= 840.dp
            }

            val initialFocusRequester = remember { FocusRequester() }

            LaunchedEffect(isTv) {
                if (isTv) {
                    kotlinx.coroutines.delay(350)
                    try {
                        initialFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            }

            val horizontalPad = if (isMobile) 14.dp else 24.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1120.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = if (isMobile) 96.dp else 136.dp)
            ) {
                item(key = "top_bar") {
                    // Lean-back TV & Mobile Top Bar
                    TopBarHeader(
                        targetLanguage = targetLanguage,
                        points = points,
                        streakDays = streakDays,
                        onOpenLanguagePicker = onOpenLanguagePicker,
                        onNavigateParentHub = onNavigateParentHub,
                        onNavigateSettings = { onNavigateGame("settings") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                item(key = "welcome_card") {
                    MinimalWelcomeProgressCard(
                        childName = childName,
                        childAvatar = childAvatar,
                        todayLessons = todayLessonsCompleted,
                        todayWords = todayWordsPracticed,
                        claimedIds = claimedDailyQuestIds,
                        onEditProfile = { showKidProfileDialog = true },
                        onClaimQuest = { questId, bonusStars ->
                            viewModel.claimDailyQuestReward(questId, bonusStars)
                        },
                        onViewAnalytics = { onNavigateGame("analytics") },
                        modifier = Modifier.padding(horizontal = horizontalPad, vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                item(key = "quick_nav_strip") {
                    // Clean 3-Shortcut Strip (Map, My Words/Favorites/Flashcards, Stickers)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickNavPill(
                            emoji = "🗺️",
                            label = stringResource(R.string.home_quick_world_map),
                            focusColor = SleekOcean,
                            testTag = "home_quick_world_map",
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateWorldMap
                        )
                        QuickNavPill(
                            emoji = if (favoriteWordIds.isNotEmpty()) "❤️" else "📖",
                            label = stringResource(R.string.home_quick_my_words),
                            focusColor = SleekPurple,
                            testTag = "home_quick_word_library",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateGame("word_library") }
                        )
                        QuickNavPill(
                            emoji = "🎨",
                            label = stringResource(R.string.home_quick_stickers),
                            focusColor = SleekCoral,
                            testTag = "home_quick_sticker_book",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateGame("sticker_book") }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                item(key = "smart_review_banner") {
                    // Daily SM-2 Smart Review Deck Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 4.dp)
                    ) {
                        val hasDue = dueReviewWords.isNotEmpty()
                        FocusableCard(
                            onClick = { onNavigateGame("smart_review") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            backgroundColor = if (hasDue) SleekEmerald.copy(alpha = 0.14f) else colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            unfocusedBorderColor = if (hasDue) SleekEmerald.copy(alpha = 0.7f) else colorScheme.outline.copy(alpha = 0.6f),
                            focusedBorderColor = SleekOcean,
                            testTag = "smart_review_home_banner"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("🧠", fontSize = 24.sp)
                                    Column {
                                        Text(
                                            text = if (hasDue) {
                                                stringResource(R.string.home_smart_review_due, dueReviewWords.size)
                                            } else {
                                                stringResource(R.string.home_smart_review_fresh)
                                            },
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.home_smart_review_desc),
                                            fontSize = 12.sp,
                                            color = SleekEmerald,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SleekEmerald
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_smart_review_cta),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Review Mistakes Quick Banner (Dark-Mode Safe)
                if (missedWords.isNotEmpty()) {
                    item(key = "review_mistakes_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 6.dp)
                        ) {
                            FocusableCard(
                                onClick = { onNavigateGame("review_mistakes") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                backgroundColor = SleekCoral.copy(alpha = 0.14f),
                                unfocusedBorderColor = SleekCoral.copy(alpha = 0.65f),
                                focusedBorderColor = SleekOcean,
                                testTag = "review_mistakes_quick_banner"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("💡", fontSize = 24.sp)
                                        Column {
                                            Text(
                                                text = stringResource(R.string.home_practice_weak_points, missedWords.size),
                                                fontWeight = FontWeight.Black,
                                                fontSize = 14.sp,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.home_review_missed_desc),
                                                fontSize = 12.sp,
                                                color = SleekCoral,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SleekCoral
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_practice_now),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 1: Explore Worlds & Islands (with mastery counts)
                item(key = "islands_section") {
                    Column(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 8.dp)) {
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
                                    shape = CircleShape,
                                    color = SleekGold.copy(alpha = 0.2f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = SleekGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.home_world_explorer_islands),
                                        style = if (isMobile) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onBackground
                                    )
                                    Text(
                                        text = stringResource(R.string.home_choose_island_subtitle),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurfaceVariant,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val categoryList = remember { LearningCategory.entries.toList() }
                        LazyRow(
                            contentPadding = PaddingValues(end = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusGroup()
                        ) {
                            items(categoryList.size, key = { categoryList[it].id }) { index ->
                                val category = categoryList[index]
                                val (mastered, total) = masteryByCategory[category] ?: Pair(0, 0)
                                CategoryIslandCard(
                                    category = category,
                                    masteredCount = mastered,
                                    totalCount = total,
                                    isMobile = isMobile,
                                    modifier = if (index == 0) Modifier.focusRequester(initialFocusRequester) else Modifier,
                                    onClick = {
                                        viewModel.setActiveCategory(category)
                                        onNavigateCategory(category)
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Section 2: Clean Curated Games Section
                item(key = "games_section") {
                    Column(modifier = Modifier.padding(horizontal = horizontalPad, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.home_lumi_game_shows),
                            style = if (isMobile) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Clean Filter Chips (Defaults to curated Featured games)
                        val filterOptions = listOf(
                            GameCategoryFilter.FEATURED to stringResource(R.string.home_filter_featured),
                            GameCategoryFilter.LISTEN_SPEAK to stringResource(R.string.home_filter_listen),
                            GameCategoryFilter.WORDS_QUIZ to stringResource(R.string.home_filter_words),
                            GameCategoryFilter.ARCADE_FUN to stringResource(R.string.home_filter_arcade),
                            GameCategoryFilter.ALL to stringResource(R.string.home_filter_all)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(filterOptions, key = { it.first.name }) { (filter, label) ->
                                val isSelected = selectedGameFilter == filter
                                FocusableCard(
                                    onClick = {
                                        SoundFxHelper.playPop()
                                        selectedGameFilter = filter
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = if (isSelected) SleekEmerald else colorScheme.surface,
                                    unfocusedBorderColor = if (isSelected) SleekEmeraldDark else colorScheme.outline,
                                    focusedBorderColor = SleekGold,
                                    testTag = "game_filter_${filter.name.lowercase()}"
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
                                            color = if (isSelected) Color.White else colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(end = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusGroup()
                        ) {
                            items(filteredGames, key = { it.id }) { show ->
                                GameShowCard(
                                    item = show,
                                    isMobile = isMobile,
                                    onClick = { onNavigateGame(show.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Show floating Lumi companion only on wide/tablet/TV screens so compact mobile screens stay unobstructed
            if (!isMobile) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 24.dp, bottom = 16.dp)
                ) {
                    LumiMascot(
                        mood = mascotMood,
                        isSpeaking = isSpeaking,
                        thoughtBubbleEmoji = mascotBubble,
                        size = 104.dp,
                        onClick = {
                            val namePart = childName.ifBlank { "friend" }
                            val greetings = listOf(
                                "You are doing amazing, $namePart!",
                                "Which island should we visit next?",
                                "I love learning new words with you!"
                            )
                            viewModel.speakLumi(greetings.random(), MascotMood.HAPPY)
                        }
                    )
                }
            }

            if (activeMilestone != null) {
                LumiMilestoneCelebrationDialog(
                    milestone = activeMilestone!!,
                    onDismiss = { viewModel.dismissMilestone() },
                    onSpeak = { speechText -> viewModel.speakLumi(speechText, MascotMood.SUPERSTAR) }
                )
            }

            if (showKidProfileDialog) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val uiPrefs = remember { context.getSharedPreferences("lumi_ui_prefs", android.content.Context.MODE_PRIVATE) }
                SiblingProfileManagerDialog(
                    profiles = kidProfiles,
                    activeProfileId = activeProfileId,
                    currentName = childName,
                    currentAvatar = childAvatar,
                    onSwitchProfile = { profileId -> viewModel.switchKidProfile(profileId) },
                    onUpdateActiveProfile = { newName, newAvatar ->
                        viewModel.setChildProfile(newName, newAvatar)
                    },
                    onCreateProfile = { newName, newAvatar ->
                        viewModel.createKidProfile(newName, newAvatar, targetLanguage)
                    },
                    onDeleteProfile = { profileId ->
                        viewModel.deleteKidProfile(profileId) { deletedId ->
                            com.example.util.ProfilePrefsHelper.clearProfileData(uiPrefs, deletedId)
                        }
                    },
                    onDismiss = { showKidProfileDialog = false }
                )
            }
        }
    }
}

@Composable
private fun QuickNavPill(
    emoji: String,
    label: String,
    focusColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    TvFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        backgroundColor = colorScheme.surface,
        focusedBorderColor = focusColor,
        unfocusedBorderColor = colorScheme.outline,
        modifier = modifier,
        testTag = testTag
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CategoryIslandCard(
    category: LearningCategory,
    masteredCount: Int = 0,
    totalCount: Int = 0,
    isMobile: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val categoryColor = Color(category.colorHex)
    val colorScheme = MaterialTheme.colorScheme

    TvFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = colorScheme.surface,
        unfocusedBorderColor = colorScheme.outline,
        focusedBorderColor = categoryColor,
        focusedScale = 1.06f,
        elevation = 3.dp,
        modifier = modifier
            .width(if (isMobile) 156.dp else 192.dp)
            .height(if (isMobile) 186.dp else 218.dp)
            .testTag("island_${category.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isMobile) 12.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = categoryColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .size(if (isMobile) 64.dp else 80.dp)
                        .align(Alignment.Center)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = category.emoji, fontSize = if (isMobile) 34.sp else 42.sp)
                    }
                }

                if (totalCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (masteredCount >= totalCount) SleekEmerald else colorScheme.surfaceVariant,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = "$masteredCount/$totalCount★",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (masteredCount >= totalCount) Color.White else colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = category.title,
                    fontSize = if (isMobile) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    lineHeight = if (isMobile) 17.sp else 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = categoryColor.copy(alpha = 0.16f),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_explore_badge),
                        fontSize = 10.sp,
                        color = categoryColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GameShowCard(
    item: GameShowItem,
    isMobile: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    TvFocusableCard(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = colorScheme.surface,
        unfocusedBorderColor = colorScheme.outline,
        focusedBorderColor = item.color,
        focusedScale = 1.06f,
        elevation = 3.dp,
        modifier = modifier
            .width(if (isMobile) 172.dp else 210.dp)
            .height(if (isMobile) 172.dp else 196.dp)
            .testTag("game_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isMobile) 12.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = item.color,
                    border = BorderStroke(1.dp, item.colorDark)
                ) {
                    Text(
                        text = item.badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = item.color.copy(alpha = 0.16f),
                    modifier = Modifier.size(if (isMobile) 36.dp else 40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.color,
                            modifier = Modifier.size(if (isMobile) 18.dp else 20.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = stringResource(item.titleRes),
                    fontSize = if (isMobile) 15.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(item.subtitleRes),
                    fontSize = if (isMobile) 11.sp else 12.sp,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
