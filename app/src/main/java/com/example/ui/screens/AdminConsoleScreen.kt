package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.ReferralEventEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.TextbookEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.BihreCard
import com.example.ui.components.CourseProgressRow
import com.example.ui.components.ReferralGrowthChart
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings

@Composable
fun AdminPaymentsScreen(
    strings: BihreStrings,
    payments: List<PaymentRequestEntity>,
    onReverifyCheckEt: (PaymentRequestEntity) -> Unit,
    onApprove: (PaymentRequestEntity) -> Unit,
    onReject: (PaymentRequestEntity) -> Unit
) {
    var statusFilter by remember { mutableStateOf("pending") }
    val filtered = remember(payments, statusFilter) {
        if (statusFilter == "all") payments else payments.filter { it.approvalStatus == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.adminPaymentsTitle, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pending" to "Pending", "approved" to "Approved", "rejected" to "Rejected", "all" to "All").forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text("$label (${if (key == "all") payments.size else payments.count { it.approvalStatus == key }})") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                BihreCard {
                    Text("No payment requests in '$statusFilter'", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Students who submit Telebirr or bank receipts from Pro Plans appear here for instant check.et review and approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { pay ->
            BihreCard(modifier = Modifier.testTag("admin_payment_${pay.id}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(pay.studentName, style = MaterialTheme.typography.titleMedium)
                        Text("${pay.universityId} · ${pay.planCode.uppercase()} (${pay.amountEtb} ETB)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Spacer(Modifier.height(8.dp))
                Text("Method: ${pay.paymentMethod.uppercase()} · Ref: ${pay.transactionRef}", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                StatusPill(
                    label = pay.checkEtSummary.ifBlank { "check.et: ${pay.checkEtStatus}" },
                    containerColor = if (pay.checkEtStatus == "verified") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (pay.checkEtStatus == "verified") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onReverifyCheckEt(pay) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("check.et", maxLines = 1)
                    }
                    if (pay.approvalStatus == "pending") {
                        OutlinedButton(
                            onClick = { onReject(pay) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.9f).testTag("admin_reject_${pay.id}")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.rejectButton, maxLines = 1)
                        }
                        Button(
                            onClick = { onApprove(pay) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1.1f).testTag("admin_approve_${pay.id}")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.approveButton, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBooksScreen(
    strings: BihreStrings,
    textbooks: List<TextbookEntity>,
    onUploadBookUri: (Uri, String, String, String) -> Unit,
    onPublishManualBook: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var courseCode by remember { mutableStateOf("SE302") }
    var author by remember { mutableStateOf("Admin Faculty") }
    var lang by remember { mutableStateOf("en") }
    var chapterText by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onUploadBookUri(uri, courseCode, author, lang)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.adminBooksTitle, style = MaterialTheme.typography.headlineMedium)
        }

        item {
            BihreCard {
                Text("Upload Textbook for Student Testing", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Import a .pdf, .txt, or .md textbook from your device OR paste sample chapters below—students can immediately read, highlight in color, and test auto-extracted notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = { courseCode = it },
                        label = { Text("Course Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = lang == "en", onClick = { lang = "en" }, label = { Text("English") })
                    FilterChip(selected = lang == "am", onClick = { lang = "am" }, label = { Text("አማርኛ") })
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "text/*")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_upload_file_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick PDF / TXT / MD File")
                }

                Spacer(Modifier.height(14.dp))
                Text("Or Author a Quick Test Chapter", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Textbook Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_book_title_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = chapterText,
                    onValueChange = { chapterText = it },
                    label = { Text("Chapter Paragraphs (separate with blank line)") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("admin_book_content_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onPublishManualBook(title, courseCode, author, lang, chapterText)
                        title = ""
                        chapterText = ""
                    },
                    enabled = title.isNotBlank() && chapterText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_publish_manual_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.publishTextbook)
                }
            }
        }

        item {
            Text("Published Catalog (${textbooks.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(textbooks, key = { it.id }) { book ->
            BihreCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(book.courseCode, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    StatusPill(if (book.language == "am") "አማርኛ" else "EN", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Text(book.title, style = MaterialTheme.typography.titleMedium)
                Text("${book.author} · Avg student progress ${book.progressPercent}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AdminAnalyticsScreen(
    strings: BihreStrings,
    profiles: List<UserProfileEntity>,
    textbooks: List<TextbookEntity>,
    allNotes: List<StudyNoteEntity>,
    referrals: List<ReferralEventEntity>,
    payments: List<PaymentRequestEntity>
) {
    val proCount = profiles.count { it.subscriptionTier == "pro" }
    val approvedRevenueEtb = payments.filter { it.approvalStatus == "approved" }.sumOf { it.amountEtb }
    val monthlySeries = remember(referrals) {
        val grouped = referrals.groupBy { it.monthLabel }.mapValues { it.value.size }
        listOf("Aug", "Sep", "Oct", "Nov").map { m -> m to (grouped[m] ?: 0) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.adminAnalyticsTitle, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Consolidated Student Performance, Course Mastery & Referral Growth (Admin Console)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = strings.activeStudentsMetric,
                        value = "${profiles.size}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = strings.proMembersMetric,
                        value = "$proCount · $approvedRevenueEtb ETB",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        title = strings.totalHighlightsMetric,
                        value = "${allNotes.size}",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = strings.referralConversionsMetric,
                        value = "${referrals.size}",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Real-Time Course Performance Monitoring
        item {
            BihreCard {
                Text("Real-Time Course Engagement", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    textbooks.forEach { book ->
                        CourseProgressRow(
                            courseCode = book.courseCode,
                            bookTitle = book.title,
                            progressPercent = book.progressPercent,
                            highlightsCount = allNotes.count { it.courseCode.equals(book.courseCode, ignoreCase = true) }
                        )
                    }
                }
            }
        }

        // Referral Growth Analytics Chart
        item {
            BihreCard {
                Text(strings.referralGrowthTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ReferralGrowthChart(monthlyCounts = monthlySeries)
            }
        }

        // Student Roster & Streak Giveaway Tracking
        item {
            BihreCard {
                Text("Student Performance & Streak Monitor", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                profiles.sortedByDescending { it.streakCount }.forEach { student ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${student.universityId} · ${student.department}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("${student.streakCount}d streak", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            StatusPill(
                                student.subscriptionTier.uppercase(),
                                if (student.subscriptionTier == "pro") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                if (student.subscriptionTier == "pro") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    BihreCard(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
