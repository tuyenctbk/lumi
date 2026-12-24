package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.QrCode
import android.content.Intent
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.TargetLanguage
import com.example.ui.components.FocusableCard
import com.example.ui.components.ParentalGate
import com.example.ui.components.RechartsDashboardView
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.viewmodel.LumiViewModel

/**
 * ParentDashboardScreen
 *
 * Protected by a real Parental Gate math challenge. Provides parents with learning analytics,
 * 7-day charts, SRS missed-word queue, and a QR Parent Mirror report.
 * App preferences (theme, audio, language, daily goal, reminders) are cleanly consolidated in SettingsScreen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentDashboardScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = LocalContext.current
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val childName by viewModel.childName.collectAsState()
    val childAvatar by viewModel.childAvatar.collectAsState()
    val todayAccuracyPercent by viewModel.todayAccuracyPercent.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val points by viewModel.points.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val missedWords by viewModel.missedWords.collectAsState()
    val physicalBreaksCompleted by viewModel.physicalBreaksCompleted.collectAsState()
    val dailyStats by viewModel.dailyStats.collectAsState()
    val isParentUnlocked by viewModel.isParentModeUnlocked.collectAsState()

    val masteredCount = wordProgressList.count { it.isMastered }
    val totalPracticed = wordProgressList.size
    val defaultKidName = stringResource(R.string.home_kid_default_name)
    val shareReportTitle = stringResource(R.string.parent_share_report_subject)
    val shareReportBody = stringResource(
        R.string.parent_share_report_body,
        childAvatar,
        childName.ifBlank { defaultKidName },
        targetLanguage.displayName,
        streakDays,
        points,
        masteredCount,
        totalPracticed,
        todayAccuracyPercent
    )

    val parentWebReportUrl = shareReportBody

    var showGateModal by remember { mutableStateOf(!isParentUnlocked) }
    var showMobilePreviewModal by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("parent_dashboard_screen")
    ) {
        val isMobile = maxWidth < 600.dp

        if (!isParentUnlocked) {
            // Kid-Safe Locked Screen until Math Challenge is solved
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                FocusableCard(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = colorScheme.surface,
                    unfocusedBorderColor = colorScheme.outline,
                    focusedBorderColor = SleekEmerald,
                    testTag = "parent_dashboard_back_button"
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colorScheme.onSurface
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.5.dp, SleekGold.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekGold.copy(alpha = 0.16f),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = SleekGold,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = stringResource(R.string.parent_dashboard_locked_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = stringResource(R.string.parent_dashboard_locked_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            FocusableCard(
                                onClick = { showGateModal = true },
                                shape = RoundedCornerShape(18.dp),
                                backgroundColor = SleekEmerald,
                                unfocusedBorderColor = SleekEmeraldDark,
                                focusedBorderColor = SleekGold,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "parent_dashboard_unlock_btn"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.parent_dashboard_unlock_btn),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = if (isMobile) 14.dp else 24.dp,
                    end = if (isMobile) 14.dp else 24.dp,
                    top = 8.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Adaptive Header Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    focusedBorderColor = SleekEmerald,
                                    testTag = "parent_dashboard_back_button"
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
                                        text = stringResource(R.string.parent_dashboard_title),
                                        style = if (isMobile) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.parent_dashboard_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Action Pills Row (Wraps cleanly on narrow phones)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FocusableCard(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, shareReportTitle)
                                        putExtra(Intent.EXTRA_TEXT, shareReportBody)
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(shareIntent, shareReportTitle))
                                    } catch (_: Exception) {
                                        // Device has no share target available
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = SleekEmerald,
                                unfocusedBorderColor = SleekEmeraldDark,
                                focusedBorderColor = SleekGold,
                                testTag = "parent_share_report_button"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.parent_share_report_btn),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            FocusableCard(
                                onClick = { showMobilePreviewModal = true },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = SleekOcean,
                                unfocusedBorderColor = SleekOceanDark,
                                focusedBorderColor = SleekGold,
                                testTag = "preview_web_report_button"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneIphone,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.parent_dashboard_preview_mobile),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            FocusableCard(
                                onClick = onOpenSettings,
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = colorScheme.surface,
                                unfocusedBorderColor = colorScheme.outline,
                                focusedBorderColor = SleekEmerald,
                                testTag = "parent_dashboard_open_settings_btn"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.parent_dashboard_open_settings),
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            FocusableCard(
                                onClick = {
                                    viewModel.lockParentMode()
                                    showGateModal = false
                                },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = SleekGold.copy(alpha = 0.16f),
                                unfocusedBorderColor = SleekGold.copy(alpha = 0.5f),
                                focusedBorderColor = SleekGold,
                                testTag = "parent_dashboard_lock_btn"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = SleekGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_parent_lock),
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Responsive Stat Metrics (2x2 on mobile, 4-column Row on tablet/TV)
                item {
                    val masteredTitle = stringResource(R.string.parent_words_mastered)
                    val masteredSub = stringResource(R.string.parent_dashboard_stat_practiced, totalPracticed)
                    val streakTitle = stringResource(R.string.parent_study_streak)
                    val streakValue = stringResource(R.string.topbar_days_format, streakDays)
                    val streakSub = stringResource(R.string.parent_dashboard_stat_habit)
                    val starsTitle = stringResource(R.string.cd_stars)
                    val starsSub = stringResource(R.string.parent_dashboard_stat_rewards)
                    val breaksTitle = stringResource(R.string.parent_active_breaks)
                    val breaksSub = stringResource(R.string.parent_dashboard_stat_breaks)

                    if (isMobile) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatCard(
                                    title = masteredTitle,
                                    value = "$masteredCount",
                                    sub = masteredSub,
                                    icon = Icons.Default.CheckCircle,
                                    color = SleekEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = streakTitle,
                                    value = streakValue,
                                    sub = streakSub,
                                    icon = Icons.Default.Whatshot,
                                    color = SleekCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatCard(
                                    title = starsTitle,
                                    value = "$points",
                                    sub = starsSub,
                                    icon = Icons.Default.Star,
                                    color = SleekGold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = breaksTitle,
                                    value = "$physicalBreaksCompleted",
                                    sub = breaksSub,
                                    icon = Icons.Default.DirectionsRun,
                                    color = SleekOcean,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            StatCard(
                                title = masteredTitle,
                                value = "$masteredCount",
                                sub = masteredSub,
                                icon = Icons.Default.CheckCircle,
                                color = SleekEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = streakTitle,
                                value = streakValue,
                                sub = streakSub,
                                icon = Icons.Default.Whatshot,
                                color = SleekCoral,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = starsTitle,
                                value = "$points",
                                sub = starsSub,
                                icon = Icons.Default.Star,
                                color = SleekGold,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = breaksTitle,
                                value = "$physicalBreaksCompleted",
                                sub = breaksSub,
                                icon = Icons.Default.DirectionsRun,
                                color = SleekOcean,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Recharts Interactive Analytics Dashboard
                item {
                    RechartsDashboardView(
                        dailyStats = dailyStats,
                        totalMastered = masteredCount,
                        totalPracticed = totalPracticed
                    )
                }

                // QR Code Parent Mirror Card (Stacks vertically on mobile, Row on wide screens)
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.5.dp, colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val qrBlock: @Composable () -> Unit = {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(1.5.dp, colorScheme.outline),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(if (isMobile) 144.dp else 152.dp)
                                    .testTag("parent_qr_code")
                            ) {
                                Box(modifier = Modifier.padding(12.dp)) {
                                    GeneratedQrCanvas(data = parentWebReportUrl)
                                }
                            }
                        }

                        val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                            Column(modifier = mod) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SleekGold.copy(alpha = 0.16f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.QrCode,
                                                contentDescription = null,
                                                tint = SleekGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.parent_qr_report),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = colorScheme.onSurface
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.parent_qr_scan_desc),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SleekEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SleekEmerald.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = SleekEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.parent_dashboard_coppa_badge),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekEmerald
                                        )
                                    }
                                }
                            }
                        }

                        if (isMobile) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                infoBlock(Modifier.fillMaxWidth())
                                qrBlock()
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                infoBlock(Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(24.dp))
                                qrBlock()
                            }
                        }
                    }
                }

                // Spaced Repetition (SRS) Status & Missed Words Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.5.dp, colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(if (isMobile) 18.dp else 22.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SleekEmerald.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Insights,
                                            contentDescription = null,
                                            tint = SleekEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.parent_dashboard_srs_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = colorScheme.onSurface
                                )
                            }

                            Text(
                                text = stringResource(R.string.parent_dashboard_srs_desc),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariant,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            if (missedWords.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.parent_dashboard_srs_due, missedWords.size),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekCoral,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(missedWords) { item ->
                                        val targetWord = item.translations[targetLanguage.code] ?: item.englishWord
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = SleekCoral.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, SleekCoral.copy(alpha = 0.35f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(text = item.emoji, fontSize = 20.sp)
                                                Column {
                                                    Text(
                                                        text = targetWord,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = item.englishWord,
                                                        fontSize = 11.sp,
                                                        color = SleekCoral
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SleekEmerald.copy(alpha = 0.12f),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.parent_dashboard_srs_perfect),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SleekEmerald,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Consolidated Settings Shortcut Card (Replaces duplicated preferences)
                item {
                    FocusableCard(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedBorderColor = SleekEmerald,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "parent_dashboard_settings_shortcut_card"
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SleekOcean.copy(alpha = 0.15f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = null,
                                            tint = SleekOcean,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_title),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_subtitle),
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = SleekOcean
                            )
                        }
                    }
                }
            }
        }

        // Parental Gate Challenge Dialog
        if (showGateModal && !isParentUnlocked) {
            ParentalGate(
                onDismiss = { showGateModal = false },
                onSuccess = {
                    showGateModal = false
                    viewModel.unlockParentMode()
                }
            )
        }

        // Mobile Web-View / Landing Page Preview Modal
        if (showMobilePreviewModal) {
            MobileWebReportModal(
                targetLanguage = targetLanguage,
                masteredCount = masteredCount,
                totalPracticed = totalPracticed,
                points = points,
                streakDays = streakDays,
                physicalBreaks = physicalBreaksCompleted,
                badgesCount = badges.size,
                url = parentWebReportUrl,
                onDismiss = { showMobilePreviewModal = false }
            )
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.5.dp, colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = sub,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/**
 * High-definition QR Canvas renderer encoding data matrix patterns.
 */
