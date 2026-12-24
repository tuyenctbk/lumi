package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TargetLanguage
import com.example.ui.components.FocusableCard
import com.example.ui.theme.SleekBackground
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekEmeraldDark
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekGoldDark
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekOceanDark
import com.example.ui.theme.SleekPurple
import com.example.ui.theme.SleekSurface
import com.example.ui.theme.SleekSurfaceBorder
import com.example.ui.theme.SleekTextDark
import com.example.ui.theme.SleekTextMuted
import com.example.ui.viewmodel.LumiViewModel

/**
 * ParentQrSyncScreen
 *
 * Dedicated screen generating a unique, high-resolution QR code for parents.
 * Scanning it connects directly to an external web-based dashboard displaying
 * their child's learning statistics, retention curves, and vocabulary progress.
 */
@Composable
fun ParentQrSyncScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val context = LocalContext.current
    val targetLanguage by viewModel.targetLanguage.collectAsState()
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val points by viewModel.points.collectAsState()
    val badges by viewModel.badges.collectAsState()
    val physicalBreaksCompleted by viewModel.physicalBreaksCompleted.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    val masteredCount = wordProgressList.count { it.isMastered }
    val totalPracticed = wordProgressList.size
    val accuracy = if (totalPracticed > 0) {
        val totalCorrect = wordProgressList.sumOf { it.correctCount }
        val totalErrors = wordProgressList.sumOf { it.errorCount }
        if (totalCorrect + totalErrors > 0) {
            ((totalCorrect.toFloat() / (totalCorrect + totalErrors)) * 100).toInt()
        } else 100
    } else 100

    val childName by viewModel.childName.collectAsState()
    val childAvatar by viewModel.childAvatar.collectAsState()
    val defaultKidName = stringResource(R.string.home_kid_default_name)
    val shareReportTitle = stringResource(R.string.parent_share_report_subject)
    val dashboardWebUrl = stringResource(
        R.string.parent_share_report_body,
        childAvatar,
        childName.ifBlank { defaultKidName },
        targetLanguage.displayName,
        streakDays,
        points,
        masteredCount,
        totalPracticed,
        accuracy
    )

    var showLiveWebSimulator by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        val isMobile = maxWidth < 650.dp

        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isMobile) 16.dp else 24.dp,
                end = if (isMobile) 16.dp else 24.dp,
                top = if (isMobile) 6.dp else 8.dp,
                bottom = if (isMobile) 16.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Bar
            item {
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
                            modifier = Modifier.size(48.dp),
                            testTag = "parent_qr_back_button"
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
                            Text(
                                text = stringResource(R.string.parent_qr_title),
                                style = if (isMobile) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.parent_qr_subtitle),
                                fontSize = if (isMobile) 12.sp else 14.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FocusableCard(
                        onClick = { showLiveWebSimulator = true },
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = SleekOcean,
                        unfocusedBorderColor = SleekOceanDark,
                        focusedBorderColor = SleekGold,
                        testTag = "open_web_simulator_button"
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneIphone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.parent_dashboard_preview_mobile),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // QR Code Hero Box
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.5.dp, colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isMobile) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, colorScheme.outline),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(180.dp)
                                    .testTag("parent_qr_code_view")
                            ) {
                                Box(modifier = Modifier.padding(14.dp)) {
                                    GeneratedQrCanvas(data = dashboardWebUrl)
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.parent_qr_scan_title),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.parent_qr_scan_short),
                                    fontSize = 13.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )

                                ActionButtonsRow(
                                    context = context,
                                    reportText = dashboardWebUrl,
                                    reportSubject = shareReportTitle
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SleekGold.copy(alpha = 0.15f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.QrCode,
                                                contentDescription = null,
                                                tint = SleekGold,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.parent_qr_scan_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                        color = colorScheme.onSurface
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.parent_qr_scan_short),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )

                                ActionButtonsRow(
                                    context = context,
                                    reportText = dashboardWebUrl,
                                    reportSubject = shareReportTitle
                                )
                            }

                            Spacer(modifier = Modifier.width(28.dp))

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, colorScheme.outline),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(170.dp)
                                    .testTag("parent_qr_code_view")
                            ) {
                                Box(modifier = Modifier.padding(14.dp)) {
                                    GeneratedQrCanvas(data = dashboardWebUrl)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Learning Overview Cards (2x2 on mobile, 4-across on wide screens)
            item {
                val accTitle = stringResource(R.string.celebration_accuracy)
                val accSub = stringResource(R.string.parent_retention_accuracy)
                val masteredTitle = stringResource(R.string.parent_words_mastered)
                val masteredSub = stringResource(R.string.parent_dashboard_stat_practiced, totalPracticed)
                val streakTitle = stringResource(R.string.parent_study_streak)
                val streakVal = stringResource(R.string.topbar_days_format, streakDays)
                val streakSub = stringResource(R.string.parent_dashboard_stat_habit)
                val breaksTitle = stringResource(R.string.parent_active_breaks)
                val breaksSub = stringResource(R.string.parent_dashboard_stat_breaks)

                if (isMobile) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                title = accTitle,
                                value = "$accuracy%",
                                sub = accSub,
                                icon = Icons.Default.Insights,
                                color = SleekEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = masteredTitle,
                                value = "$masteredCount",
                                sub = masteredSub,
                                icon = Icons.Default.CheckCircle,
                                color = SleekOcean,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                title = streakTitle,
                                value = streakVal,
                                sub = streakSub,
                                icon = Icons.Default.Whatshot,
                                color = SleekCoral,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = breaksTitle,
                                value = "$physicalBreaksCompleted",
                                sub = breaksSub,
                                icon = Icons.Default.DirectionsRun,
                                color = SleekGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            title = accTitle,
                            value = "$accuracy%",
                            sub = accSub,
                            icon = Icons.Default.Insights,
                            color = SleekEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = masteredTitle,
                            value = "$masteredCount",
                            sub = masteredSub,
                            icon = Icons.Default.CheckCircle,
                            color = SleekOcean,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = streakTitle,
                            value = streakVal,
                            sub = streakSub,
                            icon = Icons.Default.Whatshot,
                            color = SleekCoral,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = breaksTitle,
                            value = "$physicalBreaksCompleted",
                            sub = breaksSub,
                            icon = Icons.Default.DirectionsRun,
                            color = SleekGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // COPPA Data Protection Guarantee
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SleekEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SleekEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SleekEmerald.copy(alpha = 0.2f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = SleekEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.parent_qr_privacy_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = SleekEmerald
                            )
                            Text(
                                text = stringResource(R.string.parent_qr_privacy_desc),
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Live Web Preview Simulator Modal
        if (showLiveWebSimulator) {
            MobileWebReportModal(
                targetLanguage = targetLanguage,
                masteredCount = masteredCount,
                totalPracticed = totalPracticed,
                points = points,
                streakDays = streakDays,
                physicalBreaks = physicalBreaksCompleted,
                badgesCount = badges.size,
                url = dashboardWebUrl,
                onDismiss = { showLiveWebSimulator = false }
            )
        }
    }
}

@Composable
private fun ActionButtonsRow(
    context: Context,
    reportText: String,
    reportSubject: String
) {
    val copiedToast = stringResource(R.string.parent_qr_copied_toast)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FocusableCard(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText(reportSubject, reportText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(12.dp),
            backgroundColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedBorderColor = SleekOcean,
            testTag = "copy_dashboard_link_button"
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.parent_qr_copy_btn),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        FocusableCard(
            onClick = {
                try {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, reportSubject)
                        putExtra(Intent.EXTRA_TEXT, reportText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, reportSubject))
                } catch (_: Exception) {
                    // Device has no share handler
                }
            },
            shape = RoundedCornerShape(12.dp),
            backgroundColor = SleekEmerald,
            unfocusedBorderColor = SleekEmeraldDark,
            focusedBorderColor = SleekGold,
            testTag = "open_browser_dashboard_button"
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInBrowser,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.parent_share_report_btn),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
