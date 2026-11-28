package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BihreDao {
    // Profiles
    @Query("SELECT * FROM user_profiles WHERE id = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): UserProfileEntity?

    @Query("SELECT * FROM user_profiles ORDER BY streakCount DESC")
    fun observeAllProfiles(): Flow<List<UserProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("UPDATE user_profiles SET subscriptionTier = :tier, proExpiresAtMillis = :expiresAt WHERE id = :userId")
    suspend fun updateSubscription(userId: String, tier: String, expiresAt: Long?)

    @Query("UPDATE user_profiles SET portalSyncedAtMillis = :syncedAt WHERE id = :userId")
    suspend fun updatePortalSyncedAt(userId: String, syncedAt: Long)

    // Textbooks
    @Query("SELECT * FROM textbooks ORDER BY createdAtMillis DESC")
    fun observeTextbooks(): Flow<List<TextbookEntity>>

    @Query("SELECT * FROM textbooks WHERE id = :bookId LIMIT 1")
    suspend fun getTextbookById(bookId: String): TextbookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTextbook(book: TextbookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTextbooks(books: List<TextbookEntity>)

    @Query("UPDATE textbooks SET offlineSaved = :saved WHERE id = :bookId")
    suspend fun setBookOffline(bookId: String, saved: Boolean)

    @Query("UPDATE textbooks SET progressPercent = :percent WHERE id = :bookId")
    suspend fun updateBookProgress(bookId: String, percent: Int)

    // Study Notes & Extracted Highlights
    @Query("SELECT * FROM study_notes ORDER BY createdAtMillis DESC")
    fun observeAllNotes(): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeNotesForUser(userId: String): Flow<List<StudyNoteEntity>>

    @Query("SELECT * FROM study_notes WHERE userId = :userId ORDER BY createdAtMillis DESC")
    suspend fun getNotesForUserOnce(userId: String): List<StudyNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity)

    @Query("UPDATE study_notes SET conceptLinksJson = :linksJson WHERE id = :noteId")
    suspend fun updateNoteConceptLinks(noteId: String, linksJson: String)

    @Query("UPDATE study_notes SET pendingSync = 0 WHERE userId = :userId")
    suspend fun markNotesSynced(userId: String)

    @Query("DELETE FROM study_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)

    // Study Rooms & Messages
    @Query("SELECT * FROM study_rooms ORDER BY createdAtMillis DESC")
    fun observeStudyRooms(): Flow<List<StudyRoomEntity>>

    @Query("SELECT * FROM study_rooms WHERE inviteCode = :code LIMIT 1")
    suspend fun findRoomByCode(code: String): StudyRoomEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyRoom(room: StudyRoomEntity)

    @Query("SELECT * FROM room_messages WHERE roomId = :roomId ORDER BY createdAtMillis ASC")
    fun observeMessagesForRoom(roomId: String): Flow<List<RoomMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoomMessage(message: RoomMessageEntity)

    // Payment Requests (Telebirr / check.et / Admin Queue)
    @Query("SELECT * FROM payment_requests ORDER BY createdAtMillis DESC")
    fun observeAllPaymentRequests(): Flow<List<PaymentRequestEntity>>

    @Query("SELECT * FROM payment_requests WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observePaymentsForUser(userId: String): Flow<List<PaymentRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentRequest(payment: PaymentRequestEntity)

    @Query("UPDATE payment_requests SET checkEtStatus = :status, checkEtSummary = :summary WHERE id = :paymentId")
    suspend fun updatePaymentCheckEt(paymentId: String, status: String, summary: String)

    @Query("UPDATE payment_requests SET approvalStatus = :status, adminNote = :note WHERE id = :paymentId")
    suspend fun updatePaymentApproval(paymentId: String, status: String, note: String)

    // Referral Events
    @Query("SELECT * FROM referral_events ORDER BY createdAtMillis DESC")
    fun observeAllReferrals(): Flow<List<ReferralEventEntity>>

    @Query("SELECT * FROM referral_events WHERE referrerId = :userId ORDER BY createdAtMillis DESC")
    fun observeReferralsForUser(userId: String): Flow<List<ReferralEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferral(event: ReferralEventEntity)
}
