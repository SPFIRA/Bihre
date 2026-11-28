package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HighlightOchreBg
import com.example.ui.theme.HighlightSageBg
import com.example.ui.theme.HighlightTealBg
import com.example.ui.theme.HighlightTerracottaBg
import com.example.ui.theme.OchreTertiary
import com.example.ui.theme.SageAccent
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TerracottaPrimary

enum class AppLanguage(val code: String, val nativeName: String) {
    EN("en", "EN"),
    AM("am", "አማ")
}

enum class UserRole(val dbValue: String) {
    STUDENT("student"),
    ADMIN("admin");

    companion object {
        fun fromDb(raw: String): UserRole = entries.firstOrNull { it.dbValue == raw } ?: STUDENT
    }
}

enum class SubscriptionTier(val dbValue: String) {
    FREE("free"),
    PRO("pro");

    companion object {
        fun fromDb(raw: String): SubscriptionTier = entries.firstOrNull { it.dbValue == raw } ?: FREE
    }
}

enum class HighlightColor(
    val dbValue: String,
    val accent: Color,
    val markerBackground: Color
) {
    TERRACOTTA("terracotta", TerracottaPrimary, HighlightTerracottaBg),
    TEAL("teal", TealSecondary, HighlightTealBg),
    OCHRE("ochre", OchreTertiary, HighlightOchreBg),
    SAGE("sage", SageAccent, HighlightSageBg);

    companion object {
        fun fromDb(raw: String): HighlightColor = entries.firstOrNull { it.dbValue == raw } ?: TERRACOTTA
    }
}

enum class PaymentMethod(val checkEtBank: String, val displayName: String) {
    TELEBIRR("telebirr", "Telebirr"),
    CBE_BIRR("cbe_birr", "CBE Birr"),
    CBE("cbe", "Commercial Bank of Ethiopia"),
    MPESA("mpesa", "M-Pesa Ethiopia");

    companion object {
        fun fromDb(raw: String): PaymentMethod = entries.firstOrNull { it.checkEtBank == raw } ?: TELEBIRR
    }
}

enum class SubscriptionPlan(
    val code: String,
    val titleEn: String,
    val titleAm: String,
    val priceEtb: Int,
    val durationDays: Int,
    val badgeEn: String
) {
    MONTHLY("monthly", "Monthly Pro", "ወርሃዊ Pro", 199, 30, "Flexible"),
    SEMESTER("semester", "Semester Pass", "የሴሚስተር ፓስ", 499, 120, "Most Popular"),
    ANNUAL("annual", "Annual Scholar", "ዓመታዊ Pro", 1299, 365, "Best Value");

    companion object {
        fun fromCode(raw: String): SubscriptionPlan = entries.firstOrNull { it.code == raw } ?: SEMESTER
    }
}

data class BookSection(
    val index: Int,
    val title: String,
    val paragraphs: List<String>
)

data class ConceptLink(
    val targetNoteId: String,
    val targetTopic: String,
    val relationship: String
)

enum class AiTutorMode(val labelEn: String, val labelAm: String, val modelId: String) {
    FAST("Fast", "ፈጣን", "gemini-3.1-flash-lite"),
    BALANCED("Tutor", "አስተማሪ", "gemini-4-hydrogen"),
    DEEP_THINKING("Deep Think", "ጥልቅ ትንተና", "gemini-4-carbon"),
    SEARCH("Web Search", "ድር ፍለጋ", "gemini-4-hydrogen"),
    MAPS("Campus Maps", "ካርታ", "gemini-4-hydrogen")
}

enum class ImageAspectOption(val ratio: String) {
    SQUARE("1:1"),
    PORTRAIT_2_3("2:3"),
    LANDSCAPE_3_2("3:2"),
    PORTRAIT_3_4("3:4"),
    LANDSCAPE_4_3("4:3"),
    TALL_9_16("9:16"),
    WIDE_16_9("16:9"),
    CINEMA_21_9("21:9")
}

enum class ImageResolutionOption(val label: String, val modelId: String) {
    SIZE_1K("1K", "gemini-nano-banana-2.1"),
    SIZE_2K("2K", "gemini-3-pro-image-preview"),
    SIZE_4K("4K", "gemini-3-pro-image-preview")
}

data class ChatTurn(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val modeLabel: String = "",
    val groundingSources: List<String> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis()
)

data class CheckEtVerificationResult(
    val status: String, // "verified", "duplicate", "failed", "unverified"
    val summary: String,
    val amountEtb: Double? = null,
    val payerName: String? = null
)

data class LeaderboardEntry(
    val studentName: String,
    val universityId: String,
    val universityName: String,
    val streakDays: Int,
    val notesExtracted: Int,
    val isCurrentUser: Boolean = false
)
