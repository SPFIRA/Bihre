package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BookSection
import com.example.data.model.ConceptLink
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    val fullName: String,
    val role: String, // "student" | "admin"
    val universityId: String,
    val universityName: String,
    val department: String,
    val coursesCsv: String,
    val subscriptionTier: String, // "free" | "pro"
    val proExpiresAtMillis: Long?,
    val streakCount: Int,
    val longestStreak: Int,
    val lastStudyEpochDay: Long,
    val referralCode: String,
    val referredByCode: String?,
    val referralCount: Int,
    val earnedProDays: Int,
    val portalSyncedAtMillis: Long?
)

@Entity(tableName = "textbooks")
data class TextbookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseCode: String,
    val author: String,
    val language: String, // "en" | "am"
    val description: String,
    val sectionsJson: String,
    val uploadedBy: String,
    val offlineSaved: Boolean,
    val progressPercent: Int,
    val createdAtMillis: Long
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bookId: String?,
    val bookTitle: String,
    val courseCode: String,
    val sectionTitle: String,
    val markedText: String,
    val commentary: String,
    val highlightColor: String, // "terracotta" | "teal" | "ochre" | "sage"
    val topicTitle: String,
    val conceptLinksJson: String,
    val pendingSync: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "study_rooms")
data class StudyRoomEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseCode: String,
    val inviteCode: String,
    val memberCount: Int,
    val lastActivityPreview: String,
    val createdAtMillis: Long
)

@Entity(tableName = "room_messages")
data class RoomMessageEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val sharedHighlightText: String?,
    val sharedHighlightColor: String?,
    val createdAtMillis: Long
)

@Entity(tableName = "payment_requests")
data class PaymentRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val studentName: String,
    val universityId: String,
    val planCode: String,
    val amountEtb: Int,
    val paymentMethod: String,
    val transactionRef: String,
    val receiptUrl: String?,
    val checkEtStatus: String, // "unverified" | "verified" | "duplicate" | "failed"
    val checkEtSummary: String,
    val approvalStatus: String, // "pending" | "approved" | "rejected"
    val adminNote: String,
    val createdAtMillis: Long
)

@Entity(tableName = "referral_events")
data class ReferralEventEntity(
    @PrimaryKey val id: String,
    val referrerId: String,
    val referredName: String,
    val universityId: String,
    val rewardDays: Int,
    val monthLabel: String,
    val createdAtMillis: Long
)

object BihreJsonCodec {
    fun encodeSections(sections: List<BookSection>): String {
        val arr = JSONArray()
        sections.forEach { sec ->
            val obj = JSONObject()
            obj.put("index", sec.index)
            obj.put("title", sec.title)
            val pArr = JSONArray()
            sec.paragraphs.forEach { pArr.put(it) }
            obj.put("paragraphs", pArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeSections(json: String): List<BookSection> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val pArr = obj.optJSONArray("paragraphs") ?: JSONArray()
                val paragraphs = (0 until pArr.length()).map { pArr.getString(it) }
                BookSection(
                    index = obj.optInt("index", idx),
                    title = obj.optString("title", "Section ${idx + 1}"),
                    paragraphs = paragraphs
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeConceptLinks(links: List<ConceptLink>): String {
        val arr = JSONArray()
        links.forEach { link ->
            val obj = JSONObject()
            obj.put("targetNoteId", link.targetNoteId)
            obj.put("targetTopic", link.targetTopic)
            obj.put("relationship", link.relationship)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeConceptLinks(json: String): List<ConceptLink> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                ConceptLink(
                    targetNoteId = obj.optString("targetNoteId"),
                    targetTopic = obj.optString("targetTopic"),
                    relationship = obj.optString("relationship")
                )
            }
        }.getOrDefault(emptyList())
    }
}
