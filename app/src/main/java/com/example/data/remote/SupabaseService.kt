package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.TextbookEntity
import com.example.data.local.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "SupabasePostgresService"

data class SupabaseAuthResult(
    val userId: String,
    val email: String,
    val accessToken: String
)

/**
 * Real Supabase PostgreSQL (PostgREST) + GoTrue Auth + Student Portal REST client.
 * Reads credentials from BuildConfig injected via AI Studio Secrets (.env / .env.example).
 */
class SupabasePostgresService {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val portalApiUrl: String
        get() = BuildConfig.STUDENT_PORTAL_API_URL.trim().trimEnd('/')

    fun isSupabaseConfigured(): Boolean {
        return supabaseUrl.startsWith("https://") &&
            !supabaseUrl.contains("your-project-ref", ignoreCase = true) &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseAnonKey.startsWith("YOUR_")
    }

    fun isPortalApiConfigured(): Boolean {
        return portalApiUrl.startsWith("https://") &&
            !portalApiUrl.contains("your-university.edu.et", ignoreCase = true)
    }

    suspend fun signInWithEmailPassword(email: String, password: String): Result<SupabaseAuthResult> =
        withContext(Dispatchers.IO) {
            if (!isSupabaseConfigured()) {
                return@withContext Result.failure(
                    IllegalStateException("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.")
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val request = Request.Builder()
                    .url("$supabaseUrl/auth/v1/token?grant_type=password")
                    .addHeader("apikey", supabaseAnonKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val err = runCatching { JSONObject(bodyStr).optString("error_description", bodyStr) }
                            .getOrDefault(bodyStr)
                        return@withContext Result.failure(IllegalStateException("Supabase sign-in failed (${response.code}): $err"))
                    }
                    val json = JSONObject(bodyStr)
                    val user = json.getJSONObject("user")
                    Result.success(
                        SupabaseAuthResult(
                            userId = user.getString("id"),
                            email = user.optString("email", email),
                            accessToken = json.getString("access_token")
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Supabase sign-in failed", e)
                Result.failure(e)
            }
        }

    suspend fun signUpWithEmailPassword(
        email: String,
        password: String,
        fullName: String,
        universityId: String
    ): Result<SupabaseAuthResult> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.")
            )
        }
        try {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put("data", JSONObject().apply {
                    put("full_name", fullName.trim())
                    put("university_id", universityId.trim())
                })
            }
            val request = Request.Builder()
                .url("$supabaseUrl/auth/v1/signup")
                .addHeader("apikey", supabaseAnonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val err = runCatching { JSONObject(bodyStr).optString("msg", bodyStr) }.getOrDefault(bodyStr)
                    return@withContext Result.failure(IllegalStateException("Supabase signup failed (${response.code}): $err"))
                }
                val json = JSONObject(bodyStr)
                val userObj = json.optJSONObject("user") ?: json
                val uid = userObj.optString("id").ifBlank { "supa_${System.currentTimeMillis()}" }
                val token = json.optString("access_token", "")
                Result.success(SupabaseAuthResult(uid, email.trim(), token))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Supabase sign-up failed", e)
            Result.failure(e)
        }
    }

    suspend fun upsertProfile(profile: UserProfileEntity, accessToken: String): Result<Unit> =
        postgrestUpsert(
            table = "profiles",
            accessToken = accessToken,
            body = JSONObject().apply {
                put("id", profile.id)
                put("email", profile.email)
                put("full_name", profile.fullName)
                put("role", profile.role)
                put("university_id", profile.universityId)
                put("university_name", profile.universityName)
                put("department", profile.department)
                put("courses", JSONArray(profile.coursesCsv.split(",").filter { it.isNotBlank() }))
                put("subscription_tier", profile.subscriptionTier)
                put("streak_count", profile.streakCount)
                put("longest_streak", profile.longestStreak)
                put("referral_code", profile.referralCode)
                put("referral_count", profile.referralCount)
                put("earned_pro_days", profile.earnedProDays)
            }
        )

    suspend fun upsertNote(note: StudyNoteEntity, accessToken: String): Result<Unit> =
        postgrestUpsert(
            table = "study_notes",
            accessToken = accessToken,
            body = JSONObject().apply {
                put("id", note.id)
                put("user_id", note.userId)
                if (!note.bookId.isNullOrBlank()) put("book_id", note.bookId)
                put("book_title", note.bookTitle)
                put("course_code", note.courseCode)
                put("section_title", note.sectionTitle)
                put("marked_text", note.markedText)
                put("commentary", note.commentary)
                put("highlight_color", note.highlightColor)
                put("topic_title", note.topicTitle)
                put("concept_links_json", runCatching { JSONArray(note.conceptLinksJson) }.getOrDefault(JSONArray()))
            }
        )

    suspend fun upsertTextbook(book: TextbookEntity, accessToken: String): Result<Unit> =
        postgrestUpsert(
            table = "textbooks",
            accessToken = accessToken,
            body = JSONObject().apply {
                put("id", book.id)
                put("title", book.title)
                put("course_code", book.courseCode)
                put("author", book.author)
                put("language", book.language)
                put("description", book.description)
                put("sections_json", runCatching { JSONArray(book.sectionsJson) }.getOrDefault(JSONArray()))
                put("is_published", true)
            }
        )

    suspend fun upsertPaymentRequest(payment: PaymentRequestEntity, accessToken: String): Result<Unit> =
        postgrestUpsert(
            table = "payment_requests",
            accessToken = accessToken,
            body = JSONObject().apply {
                put("id", payment.id)
                put("user_id", payment.userId)
                put("student_name", payment.studentName)
                put("university_id", payment.universityId)
                put("plan_code", payment.planCode)
                put("amount_etb", payment.amountEtb)
                put("payment_method", payment.paymentMethod)
                put("transaction_ref", payment.transactionRef)
                if (!payment.receiptUrl.isNullOrBlank()) put("receipt_url", payment.receiptUrl)
                put("check_et_status", payment.checkEtStatus)
                put("check_et_summary", payment.checkEtSummary)
                put("approval_status", payment.approvalStatus)
                put("admin_note", payment.adminNote)
            }
        )

    /**
     * Syncs student University ID, enrolled courses, and extracted note progress
     * with the proprietary Student Portal API (or Supabase Postgres when portal URL is unset).
     */
    suspend fun syncWithStudentPortal(
        profile: UserProfileEntity,
        notesCount: Int,
        accessToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (isPortalApiConfigured()) {
            return@withContext try {
                val payload = JSONObject().apply {
                    put("university_id", profile.universityId)
                    put("student_name", profile.fullName)
                    put("department", profile.department)
                    put("courses", JSONArray(profile.coursesCsv.split(",").filter { it.isNotBlank() }))
                    put("notes_extracted", notesCount)
                    put("streak_days", profile.streakCount)
                }
                val request = Request.Builder()
                    .url("$portalApiUrl/students/sync")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        Result.success("Synced ${profile.universityId} with Student Portal API")
                    } else {
                        Result.failure(IllegalStateException("Portal API HTTP ${resp.code}"))
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Student Portal sync failed", e)
                Result.failure(e)
            }
        }
        if (isSupabaseConfigured()) {
            val res = upsertProfile(profile, accessToken)
            return@withContext if (res.isSuccess) {
                Result.success("Synced ${profile.universityId} to Supabase PostgreSQL")
            } else {
                Result.failure(res.exceptionOrNull() ?: IllegalStateException("Supabase sync failed"))
            }
        }
        Result.success("Saved offline in Room SQLite (${profile.universityId}) — add SUPABASE_URL & SUPABASE_ANON_KEY in Secrets to push to Postgres.")
    }

    private suspend fun postgrestUpsert(
        table: String,
        accessToken: String,
        body: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured()) {
            return@withContext Result.success(Unit)
        }
        try {
            val bearer = accessToken.ifBlank { supabaseAnonKey }
            val request = Request.Builder()
                .url("$supabaseUrl/rest/v1/$table")
                .addHeader("apikey", supabaseAnonKey)
                .addHeader("Authorization", "Bearer $bearer")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val err = resp.body?.string().orEmpty()
                    Log.w(TAG, "PostgREST upsert $table failed ${resp.code}: $err")
                    Result.failure(IllegalStateException("Postgres upsert failed (${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "PostgREST upsert $table error", e)
            Result.failure(e)
        }
    }
}
