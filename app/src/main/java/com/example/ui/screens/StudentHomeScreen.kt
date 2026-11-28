package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.StudyNoteEntity
import com.example.data.local.TextbookEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.BihreCard
import com.example.ui.components.CourseProgressRow
import com.example.ui.components.StatusPill
import com.example.ui.components.StreakCadenceStrip
import com.example.ui.i18n.BihreStrings

@Composable
fun StudentHomeScreen(
    strings: BihreStrings,
    profile: UserProfileEntity?,
    textbooks: List<TextbookEntity>,
    notes: List<StudyNoteEntity>,
    isSupabaseConfigured: Boolean,
    onSyncPortal: () -> Unit,
    onOpenBook: (TextbookEntity) -> Unit,
    onOpenRewardsAndPro: () -> Unit,
    onOpenAiStudio: () -> Unit
) {
    val isPro = profile?.subscriptionTier == "pro"
    val pendingSyncCount = notes.count { it.pendingSync }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Greeting + University ID & Portal Sync Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${strings.welcomeBack}, ${profile?.fullName?.substringBefore(" ") ?: "Scholar"}",
                    style = MaterialTheme.typography.headlineLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = profile?.universityId?.ifBlank { "UGR/4821/16" } ?: "UGR/4821/16",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StatusPill(
                        label = if (isPro) "${strings.proTierTitle} · Active" else strings.freeTierTitle,
                        containerColor = if (isPro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isPro) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Supabase Postgres & Proprietary Student Portal Sync Bar
        item {
            BihreCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSupabaseConfigured) strings.supabaseConnected else "Student Portal & Postgres Sync",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${profile?.universityName ?: "Addis Ababa University"} · ${if (pendingSyncCount > 0) "$pendingSyncCount offline notes queued" else strings.syncedStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    FilledTonalButton(
                        onClick = onSyncPortal,
                        modifier = Modifier.testTag("home_sync_portal_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.syncNow)
                    }
                }
            }
        }

        // Daily Study Streak & Monthly Giveaway Card
        item {
            BihreCard(onClick = onOpenRewardsAndPro) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Study streak flame",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${profile?.streakCount ?: 12} ${strings.dayStreak}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.streakGiveawaySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        label = "Ref: ${profile?.referralCode ?: "BIHRE-FR48"}",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Spacer(Modifier.height(14.dp))
                StreakCadenceStrip(activeDays = profile?.streakCount ?: 12)
            }
        }

        // Pro Upgrade (Telebirr / ETB) + Referral Rewards Quick Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BihreCard(
                    modifier = Modifier.weight(1f).testTag("home_pro_card"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    onClick = onOpenRewardsAndPro
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isPro) strings.proTierTitle else strings.payWithTelebirr,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "199 ETB/mo · check.et",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                BihreCard(
                    modifier = Modifier.weight(1f).testTag("home_ai_card"),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                    onClick = onOpenAiStudio
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.navAi,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Tutor · Scan · Diagrams",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Multi-Course Progress Tracker
        item {
            BihreCard {
                Text(
                    text = strings.courseProgressTitle,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    textbooks.take(4).forEach { book ->
                        val noteCount = notes.count { it.courseCode.equals(book.courseCode, ignoreCase = true) }
                        CourseProgressRow(
                            courseCode = book.courseCode,
                            bookTitle = book.title,
                            progressPercent = book.progressPercent,
                            highlightsCount = noteCount
                        )
                    }
                }
            }
        }

        // Continue Reading Shelf
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.continueReadingTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${textbooks.count { it.offlineSaved }} ${strings.offlineCacheReady}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        items(textbooks, key = { it.id }) { book ->
            BihreCard(
                onClick = { onOpenBook(book) },
                modifier = Modifier.testTag("home_book_${book.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                label = book.courseCode,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            if (book.offlineSaved) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = strings.availableOffline,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(book.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${book.author} · ${book.progressPercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onOpenBook(book) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.openReader)
                    }
                }
            }
        }

        // Referral Bonus Banner at bottom
        item {
            BihreCard(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                onClick = onOpenRewardsAndPro
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.referralDashboardTitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${profile?.referralCount ?: 0} ${strings.invitedFriendsLabel} · +${profile?.earnedProDays ?: 0} ${strings.earnedProDaysLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
