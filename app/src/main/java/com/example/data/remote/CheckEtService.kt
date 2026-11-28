package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.CheckEtVerificationResult
import com.example.data.model.PaymentMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "CheckEtService"

/**
 * Real Check.et Ethiopian Payment Receipt Verification API client.
 * Endpoint: POST https://api.check.et/api/v1/verify
 * Supports Telebirr, CBE, CBE Birr, M-Pesa Ethiopia, Awash, BOA, and Dashen.
 */
class CheckEtService {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = BuildConfig.CHECK_ET_API_KEY.trim()

    fun isConfigured(): Boolean = apiKey.isNotBlank() && !apiKey.startsWith("YOUR_")

    suspend fun verifyReceipt(
        method: PaymentMethod,
        transactionRef: String,
        receiptUrl: String? = null
    ): CheckEtVerificationResult = withContext(Dispatchers.IO) {
        val cleanRef = transactionRef.trim()
        val cleanUrl = receiptUrl?.trim().orEmpty()
        if (cleanRef.isBlank() && cleanUrl.isBlank()) {
            return@withContext CheckEtVerificationResult(
                status = "failed",
                summary = "Enter a Telebirr / bank transaction reference or receipt URL."
            )
        }
        if (!isConfigured()) {
            return@withContext CheckEtVerificationResult(
                status = "unverified",
                summary = "Queued for Admin manual review (set CHECK_ET_API_KEY in Secrets for live check.et verification)."
            )
        }

        try {
            val payload = JSONObject().apply {
                put("bank", method.checkEtBank)
                if (cleanRef.isNotBlank()) put("transaction_number", cleanRef)
                if (cleanUrl.isNotBlank()) put("receipt_url", cleanUrl)
            }
            val request = Request.Builder()
                .url("https://api.check.et/api/v1/verify")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = runCatching { JSONObject(raw).optString("message", raw) }.getOrDefault(raw)
                    return@withContext CheckEtVerificationResult(
                        status = "failed",
                        summary = "check.et HTTP ${response.code}: ${errMsg.take(140)}"
                    )
                }

                val root = JSONObject(raw)
                val success = root.optBoolean("success", false)
                val exists = root.optBoolean("exists", false)
                val duplicate = root.optBoolean("duplicate", false)
                val data = root.optJSONObject("data")
                val receipt = data?.optJSONObject("receipt")
                val amount = receipt?.optDouble("amount")?.takeIf { !it.isNaN() }
                val currency = receipt?.optString("currency", "ETB") ?: "ETB"
                val payer = receipt?.optString("payer_name").orEmpty()
                val statusStr = receipt?.optString("status").orEmpty()

                when {
                    duplicate -> CheckEtVerificationResult(
                        status = "duplicate",
                        summary = "Duplicate receipt flagged by check.et (${method.displayName}).",
                        amountEtb = amount,
                        payerName = payer.ifBlank { null }
                    )
                    success && exists -> CheckEtVerificationResult(
                        status = "verified",
                        summary = buildString {
                            append("Verified via check.et · ")
                            if (amount != null) append("${"%.2f".format(amount)} $currency · ")
                            append(method.displayName)
                            if (payer.isNotBlank()) append(" ($payer)")
                            if (statusStr.isNotBlank()) append(" [$statusStr]")
                        },
                        amountEtb = amount,
                        payerName = payer.ifBlank { null }
                    )
                    else -> CheckEtVerificationResult(
                        status = "failed",
                        summary = root.optString("message").ifBlank {
                            "Receipt not found on ${method.displayName} via check.et."
                        }
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "check.et verification failed", e)
            CheckEtVerificationResult(
                status = "failed",
                summary = "check.et network error: ${e.localizedMessage ?: "Unable to reach api.check.et"}"
            )
        }
    }
}
