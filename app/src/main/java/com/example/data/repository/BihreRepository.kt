package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AppPrefs
import com.example.data.local.BihreDatabase
import com.example.data.local.BihreJsonCodec
import com.example.data.local.BihreSeedData
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ReferralEventEntity
import com.example.data.local.RoomMessageEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyRoomEntity
import com.example.data.local.TextbookEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.AiTutorMode
import com.example.data.model.AppLanguage
import com.example.data.model.BookSection
import com.example.data.model.ChatTurn
import com.example.data.model.CheckEtVerificationResult
import com.example.data.model.ConceptLink
import com.example.data.model.HighlightColor
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageResolutionOption
import com.example.data.model.PaymentMethod
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserRole
import com.example.data.remote.CheckEtService
import com.example.data.remote.GeminiRestService
import com.example.data.remote.SupabasePostgresService
import com.example.data.remote.TutorReply
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class BihreRepository(private val context: Context) {
    private val db = BihreDatabase.getInstance(context)
    private val dao = db.dao()
    val prefs = PreferencesManager(context)
    val supabase = SupabasePostgresService()
    val checkEt = CheckEtService()
    val gemini = GeminiRestService()

    val prefsFlow: Flow<AppPrefs> = prefs.prefsFlow
    val textbooksFlow: Flow<List<TextbookEntity>> = dao.observeTextbooks()
    val allProfilesFlow: Flow<List<UserProfileEntity>> = dao.observeAllProfiles()
    val allNotesFlow: Flow<List<StudyNoteEntity>> = dao.observeAllNotes()
    val studyRoomsFlow: Flow<List<StudyRoomEntity>> = dao.observeStudyRooms()
    val allPaymentsFlow: Flow<List<PaymentRequestEntity>> = dao.observeAllPaymentRequests()
    val allReferralsFlow: Flow<List<ReferralEventEntity>> = dao.observeAllReferrals()

    fun observeProfile(userId: String): Flow<UserProfileEntity?> = dao.observeProfile(userId)
    fun observeNotesForUser(userId: String): Flow<List<StudyNoteEntity>> = dao.observeNotesForUser(userId)
    fun observeRoomMessages(roomId: String): Flow<List<RoomMessageEntity>> = dao.observeMessagesForRoom(roomId)

    suspend fun ensureSeeded() {
        BihreSeedData.seedIfNeeded(dao)
    }

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    suspend fun switchRole(role: UserRole) = prefs.switchRole(role)
    suspend fun signOut() = prefs.signOut()

    suspend fun signInOrOnboard(
        email: String,
        password: String,
        fullName: String,
        universityId: String,
        universityName: String,
        department: String,
        referralCodeInput: String,
        isSignUp: Boolean,
        role: UserRole,
        useLocalOffline: Boolean
    ): Result<String> {
        ensureSeeded()
        val now = System.currentTimeMillis()
        val cleanEmail = email.trim().ifBlank { "fraolmarkos@gmail.com" }
        val cleanName = fullName.trim().ifBlank { "Fraol Markos" }
        val cleanUniId = universityId.trim().ifBlank { "UGR/4821/16" }
        val cleanUni = universityName.trim().ifBlank { "Addis Ababa University" }
        val cleanDept = department.trim().ifBlank { "Software Engineering" }

        var userId = "student_local_1"
        var accessToken = ""

        if (!useLocalOffline && supabase.isSupabaseConfigured()) {
            val authResult = if (isSignUp) {
                supabase.signUpWithEmailPassword(cleanEmail, password, cleanName, cleanUniId)
            } else {
                supabase.signInWithEmailPassword(cleanEmail, password)
            }
            if (authResult.isFailure) {
                return Result.failure(authResult.exceptionOrNull() ?: IllegalStateException("Auth failed"))
            }
            val auth = authResult.getOrThrow()
            userId = auth.userId
            accessToken = auth.accessToken
        }

        val existing = dao.getProfileOnce(userId)
        val generatedRefCode = existing?.referralCode
            ?: "BIHRE-${cleanName.take(2).uppercase()}${(1000..9999).random()}"

        val appliedReferral = referralCodeInput.trim().uppercase().takeIf {
            it.isNotBlank() && it != generatedRefCode && existing?.referredByCode.isNullOrBlank()
        }

        val profile = (existing ?: UserProfileEntity(
            id = userId,
            email = cleanEmail,
            fullName = cleanName,
            role = role.dbValue,
            universityId = cleanUniId,
            universityName = cleanUni,
            department = cleanDept,
            coursesCsv = "CS201,ECON104,PHYS101",
            subscriptionTier = if (appliedReferral != null) "pro" else "free",
            proExpiresAtMillis = if (appliedReferral != null) now + 14L * 86_400_000L else null,
            streakCount = 1,
            longestStreak = 1,
            lastStudyEpochDay = now / 86_400_000L,
            referralCode = generatedRefCode,
            referredByCode = appliedReferral,
            referralCount = 0,
            earnedProDays = if (appliedReferral != null) 14 else 0,
            portalSyncedAtMillis = now
        )).copy(
            email = cleanEmail,
            fullName = cleanName,
            universityId = cleanUniId,
            universityName = cleanUni,
            department = cleanDept,
            role = role.dbValue
        )

        dao.upsertProfile(profile)
        if (appliedReferral != null) {
            recordReferralReward(referrerId = "student_local_1", referredName = cleanName, universityId = cleanUniId)
        }
        supabase.upsertProfile(profile, accessToken)
        prefs.setSession(userId = userId, role = role, accessToken = accessToken)
        return Result.success(userId)
    }

    suspend fun recordReferralReward(referrerId: String, referredName: String, universityId: String) {
        val now = System.currentTimeMillis()
        val monthLabel = SimpleDateFormat("MMM", Locale.US).format(Date(now))
        dao.insertReferral(
            ReferralEventEntity(
                id = "ref_${UUID.randomUUID().toString().take(8)}",
                referrerId = referrerId,
                referredName = referredName,
                universityId = universityId,
                rewardDays = 14,
                monthLabel = monthLabel,
                createdAtMillis = now
            )
        )
        val referrer = dao.getProfileOnce(referrerId) ?: return
        val newEarnedDays = referrer.earnedProDays + 14
        val newCount = referrer.referralCount + 1
        val currentExpiry = referrer.proExpiresAtMillis?.coerceAtLeast(now) ?: now
        val upgraded = referrer.copy(
            referralCount = newCount,
            earnedProDays = newEarnedDays,
            subscriptionTier = "pro",
            proExpiresAtMillis = currentExpiry + 14L * 86_400_000L
        )
        dao.upsertProfile(upgraded)
    }

    /**
     * Highlights a passage in WPS reader -> auto-extracts to Study Notes -> increments streak ->
     * auto-discovers related concepts via Gemini -> pushes to Supabase Postgres.
     */
    suspend fun extractColorHighlightToNote(
        userId: String,
        book: TextbookEntity,
        sectionTitle: String,
        markedText: String,
        color: HighlightColor,
        commentary: String,
        language: AppLanguage
    ): StudyNoteEntity {
        val existingNotes = dao.getNotesForUserOnce(userId)
        val autoTopic = markedText.split(Regex("[.!?]")).firstOrNull()
            ?.trim()?.take(48)?.ifBlank { sectionTitle } ?: sectionTitle

        val links = gemini.discoverRelatedConcepts(
            newTopic = "$autoTopic (${book.courseCode})",
            newMarkedText = markedText,
            existingNotes = existingNotes,
            language = language
        ).getOrDefault(emptyList())

        val note = StudyNoteEntity(
            id = "note_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            bookId = book.id,
            bookTitle = book.title,
            courseCode = book.courseCode,
            sectionTitle = sectionTitle,
            markedText = markedText.trim(),
            commentary = commentary.trim(),
            highlightColor = color.dbValue,
            topicTitle = autoTopic,
            conceptLinksJson = BihreJsonCodec.encodeConceptLinks(links),
            pendingSync = true,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertNote(note)
        incrementStudyStreak(userId)
        dao.updateBookProgress(book.id, (book.progressPercent + 6).coerceAtMost(100))

        val token = prefsFlow.first().supabaseAccessToken
        if (supabase.upsertNote(note, token).isSuccess && supabase.isSupabaseConfigured()) {
            dao.upsertNote(note.copy(pendingSync = false))
        }
        return note
    }

    suspend fun createTopicNoteWithAutoLinks(
        userId: String,
        courseCode: String,
        topicTitle: String,
        bodyText: String,
        color: HighlightColor,
        language: AppLanguage
    ): StudyNoteEntity {
        val existingNotes = dao.getNotesForUserOnce(userId)
        val links = gemini.discoverRelatedConcepts(
            newTopic = "$topicTitle ($courseCode)",
            newMarkedText = bodyText,
            existingNotes = existingNotes,
            language = language
        ).getOrDefault(emptyList())

        val note = StudyNoteEntity(
            id = "note_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            bookId = null,
            bookTitle = "Personal Topic Note",
            courseCode = courseCode.trim().uppercase().ifBlank { "GENERAL" },
            sectionTitle = topicTitle.trim(),
            markedText = bodyText.trim(),
            commentary = "",
            highlightColor = color.dbValue,
            topicTitle = topicTitle.trim(),
            conceptLinksJson = BihreJsonCodec.encodeConceptLinks(links),
            pendingSync = true,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertNote(note)
        incrementStudyStreak(userId)

        val token = prefsFlow.first().supabaseAccessToken
        if (supabase.upsertNote(note, token).isSuccess && supabase.isSupabaseConfigured()) {
            dao.upsertNote(note.copy(pendingSync = false))
        }
        return note
    }

    suspend fun relinkNoteConcepts(userId: String, note: StudyNoteEntity, language: AppLanguage): List<ConceptLink> {
        val others = dao.getNotesForUserOnce(userId).filter { it.id != note.id }
        val links = gemini.discoverRelatedConcepts(
            newTopic = note.topicTitle,
            newMarkedText = note.markedText,
            existingNotes = others,
            language = language
        ).getOrDefault(emptyList())
        dao.updateNoteConceptLinks(note.id, BihreJsonCodec.encodeConceptLinks(links))
        return links
    }

    suspend fun deleteNote(noteId: String) = dao.deleteNote(noteId)

    suspend fun toggleBookOffline(bookId: String, currentlySaved: Boolean) {
        dao.setBookOffline(bookId, !currentlySaved)
    }

    /**
     * Imports a textbook (.txt, .md, or .pdf) using zero-permission Android SAF URI,
     * splits it into readable sections, caches offline in Room, and pushes to Supabase Postgres.
     */
    suspend fun importTextbookFromUri(
        uri: Uri,
        courseCode: String,
        author: String,
        language: String,
        uploadedBy: String
    ): Result<TextbookEntity> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveDisplayName(uri) ?: "Uploaded Textbook"
            val cleanTitle = fileName.substringBeforeLast('.').replace('_', ' ').ifBlank { "Uploaded Textbook" }
            val mimeType = context.contentResolver.getType(uri).orEmpty()

            val sections = if (mimeType.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)) {
                extractSectionsFromPdf(uri, cleanTitle)
            } else {
                extractSectionsFromText(uri, cleanTitle)
            }

            val book = TextbookEntity(
                id = "book_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                courseCode = courseCode.trim().uppercase().ifBlank { "COURSE101" },
                author = author.trim().ifBlank { "Uploaded Resource" },
                language = if (language == "am") "am" else "en",
                description = "Imported via Bihre SAF uploader (${sections.size} sections · offline ready).",
                sectionsJson = BihreJsonCodec.encodeSections(sections),
                uploadedBy = uploadedBy,
                offlineSaved = true,
                progressPercent = 0,
                createdAtMillis = System.currentTimeMillis()
            )
            dao.upsertTextbook(book)
            val token = prefsFlow.first().supabaseAccessToken
            supabase.upsertTextbook(book, token)
            Result.success(book)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishManualTextbook(
        title: String,
        courseCode: String,
        author: String,
        language: String,
        rawContent: String,
        uploadedBy: String
    ): TextbookEntity {
        val paragraphs = rawContent.split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(rawContent.trim().ifBlank { "Chapter 1 content ready for highlighting." }) }
        val sections = paragraphs.chunked(3).mapIndexed { idx, chunk ->
            BookSection(index = idx, title = "Section ${idx + 1}", paragraphs = chunk)
        }
        val book = TextbookEntity(
            id = "book_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            courseCode = courseCode.trim().uppercase().ifBlank { "CS201" },
            author = author.trim().ifBlank { "Bihre Faculty" },
            language = if (language == "am") "am" else "en",
            description = "Published by Admin (${sections.size} interactive sections).",
            sectionsJson = BihreJsonCodec.encodeSections(sections),
            uploadedBy = uploadedBy,
            offlineSaved = true,
            progressPercent = 0,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertTextbook(book)
        val token = prefsFlow.first().supabaseAccessToken
        supabase.upsertTextbook(book, token)
        return book
    }

    suspend fun syncWithPortalAndSupabase(userId: String): Result<String> {
        val profile = dao.getProfileOnce(userId) ?: return Result.failure(IllegalStateException("Profile not found"))
        val notes = dao.getNotesForUserOnce(userId)
        val token = prefsFlow.first().supabaseAccessToken
        notes.filter { it.pendingSync }.forEach { supabase.upsertNote(it, token) }
        val result = supabase.syncWithStudentPortal(profile, notes.size, token)
        if (result.isSuccess) {
            dao.updatePortalSyncedAt(userId, System.currentTimeMillis())
            if (supabase.isSupabaseConfigured()) dao.markNotesSynced(userId)
        }
        return result
    }

    // Collaborative Study Rooms
    suspend fun createStudyRoom(title: String, courseCode: String, creatorName: String): StudyRoomEntity {
        val code = (1..6).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")
        val room = StudyRoomEntity(
            id = "room_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            courseCode = courseCode.trim().uppercase().ifBlank { "GENERAL" },
            inviteCode = code,
            memberCount = 1,
            lastActivityPreview = "$creatorName created this study circle",
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertStudyRoom(room)
        return room
    }

    suspend fun joinRoomByCode(code: String): StudyRoomEntity? {
        val room = dao.findRoomByCode(code.trim().uppercase()) ?: return null
        val updated = room.copy(memberCount = room.memberCount + 1)
        dao.upsertStudyRoom(updated)
        return updated
    }

    suspend fun sendRoomMessage(
        room: StudyRoomEntity,
        senderId: String,
        senderName: String,
        body: String,
        sharedNote: StudyNoteEntity? = null
    ) {
        val msg = RoomMessageEntity(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            roomId = room.id,
            senderId = senderId,
            senderName = senderName,
            body = body.trim().ifBlank { "Shared a highlighted note from ${sharedNote?.courseCode.orEmpty()}" },
            sharedHighlightText = sharedNote?.markedText,
            sharedHighlightColor = sharedNote?.highlightColor,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.insertRoomMessage(msg)
        dao.upsertStudyRoom(
            room.copy(lastActivityPreview = "$senderName: ${msg.body.take(64)}")
        )
    }

    // Ethiopian Birr Subscriptions (Telebirr + check.et + Admin Approval Queue)
    suspend fun verifyPaymentWithCheckEt(
        method: PaymentMethod,
        transactionRef: String,
        receiptUrl: String?
    ): CheckEtVerificationResult = checkEt.verifyReceipt(method, transactionRef, receiptUrl)

    suspend fun submitPaymentRequest(
        profile: UserProfileEntity,
        plan: SubscriptionPlan,
        method: PaymentMethod,
        transactionRef: String,
        receiptUrl: String?
    ): PaymentRequestEntity {
        val checkResult = checkEt.verifyReceipt(method, transactionRef, receiptUrl)
        val request = PaymentRequestEntity(
            id = "pay_${UUID.randomUUID().toString().take(8)}",
            userId = profile.id,
            studentName = profile.fullName,
            universityId = profile.universityId,
            planCode = plan.code,
            amountEtb = plan.priceEtb,
            paymentMethod = method.checkEtBank,
            transactionRef = transactionRef.trim().uppercase(),
            receiptUrl = receiptUrl?.trim()?.ifBlank { null },
            checkEtStatus = checkResult.status,
            checkEtSummary = checkResult.summary,
            approvalStatus = "pending",
            adminNote = "",
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertPaymentRequest(request)
        val token = prefsFlow.first().supabaseAccessToken
        supabase.upsertPaymentRequest(request, token)
        return request
    }

    suspend fun adminReverifyPayment(payment: PaymentRequestEntity): CheckEtVerificationResult {
        val res = checkEt.verifyReceipt(
            method = PaymentMethod.fromDb(payment.paymentMethod),
            transactionRef = payment.transactionRef,
            receiptUrl = payment.receiptUrl
        )
        dao.updatePaymentCheckEt(payment.id, res.status, res.summary)
        return res
    }

    suspend fun adminReviewPayment(payment: PaymentRequestEntity, approve: Boolean, note: String) {
        val status = if (approve) "approved" else "rejected"
        dao.updatePaymentApproval(payment.id, status, note.trim())
        if (approve) {
            val plan = SubscriptionPlan.fromCode(payment.planCode)
            val expiresAt = System.currentTimeMillis() + plan.durationDays * 86_400_000L
            dao.updateSubscription(payment.userId, "pro", expiresAt)
        }
        val token = prefsFlow.first().supabaseAccessToken
        supabase.upsertPaymentRequest(payment.copy(approvalStatus = status, adminNote = note.trim()), token)
    }

    // AI Studio Delegations
    suspend fun askTutor(
        history: List<ChatTurn>,
        prompt: String,
        mode: AiTutorMode,
        language: AppLanguage,
        userId: String
    ): Result<TutorReply> {
        val notesCtx = dao.getNotesForUserOnce(userId).take(6)
            .joinToString("\n") { "[${it.courseCode}] ${it.topicTitle}: ${it.markedText.take(140)}" }
        return gemini.sendTutorMessage(history, prompt, mode, language, notesCtx)
    }

    suspend fun scanTextbookImage(bitmap: Bitmap, prompt: String, language: AppLanguage): Result<String> =
        gemini.analyzeTextbookImage(bitmap, prompt, language)

    suspend fun generateDiagram(
        prompt: String,
        aspect: ImageAspectOption,
        resolution: ImageResolutionOption,
        referenceBitmap: Bitmap?
    ): Result<Bitmap> = gemini.generateOrEditStudyDiagram(prompt, aspect, resolution, referenceBitmap)

    private suspend fun incrementStudyStreak(userId: String) {
        val profile = dao.getProfileOnce(userId) ?: return
        val today = System.currentTimeMillis() / 86_400_000L
        if (profile.lastStudyEpochDay == today) return
        val nextStreak = if (profile.lastStudyEpochDay == today - 1L) profile.streakCount + 1 else 1
        dao.upsertProfile(
            profile.copy(
                streakCount = nextStreak,
                longestStreak = maxOf(profile.longestStreak, nextStreak),
                lastStudyEpochDay = today
            )
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return uri.lastPathSegment
    }

    private fun extractSectionsFromText(uri: Uri, title: String): List<BookSection> {
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).readText()
        }.orEmpty()
        val blocks = raw.split(Regex("\\r?\\n\\s*\\r?\\n"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 12 }
            .ifEmpty { listOf("Imported text from $title is ready for color highlighting and study notes.") }
        return blocks.chunked(4).mapIndexed { idx, chunk ->
            BookSection(index = idx, title = "Chapter ${idx + 1}", paragraphs = chunk)
        }
    }

    private fun extractSectionsFromPdf(uri: Uri, title: String): List<BookSection> {
        var pageCount = 1
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer -> pageCount = renderer.pageCount.coerceAtLeast(1) }
            }
        }
        // Lightweight text stream scan for selectable ASCII/UTF-8 passages inside PDF
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes().take(250_000).toByteArray() }
            ?: ByteArray(0)
        val asciiText = String(rawBytes, Charsets.ISO_8859_1)
        val extractedStrings = Regex("\\(([^()]{18,220})\\)").findAll(asciiText)
            .map { it.groupValues[1].replace(Regex("[^\\p{Print}\\s]"), " ").replace(Regex("\\s+"), " ").trim() }
            .filter { it.count { ch -> ch.isLetter() } >= 12 }
            .distinct()
            .take(24)
            .toList()

        return if (extractedStrings.isNotEmpty()) {
            extractedStrings.chunked(4).mapIndexed { idx, chunk ->
                BookSection(index = idx, title = "PDF Section ${idx + 1} ($pageCount pages)", paragraphs = chunk)
            }
        } else {
            listOf(
                BookSection(
                    index = 0,
                    title = "Imported PDF · $pageCount pages",
                    paragraphs = listOf(
                        "$title ($pageCount PDF pages) was imported cleanly via Android Storage Access Framework and cached offline in Bihre.",
                        "For scanned image-based PDFs, use AI Studio → Scan Page (Gemini Vision) to convert photographed pages directly into highlightable Smart Notes."
                    )
                )
            )
        }
    }
}
