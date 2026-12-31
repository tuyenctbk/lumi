package com.example

import com.example.review.InAppReviewAndShareManager

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.LearningCategory
import com.example.ui.components.AchievementUnlockedDialog
import com.example.ui.components.LumiQuizFeedbackOverlay
import com.example.ui.components.LumiQuestModal
import com.example.ui.screens.ColorMixerScreen
import com.example.ui.screens.ExploreCategoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguagePickerDialog
import com.example.ui.screens.MovementQuestScreen
import com.example.ui.screens.MysterySpotlightScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ParentHubScreen
import com.example.ui.screens.ParentQrSyncScreen
import com.example.ui.screens.ShadowGuessScreen
import com.example.ui.screens.SoundMatchScreen
import com.example.ui.screens.StickerBookScreen
import com.example.ui.screens.WorldMapScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.LumiViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.util.SmartEngagementManager
import com.example.util.SmartSuggestionType
import com.example.ui.components.SmartEngagementDialog
import com.example.ui.screens.BalloonPopGameScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WordSorterGameScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }


    private val viewModel: LumiViewModel by viewModels {
        val app = application as LumiApplication
        LumiViewModel.Factory(
            repository = app.repository,
            speechHelper = app.speechHelper,
            freesoundRepository = app.freesoundRepository,
            giphyRepository = app.giphyRepository,
            pixabayRepository = app.pixabayRepository,
            freeDictionaryRepository = app.freeDictionaryRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        enableEdgeToEdge()
        val uiPrefs = getSharedPreferences("lumi_ui_prefs", MODE_PRIVATE)
        val vm = viewModel
        val reloadProfileScopedPrefs: (String) -> Unit = { profileId ->
            vm.loadUnlockedStickers(
                com.example.util.ProfilePrefsHelper.getUnlockedStickers(uiPrefs, profileId)
            )
            vm.loadClaimedDailyQuests(
                savedDate = com.example.util.ProfilePrefsHelper.getDailyQuestsDate(uiPrefs, profileId),
                claimedIds = com.example.util.ProfilePrefsHelper.getClaimedDailyQuestIds(uiPrefs, profileId)
            )
            vm.loadFavoriteWords(
                com.example.util.ProfilePrefsHelper.getFavoriteWordIds(uiPrefs, profileId)
            )
            vm.loadSavedQuestPacksJson(
                com.example.util.ProfilePrefsHelper.getSavedQuestPacksJson(uiPrefs, profileId)
            )
            vm.markProfilePrefsLoaded(profileId)
        }
        vm.onProfileSwitchedHook = reloadProfileScopedPrefs

        if (!vm.hasLoadedUiPrefs) {
            vm.setDarkMode(uiPrefs.getBoolean("dark_mode", false))
            vm.setSlowSpeechMode(uiPrefs.getBoolean("slow_speech_mode", false))
            vm.setTtsOfflineMode(uiPrefs.getBoolean("tts_offline_mode", true))
            vm.hasLoadedUiPrefs = true
        }
        if (vm.isProfileHydrated.value && vm.loadedPrefsProfileId.value != vm.activeProfileId.value) {
            reloadProfileScopedPrefs(vm.activeProfileId.value)
        }

        val rawOpenRoute = intent?.getStringExtra(com.example.widget.LumiStreakWidgetProvider.EXTRA_OPEN_ROUTE)
        val navigateToExtra = intent?.getStringExtra("navigate_to")
        val initialQuestId = intent?.getStringExtra(com.example.service.LumiQuestSchedulerService.EXTRA_QUEST_ID)
        val allowedDeepLinkRoutes = setOf(
            com.example.widget.LumiStreakWidgetProvider.ROUTE_SMART_REVIEW,
            "home",
            "world_map",
            "word_library",
            "settings"
        )
        val initialOpenRoute = when {
            rawOpenRoute in allowedDeepLinkRoutes -> rawOpenRoute
            navigateToExtra == "daily_lesson" -> com.example.widget.LumiStreakWidgetProvider.ROUTE_SMART_REVIEW
            else -> null
        }

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

            val isDark by viewModel.isDarkMode.collectAsState()
            val isSlowSpeech by viewModel.isSlowSpeechMode.collectAsState()
            val isTtsOffline by viewModel.ttsOfflineMode.collectAsState()
            val isProfileHydrated by viewModel.isProfileHydrated.collectAsState()
            val loadedPrefsProfileId by viewModel.loadedPrefsProfileId.collectAsState()
            val activeProfileId by viewModel.activeProfileId.collectAsState()
            val childName by viewModel.childName.collectAsState()
            val childAvatar by viewModel.childAvatar.collectAsState()
            val targetLanguage by viewModel.targetLanguage.collectAsState()
            val streakDays by viewModel.streakDays.collectAsState()
            val dueReviewWords by viewModel.dueReviewWords.collectAsState()
            val totalStars by viewModel.points.collectAsState()
            val unlockedStickers by viewModel.unlockedStickerIds.collectAsState()
            val dailyQuestsDate by viewModel.dailyQuestsDate.collectAsState()
            val claimedDailyQuests by viewModel.claimedDailyQuestIds.collectAsState()
            val favoriteWordIds by viewModel.favoriteWordIds.collectAsState()
            val savedQuestPacks by viewModel.savedQuestPacks.collectAsState()
            LaunchedEffect(isDark) {
                uiPrefs.edit().putBoolean("dark_mode", isDark).apply()
            }
            LaunchedEffect(isSlowSpeech) {
                uiPrefs.edit().putBoolean("slow_speech_mode", isSlowSpeech).apply()
            }
            LaunchedEffect(isTtsOffline) {
                uiPrefs.edit().putBoolean("tts_offline_mode", isTtsOffline).apply()
            }
            LaunchedEffect(isProfileHydrated, loadedPrefsProfileId, activeProfileId, childName, childAvatar) {
                if (isProfileHydrated && loadedPrefsProfileId == activeProfileId && activeProfileId == com.example.data.db.DEFAULT_PROFILE_ID) {
                    uiPrefs.edit()
                        .putString("child_name", childName)
                        .putString("child_avatar", childAvatar)
                        .apply()
                }
            }
            LaunchedEffect(isProfileHydrated, loadedPrefsProfileId, unlockedStickers, activeProfileId) {
                if (isProfileHydrated && loadedPrefsProfileId == activeProfileId) {
                    com.example.util.ProfilePrefsHelper.setUnlockedStickers(uiPrefs, activeProfileId, unlockedStickers)
                }
            }
            LaunchedEffect(isProfileHydrated, loadedPrefsProfileId, dailyQuestsDate, claimedDailyQuests, activeProfileId) {
                if (isProfileHydrated && loadedPrefsProfileId == activeProfileId) {
                    com.example.util.ProfilePrefsHelper.setClaimedDailyQuests(uiPrefs, activeProfileId, dailyQuestsDate, claimedDailyQuests)
                }
            }
            LaunchedEffect(isProfileHydrated, loadedPrefsProfileId, favoriteWordIds, activeProfileId) {
                if (isProfileHydrated && loadedPrefsProfileId == activeProfileId) {
                    com.example.util.ProfilePrefsHelper.setFavoriteWordIds(uiPrefs, activeProfileId, favoriteWordIds)
                }
            }
            LaunchedEffect(isProfileHydrated, loadedPrefsProfileId, savedQuestPacks, activeProfileId) {
                if (isProfileHydrated && loadedPrefsProfileId == activeProfileId) {
                    com.example.util.ProfilePrefsHelper.setSavedQuestPacksJson(
                        uiPrefs,
                        activeProfileId,
                        viewModel.serializeSavedQuestPacksJson(savedQuestPacks)
                    )
                }
            }
            // Keep Android Home Screen Widget in sync once initial profile hydration completes
            LaunchedEffect(isProfileHydrated, childName, childAvatar, streakDays, dueReviewWords.size, totalStars, targetLanguage) {
                if (!isProfileHydrated) return@LaunchedEffect
                val wotd = viewModel.wordOfTheDay
                val wotdTarget = wotd.translations[targetLanguage.code] ?: wotd.englishWord
                com.example.widget.LumiStreakWidgetProvider.saveSnapshotAndRefresh(
                    context = this@MainActivity,
                    kidName = childName,
                    kidAvatar = childAvatar,
                    streakDays = streakDays,
                    dueCount = dueReviewWords.size,
                    totalStars = totalStars,
                    langFlag = targetLanguage.flagEmoji,
                    wordEmoji = wotd.emoji,
                    wordTarget = wotdTarget,
                    wordEnglish = wotd.englishWord
                )
            }
            MyApplicationTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LumiApp(
                        viewModel = viewModel,
                        initialOpenRoute = initialOpenRoute,
                        initialQuestId = initialQuestId
                    )
                }
            }
        
            }
        }
    }

    override fun onDestroy() {
        viewModel.onProfileSwitchedHook = null
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun LumiApp(
    viewModel: LumiViewModel,
    initialOpenRoute: String? = null,
    initialQuestId: String? = null
) {
    val context = LocalContext.current
    val engagementManager = remember { SmartEngagementManager(context) }
    val networkObserver = remember { com.example.util.NetworkObserver.getInstance(context) }
    val isOnline by networkObserver.isOnline.collectAsState(initial = networkObserver.checkCurrentConnectivity())

    val navController = rememberNavController()
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    var showLanguagePicker by remember { mutableStateOf(false) }

    val activeBreakQuest by viewModel.activePhysicalBreak.collectAsState()
    val isBreakVisible by viewModel.isPhysicalBreakVisible.collectAsState()
    val unlockedBadge by viewModel.unlockedBadgeEvent.collectAsState()
    val quizFeedback by viewModel.quizFeedbackEvent.collectAsState()

    var activeEngagementSuggestion by remember { mutableStateOf<SmartSuggestionType?>(null) }

    LaunchedEffect(Unit) {
        engagementManager.recordAppLaunch()
        if (!initialQuestId.isNullOrBlank()) {
            val quest = com.example.model.PhysicalBreakCatalog.allQuests.find { it.id == initialQuestId }
            if (quest != null) {
                viewModel.triggerPhysicalActivitySuggestion(quest)
            }
        }
    }

    LaunchedEffect(navController.currentBackStackEntryFlow) {
        navController.currentBackStackEntryFlow.collectLatest { backStackEntry ->
            if (backStackEntry.destination.route == "home" && engagementManager.isOnboardingCompleted) {
                delay(2000)
                if (
                    navController.currentDestination?.route == "home" &&
                    activeEngagementSuggestion == null &&
                    !isBreakVisible &&
                    unlockedBadge == null
                ) {
                    val suggestion = engagementManager.calculateBestTimeSuggestion()
                    if (suggestion != null) {
                        activeEngagementSuggestion = suggestion
                        engagementManager.recordPromptShown(suggestion)
                    }
                }
            }
        }
    }

    val completedSessionEvents by viewModel.completedSessionEvents.collectAsState()
    var lastRecordedSessionEvent by remember { mutableStateOf(completedSessionEvents) }

    LaunchedEffect(completedSessionEvents) {
        if (completedSessionEvents > lastRecordedSessionEvent) {
            engagementManager.recordGameCompleted()
            lastRecordedSessionEvent = completedSessionEvents
        }
    }

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        val startRoute = "splash"

        NavHost(
                navController = navController,
                startDestination = startRoute,
                enterTransition = { fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260)) },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260)) },
                popExitTransition = { fadeOut(tween(200)) }
            ) {
                composable("splash") {
                    SplashScreen(
                        onSplashFinished = {
                            if (!engagementManager.isOnboardingCompleted) {
                                navController.navigate("onboarding") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            } else if (!initialOpenRoute.isNullOrBlank() && initialOpenRoute != "home" && navController.graph.findNode(initialOpenRoute) != null) {
                                navController.navigate("home") {
                                    popUpTo("splash") { inclusive = true }
                                }
                                navController.navigate(initialOpenRoute)
                            } else {
                                navController.navigate("home") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable("onboarding") {
                    OnboardingScreen(
                        onOnboardingFinished = {
                            navController.navigate("home") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    )
                }

                composable("home") {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigateCategory = { category ->
                            navController.navigate("category/${category.id}")
                        },
                        onNavigateGame = { gameId ->
                            navController.navigate("game/$gameId")
                        },
                        onNavigateParentHub = {
                            navController.navigate("parent_hub")
                        },
                        onOpenLanguagePicker = {
                            showLanguagePicker = true
                        },
                        onNavigateWorldMap = {
                            navController.navigate("world_map")
                        },
                        onNavigateParentQrSync = {
                            navController.navigate("parent_qr_sync")
                        }
                    )
                }

                composable("world_map") {
                    WorldMapScreen(
                        viewModel = viewModel,
                        onSelectCategory = { category ->
                            navController.navigate("category/${category.id}")
                        },
                        onBack = { navController.popBackStack() },
                        animatedVisibilityScope = this
                    )
                }

                composable("word_library") {
                    com.example.ui.screens.WordLibraryScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("game/word_library") {
                    com.example.ui.screens.WordLibraryScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "category/{categoryId}",
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val catId = backStackEntry.arguments?.getString("categoryId")
                    val category = LearningCategory.entries.find { it.id == catId } ?: LearningCategory.ANIMALS
                    ExploreCategoryScreen(
                        category = category,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onStartQuiz = {
                            viewModel.setActiveCategory(category)
                            navController.navigate("game/quiz")
                        },
                        animatedVisibilityScope = this
                    )
                }

                composable("game/mystery_spotlight") {
                    MysterySpotlightScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("mystery_spotlight") {
                    MysterySpotlightScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("game/sound_match") {
                    SoundMatchScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("sound_match") {
                    SoundMatchScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("game/shadow_guess") {
                    ShadowGuessScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("shadow_guess") {
                    ShadowGuessScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("game/color_mixer") {
                    ColorMixerScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("color_mixer") {
                    ColorMixerScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("game/review_mistakes") {
                    com.example.ui.screens.ReviewMistakesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable("review_mistakes") {
                    com.example.ui.screens.ReviewMistakesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable("game/movement_quest") {
                    MovementQuestScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("movement_quest") {
                    MovementQuestScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

            composable("game/find_it") {
                com.example.ui.screens.FindItGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("find_it") {
                com.example.ui.screens.FindItGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/achievement_gallery") {
                com.example.ui.screens.AchievementGalleryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("achievement_gallery") {
                com.example.ui.screens.AchievementGalleryScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/quiz") {
                com.example.ui.screens.QuizScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinishQuiz = { score, total ->
                        navController.navigate("lesson_celebration/$score/$total")
                    }
                )
            }

            composable("quiz") {
                com.example.ui.screens.QuizScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinishQuiz = { score, total ->
                        navController.navigate("lesson_celebration/$score/$total")
                    }
                )
            }

            composable("game/pronunciation") {
                com.example.ui.screens.PronunciationPracticeScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinishLesson = { score, total ->
                        navController.navigate("lesson_celebration/$score/$total")
                    }
                )
            }

            composable("pronunciation") {
                com.example.ui.screens.PronunciationPracticeScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinishLesson = { score, total ->
                        navController.navigate("lesson_celebration/$score/$total")
                    }
                )
            }

            composable("game/spelling_bee") {
                com.example.ui.screens.SpellingBeeScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("spelling_bee") {
                com.example.ui.screens.SpellingBeeScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/memory_match") {
                com.example.ui.screens.MemoryMatchScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("memory_match") {
                com.example.ui.screens.MemoryMatchScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/ai_quest") {
                com.example.ui.screens.AiQuestGeneratorScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("ai_quest") {
                com.example.ui.screens.AiQuestGeneratorScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/balloon_pop") {
                BalloonPopGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("balloon_pop") {
                BalloonPopGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/word_sorter") {
                WordSorterGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("word_sorter") {
                WordSorterGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/star_catcher") {
                com.example.ui.screens.StarCatcherGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("star_catcher") {
                com.example.ui.screens.StarCatcherGameScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "lesson_celebration/{score}/{total}",
                arguments = listOf(
                    navArgument("score") { type = NavType.IntType },
                    navArgument("total") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val score = backStackEntry.arguments?.getInt("score") ?: 0
                val total = (backStackEntry.arguments?.getInt("total") ?: 5).coerceAtLeast(1)
                val correctCount = (score / 20).coerceIn(0, total)
                val realAccuracy = ((correctCount * 100) / total).coerceIn(0, 100)
                com.example.ui.screens.LessonCelebrationScreen(
                    viewModel = viewModel,
                    score = score,
                    wordsMasteredCount = correctCount,
                    accuracyPercent = realAccuracy,
                    onContinueNext = {
                        navController.navigate("game/quiz") {
                            popUpTo("home")
                        }
                    },
                    onBackHome = {
                        navController.navigate("home") {
                            popUpTo("home") { inclusive = true }
                        }
                    }
                )
            }

            composable("lesson_celebration") {
                com.example.ui.screens.LessonCelebrationScreen(
                    viewModel = viewModel,
                    score = 0,
                    wordsMasteredCount = 0,
                    accuracyPercent = 0,
                    onContinueNext = {
                        navController.navigate("game/quiz") {
                            popUpTo("home")
                        }
                    },
                    onBackHome = {
                        navController.navigate("home") {
                            popUpTo("home") { inclusive = true }
                        }
                    }
                )
            }

            composable("game/dashboard") {
                com.example.ui.screens.ProgressDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("dashboard") {
                com.example.ui.screens.ProgressDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/analytics") {
                com.example.ui.screens.ProgressDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("analytics") {
                com.example.ui.screens.ProgressDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/sticker_book") {
                StickerBookScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("sticker_book") {
                StickerBookScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("game/world_map") {
                WorldMapScreen(
                    viewModel = viewModel,
                    onSelectCategory = { category ->
                        navController.navigate("category/${category.id}")
                    },
                    onBack = { navController.popBackStack() },
                    animatedVisibilityScope = this
                )
            }

            composable("game/parent_qr_sync") {
                ParentQrSyncScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("parent_hub") {
                ParentHubScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable("game/parent_hub") {
                ParentHubScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable("parent_dashboard") {
                ParentDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable("game/parent_dashboard") {
                ParentDashboardScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable("parent_qr_sync") {
                ParentQrSyncScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("settings") {
                com.example.ui.screens.SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenParentDashboard = { navController.navigate("parent_dashboard") }
                )
            }

            composable("game/settings") {
                com.example.ui.screens.SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenParentDashboard = { navController.navigate("parent_dashboard") }
                )
            }

            composable("smart_review") {
                com.example.ui.screens.SmartReviewScreen(
                    viewModel = viewModel,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate("home") {
                                popUpTo("smart_review") { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable("game/smart_review") {
                com.example.ui.screens.SmartReviewScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        com.example.ui.components.OfflineModeBanner(
            isOffline = !isOnline,
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
        )
    }

    // Global Language Picker Dialog
    if (showLanguagePicker) {
        LanguagePickerDialog(
            currentLanguage = targetLanguage,
            onLanguageSelected = { lang ->
                viewModel.setLanguage(lang)
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    // Global Movement / Physical Break Quest Notification Popup
    if (isBreakVisible && activeBreakQuest != null) {
        LumiQuestModal(
            quest = activeBreakQuest!!,
            onCompleted = { viewModel.completePhysicalActivity(activeBreakQuest!!) },
            onDismiss = { viewModel.dismissPhysicalActivity() },
            onReplayAudio = { viewModel.speakLumi(activeBreakQuest!!.spokenPrompt) }
        )
    }

    // Global Achievement Milestone Unlocked Popup Dialog
    if (unlockedBadge != null) {
        AchievementUnlockedDialog(
            badge = unlockedBadge!!,
            onDismiss = { viewModel.dismissUnlockedBadgeEvent() },
            onViewGallery = {
                navController.navigate("achievement_gallery")
            }
        )
    }

    // Global Quiz Feedback Lottie Mascot Overlay
    if (quizFeedback != null) {
        LumiQuizFeedbackOverlay(
            feedbackType = quizFeedback!!,
            visible = true,
            onFinished = { viewModel.dismissQuizFeedback() }
        )
    }

    // Smart Engagement suggestion dialog
    if (activeEngagementSuggestion != null) {
        SmartEngagementDialog(
            suggestionType = activeEngagementSuggestion!!,
            onConfirm = {
                when (activeEngagementSuggestion!!) {
                    com.example.util.SmartSuggestionType.SHARE_APP -> engagementManager.executeShareApp()
                    com.example.util.SmartSuggestionType.RATE_APP -> engagementManager.executeRateApp()
                    com.example.util.SmartSuggestionType.UPDATE_APP -> engagementManager.executeUpdateApp()
                }
                activeEngagementSuggestion = null
            },
            onDismiss = {
                val suggestion = activeEngagementSuggestion
                if (suggestion != null) {
                    engagementManager.recordPromptDismissed(suggestion)
                }
                activeEngagementSuggestion = null
            }
        )
    }
}
