package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TargetLanguage
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean

@Composable
fun TopBarHeader(
    targetLanguage: TargetLanguage,
    points: Int,
    streakDays: Int,
    onOpenLanguagePicker: () -> Unit,
    onNavigateParentHub: (() -> Unit)? = null,
    onNavigateSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outline
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 8.dp)
    ) {
        val isCompact = maxWidth < 600.dp

        if (isCompact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusableCard(
                    onClick = onOpenLanguagePicker,
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = surfaceColor,
                    unfocusedBorderColor = borderColor,
                    focusedBorderColor = SleekEmerald,
                    modifier = Modifier.heightIn(min = 48.dp),
                    testTag = "language_picker_button"
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = targetLanguage.flagEmoji, fontSize = 16.sp)
                        Text(
                            text = targetLanguage.displayName.substringBefore(" "),
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = stringResource(R.string.celebration_streak),
                                tint = SleekCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.topbar_days_short, streakDays),
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.celebration_score),
                                tint = SleekGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$points",
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (onNavigateSettings != null) {
                        FocusableCard(
                            onClick = onNavigateSettings,
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = surfaceColor,
                            unfocusedBorderColor = borderColor,
                            focusedBorderColor = SleekGold,
                            modifier = Modifier.size(48.dp),
                            testTag = "topbar_settings_button"
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.home_quick_settings),
                                    tint = textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (onNavigateParentHub != null) {
                        FocusableCard(
                            onClick = onNavigateParentHub,
                            shape = RoundedCornerShape(14.dp),
                            backgroundColor = surfaceColor,
                            unfocusedBorderColor = borderColor,
                            focusedBorderColor = SleekOcean,
                            modifier = Modifier.size(48.dp),
                            testTag = "topbar_parent_hub_button"
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = stringResource(R.string.topbar_parents),
                                    tint = SleekOcean,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusableCard(
                    onClick = onOpenLanguagePicker,
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = surfaceColor,
                    unfocusedBorderColor = borderColor,
                    focusedBorderColor = SleekEmerald,
                    modifier = Modifier.heightIn(min = 48.dp),
                    testTag = "language_picker_button"
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = targetLanguage.flagEmoji, fontSize = 20.sp)
                        Column {
                            Text(
                                text = targetLanguage.displayName.substringBefore(" "),
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = stringResource(R.string.topbar_language),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = textMuted,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.5.dp, borderColor),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = stringResource(R.string.celebration_streak),
                                tint = SleekCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.topbar_days_format, streakDays),
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.5.dp, borderColor),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stringResource(R.string.celebration_score),
                                tint = SleekGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$points",
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                fontSize = 15.sp
                            )
                        }
                    }

                    if (onNavigateParentHub != null) {
                        FocusableCard(
                            onClick = onNavigateParentHub,
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = surfaceColor,
                            unfocusedBorderColor = borderColor,
                            focusedBorderColor = SleekOcean,
                            modifier = Modifier.heightIn(min = 48.dp),
                            testTag = "topbar_parent_hub_button_expanded"
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = stringResource(R.string.topbar_parents),
                                    tint = SleekOcean,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.topbar_parents),
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    if (onNavigateSettings != null) {
                        FocusableCard(
                            onClick = onNavigateSettings,
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = surfaceColor,
                            unfocusedBorderColor = borderColor,
                            focusedBorderColor = SleekGold,
                            modifier = Modifier.size(48.dp),
                            testTag = "topbar_settings_button_expanded"
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.home_quick_settings),
                                    tint = textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
