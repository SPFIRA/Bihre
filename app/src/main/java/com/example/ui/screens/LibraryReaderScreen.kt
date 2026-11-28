package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BihreJsonCodec
import com.example.data.local.StudyNoteEntity
import com.example.data.local.TextbookEntity
import com.example.data.model.HighlightColor
import com.example.ui.components.BihreCard
import com.example.ui.components.HighlighterColorBar
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings

@Composable
fun LibraryReaderScreen(
    strings: BihreStrings,
    textbooks: List<TextbookEntity>,
    notes: List<StudyNoteEntity>,
    activeBook: TextbookEntity?,
    lastExtractedNote: StudyNoteEntity?,
    isWideScreen: Boolean,
    onSelectBook: (TextbookEntity?) -> Unit,
    onToggleOffline: (TextbookEntity) -> Unit,
    onHighlightParagraph: (TextbookEntity, String, String, HighlightColor, String) -> Unit,
    onImportBookUri: (Uri, String, String, String) -> Unit,
    onNavigateToNotes: () -> Unit,
    onDismissBanner: () -> Unit
) {
    if (activeBook != null) {
        BackHandler { onSelectBook(null) }
        WpsColorReaderView(
            strings = strings,
            book = activeBook,
            bookNotes = notes.filter { it.bookId == activeBook.id },
            lastExtractedNote = lastExtractedNote,
            isWideScreen = isWideScreen,
            onBack = { onSelectBook(null) },
            onToggleOffline = { onToggleOffline(activeBook) },
            onHighlightParagraph = { section, text, color, comment ->
                onHighlightParagraph(activeBook, section, text, color, comment)
            },
            onViewNotes = onNavigateToNotes,
            onDismissBanner = onDismissBanner
        )
        return
    }

    var selectedCourse by remember { mutableStateOf("ALL") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importCourse by remember { mutableStateOf("CS201") }
    var importAuthor by remember { mutableStateOf("University Lecturer") }
    var importLang by remember { mutableStateOf("en") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBookUri(uri, importCourse, importAuthor, importLang)
            showImportDialog = false
        }
    }

    val courses = remember(textbooks) { listOf("ALL") + textbooks.map { it.courseCode }.distinct() }
    val filtered = remember(textbooks, selectedCourse) {
        if (selectedCourse == "ALL") textbooks else textbooks.filter { it.courseCode == selectedCourse }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.navLibrary, style = MaterialTheme.typography.headlineMedium)
            Button(
                onClick = { showImportDialog = true },
                modifier = Modifier.testTag("library_import_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.uploadTextbook)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(courses) { course ->
                FilterChip(
                    selected = selectedCourse == course,
                    onClick = { selectedCourse = course },
                    label = { Text(course) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { book ->
                val bookHighlightCount = notes.count { it.bookId == book.id }
                BihreCard(
                    onClick = { onSelectBook(book) },
                    modifier = Modifier.testTag("library_book_${book.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = book.courseCode,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            StatusPill(
                                label = if (book.language == "am") "አማርኛ" else "EN",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onToggleOffline(book) },
                            modifier = Modifier.testTag("toggle_offline_${book.id}")
                        ) {
                            Icon(
                                imageVector = if (book.offlineSaved) Icons.Rounded.OfflinePin else Icons.Rounded.DownloadForOffline,
                                contentDescription = if (book.offlineSaved) strings.availableOffline else strings.downloadOffline,
                                tint = if (book.offlineSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(book.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = book.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${book.progressPercent}% read · $bookHighlightCount highlights",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = { onSelectBook(book) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.openReader)
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(strings.uploadTextbook) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pick a .pdf, .txt, or .md textbook from your device via Android Storage Access Framework (no broad storage permission required).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importCourse,
                        onValueChange = { importCourse = it },
                        label = { Text("Course Code (e.g. CS201)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = importAuthor,
                        onValueChange = { importAuthor = it },
                        label = { Text("Author / Instructor") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = importLang == "en", onClick = { importLang = "en" }, label = { Text("English") })
                        FilterChip(selected = importLang == "am", onClick = { importLang = "am" }, label = { Text("አማርኛ") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    filePicker.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "text/*"))
                }) {
                    Text("Choose File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WpsColorReaderView(
    strings: BihreStrings,
    book: TextbookEntity,
    bookNotes: List<StudyNoteEntity>,
    lastExtractedNote: StudyNoteEntity?,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onToggleOffline: () -> Unit,
    onHighlightParagraph: (sectionTitle: String, paragraph: String, color: HighlightColor, commentary: String) -> Unit,
    onViewNotes: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val sections = remember(book.sectionsJson) { BihreJsonCodec.decodeSections(book.sectionsJson) }
    var selectedParagraph by remember { mutableStateOf<Pair<String, String>?>(null) }
    var marginComment by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // WPS-style Minimal Reader Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Library")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        "${book.courseCode} · ${strings.tapToHighlightHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onToggleOffline) {
                    Icon(
                        imageVector = if (book.offlineSaved) Icons.Rounded.OfflinePin else Icons.Rounded.DownloadForOffline,
                        contentDescription = strings.availableOffline,
                        tint = if (book.offlineSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Auto-Extracted Toast Banner with jump to Notes page
        AnimatedVisibility(visible = lastExtractedNote != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.extractedToNotesBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(onClick = {
                        onDismissBanner()
                        onViewNotes()
                    }) {
                        Text(strings.viewNotesAction, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Adaptive Reader Content: Split Pane on Tablets, Stacked on Phones
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier.weight(1.35f).fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                sections.forEach { section ->
                    item(key = "sec_${section.index}") {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(section.paragraphs.size, key = { idx -> "p_${section.index}_$idx" }) { pIdx ->
                        val paragraph = section.paragraphs[pIdx]
                        val existingHighlight = bookNotes.firstOrNull { it.markedText == paragraph }
                        val highlightColor = existingHighlight?.let { HighlightColor.fromDb(it.highlightColor) }
                        val isSelected = selectedParagraph?.second == paragraph

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedParagraph = if (isSelected) null else section.title to paragraph
                                    marginComment = ""
                                }
                                .testTag("reader_paragraph_${section.index}_$pIdx"),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                highlightColor != null -> highlightColor.markerBackground
                                isSelected -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    highlightColor != null -> highlightColor.accent.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (highlightColor != null) {
                                    StatusPill(
                                        label = "${strings.labelForColor(highlightColor)} · Extracted",
                                        containerColor = highlightColor.accent,
                                        contentColor = Color.White,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                                Text(
                                    text = paragraph,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Live Side-by-Side Auto-Extracted Notes Pane on Tablets / Foldables
            if (isWideScreen) {
                Surface(
                    modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = "${strings.autoExtractedNotesTitle} (${bookNotes.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(bookNotes, key = { it.id }) { note ->
                            val hc = HighlightColor.fromDb(note.highlightColor)
                            BihreCard(borderColor = hc.accent.copy(alpha = 0.5f)) {
                                StatusPill(strings.labelForColor(hc), hc.accent, Color.White)
                                Spacer(Modifier.height(6.dp))
                                Text(note.markedText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Floating 4-Color Highlighter Bar when a paragraph is tapped
        AnimatedVisibility(visible = selectedParagraph != null) {
            selectedParagraph?.let { (sectionTitle, paragraph) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = marginComment,
                        onValueChange = { marginComment = it },
                        placeholder = { Text("Optional margin note before color-extracting...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HighlighterColorBar(
                        strings = strings,
                        onSelectColor = { color ->
                            onHighlightParagraph(sectionTitle, paragraph, color, marginComment)
                            selectedParagraph = null
                            marginComment = ""
                        }
                    )
                }
            }
        }
    }
}
