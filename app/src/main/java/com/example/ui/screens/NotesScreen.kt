package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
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
import com.example.data.model.HighlightColor
import com.example.ui.components.BihreCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings

@Composable
fun NotesScreen(
    strings: BihreStrings,
    notes: List<StudyNoteEntity>,
    speakingNoteId: String?,
    onAddTopicNote: (courseCode: String, topicTitle: String, body: String, color: HighlightColor) -> Unit,
    onRelinkConcepts: (StudyNoteEntity) -> Unit,
    onToggleReadAloud: (StudyNoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var selectedColorFilter by remember { mutableStateOf<HighlightColor?>(null) }
    var highlightedNoteId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, selectedColorFilter) {
        if (selectedColorFilter == null) notes
        else notes.filter { it.highlightColor == selectedColorFilter!!.dbValue }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.autoExtractedNotesTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${notes.size} notes · AI concept links active",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("notes_add_topic_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addTopicNote)
            }
        }

        // Color Category Filter Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedColorFilter == null,
                    onClick = { selectedColorFilter = null },
                    label = { Text("All (${notes.size})") }
                )
            }
            items(HighlightColor.entries) { color ->
                FilterChip(
                    selected = selectedColorFilter == color,
                    onClick = { selectedColorFilter = if (selectedColorFilter == color) null else color },
                    label = { Text(strings.labelForColor(color)) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredNotes.isEmpty()) {
                item {
                    BihreCard {
                        Text("No extracted highlights yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Open any textbook in Library and tap a paragraph to mark it with color—or tap '${strings.addTopicNote}' above to auto-link concepts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(filteredNotes, key = { it.id }) { note ->
                val hc = HighlightColor.fromDb(note.highlightColor)
                val links = remember(note.conceptLinksJson) { BihreJsonCodec.decodeConceptLinks(note.conceptLinksJson) }
                val isSpeaking = speakingNoteId == note.id
                val isFocused = highlightedNoteId == note.id

                BihreCard(
                    borderColor = if (isFocused) MaterialTheme.colorScheme.secondary else hc.accent.copy(alpha = 0.45f),
                    containerColor = if (isFocused) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(strings.labelForColor(hc), hc.accent, Color.White)
                            StatusPill(
                                note.courseCode,
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onToggleReadAloud(note) },
                                modifier = Modifier.testTag("note_tts_${note.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isSpeaking) strings.stopAudio else strings.readAloud,
                                    tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(note.topicTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${note.bookTitle} · ${note.sectionTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(10.dp))
                    // Color-marked extracted passage block
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(hc.markerBackground)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = note.markedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (note.commentary.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = note.commentary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Automatic Cross-Topic AI Concept Links
                    Spacer(Modifier.height(10.dp))
                    if (links.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Hub,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        strings.relatedConceptsTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                links.forEach { link ->
                                    Surface(
                                        onClick = { highlightedNoteId = link.targetNoteId },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                            Text(
                                                text = "→ ${link.targetTopic}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = link.relationship,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onRelinkConcepts(note) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("note_relink_${note.id}")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.autoLinkConcepts)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var course by remember { mutableStateOf("CS201") }
        var topic by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var color by remember { mutableStateOf(HighlightColor.TEAL) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addTopicNote) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "When you save a new topic, Bihre AI automatically links related concepts across your existing notes.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text("Course Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topic Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Key Concept / Notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(HighlightColor.entries) { hc ->
                            FilterChip(
                                selected = color == hc,
                                onClick = { color = hc },
                                label = { Text(strings.labelForColor(hc)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTopicNote(course, topic, body, color)
                        showAddDialog = false
                    },
                    enabled = topic.isNotBlank() && body.isNotBlank()
                ) {
                    Text("Save & Auto-Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
