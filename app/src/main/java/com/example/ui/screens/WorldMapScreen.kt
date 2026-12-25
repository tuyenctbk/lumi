package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LearningCategory
import com.example.ui.components.FocusableCard
import com.example.ui.components.LumiMascot
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

enum class WorldRealm {
    NATURE_LIFE,
    PLAY_CREATIVE,
    WORLD_WONDERS
}

data class WorldIslandData(
    val category: LearningCategory,
    val realm: WorldRealm,
    val islandName: String,
    val subtitle: String,
    val description: String,
    val normalizedX: Float, // 0.0f to 1.0f on map canvas
    val normalizedY: Float,
    val mainColor: Color,
    val accentColor: Color,
    val badge: String
)

data class IslandMastery(
    val mastered: Int,
    val total: Int
) {
    val progress: Float get() = if (total > 0) mastered.toFloat() / total.toFloat() else 0f
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun WorldMapScreen(
    viewModel: LumiViewModel,
    onSelectCategory: (LearningCategory) -> Unit,
    onBack: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    androidx.activity.compose.BackHandler { onBack() }
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val points by viewModel.points.collectAsState()
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()

    val allIslands = remember {
        listOf(
            // Realm 1: Nature & Life (5 spacious islands)
            WorldIslandData(
                category = LearningCategory.ANIMALS,
                realm = WorldRealm.NATURE_LIFE,
                islandName = "Emerald Jungle",
                subtitle = "Animals & Wild Nature",
                description = "Meet friendly lions, curious cats, birds, and playful frogs!",
                normalizedX = 0.20f,
                normalizedY = 0.28f,
                mainColor = SleekEmerald,
                accentColor = SleekEmeraldDark,
                badge = "🦁"
            ),
            WorldIslandData(
                category = LearningCategory.FOOD,
                realm = WorldRealm.NATURE_LIFE,
                islandName = "Sunny Orchard",
                subtitle = "Yummy Fruits & Treats",
                description = "Pick crunchy apples, sweet bananas, and tasty treats!",
                normalizedX = 0.50f,
                normalizedY = 0.22f,
                mainColor = SleekGold,
                accentColor = SleekGoldDark,
                badge = "🍎"
            ),
            WorldIslandData(
                category = LearningCategory.NATURE,
                realm = WorldRealm.NATURE_LIFE,
                islandName = "Whispering Woods",
                subtitle = "Forest & Weather",
                description = "Explore tall pines, shining sunbeams, rain clouds, and flowers!",
                normalizedX = 0.80f,
                normalizedY = 0.30f,
                mainColor = Color(0xFF2E7D32),
                accentColor = Color(0xFF1B5E20),
                badge = "🌲"
            ),
            WorldIslandData(
                category = LearningCategory.HOME,
                realm = WorldRealm.NATURE_LIFE,
                islandName = "Cozy Town",
                subtitle = "Everyday Objects",
                description = "Explore cozy houses, books, clocks, chairs, and friendly streets!",
                normalizedX = 0.32f,
                normalizedY = 0.72f,
                mainColor = SleekOcean,
                accentColor = SleekOceanDark,
                badge = "🏠"
            ),
            WorldIslandData(
                category = LearningCategory.FAMILY,
                realm = WorldRealm.NATURE_LIFE,
                islandName = "Kindred Cove",
                subtitle = "Family & Friends",
                description = "Say hello to mom, dad, grandparents, brothers, and best friends!",
                normalizedX = 0.70f,
                normalizedY = 0.72f,
                mainColor = Color(0xFF009688),
                accentColor = Color(0xFF00695C),
                badge = "👨‍👩‍👧‍👦"
            ),

            // Realm 2: Play & Creativity (5 spacious islands)
            WorldIslandData(
                category = LearningCategory.COLORS,
                realm = WorldRealm.PLAY_CREATIVE,
                islandName = "Prism Haven",
                subtitle = "Colors & Shapes",
                description = "Paint shimmering rainbow arcs, circles, and glowing crystals!",
                normalizedX = 0.20f,
                normalizedY = 0.28f,
                mainColor = Color(0xFFAB47BC),
                accentColor = Color(0xFF7B1FA2),
                badge = "🎨"
            ),
            WorldIslandData(
                category = LearningCategory.ACTIONS,
                realm = WorldRealm.PLAY_CREATIVE,
                islandName = "Action Arena",
                subtitle = "Movement & Verbs",
                description = "Jump, run, dance, and swim with lively animated movements!",
                normalizedX = 0.50f,
                normalizedY = 0.22f,
                mainColor = SleekCoral,
                accentColor = Color(0xFFC2185B),
                badge = "🏃"
            ),
            WorldIslandData(
                category = LearningCategory.MUSIC,
                realm = WorldRealm.PLAY_CREATIVE,
                islandName = "Melody Bay",
                subtitle = "Music & Instruments",
                description = "Strum guitars, tap drums, and play cheerful piano melodies!",
                normalizedX = 0.80f,
                normalizedY = 0.30f,
                mainColor = SleekPurple,
                accentColor = Color(0xFF5B1AA8),
                badge = "🎵"
            ),
            WorldIslandData(
                category = LearningCategory.SPORTS,
                realm = WorldRealm.PLAY_CREATIVE,
                islandName = "Champion Meadow",
                subtitle = "Sports & Play",
                description = "Kick soccer balls, shoot hoops, and cheer on every team!",
                normalizedX = 0.32f,
                normalizedY = 0.72f,
                mainColor = Color(0xFFFF5722),
                accentColor = Color(0xFFD84315),
                badge = "⚽"
            ),
            WorldIslandData(
                category = LearningCategory.CLOTHES,
                realm = WorldRealm.PLAY_CREATIVE,
                islandName = "Style Harbor",
                subtitle = "Clothes & Dressing",
                description = "Pick cozy hats, sneakers, coats, and sunny outfits!",
                normalizedX = 0.70f,
                normalizedY = 0.72f,
                mainColor = Color(0xFFEC407A),
                accentColor = Color(0xFFC2185B),
                badge = "👕"
            ),

            // Realm 3: World & Wonders (5 spacious islands)
            WorldIslandData(
                category = LearningCategory.SPACE,
                realm = WorldRealm.WORLD_WONDERS,
                islandName = "Cosmic Galaxy",
                subtitle = "Space, Stars & Rockets",
                description = "Blast off in a glowing rocket across constellations and moons!",
                normalizedX = 0.20f,
                normalizedY = 0.28f,
                mainColor = SleekPurple,
                accentColor = Color(0xFF4A148C),
                badge = "🚀"
            ),
            WorldIslandData(
                category = LearningCategory.VEHICLES,
                realm = WorldRealm.WORLD_WONDERS,
                islandName = "Voyager Pier",
                subtitle = "Vehicles & Travel",
                description = "Zoom across land, sea, and sky in trains, boats, and planes!",
                normalizedX = 0.50f,
                normalizedY = 0.22f,
                mainColor = Color(0xFF673AB7),
                accentColor = Color(0xFF4527A0),
                badge = "🚗"
            ),
            WorldIslandData(
                category = LearningCategory.NUMBERS,
                realm = WorldRealm.WORLD_WONDERS,
                islandName = "Count Peak",
                subtitle = "Numbers & Counting",
                description = "Count glowing stars and climb number trails from one to ten!",
                normalizedX = 0.80f,
                normalizedY = 0.30f,
                mainColor = Color(0xFFFF7043),
                accentColor = Color(0xFFD84315),
                badge = "🔢"
            ),
            WorldIslandData(
                category = LearningCategory.BODY,
                realm = WorldRealm.WORLD_WONDERS,
                islandName = "Wellness Springs",
                subtitle = "My Body & Health",
                description = "Learn eyes, hands, heart, and healthy everyday habits!",
                normalizedX = 0.32f,
                normalizedY = 0.72f,
                mainColor = Color(0xFF1565C0),
                accentColor = Color(0xFF0D47A1),
                badge = "👁️"
            ),
            WorldIslandData(
                category = LearningCategory.FEELINGS,
                realm = WorldRealm.WORLD_WONDERS,
                islandName = "Sunshine Lagoon",
                subtitle = "Feelings & Moods",
                description = "Express happy, proud, calm, excited, and kind feelings!",
                normalizedX = 0.70f,
                normalizedY = 0.72f,
                mainColor = Color(0xFF00ACC1),
                accentColor = Color(0xFF00838F),
                badge = "😊"
            )
        )
    }

    var selectedRealm by remember { mutableStateOf(WorldRealm.NATURE_LIFE) }
    val islands = remember(selectedRealm, allIslands) {
        allIslands.filter { it.realm == selectedRealm }
    }

    val masteryByCategory = remember(wordProgressList, allIslands) {
        val masteredIds = wordProgressList.filter { it.isMastered }.map { it.wordId }.toSet()
        allIslands.associate { island ->
            val words = viewModel.getWordsForCategory(island.category)
            island.category to IslandMastery(
                mastered = words.count { it.id in masteredIds },
                total = words.size
            )
        }
    }

    var selectedIsland by remember(selectedRealm) { mutableStateOf(islands.first()) }
    val colorScheme = MaterialTheme.colorScheme

    val bgGradient = if (isDarkMode) {
        listOf(Color(0xFF0A1628), Color(0xFF10223D), Color(0xFF162D4F))
    } else {
        listOf(Color(0xFFE8F7FD), Color(0xFFD3EEF9), Color(0xFFBCE3F5))
    }
    val mapSurfaceColor = if (isDarkMode) Color(0xFF122742) else Color(0xFFC7EBF9)
    val mapBorderColor = if (isDarkMode) Color(0xFF2D5986) else Color(0xFF90CAF9)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = Brush.verticalGradient(colors = bgGradient))
    ) {
        val isCompactScreen = maxWidth < 700.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // World Map Top Header Bar (Adaptive for TV and Mobile)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isCompactScreen) 14.dp else 24.dp,
                        end = if (isCompactScreen) 14.dp else 24.dp,
                        top = if (isCompactScreen) 4.dp else 12.dp,
                        bottom = if (isCompactScreen) 6.dp else 12.dp
                    ),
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
                        focusedBorderColor = SleekGold,
                        testTag = "world_map_back_button"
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "🗺️", fontSize = 20.sp)
                            Text(
                                text = stringResource(R.string.world_map_title),
                                style = if (isCompactScreen) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isCompactScreen) {
                                stringResource(
                                    R.string.world_map_choose_compact,
                                    targetLanguage.displayName.substringBefore(" ").uppercase()
                                )
                            } else {
                                stringResource(
                                    R.string.world_map_choose_wide,
                                    targetLanguage.displayName.uppercase()
                                )
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurfaceVariant,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Stars Badge
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.5.dp, SleekGold.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = stringResource(R.string.cd_stars),
                            tint = SleekGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.world_map_stars_count, points),
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Clean 3-Realm Selector so all 15 islands stay spacious & easy to explore
            val realmOptions = listOf(
                Triple(WorldRealm.NATURE_LIFE, "🌿", R.string.world_realm_nature),
                Triple(WorldRealm.PLAY_CREATIVE, "🎨", R.string.world_realm_play),
                Triple(WorldRealm.WORLD_WONDERS, "🚀", R.string.world_realm_wonders)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (isCompactScreen) 14.dp else 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                items(realmOptions) { (realm, emoji, labelRes) ->
                    val isSelected = selectedRealm == realm
                    FocusableCard(
                        onClick = { selectedRealm = realm },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = if (isSelected) SleekEmerald else colorScheme.surface,
                        unfocusedBorderColor = if (isSelected) SleekEmeraldDark else colorScheme.outline,
                        focusedBorderColor = SleekGold,
                        testTag = "world_realm_${realm.name.lowercase()}"
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = emoji, fontSize = 15.sp)
                            Text(
                                text = stringResource(labelRes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!isCompactScreen) {
                // Wide / Android TV Layout: 2D Interactive Archipelago Canvas + Side Detail Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.66f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(32.dp))
                            .background(mapSurfaceColor)
                            .border(2.dp, mapBorderColor, RoundedCornerShape(32.dp))
                    ) {
                        InteractiveMapCanvas(
                            islands = islands,
                            masteryByCategory = masteryByCategory,
                            selectedIsland = selectedIsland,
                            isDarkMode = isDarkMode,
                            onIslandSelected = { island ->
                                selectedIsland = island
                                viewModel.speakLumi("Welcome to ${island.islandName}! ${island.subtitle}")
                            },
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedTransitionScope = sharedTransitionScope
                        )
                    }

                    IslandDetailPanel(
                        island = selectedIsland,
                        mastery = masteryByCategory[selectedIsland.category] ?: IslandMastery(0, 0),
                        modifier = Modifier
                            .weight(0.34f)
                            .fillMaxHeight(),
                        onLaunch = {
                            viewModel.setActiveCategory(selectedIsland.category)
                            onSelectCategory(selectedIsland.category)
                        },
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedTransitionScope = sharedTransitionScope
                    )
                }
            } else {
                // Mobile Portrait Layout: Interactive Visual Archipelago Map + Quick Chips + Detail Card
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(mapSurfaceColor)
                            .border(1.5.dp, mapBorderColor, RoundedCornerShape(24.dp))
                    ) {
                        InteractiveMapCanvas(
                            islands = islands,
                            masteryByCategory = masteryByCategory,
                            selectedIsland = selectedIsland,
                            isDarkMode = isDarkMode,
                            onIslandSelected = { island ->
                                selectedIsland = island
                                viewModel.speakLumi("Welcome to ${island.islandName}!")
                            },
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedTransitionScope = sharedTransitionScope
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Island Quick Selection Row
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(islands) { island ->
                            val isSelected = island.category == selectedIsland.category
                            val m = masteryByCategory[island.category] ?: IslandMastery(0, 0)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) island.mainColor else colorScheme.surface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isSelected) island.accentColor else colorScheme.outline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedIsland = island }
                                    .testTag("island_chip_${island.category.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = island.category.emoji, fontSize = 15.sp)
                                    Text(
                                        text = island.islandName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${m.mastered}/${m.total}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) Color.White.copy(alpha = 0.9f) else SleekGold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    IslandDetailPanel(
                        island = selectedIsland,
                        mastery = masteryByCategory[selectedIsland.category] ?: IslandMastery(0, 0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onLaunch = {
                            viewModel.setActiveCategory(selectedIsland.category)
                            onSelectCategory(selectedIsland.category)
                        },
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedTransitionScope = sharedTransitionScope
                    )
                }
            }
        }

        // Mascot in Bottom Corner (Wide screens / tablets / TV only so compact CTA is never overlapped)
        if (!isCompactScreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 12.dp)
            ) {
                LumiMascot(
                    mood = mascotMood,
                    isSpeaking = isSpeaking,
                    thoughtBubbleEmoji = mascotBubble ?: selectedIsland.category.emoji,
                    size = 108.dp,
                    onClick = {
                        viewModel.speakLumi("Tap any island on the map to explore lessons in ${targetLanguage.displayName}!")
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun InteractiveMapCanvas(
    islands: List<WorldIslandData>,
    masteryByCategory: Map<LearningCategory, IslandMastery>,
    selectedIsland: WorldIslandData,
    isDarkMode: Boolean,
    onIslandSelected: (WorldIslandData) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val waveOffsetState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_anim"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        // Background Sea Current Trails Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trailColor = if (isDarkMode) Color(0x6664B5F6) else Color(0x604FC3F7)
            for (i in 0 until islands.size - 1) {
                val start = islands[i]
                val end = islands[i + 1]
                val p1 = Offset(start.normalizedX * widthPx, start.normalizedY * heightPx)
                val p2 = Offset(end.normalizedX * widthPx, end.normalizedY * heightPx)

                drawLine(
                    color = trailColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 18f), waveOffsetState.value)
                )
            }
        }

        // Render Islands as Focusable, D-pad accessible & Tappable nodes
        islands.forEach { island ->
            val isSelected = island.category == selectedIsland.category
            val mastery = masteryByCategory[island.category] ?: IslandMastery(0, 0)

            val maxX = (maxWidth - 96.dp).coerceAtLeast(0.dp)
            val maxY = (maxHeight - 96.dp).coerceAtLeast(0.dp)
            val islandOffsetXDp = ((island.normalizedX * maxWidth.value).dp - 46.dp).coerceIn(0.dp, maxX)
            val islandOffsetYDp = ((island.normalizedY * maxHeight.value).dp - 46.dp).coerceIn(0.dp, maxY)

            Box(
                modifier = Modifier
                    .offset(x = islandOffsetXDp, y = islandOffsetYDp)
                    .size(96.dp)
            ) {
                FocusableIslandNode(
                    island = island,
                    mastery = mastery,
                    isSelected = isSelected,
                    onClick = { onIslandSelected(island) },
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedTransitionScope = sharedTransitionScope
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FocusableIslandNode(
    island: WorldIslandData,
    mastery: IslandMastery,
    isSelected: Boolean,
    onClick: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colorScheme = MaterialTheme.colorScheme

    val pulseScale = if (isSelected || isFocused) 1.12f else 1.0f

    val discSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "category_icon_${island.category.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else {
        Modifier
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(pulseScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("island_node_${island.category.id}")
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Surface(
                shape = CircleShape,
                color = if (isSelected || isFocused) island.mainColor else colorScheme.surface,
                border = BorderStroke(
                    if (isSelected || isFocused) 3.dp else 2.dp,
                    if (isSelected || isFocused) island.accentColor else island.mainColor.copy(alpha = 0.6f)
                ),
                shadowElevation = if (isSelected || isFocused) 8.dp else 3.dp,
                modifier = Modifier
                    .size(58.dp)
                    .then(discSharedModifier)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = island.category.emoji, fontSize = 30.sp)
                }
            }

            // Compact mastery pill on island node
            if (mastery.total > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (mastery.mastered >= mastery.total) SleekEmerald else colorScheme.surface,
                    border = BorderStroke(1.dp, SleekGold.copy(alpha = 0.7f)),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = "${mastery.mastered}/${mastery.total}★",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = if (mastery.mastered >= mastery.total) Color.White else colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // Island Label Pill
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected || isFocused) island.accentColor else colorScheme.surface.copy(alpha = 0.92f),
            modifier = Modifier
                .padding(top = 3.dp)
                .shadow(2.dp, RoundedCornerShape(10.dp))
        ) {
            Text(
                text = island.islandName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected || isFocused) Color.White else colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun IslandDetailPanel(
    island: WorldIslandData,
    mastery: IslandMastery,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedTransitionScope: SharedTransitionScope? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedElement(
                state = rememberSharedContentState(key = "category_card_${island.category.id}"),
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surface,
        border = BorderStroke(2.dp, island.mainColor.copy(alpha = 0.4f)),
        shadowElevation = 4.dp,
        modifier = modifier.then(containerSharedModifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Tag & Kid Safe Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = island.mainColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, island.mainColor.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = island.badge,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = island.mainColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.world_map_kid_safe),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekEmerald
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = island.mainColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = island.category.emoji, fontSize = 34.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = island.islandName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = island.subtitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = island.mainColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Island Mastery Progress Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.world_map_island_mastery,
                                mastery.mastered,
                                mastery.total
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "${(mastery.progress * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = island.mainColor
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { mastery.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = island.mainColor,
                        trackColor = colorScheme.outline.copy(alpha = 0.35f),
                        strokeCap = StrokeCap.Round
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = island.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Launch Island Exploration Button
            FocusableCard(
                onClick = onLaunch,
                shape = RoundedCornerShape(20.dp),
                backgroundColor = island.mainColor,
                unfocusedBorderColor = island.accentColor,
                focusedBorderColor = SleekGold,
                focusedScale = 1.04f,
                elevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("launch_island_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.world_map_start_lessons),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }
    }
}
