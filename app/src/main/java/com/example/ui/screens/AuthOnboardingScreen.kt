package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.UserRole
import com.example.ui.components.BihreCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.BihreStrings

@Composable
fun AuthOnboardingScreen(
    strings: BihreStrings,
    language: AppLanguage,
    isSupabaseConfigured: Boolean,
    authLoading: Boolean,
    authError: String?,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignIn: (
        email: String,
        password: String,
        fullName: String,
        universityId: String,
        universityName: String,
        department: String,
        referralCode: String,
        isSignUp: Boolean,
        role: UserRole,
        useLocalOffline: Boolean
    ) -> Unit
) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("Fraol Markos") }
    var email by remember { mutableStateOf("fraolmarkos@gmail.com") }
    var password by remember { mutableStateOf("") }
    var universityId by remember { mutableStateOf("UGR/4821/16") }
    var universityName by remember { mutableStateOf("Addis Ababa University") }
    var department by remember { mutableStateOf("Software Engineering") }
    var referralCode by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Bar + Bilingual Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = "Bihre logo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeName) },
                            modifier = Modifier.testTag("auth_lang_${lang.code}")
                        )
                    }
                }
            }

            // Editorial Hero Artwork
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(172.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bihre_welcome_art_1795893830580),
                        contentDescription = "Bihre study notebook editorial illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    StatusPill(
                        label = if (isSupabaseConfigured) strings.supabaseConnected else strings.supabaseLocalFallback,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = if (isSupabaseConfigured) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.signInTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Student Onboarding & Supabase Postgres Form
            BihreCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = "Database status",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSignUpMode) strings.signUpButton else strings.signInButton,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TextButton(onClick = { isSignUpMode = !isSignUpMode }) {
                        Text(if (isSignUpMode) "Have account?" else "New student?")
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(strings.fullNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                )
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = universityId,
                        onValueChange = { universityId = it },
                        label = { Text(strings.universityIdLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("auth_uni_id_input")
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text(strings.departmentLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = universityName,
                    onValueChange = { universityName = it },
                    label = { Text(strings.universityNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.emailLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                )

                if (isSupabaseConfigured) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(strings.passwordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = referralCode,
                    onValueChange = { referralCode = it },
                    label = { Text(strings.referralCodeOptional) },
                    placeholder = { Text("BIHRE-FR48") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_referral_input")
                )

                if (!authError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = authError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (isSupabaseConfigured) {
                    Button(
                        onClick = {
                            onSignIn(
                                email, password, fullName, universityId, universityName,
                                department, referralCode, isSignUpMode, UserRole.STUDENT, false
                            )
                        },
                        enabled = !authLoading,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("supabase_auth_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (authLoading) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(if (isSignUpMode) strings.signUpButton else strings.signInButton)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Instant Offline-First Student & Admin Entry (Student & Admin Only)
                Button(
                    onClick = {
                        onSignIn(
                            email, password, fullName, universityId, universityName,
                            department, referralCode, isSignUpMode, UserRole.STUDENT, true
                        )
                    },
                    enabled = !authLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("enter_student_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.continueOfflineDemo)
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        onSignIn(
                            email, password, fullName, universityId, universityName,
                            department, referralCode, false, UserRole.ADMIN, true
                        )
                    },
                    enabled = !authLoading,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enter_admin_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.continueAsAdmin)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
