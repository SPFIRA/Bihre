package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPrefs
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.ReferralEventEntity
import com.example.data.local.RoomMessageEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyRoomEntity
import com.example.data.local.TextbookEntity
import com.example.data.local.UserProfileEntity
import com.example.data.media.BihreAudioPlayer
import com.example.data.model.AiTutorMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatTurn
import com.example.data.model.CheckEtVerificationResult
import com.example.data.model.HighlightColor
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageResolutionOption
import com.example.data.model.PaymentMethod
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserRole
import com.example.data.repository.BihreRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class BihreViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = BihreRepository(application)
    private val audioPlayer = BihreAudioPlayer(application, repo.gemini)

    val isSupabaseConfigured: Boolean get() = repo.supabase.isSupabaseConfigured()
    val isPortalConfigured: Boolean get() = repo.supabase.isPortalApiConfigured()
    val isCheckEtConfigured: Boolean get() = repo.checkEt.isConfigured()
    val isGeminiConfigured: Boolean get() = repo.gemini.isConfigured()

    val prefs: StateFlow<AppPrefs> = repo.prefsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppPrefs()
    )

    val currentUser: StateFlow<UserProfileEntity?> = prefs.flatMapLatest { p ->
        repo.observeProfile(p.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allProfiles: StateFlow<List<UserProfileEntity>> = repo.allProfilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val textbooks: StateFlow<List<TextbookEntity>> = repo.textbooksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userNotes: StateFlow<List<StudyNoteEntity>> = prefs.flatMapLatest { p ->
        repo.observeNotesForUser(p.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotes: StateFlow<List<StudyNoteEntity>> = repo.allNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyRooms: StateFlow<List<StudyRoomEntity>> = repo.studyRoomsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRoomId = MutableStateFlow<String?>(null)
    val selectedRoomId: StateFlow<String?> = _selectedRoomId.asStateFlow()

    val activeRoomMessages: StateFlow<List<RoomMessageEntity>> = _selectedRoomId.flatMapLatest { roomId ->
        if (roomId == null) flowOf(emptyList()) else repo.observeRoomMessages(roomId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<PaymentRequestEntity>> = repo.allPaymentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReferrals: StateFlow<List<ReferralEventEntity>> = repo.allReferralsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Transient UI feedback states
    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lastExtractedNote = MutableStateFlow<StudyNoteEntity?>(null)
    val lastExtractedNote: StateFlow<StudyNoteEntity?> = _lastExtractedNote.asStateFlow()

    private val _speakingNoteId = MutableStateFlow<String?>(null)
    val speakingNoteId: StateFlow<String?> = _speakingNoteId.asStateFlow()

    // AI Tutor State
    private val _chatHistory = MutableStateFlow<List<ChatTurn>>(
        listOf(
            ChatTurn(
                id = "welcome_turn",
                role = "model",
                text = "Selam! I'm Bihre AI. Ask me to explain a highlighted passage, translate concepts between English & Amharic (አማርኛ), or switch to Deep Think for tough proofs.",
                modeLabel = "Tutor"
            )
        )
    )
    val chatHistory: StateFlow<List<ChatTurn>> = _chatHistory.asStateFlow()

    private val _tutorLoading = MutableStateFlow(false)
    val tutorLoading: StateFlow<Boolean> = _tutorLoading.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    // Vision Scanner State
    private val _scannerState = MutableStateFlow<AsyncUiState<String>>(AsyncUiState.Idle)
    val scannerState: StateFlow<AsyncUiState<String>> = _scannerState.asStateFlow()

    // Diagram Studio State
    private val _diagramState = MutableStateFlow<AsyncUiState<Bitmap>>(AsyncUiState.Idle)
    val diagramState: StateFlow<AsyncUiState<Bitmap>> = _diagramState.asStateFlow()

    // Check.et instant preview state
    private val _checkEtPreview = MutableStateFlow<CheckEtVerificationResult?>(null)
    val checkEtPreview: StateFlow<CheckEtVerificationResult?> = _checkEtPreview.asStateFlow()

    private val _checkEtLoading = MutableStateFlow(false)
    val checkEtLoading: StateFlow<Boolean> = _checkEtLoading.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    fun dismissExtractedBanner() { _lastExtractedNote.value = null }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repo.setLanguage(language) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { repo.setDarkTheme(!prefs.value.darkTheme) }
    }

    fun switchWorkspaceRole(role: UserRole) {
        viewModelScope.launch {
            repo.switchRole(role)
            _statusMessage.value = if (role == UserRole.ADMIN) "Switched to Admin Console" else "Switched to Student Workspace"
        }
    }

    fun signOut() {
        audioPlayer.stop()
        viewModelScope.launch { repo.signOut() }
    }

    fun signInOrEnter(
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
    ) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val res = repo.signInOrOnboard(
                email, password, fullName, universityId, universityName,
                department, referralCodeInput, isSignUp, role, useLocalOffline
            )
            _authLoading.value = false
            res.onFailure { _authError.value = it.localizedMessage ?: "Authentication failed" }
        }
    }

    fun syncPortalAndSupabase() {
        viewModelScope.launch {
            val uid = prefs.value.activeUserId
            val res = repo.syncWithPortalAndSupabase(uid)
            _statusMessage.value = res.getOrElse { it.localizedMessage ?: "Sync error" }
        }
    }

    fun highlightPassageToNotes(
        book: TextbookEntity,
        sectionTitle: String,
        markedText: String,
        color: HighlightColor,
        commentary: String = ""
    ) {
        viewModelScope.launch {
            val uid = prefs.value.activeUserId
            val note = repo.extractColorHighlightToNote(
                userId = uid,
                book = book,
                sectionTitle = sectionTitle,
                markedText = markedText,
                color = color,
                commentary = commentary,
                language = prefs.value.language
            )
            _lastExtractedNote.value = note
        }
    }

    fun addCustomTopicNote(courseCode: String, topicTitle: String, bodyText: String, color: HighlightColor) {
        if (topicTitle.isBlank() || bodyText.isBlank()) return
        viewModelScope.launch {
            val note = repo.createTopicNoteWithAutoLinks(
                userId = prefs.value.activeUserId,
                courseCode = courseCode,
                topicTitle = topicTitle,
                bodyText = bodyText,
                color = color,
                language = prefs.value.language
            )
            _statusMessage.value = "Topic saved & related concepts auto-linked!"
            _lastExtractedNote.value = note
        }
    }

    fun relinkConcepts(note: StudyNoteEntity) {
        viewModelScope.launch {
            val links = repo.relinkNoteConcepts(prefs.value.activeUserId, note, prefs.value.language)
            _statusMessage.value = if (links.isEmpty()) "No related concepts found yet—add more notes!" else "Linked ${links.size} related concepts."
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repo.deleteNote(noteId) }
    }

    fun toggleBookOffline(book: TextbookEntity) {
        viewModelScope.launch {
            repo.toggleBookOffline(book.id, book.offlineSaved)
            _statusMessage.value = if (!book.offlineSaved) "${book.title} saved for offline reading" else "Removed from offline cache"
        }
    }

    fun importTextbookUri(uri: Uri, courseCode: String, author: String, languageCode: String) {
        viewModelScope.launch {
            val res = repo.importTextbookFromUri(
                uri = uri,
                courseCode = courseCode,
                author = author,
                language = languageCode,
                uploadedBy = prefs.value.activeRole.dbValue
            )
            res.onSuccess { book ->
                _statusMessage.value = "Imported '${book.title}' (${book.courseCode}) for offline & reader testing!"
            }.onFailure { err ->
                _statusMessage.value = "Import failed: ${err.localizedMessage}"
            }
        }
    }

    fun publishManualTextbook(title: String, courseCode: String, author: String, languageCode: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            val book = repo.publishManualTextbook(title, courseCode, author, languageCode, content, "admin")
            _statusMessage.value = "Published '${book.title}' to Student Library!"
        }
    }

    fun toggleReadAloud(note: StudyNoteEntity) {
        if (_speakingNoteId.value == note.id) {
            audioPlayer.stop()
            _speakingNoteId.value = null
            return
        }
        _speakingNoteId.value = note.id
        val script = "${note.topicTitle}. ${note.markedText}. ${note.commentary}"
        audioPlayer.speak(
            scope = viewModelScope,
            text = script,
            onComplete = { _speakingNoteId.value = null },
            onStatus = { _statusMessage.value = it }
        )
    }

    // AI Studio
    fun sendTutorPrompt(prompt: String, mode: AiTutorMode) {
        val clean = prompt.trim()
        if (clean.isBlank() || _tutorLoading.value) return
        val userTurn = ChatTurn(id = UUID.randomUUID().toString(), role = "user", text = clean)
        val currentHistory = _chatHistory.value
        _chatHistory.value = currentHistory + userTurn
        _tutorLoading.value = true
        _tutorError.value = null

        viewModelScope.launch {
            val res = repo.askTutor(
                history = currentHistory,
                prompt = clean,
                mode = mode,
                language = prefs.value.language,
                userId = prefs.value.activeUserId
            )
            _tutorLoading.value = false
            res.onSuccess { reply ->
                _chatHistory.value = _chatHistory.value + ChatTurn(
                    id = UUID.randomUUID().toString(),
                    role = "model",
                    text = reply.text,
                    modeLabel = mode.labelEn,
                    groundingSources = reply.groundingSources
                )
            }.onFailure { err ->
                _tutorError.value = err.localizedMessage ?: "Tutor error"
            }
        }
    }

    fun analyzeScannedPage(bitmap: Bitmap, customPrompt: String) {
        viewModelScope.launch {
            _scannerState.value = AsyncUiState.Loading
            val res = repo.scanTextbookImage(bitmap, customPrompt, prefs.value.language)
            _scannerState.value = res.fold(
                onSuccess = { AsyncUiState.Success(it) },
                onFailure = { AsyncUiState.Error(it.localizedMessage ?: "Scan failed") }
            )
        }
    }

    fun generateStudyDiagram(
        prompt: String,
        aspect: ImageAspectOption,
        resolution: ImageResolutionOption,
        referenceBitmap: Bitmap?
    ) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _diagramState.value = AsyncUiState.Loading
            val res = repo.generateDiagram(prompt, aspect, resolution, referenceBitmap)
            _diagramState.value = res.fold(
                onSuccess = { AsyncUiState.Success(it) },
                onFailure = { AsyncUiState.Error(it.localizedMessage ?: "Diagram generation failed") }
            )
        }
    }

    // Study Rooms
    fun selectRoom(roomId: String?) { _selectedRoomId.value = roomId }

    fun createStudyRoom(title: String, courseCode: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val name = currentUser.value?.fullName ?: "Student"
            val room = repo.createStudyRoom(title, courseCode, name)
            _selectedRoomId.value = room.id
            _statusMessage.value = "Room created · Invite Code: ${room.inviteCode}"
        }
    }

    fun joinStudyRoom(code: String) {
        if (code.isBlank()) return
        viewModelScope.launch {
            val room = repo.joinRoomByCode(code)
            if (room != null) {
                _selectedRoomId.value = room.id
                _statusMessage.value = "Joined ${room.title}"
            } else {
                _statusMessage.value = "No study room found for code '$code'"
            }
        }
    }

    fun sendRoomMessage(room: StudyRoomEntity, body: String, sharedNote: StudyNoteEntity? = null) {
        val profile = currentUser.value ?: return
        if (body.isBlank() && sharedNote == null) return
        viewModelScope.launch {
            repo.sendRoomMessage(room, profile.id, profile.fullName, body, sharedNote)
        }
    }

    // Subscriptions & Telebirr / check.et
    fun previewCheckEtVerification(method: PaymentMethod, ref: String, receiptUrl: String) {
        viewModelScope.launch {
            _checkEtLoading.value = true
            _checkEtPreview.value = repo.verifyPaymentWithCheckEt(method, ref, receiptUrl)
            _checkEtLoading.value = false
        }
    }

    fun submitSubscriptionPayment(plan: SubscriptionPlan, method: PaymentMethod, ref: String, receiptUrl: String) {
        val profile = currentUser.value ?: return
        if (ref.isBlank() && receiptUrl.isBlank()) {
            _statusMessage.value = "Please enter your Telebirr / bank transaction reference."
            return
        }
        viewModelScope.launch {
            _checkEtLoading.value = true
            val req = repo.submitPaymentRequest(profile, plan, method, ref, receiptUrl)
            _checkEtLoading.value = false
            _checkEtPreview.value = CheckEtVerificationResult(req.checkEtStatus, req.checkEtSummary)
            _statusMessage.value = "Payment submitted (${req.transactionRef}) · Awaiting Admin approval"
        }
    }

    fun adminReverifyPayment(payment: PaymentRequestEntity) {
        viewModelScope.launch {
            val res = repo.adminReverifyPayment(payment)
            _statusMessage.value = res.summary
        }
    }

    fun adminApproveOrReject(payment: PaymentRequestEntity, approve: Boolean, note: String = "") {
        viewModelScope.launch {
            repo.adminReviewPayment(payment, approve, note)
            _statusMessage.value = if (approve) {
                "Approved Pro access for ${payment.studentName} (${payment.universityId})"
            } else {
                "Rejected payment ${payment.transactionRef}"
            }
        }
    }

    fun simulateReferralConversion(friendName: String, friendUniId: String) {
        if (friendName.isBlank()) return
        viewModelScope.launch {
            repo.recordReferralReward(
                referrerId = prefs.value.activeUserId,
                referredName = friendName.trim(),
                universityId = friendUniId.trim().ifBlank { "UGR/${(1000..9999).random()}/17" }
            )
            _statusMessage.value = "+14 Pro days unlocked from referral!"
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
