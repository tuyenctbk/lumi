package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FocusableCard
import com.example.ui.components.RechartsDashboardView
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.viewmodel.LumiViewModel

@Composable
fun ProgressDashboardScreen(
    viewModel: LumiViewModel,
    onBack: () -> Unit
) {
    androidx.activity.compose.BackHandler { onBack() }
    val wordProgressList by viewModel.wordProgressList.collectAsState()
    val dailyStats by viewModel.dailyStats.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState()
    val points by viewModel.points.collectAsState()
    val physicalBreaksCompleted by viewModel.physicalBreaksCompleted.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    val masteredCount = wordProgressList.count { it.isMastered }
    val totalPracticed = wordProgressList.size

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("progress_dashboard_screen")
    ) {
        val isMobile = maxWidth < 600.dp

        LazyColumn(
            contentPadding = PaddingValues(
                start = if (isMobile) 14.dp else 24.dp,
                end = if (isMobile) 14.dp else 24.dp,
                top = 12.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FocusableCard(
                        onClick = onBack,
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = colorScheme.surface,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedBorderColor = SleekEmerald,
                        modifier = Modifier.size(48.dp),
                        testTag = "progress_dashboard_back_button"
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = colorScheme.onSurface
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.progress_dashboard_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.progress_dashboard_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                if (isMobile) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                title = "Mastered",
                                value = "$masteredCount",
                                sub = "Out of $totalPracticed",
                                icon = Icons.Default.CheckCircle,
                                color = SleekEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Streak",
                                value = "$streakDays Days",
                                sub = "Daily goal",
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
                                title = "Stars",
                                value = "$points",
                                sub = "Total XP",
                                icon = Icons.Default.Star,
                                color = SleekGold,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Breaks",
                                value = "$physicalBreaksCompleted",
                                sub = "Physical fun",
                                icon = Icons.Default.DirectionsRun,
                                color = SleekOcean,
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
                            title = "Mastered",
                            value = "$masteredCount",
                            sub = "Out of $totalPracticed",
                            icon = Icons.Default.CheckCircle,
                            color = SleekEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Streak",
                            value = "$streakDays Days",
                            sub = "Daily goal",
                            icon = Icons.Default.Whatshot,
                            color = SleekCoral,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Stars",
                            value = "$points",
                            sub = "Total XP",
                            icon = Icons.Default.Star,
                            color = SleekGold,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Breaks",
                            value = "$physicalBreaksCompleted",
                            sub = "Physical fun",
                            icon = Icons.Default.DirectionsRun,
                            color = SleekOcean,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                RechartsDashboardView(
                    dailyStats = dailyStats,
                    totalMastered = masteredCount,
                    totalPracticed = totalPracticed
                )
            }
        }
    }
}
