package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiTutorMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatTurn
import com.example.data.model.HighlightColor
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageResolutionOption
import com.example.ui.components.BihreCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings
import com.example.viewmodel.AsyncUiState

@Composable
fun AiStudioScreen(
    strings: BihreStrings,
    language: AppLanguage,
    isGeminiConfigured: Boolean,
    chatHistory: List<ChatTurn>,
    tutorLoading: Boolean,
    tutorError: String?,
    scannerState: AsyncUiState<String>,
    diagramState: AsyncUiState<Bitmap>,
    onSendTutorPrompt: (String, AiTutorMode) -> Unit,
    onAnalyzeImage: (Bitmap, String) -> Unit,
    onSaveScanToNotes: (String, String, String, HighlightColor) -> Unit,
    onGenerateDiagram: (String, ImageAspectOption, ImageResolutionOption, Bitmap?) -> Unit
) {
    var activeSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(strings.aiTutorTab, strings.aiScannerTab, strings.aiDiagramTab)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navAi, style = MaterialTheme.typography.headlineMedium)
                StatusPill(
                    label = if (isGeminiConfigured) "Gemini Connected" else "Add GEMINI_API_KEY",
                    containerColor = if (isGeminiConfigured) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (isGeminiConfigured) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                subTabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeSubTab == idx,
                        onClick = { activeSubTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = subTabs.size),
                        modifier = Modifier.testTag("ai_subtab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (activeSubTab) {
            0 -> TutorChatPane(
                strings = strings,
                language = language,
                chatHistory = chatHistory,
                isLoading = tutorLoading,
                error = tutorError,
                onSend = onSendTutorPrompt
            )
            1 -> TextbookVisionScannerPane(
                strings = strings,
                scannerState = scannerState,
                onAnalyzeImage = onAnalyzeImage,
                onSaveAsNote = onSaveScanToNotes
            )
            2 -> StudyDiagramStudioPane(
                strings = strings,
                diagramState = diagramState,
                onGenerateDiagram = onGenerateDiagram
            )
        }
    }
}

@Composable
private fun TutorChatPane(
    strings: BihreStrings,
    language: AppLanguage,
    chatHistory: List<ChatTurn>,
    isLoading: Boolean,
    error: String?,
    onSend: (String, AiTutorMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(AiTutorMode.BALANCED) }
    var promptText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AiTutorMode.entries) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(if (language == AppLanguage.AM) mode.labelAm else mode.labelEn) },
                    modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chatHistory, key = { it.id }) { turn ->
                val isUser = turn.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (!isUser && turn.modeLabel.isNotBlank()) {
                                Text(
                                    text = "Bihre AI · ${turn.modeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                text = turn.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (turn.groundingSources.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Sources: ${turn.groundingSources.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Thinking with ${selectedMode.modelId}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!error.isNullOrBlank()) {
                item {
                    BihreCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                    ) {
                        Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text(strings.askTutorPlaceholder, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("ai_tutor_input"),
                    maxLines = 3
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (promptText.isNotBlank()) {
                            onSend(promptText, selectedMode)
                            promptText = ""
                        }
                    },
                    enabled = !isLoading && promptText.isNotBlank(),
                    modifier = Modifier.testTag("ai_tutor_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send prompt",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun TextbookVisionScannerPane(
    strings: BihreStrings,
    scannerState: AsyncUiState<String>,
    onAnalyzeImage: (Bitmap, String) -> Unit,
    onSaveAsNote: (String, String, String, HighlightColor) -> Unit
) {
    val context = LocalContext.current
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var customPrompt by remember { mutableStateOf("") }
    var courseCode by remember { mutableStateOf("CS201") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null) {
                pickedBitmap = bmp
                onAnalyzeImage(bmp, customPrompt)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BihreCard {
            Text("Multimodal Page & Formula Scanner", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Uses Android Photo Picker (zero storage permission) and gemini-4-neon to turn textbook pages or lecture boards into structured notes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customPrompt,
                onValueChange = { customPrompt = it },
                label = { Text("Focus instruction (optional)") },
                placeholder = { Text("e.g. Derive formula and translate summary to Amharic") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scan_pick_photo_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.scanTextbookPhoto)
            }
        }

        pickedBitmap?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected textbook page",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
            }
        }

        when (scannerState) {
            AsyncUiState.Idle -> Unit
            AsyncUiState.Loading -> {
                BihreCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Analyzing image with gemini-4-neon...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is AsyncUiState.Error -> {
                BihreCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Text(scannerState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
            is AsyncUiState.Success -> {
                BihreCard {
                    Text("Extracted Study Analysis", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(scannerState.data, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = { courseCode = it },
                        label = { Text("Course Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onSaveAsNote(courseCode, "Scanned Page Notes", scannerState.data, HighlightColor.TEAL)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.saveAnalysisAsNote)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyDiagramStudioPane(
    strings: BihreStrings,
    diagramState: AsyncUiState<Bitmap>,
    onGenerateDiagram: (String, ImageAspectOption, ImageResolutionOption, Bitmap?) -> Unit
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("Clean academic diagram comparing Breadth-First Search (Queue) vs Depth-First Search (Stack) traversal on a binary tree") }
    var selectedAspect by remember { mutableStateOf(ImageAspectOption.WIDE_16_9) }
    var selectedResolution by remember { mutableStateOf(ImageResolutionOption.SIZE_1K) }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val editImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            referenceBitmap = runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BihreCard {
            Text("Visual Study Diagram & Mnemonic Lab", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Powered by gemini-nano-banana-2.1 (1K fast) & gemini-3-pro-image-preview (2K/4K studio). Optionally attach an image to edit.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text(strings.diagramPromptPlaceholder) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("diagram_prompt_input")
            )

            Spacer(Modifier.height(10.dp))
            Text(strings.aspectRatioLabel, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ImageAspectOption.entries) { opt ->
                    FilterChip(
                        selected = selectedAspect == opt,
                        onClick = { selectedAspect = opt },
                        label = { Text(opt.ratio) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(strings.resolutionLabel, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageResolutionOption.entries.forEach { res ->
                    FilterChip(
                        selected = selectedResolution == res,
                        onClick = { selectedResolution = res },
                        label = { Text(res.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        editImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (referenceBitmap != null) "Image Attached" else "Edit Photo")
                }
                Button(
                    onClick = { onGenerateDiagram(prompt, selectedAspect, selectedResolution, referenceBitmap) },
                    enabled = diagramState !is AsyncUiState.Loading && prompt.isNotBlank(),
                    modifier = Modifier.weight(1.3f).testTag("diagram_generate_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.generateDiagram)
                }
            }
        }

        when (diagramState) {
            AsyncUiState.Idle -> Unit
            AsyncUiState.Loading -> {
                BihreCard {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Synthesizing ${selectedResolution.label} (${selectedAspect.ratio}) study visual (30-60s)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            is AsyncUiState.Error -> {
                BihreCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Text(diagramState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
            is AsyncUiState.Success -> {
                BihreCard {
                    Image(
                        bitmap = diagramState.data.asImageBitmap(),
                        contentDescription = "Generated AI study diagram",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}