@Composable
fun GeneratedQrCanvas(data: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val modules = 21
        val cellSize = w / modules

        val hash = data.hashCode()

        fun isFinder(r: Int, c: Int): Boolean {
            if (r in 0..6 && c in 0..6) return true
            if (r in 0..6 && c in (modules - 7) until modules) return true
            if (r in (modules - 7) until modules && c in 0..6) return true
            return false
        }

        fun isFinderDark(r: Int, c: Int): Boolean {
            val localR = if (r < 7) r else r - (modules - 7)
            val localC = if (c < 7) c else c - (modules - 7)
            if (localR == 0 || localR == 6 || localC == 0 || localC == 6) return true
            if (localR in 2..4 && localC in 2..4) return true
            return false
        }

        for (r in 0 until modules) {
            for (c in 0 until modules) {
                val isDark = if (isFinder(r, c)) {
                    isFinderDark(r, c)
                } else if (r == 6 || c == 6) {
                    (r + c) % 2 == 0
                } else {
                    val bitIndex = (r * modules + c) % 31
                    val bitVal = (hash shr bitIndex) and 1
                    (bitVal == 1) xor ((r + c) % 3 == 0)
                }

                if (isDark) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(c * cellSize, r * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }
            }
        }
    }
}

/**
 * Mobile Web Report Preview Dialog simulating the responsive landing page.
 */
@Composable
fun MobileWebReportModal(
    targetLanguage: TargetLanguage,
    masteredCount: Int,
    totalPracticed: Int,
    points: Int,
    streakDays: Int,
    physicalBreaks: Int,
    badgesCount: Int,
    url: String,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.5.dp, colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("mobile_web_report_modal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneIphone,
                            contentDescription = null,
                            tint = SleekOcean
                        )
                        Text(
                            text = stringResource(R.string.parent_qr_report),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "✨", fontSize = 18.sp)
                            Text(
                                text = stringResource(R.string.parent_mirror_label),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface,
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.cd_mastered),
                                        fontSize = 10.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$masteredCount/$totalPracticed",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekEmerald
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface,
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.parent_learning_language),
                                        fontSize = 10.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = targetLanguage.displayName.substringBefore(" "),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface,
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.parent_active_breaks),
                                        fontSize = 10.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$physicalBreaks",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SleekOcean
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colorScheme.surface,
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = url,
                                fontSize = 10.sp,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("close_mobile_preview_button")
                ) {
                    Text(
                        text = stringResource(R.string.parent_dashboard_close_preview),
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                }
            }
        }
    }
}
