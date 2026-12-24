package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.audio.SoundFxHelper
import com.example.data.db.DEFAULT_PROFILE_ID
import com.example.data.db.KidProfileEntity
import com.example.model.TargetLanguage
import com.example.ui.theme.SleekCoral
import com.example.ui.theme.SleekEmerald
import com.example.ui.theme.SleekGold
import com.example.ui.theme.SleekOcean
import com.example.ui.theme.SleekPurple

/**
 * SiblingProfileManagerDialog
 *
 * Local multi-kid profile switcher & editor:
 * - Lists all sibling profiles with avatar, name, target language flag, and star count.
 * - Tap any card to switch active learner immediately (isolated Room progress & streaks).
 * - Edit the active profile or add a new sibling profile (up to 6).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiblingProfileManagerDialog(
    profiles: List<KidProfileEntity>,
    activeProfileId: String,
    currentName: String,
    currentAvatar: String,
    onSwitchProfile: (String) -> Unit,
    onUpdateActiveProfile: (name: String, avatar: String) -> Unit,
    onCreateProfile: (name: String, avatar: String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var isAddingNew by remember { mutableStateOf(false) }
    var nameInput by remember(currentName, isAddingNew) { mutableStateOf(if (isAddingNew) "" else currentName) }
    var selectedAvatar by remember(currentAvatar, isAddingNew) {
        mutableStateOf(if (isAddingNew) KID_AVATAR_CHOICES[(profiles.size) % KID_AVATAR_CHOICES.size] else currentAvatar)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.5.dp, colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("sibling_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profiles_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = colorScheme.onSurface
                    )
                    if (profiles.size < 6) {
                        TextButton(
                            onClick = {
                                SoundFxHelper.playPop()
                                isAddingNew = !isAddingNew
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profiles_toggle_add_btn")
                        ) {
                            if (!isAddingNew) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = stringResource(
                                    if (isAddingNew) R.string.profiles_back_to_edit else R.string.profiles_add_sibling
                                ),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Sibling Switcher List (only when not adding a new one)
                if (!isAddingNew && profiles.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.profiles_switch_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.forEach { profile ->
                            val isActive = profile.id == activeProfileId
                            val lang = TargetLanguage.fromCode(profile.languageCode)
                            val displayName = profile.name.ifBlank { stringResource(R.string.home_kid_default_name) }
                            FocusableCard(
                                onClick = {
                                    if (!isActive) {
                                        onSwitchProfile(profile.id)
                                        onDismiss()
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                backgroundColor = if (isActive) SleekPurple.copy(alpha = 0.14f) else colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                unfocusedBorderColor = if (isActive) SleekPurple else colorScheme.outline.copy(alpha = 0.5f),
                                focusedBorderColor = SleekGold,
                                testTag = "profile_item_${profile.id}"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isActive) SleekPurple.copy(alpha = 0.22f) else colorScheme.surface,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = profile.avatar.ifBlank { "🦊" }, fontSize = 20.sp)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 15.sp,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${lang.flagEmoji} ${lang.displayName} • ${profile.totalStarsEarned} ★",
                                            fontSize = 12.sp,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = SleekEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (profile.id != DEFAULT_PROFILE_ID && profiles.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteProfile(profile.id) },
                                            modifier = Modifier.testTag("delete_profile_${profile.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.profiles_delete_desc),
                                                tint = SleekCoral,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                Text(
                    text = stringResource(
                        if (isAddingNew) R.string.profiles_new_profile_label else R.string.profiles_edit_active_label
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KID_AVATAR_CHOICES.forEachIndexed { idx, avatar ->
                        val isSelected = avatar == selectedAvatar
                        FocusableCard(
                            onClick = {
                                SoundFxHelper.playPop()
                                selectedAvatar = avatar
                            },
                            shape = CircleShape,
                            backgroundColor = if (isSelected) SleekPurple.copy(alpha = 0.22f) else colorScheme.surfaceVariant,
                            unfocusedBorderColor = if (isSelected) SleekPurple else colorScheme.outline,
                            focusedBorderColor = SleekGold,
                            testTag = "kid_avatar_choice_$idx"
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = avatar, fontSize = 24.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 24) nameInput = it },
                    label = { Text(stringResource(R.string.kid_profile_name_label)) },
                    placeholder = { Text(stringResource(R.string.kid_profile_name_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kid_profile_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kid_profile_cancel_btn")
                    ) {
                        Text(text = stringResource(R.string.button_cancel), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (isAddingNew) {
                                onCreateProfile(nameInput, selectedAvatar)
                                isAddingNew = false
                                onDismiss()
                            } else {
                                SoundFxHelper.playCorrectChime()
                                onUpdateActiveProfile(nameInput, selectedAvatar)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isAddingNew) SleekOcean else SleekPurple),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kid_profile_save_btn")
                    ) {
                        Text(
                            text = stringResource(if (isAddingNew) R.string.profiles_create_btn else R.string.kid_profile_save),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
