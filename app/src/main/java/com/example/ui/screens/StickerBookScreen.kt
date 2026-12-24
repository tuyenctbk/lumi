package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundFxHelper
import com.example.model.LearningCategory
import com.example.model.MascotMood
import com.example.ui.components.ConfettiCanvas
import com.example.ui.components.FocusableCard
import com.example.ui.components.LumiMascot
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekPurple
import com.example.ui.viewmodel.LumiViewModel

data class DisplaySticker(
    val id: String,
    val title: String,
    val emoji: String,
    val isUnlocked: Boolean,
    val starCost: Int = 0,
    val progressCurrent: Int = 0,
    val progressGoal: Int = 0,
    val isShopItem: Boolean = false
)

@Composable
fun StickerBookScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val mascotMood by viewModel.mascotMood.collectAsState()
    val mascotBubble by viewModel.mascotSpeechBubble.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val points by viewModel.points.collectAsState()
    val unlockedShopIds by viewModel.unlockedStickerIds.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = My Stickers, 1 = Star Shop
    var pendingPurchase by remember { mutableStateOf<DisplaySticker?>(null) }
    var confettiTrigger by remember { mutableStateOf(false) }

    val islandStickers = remember(wordProgressList) {
        val masteredIds = wordProgressList.filter { it.isMastered }.map { it.wordId }.toSet()
        LearningCategory.entries.map { cat ->
            val words = viewModel.getWordsForCategory(cat)
            val mastered = words.count { it.id in masteredIds }
            val goal = words.size.coerceAtMost(3).coerceAtLeast(1)
            DisplaySticker(
                id = "island_${cat.id}",
                title = "${cat.title} Champ",
                emoji = cat.emoji,
                isUnlocked = mastered >= goal,
                progressCurrent = mastered.coerceAtMost(goal),
                progressGoal = goal,
                isShopItem = false
            )
        }
    }

    val shopCatalog = remember(unlockedShopIds) {
        listOf(
            Triple("shop_starter", "Explorer Star", "🌟") to 0,
            Triple("shop_unicorn", "Magic Unicorn", "🦄") to 20,
            Triple("shop_dino", "Happy T-Rex", "🦖") to 30,
            Triple("shop_rocket", "Space Rocket", "🚀") to 40,
            Triple("shop_panda", "Bamboo Panda", "🐼") to 50,
            Triple("shop_rainbow", "Color Wizard", "🌈") to 60,
            Triple("shop_robot", "Clever Bot", "🤖") to 70,
            Triple("shop_butterfly", "Garden Flutter", "🦋") to 80,
            Triple("shop_dragon", "Friendly Dragon", "🐉") to 90,
            Triple("shop_crown", "Superstar Crown", "👑") to 100,
            Triple("shop_castle", "Wonder Castle", "🏰") to 110,
            Triple("shop_trophy", "Grand Trophy", "🏆") to 120
        ).map { (info, cost) ->
            val (id, title, emoji) = info
            DisplaySticker(
                id = id,
                title = title,
                emoji = emoji,
                isUnlocked = cost == 0 || id in unlockedShopIds,
                starCost = cost,
                isShopItem = cost > 0
            )
        }
    }

    val allStickers = remember(islandStickers, shopCatalog) { islandStickers + shopCatalog }
    val displayedStickers = remember(selectedTab, islandStickers, shopCatalog, allStickers) {
        if (selectedTab == 0) {
            // My Stickers: show all unlocked first, then island mastery goals
            (allStickers.filter { it.isUnlocked } + islandStickers.filter { !it.isUnlocked }).distinctBy { it.id }
        } else {
            // Star Shop: show collectible shop items
            shopCatalog.filter { it.isShopItem }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("sticker_book_screen")
    ) {
        val isMobile = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    start = if (isMobile) 14.dp else 24.dp,
                    end = if (isMobile) 14.dp else 24.dp,
                    top = 8.dp,
                    bottom = if (isMobile) 84.dp else 104.dp
                )
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FocusableCard(
                        onClick = onBack,
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedBorderColor = SleekGold,
                        modifier = Modifier.size(48.dp),
                        testTag = "sticker_back_button"
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = SleekGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.sticker_room_title),
                                style = if (isMobile) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.sticker_collected_summary,
                                allStickers.count { it.isUnlocked },
                                allStickers.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SleekEmerald
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SleekGold.copy(alpha = 0.2f),
                    border = BorderStroke(1.5.dp, SleekGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = SleekGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$points ★",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Tabs: My Stickers vs Star Shop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusableCard(
                    onClick = {
                        SoundFxHelper.playPop()
                        selectedTab = 0
                    },
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = if (selectedTab == 0) SleekEmerald else colorScheme.surface,
                    unfocusedBorderColor = if (selectedTab == 0) SleekEmerald else colorScheme.outline,
                    focusedBorderColor = SleekGold,
                    modifier = Modifier.weight(1f),
                    testTag = "sticker_tab_collection"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (selectedTab == 0) Color.White else SleekEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.sticker_tab_collection),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (selectedTab == 0) Color.White else colorScheme.onSurface
                        )
                    }
                }

                FocusableCard(
                    onClick = {
                        SoundFxHelper.playPop()
                        selectedTab = 1
                    },
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = if (selectedTab == 1) SleekPurple else colorScheme.surface,
                    unfocusedBorderColor = if (selectedTab == 1) SleekPurple else colorScheme.outline,
                    focusedBorderColor = SleekGold,
                    modifier = Modifier.weight(1f),
                    testTag = "sticker_tab_shop"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = if (selectedTab == 1) Color.White else SleekPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.sticker_tab_shop),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (selectedTab == 1) Color.White else colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Adaptive Sticker Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isMobile) 144.dp else 168.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedStickers, key = { it.id }) { sticker ->
                    val canAfford = sticker.isShopItem && !sticker.isUnlocked && points >= sticker.starCost

                    FocusableCard(
                        onClick = {
                            when {
                                sticker.isUnlocked -> {
                                    SoundFxHelper.playStarBurst()
                                    viewModel.speakLumi("That's your ${sticker.title} sticker! Woohoo!", MascotMood.SUPERSTAR)
                                }
                                sticker.isShopItem -> {
                                    if (canAfford) {
                                        SoundFxHelper.playPop()
                                        pendingPurchase = sticker
                                    } else {
                                        SoundFxHelper.playWrongOops()
                                        val needed = (sticker.starCost - points).coerceAtLeast(1)
                                        viewModel.speakLumi("Earn $needed more stars to unlock ${sticker.title}!", MascotMood.ENCOURAGING)
                                    }
                                }
                                else -> {
                                    SoundFxHelper.playPop()
                                    viewModel.speakLumi("Master words in ${sticker.title} to earn this sticker!", MascotMood.ENCOURAGING)
                                }
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = when {
                            sticker.isUnlocked -> SleekGold.copy(alpha = 0.65f)
                            canAfford -> SleekPurple
                            else -> colorScheme.outline
                        },
                        focusedBorderColor = if (sticker.isUnlocked) SleekGold else SleekEmerald,
                        focusedScale = 1.05f,
                        elevation = 3.dp,
                        testTag = "sticker_${sticker.id}"
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = when {
                                    sticker.isUnlocked -> SleekGold.copy(alpha = 0.18f)
                                    canAfford -> SleekPurple.copy(alpha = 0.16f)
                                    else -> colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (sticker.isUnlocked) SleekGold.copy(alpha = 0.4f) else colorScheme.outline
                                ),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (sticker.isUnlocked || sticker.isShopItem) {
                                        Text(
                                            text = sticker.emoji,
                                            fontSize = 38.sp,
                                            modifier = Modifier.alpha(if (sticker.isUnlocked) 1f else 0.45f)
                                        )
                                        if (!sticker.isUnlocked) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = if (canAfford) SleekPurple else colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(6.dp)
                                                    .size(18.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = sticker.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sticker.isUnlocked || canAfford) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            when {
                                sticker.isUnlocked -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SleekEmerald.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sticker_unlocked_badge),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekEmerald,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                sticker.isShopItem -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (canAfford) SleekPurple else colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (canAfford) {
                                                stringResource(R.string.sticker_buy_for, sticker.starCost)
                                            } else {
                                                stringResource(R.string.sticker_need_stars, sticker.starCost)
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (canAfford) Color.White else colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SleekCoral.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.sticker_island_progress,
                                                sticker.progressCurrent,
                                                sticker.progressGoal
                                            ),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekCoral,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mascot
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = if (isMobile) 10.dp else 24.dp,
                    bottom = if (isMobile) 8.dp else 12.dp
                )
        ) {
            LumiMascot(
                mood = mascotMood,
                isSpeaking = isSpeaking,
                thoughtBubbleEmoji = mascotBubble,
                size = if (isMobile) 74.dp else 104.dp,
                onClick = { viewModel.speakLumi("Spend your stars in the Star Shop to collect fun stickers!") }
            )
        }

        ConfettiCanvas(trigger = confettiTrigger)

        pendingPurchase?.let { sticker ->
            AlertDialog(
                onDismissRequest = { pendingPurchase = null },
                containerColor = colorScheme.surface,
                titleContentColor = colorScheme.onSurface,
                textContentColor = colorScheme.onSurfaceVariant,
                title = {
                    Text(
                        text = "${sticker.emoji} ${stringResource(R.string.sticker_buy_dialog_title)}",
                        fontWeight = FontWeight.Black
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.sticker_buy_dialog_desc, sticker.starCost, sticker.title),
                        fontSize = 15.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (viewModel.unlockStickerWithStars(sticker.id, sticker.starCost, sticker.title)) {
                                confettiTrigger = true
                            }
                            pendingPurchase = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SleekEmerald),
                        modifier = Modifier.testTag("sticker_buy_confirm_btn")
                    ) {
                        Text(stringResource(R.string.sticker_buy_confirm), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pendingPurchase = null },
                        modifier = Modifier.testTag("sticker_buy_cancel_btn")
                    ) {
                        Text(stringResource(R.string.button_cancel))
                    }
                }
            )
        }
        androidx.compose.runtime.LaunchedEffect(confettiTrigger) {
            if (confettiTrigger) {
                kotlinx.coroutines.delay(2200)
                confettiTrigger = false
            }
        }
    }
}
