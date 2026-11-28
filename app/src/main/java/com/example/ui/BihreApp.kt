package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TextbookEntity
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminAnalyticsScreen
import com.example.ui.screens.AdminBooksScreen
import com.example.ui.screens.AdminPaymentsScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthOnboardingScreen
import com.example.ui.screens.LibraryReaderScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.RewardsBillingScreen
import com.example.ui.screens.StudentHomeScreen
import com.example.ui.screens.StudyRoomsScreen
import com.example.ui.theme.BihreTheme
import com.example.viewmodel.BihreViewModel

private data class NavTab(val label: String, val icon: ImageVector, val testTag: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BihreApp(vm: BihreViewModel = viewModel()) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val allProfiles by vm.allProfiles.collectAsStateWithLifecycle()
    val textbooks by vm.textbooks.collectAsStateWithLifecycle()
    val userNotes by vm.userNotes.collectAsStateWithLifecycle()
    val allNotes by vm.allNotes.collectAsStateWithLifecycle()
    val studyRooms by vm.studyRooms.collectAsStateWithLifecycle()
    val selectedRoomId by vm.selectedRoomId.collectAsStateWithLifecycle()
    val activeRoomMessages by vm.activeRoomMessages.collectAsStateWithLifecycle()
    val allPayments by vm.allPayments.collectAsStateWithLifecycle()
    val allReferrals by vm.allReferrals.collectAsStateWithLifecycle()

    val authLoading by vm.authLoading.collectAsStateWithLifecycle()
    val authError by vm.authError.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val lastExtractedNote by vm.lastExtractedNote.collectAsStateWithLifecycle()
    val speakingNoteId by vm.speakingNoteId.collectAsStateWithLifecycle()
    val chatHistory by vm.chatHistory.collectAsStateWithLifecycle()
    val tutorLoading by vm.tutorLoading.collectAsStateWithLifecycle()
    val tutorError by vm.tutorError.collectAsStateWithLifecycle()
    val scannerState by vm.scannerState.collectAsStateWithLifecycle()
    val diagramState by vm.diagramState.collectAsStateWithLifecycle()
    val checkEtPreview by vm.checkEtPreview.collectAsStateWithLifecycle()
    val checkEtLoading by vm.checkEtLoading.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    BihreTheme(
        darkTheme = prefs.darkTheme,
        isAmharic = prefs.language == AppLanguage.AM
    ) {
        if (!prefs.isSignedIn) {
            AuthOnboardingScreen(
                strings = strings,
                language = prefs.language,
                isSupabaseConfigured = vm.isSupabaseConfigured,
                authLoading = authLoading,
                authError = authError,
                onLanguageChange = vm::setLanguage,
                onSignIn = vm::signInOrEnter
            )
            return@BihreTheme
        }

        var studentTab by remember { mutableIntStateOf(0) }
        var adminTab by remember { mutableIntStateOf(0) }
        var activeBook by remember { mutableStateOf<TextbookEntity?>(null) }
        var showRewardsBilling by remember { mutableStateOf(false) }

        val isAdmin = prefs.activeRole == UserRole.ADMIN
        val tabs = if (isAdmin) {
            listOf(
                NavTab(strings.navAdminPayments, Icons.Rounded.Payments, "tab_admin_payments"),
                NavTab(strings.navAdminBooks, Icons.Rounded.MenuBook, "tab_admin_books"),
                NavTab(strings.navAdminAnalytics, Icons.Rounded.BarChart, "tab_admin_analytics")
            )
        } else {
            listOf(
                NavTab(strings.navHome, Icons.Rounded.Home, "tab_student_home"),
                NavTab(strings.navLibrary, Icons.Rounded.Book, "tab_student_library"),
                NavTab(strings.navNotes, Icons.Rounded.EditNote, "tab_student_notes"),
                NavTab(strings.navAi, Icons.Rounded.AutoAwesome, "tab_student_ai"),
                NavTab(strings.navRooms, Icons.Rounded.Groups, "tab_student_rooms")
            )
        }
        val selectedIndex = if (isAdmin) adminTab else studentTab

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!showRewardsBilling && activeBook == null) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(
                                        label = if (isAdmin) strings.adminWorkspace else strings.studentWorkspace,
                                        containerColor = if (isAdmin) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (isAdmin) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            },
                            actions = {
                                // Language Switcher (EN <-> አማ)
                                TextButton(
                                    onClick = {
                                        val next = if (prefs.language == AppLanguage.EN) AppLanguage.AM else AppLanguage.EN
                                        vm.setLanguage(next)
                                    },
                                    modifier = Modifier.testTag("topbar_lang_toggle")
                                ) {
                                    Text(
                                        text = if (prefs.language == AppLanguage.EN) "አማ" else "EN",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Rewards & Pro Plans shortcut (Student mode)
                                if (!isAdmin) {
                                    IconButton(
                                        onClick = { showRewardsBilling = true },
                                        modifier = Modifier.testTag("topbar_rewards_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.CardGiftcard,
                                            contentDescription = strings.rewardsAndProTitle,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // Student <-> Admin Role Switcher (No Teacher Role)
                                IconButton(
                                    onClick = {
                                        val nextRole = if (isAdmin) UserRole.STUDENT else UserRole.ADMIN
                                        activeBook = null
                                        showRewardsBilling = false
                                        vm.switchWorkspaceRole(nextRole)
                                    },
                                    modifier = Modifier.testTag("topbar_role_switcher")
                                ) {
                                    Icon(
                                        imageVector = if (isAdmin) Icons.Rounded.School else Icons.Rounded.AdminPanelSettings,
                                        contentDescription = strings.switchWorkspace
                                    )
                                }

                                IconButton(onClick = vm::toggleDarkTheme) {
                                    Icon(
                                        imageVector = if (prefs.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Toggle theme",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                IconButton(
                                    onClick = vm::signOut,
                                    modifier = Modifier.testTag("topbar_signout_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = strings.signOut,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!isWideScreen && !showRewardsBilling && activeBook == null) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                NavigationBarItem(
                                    selected = selectedIndex == idx,
                                    onClick = { if (isAdmin) adminTab = idx else studentTab = idx },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen && !showRewardsBilling) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                NavigationRailItem(
                                    selected = selectedIndex == idx,
                                    onClick = {
                                        activeBook = null
                                        if (isAdmin) adminTab = idx else studentTab = idx
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when {
                            showRewardsBilling -> RewardsBillingScreen(
                                strings = strings,
                                language = prefs.language,
                                profile = currentUser,
                                allProfiles = allProfiles,
                                myPayments = allPayments.filter { it.userId == prefs.activeUserId },
                                myReferrals = allReferrals.filter { it.referrerId == prefs.activeUserId },
                                checkEtPreview = checkEtPreview,
                                checkEtLoading = checkEtLoading,
                                onBack = { showRewardsBilling = false },
                                onVerifyCheckEt = vm::previewCheckEtVerification,
                                onSubmitPayment = vm::submitSubscriptionPayment,
                                onSimulateReferral = vm::simulateReferralConversion
                            )

                            isAdmin -> when (adminTab) {
                                0 -> AdminPaymentsScreen(
                                    strings = strings,
                                    payments = allPayments,
                                    onReverifyCheckEt = vm::adminReverifyPayment,
                                    onApprove = { vm.adminApproveOrReject(it, approve = true) },
                                    onReject = { vm.adminApproveOrReject(it, approve = false) }
                                )
                                1 -> AdminBooksScreen(
                                    strings = strings,
                                    textbooks = textbooks,
                                    onUploadBookUri = vm::importTextbookUri,
                                    onPublishManualBook = vm::publishManualTextbook
                                )
                                else -> AdminAnalyticsScreen(
                                    strings = strings,
                                    profiles = allProfiles,
                                    textbooks = textbooks,
                                    allNotes = allNotes,
                                    referrals = allReferrals,
                                    payments = allPayments
                                )
                            }

                            else -> when (studentTab) {
                                0 -> StudentHomeScreen(
                                    strings = strings,
                                    profile = currentUser,
                                    textbooks = textbooks,
                                    notes = userNotes,
                                    isSupabaseConfigured = vm.isSupabaseConfigured,
                                    onSyncPortal = vm::syncPortalAndSupabase,
                                    onOpenBook = { book ->
                                        activeBook = book
                                        studentTab = 1
                                    },
                                    onOpenRewardsAndPro = { showRewardsBilling = true },
                                    onOpenAiStudio = { studentTab = 3 }
                                )
                                1 -> LibraryReaderScreen(
                                    strings = strings,
                                    textbooks = textbooks,
                                    notes = userNotes,
                                    activeBook = activeBook,
                                    lastExtractedNote = lastExtractedNote,
                                    isWideScreen = isWideScreen,
                                    onSelectBook = { activeBook = it },
                                    onToggleOffline = vm::toggleBookOffline,
                                    onHighlightParagraph = vm::highlightPassageToNotes,
                                    onImportBookUri = vm::importTextbookUri,
                                    onNavigateToNotes = {
                                        activeBook = null
                                        studentTab = 2
                                    },
                                    onDismissBanner = vm::dismissExtractedBanner
                                )
                                2 -> NotesScreen(
                                    strings = strings,
                                    notes = userNotes,
                                    speakingNoteId = speakingNoteId,
                                    onAddTopicNote = vm::addCustomTopicNote,
                                    onRelinkConcepts = vm::relinkConcepts,
                                    onToggleReadAloud = vm::toggleReadAloud,
                                    onDeleteNote = vm::deleteNote
                                )
                                3 -> AiStudioScreen(
                                    strings = strings,
                                    language = prefs.language,
                                    isGeminiConfigured = vm.isGeminiConfigured,
                                    chatHistory = chatHistory,
                                    tutorLoading = tutorLoading,
                                    tutorError = tutorError,
                                    scannerState = scannerState,
                                    diagramState = diagramState,
                                    onSendTutorPrompt = vm::sendTutorPrompt,
                                    onAnalyzeImage = vm::analyzeScannedPage,
                                    onSaveScanToNotes = { course, topic, body, color ->
                                        vm.addCustomTopicNote(course, topic, body, color)
                                        studentTab = 2
                                    },
                                    onGenerateDiagram = vm::generateStudyDiagram
                                )
                                else -> StudyRoomsScreen(
                                    strings = strings,
                                    rooms = studyRooms,
                                    selectedRoomId = selectedRoomId,
                                    messages = activeRoomMessages,
                                    userNotes = userNotes,
                                    currentUserId = prefs.activeUserId,
                                    onSelectRoom = vm::selectRoom,
                                    onCreateRoom = vm::createStudyRoom,
                                    onJoinByCode = vm::joinStudyRoom,
                                    onSendMessage = vm::sendRoomMessage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
