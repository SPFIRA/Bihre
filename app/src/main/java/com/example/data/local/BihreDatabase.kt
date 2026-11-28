package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookSection
import com.example.data.model.ConceptLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        UserProfileEntity::class,
        TextbookEntity::class,
        StudyNoteEntity::class,
        StudyRoomEntity::class,
        RoomMessageEntity::class,
        PaymentRequestEntity::class,
        ReferralEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BihreDatabase : RoomDatabase() {
    abstract fun dao(): BihreDao

    companion object {
        @Volatile
        private var INSTANCE: BihreDatabase? = null

        fun getInstance(context: Context): BihreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BihreDatabase::class.java,
                    "bihre_study_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object BihreSeedData {
    suspend fun seedIfNeeded(dao: BihreDao) = withContext(Dispatchers.IO) {
        if (dao.getProfileOnce("student_local_1") != null) return@withContext
        val now = System.currentTimeMillis()
        val todayEpochDay = now / 86_400_000L

        // Active demo student + cohort peers for Admin performance & streak giveaway analytics
        dao.upsertProfile(
            UserProfileEntity(
                id = "student_local_1",
                email = "fraolmarkos@gmail.com",
                fullName = "Fraol Markos",
                role = "student",
                universityId = "UGR/4821/16",
                universityName = "Addis Ababa University",
                department = "Software Engineering",
                coursesCsv = "CS201,ECON104,PHYS101",
                subscriptionTier = "free",
                proExpiresAtMillis = null,
                streakCount = 12,
                longestStreak = 18,
                lastStudyEpochDay = todayEpochDay,
                referralCode = "BIHRE-FR48",
                referredByCode = null,
                referralCount = 4,
                earnedProDays = 56,
                portalSyncedAtMillis = now - 3_600_000L
            )
        )
        dao.upsertProfile(
            UserProfileEntity(
                id = "student_peer_2",
                email = "selam.t@aau.edu.et",
                fullName = "Selamawit Tesfaye",
                role = "student",
                universityId = "UGR/3190/16",
                universityName = "Addis Ababa University",
                department = "Computer Science",
                coursesCsv = "CS201,PHYS101",
                subscriptionTier = "pro",
                proExpiresAtMillis = now + 90L * 86_400_000L,
                streakCount = 19,
                longestStreak = 24,
                lastStudyEpochDay = todayEpochDay,
                referralCode = "BIHRE-SL31",
                referredByCode = "BIHRE-FR48",
                referralCount = 6,
                earnedProDays = 84,
                portalSyncedAtMillis = now - 7_200_000L
            )
        )
        dao.upsertProfile(
            UserProfileEntity(
                id = "student_peer_3",
                email = "dawit.b@astu.edu.et",
                fullName = "Dawit Bekele",
                role = "student",
                universityId = "ASTU/1104/15",
                universityName = "Adama Science & Tech University",
                department = "Electrical Engineering",
                coursesCsv = "PHYS101,CS201",
                subscriptionTier = "pro",
                proExpiresAtMillis = now + 45L * 86_400_000L,
                streakCount = 15,
                longestStreak = 15,
                lastStudyEpochDay = todayEpochDay,
                referralCode = "BIHRE-DW11",
                referredByCode = "BIHRE-FR48",
                referralCount = 2,
                earnedProDays = 28,
                portalSyncedAtMillis = now - 14_400_000L
            )
        )

        // Starter Academic Textbooks (Ready for WPS-style color marking & offline study)
        val csSections = listOf(
            BookSection(
                index = 0,
                title = "1.1 Asymptotic Analysis & Big-O Notation",
                paragraphs = listOf(
                    "Asymptotic analysis evaluates how an algorithm's execution time or memory footprint scales as the input size n grows toward infinity, abstracting away hardware-specific constants.",
                    "Big-O notation O(g(n)) provides an asymptotic upper bound on runtime growth. For example, binary search halves the search interval on each comparison, yielding O(log n) worst-case time complexity.",
                    "Divide-and-conquer algorithms such as Merge Sort split a problem into independent subproblems, solve them recursively, and combine results in O(n log n) time via the Master Theorem."
                )
            ),
            BookSection(
                index = 1,
                title = "1.2 Balanced Trees & Graph Traversal",
                paragraphs = listOf(
                    "AVL trees and Red-Black trees enforce structural height invariants through rotations so search, insertion, and deletion remain strictly O(log n) even on sorted input streams.",
                    "Breadth-First Search (BFS) explores vertices layer by layer using a FIFO queue, guaranteeing shortest paths in unweighted graphs, whereas Depth-First Search (DFS) uses a stack or recursion for topological sorting and cycle detection."
                )
            )
        )

        val econSections = listOf(
            BookSection(
                index = 0,
                title = "2.1 Monetary Policy & Inflation Dynamics",
                paragraphs = listOf(
                    "Central banks stabilize price levels and foster employment by adjusting benchmark interest rates, reserve requirements, and open-market operations.",
                    "In developing economies with supply-side bottlenecks, inflation often blends demand-pull pressures with cost-push shocks from energy, logistics, and exchange-rate pass-through.",
                    "Financial inclusion via mobile money platforms such as Telebirr accelerates payment velocity and expands formal credit visibility for students and small enterprises."
                )
            ),
            BookSection(
                index = 1,
                title = "2.2 Fiscal Balance & Productivity Growth",
                paragraphs = listOf(
                    "Public investment in digital infrastructure, universities, and renewable power raises long-run total factor productivity when paired with transparent fiscal discipline.",
                    "የኢትዮጵያ የኢኮኖሚ ዕድገት በግብርና ዘመናዊነት፣ በዲጂታል ፋይናንስ እና በሰው ኃይል ልማት ላይ የተመሠረተ ነው።"
                )
            )
        )

        val physSections = listOf(
            BookSection(
                index = 0,
                title = "3.1 First & Second Laws of Thermodynamics",
                paragraphs = listOf(
                    "The First Law of Thermodynamics expresses conservation of energy: the change in internal energy delta U equals heat added Q minus work done by the system W (delta U = Q - W).",
                    "Entropy S quantifies the number of accessible microscopic configurations of a macroscopic state. The Second Law states that total entropy of an isolated system never decreases during spontaneous processes.",
                    "Carnot efficiency eta = 1 - (T_cold / T_hot) defines the theoretical upper bound for any heat engine operating between two thermal reservoirs."
                )
            )
        )

        dao.upsertTextbooks(
            listOf(
                TextbookEntity(
                    id = "book_cs201",
                    title = "Data Structures & Algorithms",
                    courseCode = "CS201",
                    author = "Dr. Tewodros Abebe",
                    language = "en",
                    description = "Asymptotic bounds, divide-and-conquer, balanced search trees, and graph algorithms.",
                    sectionsJson = BihreJsonCodec.encodeSections(csSections),
                    uploadedBy = "admin",
                    offlineSaved = true,
                    progressPercent = 68,
                    createdAtMillis = now - 86_400_000L * 5
                ),
                TextbookEntity(
                    id = "book_econ104",
                    title = "Ethiopian Macroeconomics & Policy",
                    courseCode = "ECON104",
                    author = "Prof. Rahel Kebede",
                    language = "am",
                    description = "Monetary policy, inflation pass-through, digital finance, and bilingual Ethiopian fiscal analysis.",
                    sectionsJson = BihreJsonCodec.encodeSections(econSections),
                    uploadedBy = "admin",
                    offlineSaved = true,
                    progressPercent = 45,
                    createdAtMillis = now - 86_400_000L * 3
                ),
                TextbookEntity(
                    id = "book_phys101",
                    title = "Thermodynamics & Statistical Physics",
                    courseCode = "PHYS101",
                    author = "Dr. Girma Hailu",
                    language = "en",
                    description = "Energy conservation, entropy, heat engines, and state functions for engineering students.",
                    sectionsJson = BihreJsonCodec.encodeSections(physSections),
                    uploadedBy = "admin",
                    offlineSaved = false,
                    progressPercent = 25,
                    createdAtMillis = now - 86_400_000L
                )
            )
        )

        // Starter Extracted Highlights with Cross-Topic AI Concept Links
        val note1Links = listOf(
            ConceptLink(
                targetNoteId = "note_2",
                targetTopic = "Entropy & Algorithmic Bounds",
                relationship = "Both Big-O upper bounds and Carnot efficiency define theoretical limits that cannot be beaten regardless of hardware or engine build."
            )
        )
        val note2Links = listOf(
            ConceptLink(
                targetNoteId = "note_1",
                targetTopic = "Big-O Upper Bounds",
                relationship = "Information-theoretic entropy connects directly to comparison sorting's Omega(n log n) lower bound."
            )
        )

        dao.upsertNote(
            StudyNoteEntity(
                id = "note_1",
                userId = "student_local_1",
                bookId = "book_cs201",
                bookTitle = "Data Structures & Algorithms",
                courseCode = "CS201",
                sectionTitle = "1.1 Asymptotic Analysis & Big-O Notation",
                markedText = "Big-O notation O(g(n)) provides an asymptotic upper bound on runtime growth. Binary search halves the interval each step, yielding O(log n).",
                commentary = "Key proof for Midterm #1 — memorize Master Theorem cases.",
                highlightColor = "terracotta",
                topicTitle = "Big-O Upper Bounds",
                conceptLinksJson = BihreJsonCodec.encodeConceptLinks(note1Links),
                pendingSync = false,
                createdAtMillis = now - 50_000_000L
            )
        )
        dao.upsertNote(
            StudyNoteEntity(
                id = "note_2",
                userId = "student_local_1",
                bookId = "book_phys101",
                bookTitle = "Thermodynamics & Statistical Physics",
                courseCode = "PHYS101",
                sectionTitle = "3.1 First & Second Laws of Thermodynamics",
                markedText = "Carnot efficiency eta = 1 - (T_cold / T_hot) defines the theoretical upper bound for any heat engine operating between two thermal reservoirs.",
                commentary = "Temperatures must always be converted to Kelvin.",
                highlightColor = "ochre",
                topicTitle = "Carnot Efficiency & Entropy",
                conceptLinksJson = BihreJsonCodec.encodeConceptLinks(note2Links),
                pendingSync = false,
                createdAtMillis = now - 28_000_000L
            )
        )
        dao.upsertNote(
            StudyNoteEntity(
                id = "note_3",
                userId = "student_local_1",
                bookId = "book_econ104",
                bookTitle = "Ethiopian Macroeconomics & Policy",
                courseCode = "ECON104",
                sectionTitle = "2.1 Monetary Policy & Inflation Dynamics",
                markedText = "Financial inclusion via mobile money platforms such as Telebirr accelerates payment velocity and expands formal credit visibility.",
                commentary = "Great case study for Essay 2 on digital payments in Ethiopia.",
                highlightColor = "teal",
                topicTitle = "Mobile Money & Velocity",
                conceptLinksJson = "[]",
                pendingSync = false,
                createdAtMillis = now - 10_000_000L
            )
        )

        // Starter Collaborative Study Rooms
        dao.upsertStudyRoom(
            StudyRoomEntity(
                id = "room_cs201",
                title = "CS201 Midterm Prep Circle",
                courseCode = "CS201",
                inviteCode = "CS201A",
                memberCount = 14,
                lastActivityPreview = "Selamawit shared a Terracotta highlight on Master Theorem",
                createdAtMillis = now - 72_000_000L
            )
        )
        dao.upsertStudyRoom(
            StudyRoomEntity(
                id = "room_econ104",
                title = "Addis Economics Seminar",
                courseCode = "ECON104",
                inviteCode = "ECON04",
                memberCount = 9,
                lastActivityPreview = "Dawit: Can we compare CPI pass-through notes tonight?",
                createdAtMillis = now - 36_000_000L
            )
        )
        dao.insertRoomMessage(
            RoomMessageEntity(
                id = "msg_1",
                roomId = "room_cs201",
                senderId = "student_peer_2",
                senderName = "Selamawit Tesfaye",
                body = "Welcome everyone! Let's pool our Exam Critical highlights from Chapter 1 before Friday's quiz.",
                sharedHighlightText = "Merge Sort splits a problem into independent subproblems and combines results in O(n log n) time via the Master Theorem.",
                sharedHighlightColor = "terracotta",
                createdAtMillis = now - 18_000_000L
            )
        )
        dao.insertRoomMessage(
            RoomMessageEntity(
                id = "msg_2",
                roomId = "room_cs201",
                senderId = "student_peer_3",
                senderName = "Dawit Bekele",
                body = "Just linked AVL rotations with Binary Search complexity in Bihre Notes—super clear!",
                sharedHighlightText = null,
                sharedHighlightColor = null,
                createdAtMillis = now - 7_200_000L
            )
        )

        // Starter Payment Queue item for Admin review demo
        dao.upsertPaymentRequest(
            PaymentRequestEntity(
                id = "pay_demo_1",
                userId = "student_peer_3",
                studentName = "Dawit Bekele",
                universityId = "ASTU/1104/15",
                planCode = "semester",
                amountEtb = 499,
                paymentMethod = "telebirr",
                transactionRef = "DET94M7712",
                receiptUrl = "https://transactioninfo.ethiotelecom.et/receipt/DET94M7712",
                checkEtStatus = "verified",
                checkEtSummary = "Verified via check.et · 499.00 ETB · Telebirr (Completed)",
                approvalStatus = "pending",
                adminNote = "",
                createdAtMillis = now - 5_400_000L
            )
        )

        // Starter Referral Events for visual growth chart
        listOf(
            ReferralEventEntity("ref_1", "student_local_1", "Selamawit T.", "UGR/3190/16", 14, "Aug", now - 86_400_000L * 75),
            ReferralEventEntity("ref_2", "student_local_1", "Dawit B.", "ASTU/1104/15", 14, "Sep", now - 86_400_000L * 48),
            ReferralEventEntity("ref_3", "student_local_1", "Hanna G.", "UGR/5512/16", 14, "Oct", now - 86_400_000L * 22),
            ReferralEventEntity("ref_4", "student_local_1", "Yonas K.", "BDU/2091/16", 14, "Nov", now - 86_400_000L * 6)
        ).forEach { dao.insertReferral(it) }
    }
}
