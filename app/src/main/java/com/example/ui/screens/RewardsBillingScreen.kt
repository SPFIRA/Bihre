package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.ReferralEventEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.CheckEtVerificationResult
import com.example.data.model.PaymentMethod
import com.example.data.model.SubscriptionPlan
import com.example.ui.components.BihreCard
import com.example.ui.components.ReferralGrowthChart
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings

@Composable
fun RewardsBillingScreen(
    strings: BihreStrings,
    language: AppLanguage,
    profile: UserProfileEntity?,
    allProfiles: List<UserProfileEntity>,
    myPayments: List<PaymentRequestEntity>,
    myReferrals: List<ReferralEventEntity>,
    checkEtPreview: CheckEtVerificationResult?,
    checkEtLoading: Boolean,
    onBack: () -> Unit,
    onVerifyCheckEt: (PaymentMethod, String, String) -> Unit,
    onSubmitPayment: (SubscriptionPlan, PaymentMethod, String, String) -> Unit,
    onSimulateReferral: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.SEMESTER) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.TELEBIRR) }
    var transactionRef by remember { mutableStateOf("") }
    var receiptUrl by remember { mutableStateOf("") }
    var demoFriendName by remember { mutableStateOf("") }

    val monthlySeries = remember(myReferrals) {
        val grouped = myReferrals.groupBy { it.monthLabel }.mapValues { it.value.size }
        listOf("Aug", "Sep", "Oct", "Nov").map { m -> m to (grouped[m] ?: 0) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("rewards_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.rewardsAndProTitle, style = MaterialTheme.typography.titleLarge)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Free Tier vs Bihre Pro Plan Comparison (Ethiopian Birr - ETB)
            item {
                BihreCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.proTierTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        StatusPill(
                            label = if (profile?.subscriptionTier == "pro") strings.activePlanBadge else strings.freeTierTitle,
                            containerColor = if (profile?.subscriptionTier == "pro") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                            contentColor = if (profile?.subscriptionTier == "pro") Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Free Tier: Standard reader, color highlights, 3 offline books.\nBihre Pro: Unlimited offline textbooks, AI Deep Think proofs, Vision Page Scanner, 4K Study Diagrams & priority study rooms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubscriptionPlan.entries.forEach { plan ->
                            val isSelected = selectedPlan == plan
                            Surface(
                                onClick = { selectedPlan = plan },
                                modifier = Modifier.weight(1f).testTag("plan_${plan.code}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (language == AppLanguage.AM) plan.titleAm else plan.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${plan.priceEtb} ETB",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${plan.durationDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Telebirr & Local Ethiopian Payment Gateway + check.et Receipt Verification
            item {
                BihreCard {
                    Text(strings.payWithTelebirr, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Send ${selectedPlan.priceEtb} ETB to Bihre Merchant (Telebirr Shortcode: 8042 / 0911-000-000), then paste your transaction reference for instant check.et verification & Admin activation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PaymentMethod.entries) { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(method.displayName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = transactionRef,
                        onValueChange = { transactionRef = it.uppercase() },
                        label = { Text(strings.transactionRefLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_tx_ref_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = receiptUrl,
                        onValueChange = { receiptUrl = it },
                        label = { Text(strings.receiptUrlOptional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (checkEtPreview != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when (checkEtPreview.status) {
                                "verified" -> MaterialTheme.colorScheme.secondaryContainer
                                "duplicate", "failed" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(checkEtPreview.summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onVerifyCheckEt(selectedMethod, transactionRef, receiptUrl) },
                            enabled = !checkEtLoading && (transactionRef.isNotBlank() || receiptUrl.isNotBlank()),
                            modifier = Modifier.weight(1f).testTag("payment_verify_checket_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (checkEtLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text(strings.verifyWithCheckEt)
                        }
                        Button(
                            onClick = {
                                onSubmitPayment(selectedPlan, selectedMethod, transactionRef, receiptUrl)
                                transactionRef = ""
                                receiptUrl = ""
                            },
                            enabled = !checkEtLoading && (transactionRef.isNotBlank() || receiptUrl.isNotBlank()),
                            modifier = Modifier.weight(1.2f).testTag("payment_submit_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.submitForApproval)
                        }
                    }
                }
            }

            // Recent Payment Submissions Status
            if (myPayments.isNotEmpty()) {
                item {
                    BihreCard {
                        Text("Your Payment Submissions", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        myPayments.take(3).forEach { pay ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${pay.transactionRef} · ${pay.amountEtb} ETB (${pay.paymentMethod})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(pay.checkEtSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    label = pay.approvalStatus.uppercase(),
                                    containerColor = when (pay.approvalStatus) {
                                        "approved" -> MaterialTheme.colorScheme.secondaryContainer
                                        "rejected" -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 3. Referral Rewards & Growth Analytics Dashboard
            item {
                BihreCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.referralDashboardTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Share your personal Referral ID. Every classmate who joins unlocks +14 days of Bihre Pro for you both!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${profile?.referralCount ?: myReferrals.size}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text(strings.invitedFriendsLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("+${profile?.earnedProDays ?: 0}d", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                Text(strings.earnedProDaysLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    val refCode = profile?.referralCode ?: "BIHRE-FR48"
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join me on Bihre — mark textbooks, auto-extract notes & study with AI! Use my Referral ID $refCode to unlock 14 free days of Bihre Pro."
                                )
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, strings.shareReferralId))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_referral_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.shareReferralId}: $refCode")
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(strings.referralGrowthTitle, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    ReferralGrowthChart(monthlyCounts = monthlySeries)

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = demoFriendName,
                            onValueChange = { demoFriendName = it },
                            placeholder = { Text("Test referral sign-up (Friend name)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (demoFriendName.isNotBlank()) {
                                    onSimulateReferral(demoFriendName, "")
                                    demoFriendName = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("+14d") }
                    }
                }
            }

            // 4. Streak Giveaway Leaderboard
            item {
                BihreCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.giveawayLeaderboardTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    allProfiles.sortedByDescending { it.streakCount }.forEachIndexed { idx, student ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    label = "#${idx + 1}",
                                    containerColor = if (idx == 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${student.universityId} · ${student.universityName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${student.streakCount}d", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                if (student.subscriptionTier == "pro") {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Pro", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
