package com.example.microbedaily.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.microbedaily.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

data class OpticalTelemetry(
    val avgBrightness: Int, // 0..255
    val darkSpotPercent: Int, // 0..100
    val glarePercent: Int, // 0..100

    val warmOrganicPercent: Int, // 0..100
    val lightingLabel: String,
    val instantTips: List<String>
)

data class LiveSuggestionResult(
    val isFromGemini: Boolean,
    val detectedZone: String,
    val environmentNature: String = "",
    val detectedOrganisms: List<String> = emptyList(),
    val riskHint: String,
    val suggestions: List<String>,
    val telemetry: OpticalTelemetry,
    val statusMessage: String? = null
)

sealed class ApiTestResult {
    data class Success(val modelUsed: String) : ApiTestResult()
    data class Failure(val message: String, val httpCode: Int? = null) : ApiTestResult()
}

object GeminiAiService {
    private const val TAG = "GeminiAiService"
    private const val PREF_NAME = "MicrobeDailyAiPrefs"
    private const val KEY_API_KEY = "gemini_api_key"
    private const val KEY_LIVE_ASSIST = "live_assist_enabled"

    private const val DEFAULT_USER_KEY = ""
    private val modelFallbackChain = listOf(
        "gemini-3.5-flash-lite",
        "gemini-flash-lite-latest",
        "gemini-flash-latest",
        "gemini-3.5-flash"
    )

    private var sharedPreferences: SharedPreferences? = null

    var apiKey: String by mutableStateOf("")
        private set

    var liveAssistEnabled: Boolean by mutableStateOf(true)
        private set

    var lastApiStatus: String by mutableStateOf("API key configured")
        private set

    var isApiConnected: Boolean by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val buildKey = BuildConfig.GEMINI_API_KEY
            apiKey = if (buildKey.isNotBlank()) buildKey.trim() else DEFAULT_USER_KEY
            liveAssistEnabled = sharedPreferences?.getBoolean(KEY_LIVE_ASSIST, true) ?: true
            refreshStatusLabel()
        }
    }

    fun updateApiKey(newKey: String) {
        val cleaned = newKey.trim()
        apiKey = cleaned
        sharedPreferences?.edit()?.putString(KEY_API_KEY, cleaned)?.apply()
        isApiConnected = false
        refreshStatusLabel()
    }

    fun setLiveAssist(enabled: Boolean) {
        liveAssistEnabled = enabled
        sharedPreferences?.edit()?.putBoolean(KEY_LIVE_ASSIST, enabled)?.apply()
    }

    fun hasValidKeyFormat(key: String = apiKey): Boolean {
        val trimmed = key.trim()
        return trimmed.isNotBlank() && (
            (trimmed.startsWith("AIza") && trimmed.length >= 30) ||
                (trimmed.startsWith("AQ.") && trimmed.length >= 30) ||
                trimmed.startsWith("ya29.")
            )
    }

    private fun refreshStatusLabel() {
        lastApiStatus = when {
            apiKey.isBlank() -> "Gemini API key required for live AI vision"
            !hasValidKeyFormat(apiKey) -> "Custom key set (tap Verify to test)"
            else -> "API key configured (ready for live Gemini Vision)"
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    suspend fun testApiKey(candidateKey: String = apiKey): ApiTestResult = withContext(Dispatchers.IO) {
        val key = candidateKey.trim()
        if (key.isBlank()) {
            return@withContext ApiTestResult.Failure("API key cannot be empty.")
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", "Respond with OK") })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("maxOutputTokens", 16)
            })
        }

        var lastFailure = ApiTestResult.Failure("Unable to reach Gemini API.")
        for (model in modelFallbackChain) {
            val result = executeGeminiPost(model, key, payload, timeoutMs = 12000)
            if (result.isSuccess) {
                isApiConnected = true
                lastApiStatus = "Connected ($model)"
                return@withContext ApiTestResult.Success(model)
            } else {
                val err = result.exceptionOrNull() as? GeminiHttpException
                if (err != null) {
                    lastFailure = ApiTestResult.Failure(err.friendlyMessage, err.code)
                    if (err.code != 404) {
                        isApiConnected = false
                        lastApiStatus = err.friendlyMessage
                        return@withContext lastFailure
                    }
                } else {
                    lastFailure = ApiTestResult.Failure(result.exceptionOrNull()?.message ?: "Network error")
                    isApiConnected = false
                    lastApiStatus = lastFailure.message
                    return@withContext lastFailure
                }
            }
        }
        isApiConnected = false
        lastApiStatus = lastFailure.message
        return@withContext lastFailure
    }

    suspend fun fetchLiveSuggestions(bitmap: Bitmap, zone: String): LiveSuggestionResult = withContext(Dispatchers.Default) {
        val telemetry = analyzeOpticalTelemetry(bitmap)
        val trimmedKey = apiKey.trim()

        if (!liveAssistEnabled || trimmedKey.isBlank()) {
            return@withContext LiveSuggestionResult(
                isFromGemini = false,
                detectedZone = if (zone == "Auto-Detect") "Optical Preview" else zone,
                environmentNature = "",
                detectedOrganisms = emptyList(),
                riskHint = riskHintFromTelemetry(telemetry),
                suggestions = telemetry.instantTips,
                telemetry = telemetry,
                statusMessage = if (trimmedKey.isBlank()) "AI vision unavailable" else null
            )
        }

        return@withContext withContext(Dispatchers.IO) {
            val base64 = encodeBitmapJpeg(bitmap, maxDimension = 512, quality = 70)
            val zoneHint = if (zone == "Auto-Detect") {
                "Detect the exact area, furniture, or object directly from the image — do NOT guess."
            } else {
                "Optional hint: $zone — always identify the actual object or area visible in the image (e.g. blanket, sofa, spoon, tub, kitchen, bedroom)."
            }
            val prompt = """
                You are MicrobeDaily real-time environmental & microbiology vision AI.
                $zoneHint
                Step 1: Identify the exact area, furniture, fixture, or object visible (e.g., Blanket, Bed, Sofa, Spoon, Tub, Kitchen, Bedroom, Bathroom, Refrigerator, Table, etc.) and describe its environment/material nature.
                Step 2: Scan for unhealthy materials (grease, dust, soap scum, moisture, food film) and harmful organisms / possible microorganisms likely or visible on that surface.
                Return ONLY valid JSON:
                {
                  "detectedArea": "Exact area or object name",
                  "environmentNature": "Short material & environment nature (max 10 words)",
                  "detectedOrganisms": ["microbe or unhealthy material 1", "microbe or unhealthy material 2"],
                  "riskHint": "Safe|Moderate|Harmful",
                  "suggestions": ["short actionable tip 1 (max 12 words)", "short actionable tip 2 (max 12 words)"]
                }
            """.trimIndent()

            val payload = buildVisionPayload(prompt, base64, maxTokens = 320, temperature = 0.25)
            var lastErr: String? = null
            for (model in modelFallbackChain) {
                val res = executeGeminiPost(model, trimmedKey, payload, timeoutMs = 15000)
                if (res.isSuccess) {
                    val rawText = res.getOrNull().orEmpty()
                    val parsed = parseLiveSuggestionJson(rawText, zone, telemetry)
                    if (parsed != null) {
                        isApiConnected = true
                        lastApiStatus = "Live AI Active ($model)"
                        return@withContext parsed
                    }
                } else {
                    val ex = res.exceptionOrNull() as? GeminiHttpException
                    lastErr = ex?.friendlyMessage ?: res.exceptionOrNull()?.message
                    if (ex?.code != 404) break
                }
            }

            isApiConnected = false
            if (!lastErr.isNullOrBlank()) {
                lastApiStatus = lastErr
            }
            LiveSuggestionResult(
                isFromGemini = false,
                detectedZone = if (zone == "Auto-Detect") "Optical Preview" else zone,
                environmentNature = "",
                detectedOrganisms = emptyList(),
                riskHint = riskHintFromTelemetry(telemetry),
                suggestions = telemetry.instantTips,
                telemetry = telemetry,
                statusMessage = lastErr
            )
        }
    }

    suspend fun analyzeEnvironment(bitmap: Bitmap, zone: String): ScanReport = withContext(Dispatchers.Default) {
        val telemetry = analyzeOpticalTelemetry(bitmap)
        val trimmedKey = apiKey.trim()

        if (trimmedKey.isBlank()) {
            return@withContext buildOfflineScanReport(bitmap, zone)
        }

        return@withContext withContext(Dispatchers.IO) {
            val base64Image = encodeBitmapJpeg(bitmap, maxDimension = 800, quality = 78)
            val zoneGuidance = if (zone == "Auto-Detect" || zone == "Objects") {
                "Identify the exact area, furniture, fixture, fabric, or object visible in the image (e.g., Blanket, Sofa, Bed, Spoon, Tub, Kitchen, Bedroom, Bathroom, Refrigerator, Cutting Board, etc.)."
            } else {
                "User selected \"$zone\" as an optional hint, but you MUST report what you actually see in the image (for example, if the image shows a blanket, report Blanket, NOT $zone)."
            }
            val promptText = """
                You are MicrobeDaily, an environmental hygiene & microbiology vision inspector.
                $zoneGuidance
                First, detect the exact Area/Object visible and describe the nature of the environment and surface material (e.g., woven cotton/fleece blanket, porous fabric upholstery, stainless steel utensil, damp ceramic bathtub, kitchen countertop).
                Second, scan for unhealthy materials (grease, dust, pet dander, soap scum, stagnant moisture, food residue, rust) and identify harmful organisms and possible microorganisms specific to that detected area and material.
                Third, provide material-safe cleaning suggestions and a maintenance plan.
                Return ONLY a valid JSON object matching this exact structure:
                {
                  "title": "Concise 4-7 word finding headline",
                  "detectedArea": "Exact area or object detected (e.g., Blanket, Sofa, Spoon, Tub, Kitchen, Bedroom, Bathroom)",
                  "environmentNature": "1 sentence describing the environment & material nature",
                  "unhealthyMaterials": ["unhealthy material/residue 1", "unhealthy material/residue 2"],
                  "harmfulOrganisms": ["microorganism or harmful organism 1", "microorganism or harmful organism 2", "microorganism 3"],
                  "riskLevel": "Safe|Moderate|Harmful",
                  "confidence": 85,
                  "breakdown": [
                    {"label": "Mold & Spores", "percentage": 30, "category": "pathogen"},
                    {"label": "Organic Residue & Biofilm", "percentage": 25, "category": "organic"},
                    {"label": "Dust & Particulates", "percentage": 20, "category": "dust"},
                    {"label": "Clean / Sanitized Surface", "percentage": 25, "category": "clean"}
                  ],
                  "realTimeSuggestions": ["immediate suggestion 1", "immediate suggestion 2", "immediate suggestion 3"],
                  "possibleReasons": ["visual root cause 1", "visual root cause 2", "visual root cause 3"],
                  "cleaningSuggestions": ["material-safe cleaning step 1", "material-safe cleaning step 2", "material-safe cleaning step 3"],
                  "maintenancePlan": "1-2 sentence preventive maintenance schedule tailored to this area and material."
                }
                Ensure confidence is an integer 50..99, maintenancePlan is a single string, and breakdown is an array of positive percentages summing to 100.
            """.trimIndent()

            val payload = buildVisionPayload(promptText, base64Image, maxTokens = 2048, temperature = 0.25)
            var apiErrorMessage: String? = null

            for (model in modelFallbackChain) {
                val result = executeGeminiPost(model, trimmedKey, payload, timeoutMs = 35000)
                if (result.isSuccess) {
                    val aiText = result.getOrNull().orEmpty()
                    val parsed = parseGeminiReportJson(aiText, zone, model, telemetry)
                    if (parsed != null) {
                        isApiConnected = true
                        lastApiStatus = "Connected ($model)"
                        return@withContext parsed
                    }
                    apiErrorMessage = "Unexpected AI format"
                } else {
                    val err = result.exceptionOrNull() as? GeminiHttpException
                    apiErrorMessage = err?.friendlyMessage ?: (result.exceptionOrNull()?.message ?: "Connection failed")
                    Log.e(TAG, "Gemini API error ($model): $apiErrorMessage")
                    if (err?.code != 404) break
                }
            }

            isApiConnected = false
            lastApiStatus = apiErrorMessage ?: "Offline optical mode"
            buildOfflineScanReport(bitmap, zone)
        }
    }

    private fun buildVisionPayload(
        prompt: String,
        base64Jpeg: String,
        maxTokens: Int,
        temperature: Double
    ): JSONObject {
        return JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64Jpeg)
                            })
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", temperature)
                put("maxOutputTokens", maxTokens)
                put("responseMimeType", "application/json")
            })
        }
    }

    private class GeminiHttpException(val code: Int, val friendlyMessage: String) : Exception(friendlyMessage)

    private fun executeGeminiPost(
        model: String,
        key: String,
        payload: JSONObject,
        timeoutMs: Int
    ): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Content-Type", "application/json")
                if (key.startsWith("ya29.")) {
                    setRequestProperty("Authorization", "Bearer $key")
                } else {
                    setRequestProperty("x-goog-api-key", key)
                }
                doOutput = true
            }

            connection.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            if (code in 200..299) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(responseText)
                val candidates = jsonResponse.optJSONArray("candidates")
                val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                var text = ""
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        if (!part.optBoolean("thought", false)) {
                            val candidateText = part.optString("text", "")
                            if (candidateText.isNotBlank()) {
                                text = candidateText
                                break
                            }
                        }
                    }
                    if (text.isBlank() && parts.length() > 0) {
                        text = parts.optJSONObject(parts.length() - 1)?.optString("text", "") ?: ""
                    }
                }
                if (text.isBlank()) {
                    Result.failure(GeminiHttpException(code, "Gemini returned an empty response."))
                } else {
                    Result.success(text)
                }
            } else {
                val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val detail = extractGoogleErrorMessage(errorBody)
                val friendly = when (code) {
                    400 -> "Invalid request or API key ($detail)"
                    401 -> "API key unauthorized or expired ($detail)"
                    403 -> "API key forbidden / Gemini API not enabled ($detail)"
                    404 -> "Model $model not found ($detail)"
                    429 -> "Gemini API quota exceeded — try again shortly"
                    else -> "Gemini HTTP $code: $detail"
                }
                Result.failure(GeminiHttpException(code, friendly))
            }
        } catch (e: SecurityException) {
            Result.failure(Exception("Missing network permission: ${e.message}", e))
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage ?: e.javaClass.simpleName}", e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractGoogleErrorMessage(errorBody: String): String {
        return try {
            val errObj = JSONObject(errorBody).optJSONObject("error")
            errObj?.optString("message")?.take(120)?.ifBlank { "check key" } ?: "check key"
        } catch (_: Exception) {
            errorBody.take(100).ifBlank { "unknown error" }
        }
    }

    internal fun parseLiveSuggestionJson(
        rawText: String,
        requestedZone: String,
        telemetry: OpticalTelemetry
    ): LiveSuggestionResult? {
        return try {
            val json = JSONObject(stripMarkdownFences(rawText))
            val detectedZone = json.optString("detectedArea", "")
                .ifBlank { json.optString("detectedZone", "") }
                .ifBlank {
                    if (requestedZone == "Auto-Detect") "General Surface" else requestedZone
                }
            val environmentNature = json.optString("environmentNature", "")
                .ifBlank { inferMaterialNature(detectedZone) }
            val detectedOrganisms = jsonArrayToList(json.optJSONArray("detectedOrganisms"))
                .ifEmpty { inferOrganismsForZone(detectedZone) }
            val riskHint = normalizeRiskLevel(json.optString("riskHint", "Moderate"))
            val suggestions = jsonArrayToList(json.optJSONArray("suggestions"))
                .ifEmpty { telemetry.instantTips }
            LiveSuggestionResult(
                isFromGemini = true,
                detectedZone = detectedZone,
                environmentNature = environmentNature,
                detectedOrganisms = detectedOrganisms.take(4),
                riskHint = riskHint,
                suggestions = suggestions.take(3),
                telemetry = telemetry,
                statusMessage = "Live Gemini AI active"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse live suggestion JSON: ${e.message}")
            null
        }
    }

    internal fun parseGeminiReportJson(
        rawText: String,
        requestedZone: String,
        modelName: String,
        telemetry: OpticalTelemetry
    ): ScanReport? {
        return try {
            val json = JSONObject(stripMarkdownFences(rawText))
            val aiDetected = json.optString("detectedArea", "")
                .ifBlank { json.optString("detectedZone", "") }
            val zone = aiDetected.ifBlank {
                if (requestedZone == "Auto-Detect") classifyZoneFromTelemetry(telemetry) else requestedZone
            }
            val environmentNature = json.optString("environmentNature", "")
                .ifBlank { inferMaterialNature(zone) }
            val unhealthyMaterials = jsonArrayToList(json.optJSONArray("unhealthyMaterials"))
                .ifEmpty { listOf("Surface dust & trace organic film") }
            val harmfulOrganisms = jsonArrayToList(json.optJSONArray("harmfulOrganisms"))
                .ifEmpty { inferOrganismsForZone(zone) }
            val title = json.optString("title", "Gemini AI Inspection: $zone").ifBlank { "Gemini AI Inspection: $zone" }
            val riskLevel = normalizeRiskLevel(json.optString("riskLevel", "Moderate"))
            val rawConf = json.optDouble("confidence", 88.0)
            val confidence = (if (rawConf in 0.0..1.0) rawConf * 100.0 else rawConf).roundToInt().coerceIn(50, 99)

            val rawBreakdown = mutableListOf<MicrobialBreakdown>()
            val bArr = json.optJSONArray("breakdown")
            if (bArr != null) {
                for (i in 0 until bArr.length()) {
                    val item = bArr.optJSONObject(i) ?: continue
                    val label = item.optString("label", "Microbial Factor").ifBlank { "Microbial Factor" }
                    val pct = item.optDouble("percentage", 0.0).toFloat().coerceAtLeast(1f)
                    val category = item.optString("category", "").lowercase()
                    val color = when {
                        category.contains("pathogen") || category.contains("mold") -> Color(0xFFEF5350)
                        category.contains("organic") || category.contains("biofilm") -> Color(0xFFFFB74D)
                        category.contains("dust") || category.contains("particulate") -> Color(0xFF29B6F6)
                        category.contains("clean") || category.contains("sanitized") -> Color(0xFF10B981)
                        i == 0 -> Color(0xFFEF5350)
                        i == 1 -> Color(0xFFFFB74D)
                        i == 2 -> Color(0xFF29B6F6)
                        else -> Color(0xFF10B981)
                    }
                    rawBreakdown.add(MicrobialBreakdown(label, pct, color))
                }
            }

            val breakdown = if (rawBreakdown.isNotEmpty()) {
                normalizeBreakdown(rawBreakdown)
            } else {
                buildOpticalFallbackReport(zone, telemetry, null).breakdown
            }
            val realTimeSuggestions = jsonArrayToList(json.optJSONArray("realTimeSuggestions"))
                .ifEmpty { telemetry.instantTips }
            val possibleReasons = jsonArrayToList(json.optJSONArray("possibleReasons"))
                .ifEmpty { listOf("Surface exposure and ambient humidity variance in $zone") }
            val cleaningSuggestions = jsonArrayToList(json.optJSONArray("cleaningSuggestions"))
                .ifEmpty { listOf("Wipe surface with targeted disinfectant and dry thoroughly") }
            val maintenancePlanArr = json.optJSONArray("maintenancePlan")
            val maintenancePlan = when {
                maintenancePlanArr != null && maintenancePlanArr.length() > 0 ->
                    jsonArrayToList(maintenancePlanArr).joinToString(" ")
                else -> json.optString(
                    "maintenancePlan",
                    "Inspect and sanitize $zone twice weekly while maintaining good ventilation."
                )
            }.ifBlank {
                "Inspect and sanitize $zone twice weekly while maintaining good ventilation."
            }

            val riskLoad = when (riskLevel) {
                "Harmful" -> 76
                "Moderate" -> 48
                else -> 22
            }

            ScanReport(
                title = title,
                zone = zone,
                riskLevel = riskLevel,
                confidence = confidence,
                breakdown = breakdown,
                weeklyTrend = buildTrendFromLoad(riskLoad),
                possibleReasons = possibleReasons,
                cleaningSuggestions = cleaningSuggestions,
                maintenancePlan = maintenancePlan,
                realTimeSuggestions = realTimeSuggestions,
                environmentNature = environmentNature,
                unhealthyMaterials = unhealthyMaterials,
                harmfulOrganisms = harmfulOrganisms,
                analysisSource = "Gemini AI ($modelName)",
                apiNotice = null
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse Gemini report JSON: ${e.message}")
            null
        }
    }

    internal fun analyzeOpticalTelemetry(bitmap: Bitmap): OpticalTelemetry {
        val sample = Bitmap.createScaledBitmap(bitmap, 72, 72, true)
        val total = sample.width * sample.height
        val pixels = IntArray(total)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        if (sample !== bitmap) {
            sample.recycle()
        }

        var sumLum = 0L
        var darkCount = 0
        var glareCount = 0
        var warmOrganicCount = 0

        for (px in pixels) {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val lum = (299 * r + 587 * g + 114 * b) / 1000
            sumLum += lum
            if (lum < 52) darkCount++
            if (lum > 228 && max(max(r, g), b) - minOf(r, g, b) < 24) glareCount++
            if (r > g + 14 && g >= b && lum in 45..195) warmOrganicCount++
        }

        val avgLum = (sumLum / total).toInt().coerceIn(0, 255)
        val darkPct = ((darkCount * 100f) / total).roundToInt().coerceIn(0, 100)
        val glarePct = ((glareCount * 100f) / total).roundToInt().coerceIn(0, 100)
        val warmPct = ((warmOrganicCount * 100f) / total).roundToInt().coerceIn(0, 100)

        val lightingLabel = when {
            avgLum < 55 -> "Low Light"
            avgLum > 205 -> "High Exposure"
            else -> "Optimal Light"
        }

        val tips = mutableListOf<String>()
        if (avgLum < 55) {
            tips.add("Low lighting ($avgLum/255) — tap Flash for clearer mold & residue detection")
        }
        if (darkPct >= 28) {
            tips.add("Dark pockets ($darkPct%) detected — inspect seals & crevices for spore buildup")
        }
        if (glarePct >= 14) {
            tips.add("Moisture sheen ($glarePct%) visible — dry damp films to prevent biofilm growth")
        }
        if (warmPct >= 18) {
            tips.add("Organic/amber tint ($warmPct%) — wipe potential food or grease residue")
        }
        if (tips.isEmpty()) {
            tips.add("Surface illumination looks balanced — hold steady and capture for full breakdown")
            tips.add("Keep target surface 15–30 cm from lens for sharpest texture clarity")
        }

        return OpticalTelemetry(
            avgBrightness = avgLum,
            darkSpotPercent = darkPct,
            glarePercent = glarePct,
            warmOrganicPercent = warmPct,
            lightingLabel = lightingLabel,
            instantTips = tips.take(3)
        )
    }

    fun buildOfflineScanReport(bitmap: Bitmap, zoneHint: String): ScanReport {
        val telemetry = analyzeOpticalTelemetry(bitmap)
        val safeZone = if (zoneHint == "Auto-Detect" || zoneHint == "Objects") "Scanned Surface" else zoneHint
        return buildOpticalFallbackReport(
            zone = safeZone,
            telemetry = telemetry,
            apiNotice = null
        )
    }

    internal fun buildOpticalFallbackReport(
        zone: String,
        telemetry: OpticalTelemetry,
        apiNotice: String?
    ): ScanReport {
        val pathogenScore = (14f + telemetry.darkSpotPercent * 0.65f + telemetry.glarePercent * 0.45f)
            .coerceIn(10f, 58f)
        val organicScore = (10f + telemetry.warmOrganicPercent * 0.7f)
            .coerceIn(8f, 35f)
        val dustScore = (12f + (100 - telemetry.avgBrightness * 100 / 255) * 0.15f)
            .coerceIn(8f, 26f)
        val cleanScore = (100f - pathogenScore - organicScore - dustScore).coerceAtLeast(10f)

        val (primaryLabel, primaryColor) = when (zone) {
            "Refrigerator" -> "Mold & Cold-Chain Spores" to Color(0xFFEF5350)
            "Kitchen" -> "Surface Pathogens & Residue" to Color(0xFFEF5350)
            "Bathroom" -> "Damp Mildew & Biofilm" to Color(0xFFEF5350)
            "Bedroom" -> "Dust Mites & Allergens" to Color(0xFFFFB74D)
            else -> "Airborne & Surface Particulates" to Color(0xFFFFB74D)
        }

        val breakdown = normalizeBreakdown(
            listOf(
                MicrobialBreakdown(primaryLabel, pathogenScore, primaryColor),
                MicrobialBreakdown("Organic Residue & Biofilm", organicScore, Color(0xFFFFB74D)),
                MicrobialBreakdown("Fine Dust & Micro-particulates", dustScore, Color(0xFF29B6F6)),
                MicrobialBreakdown("Sanitized / Clean Surface", cleanScore, Color(0xFF10B981))
            )
        )

        val combinedRisk = pathogenScore + organicScore * 0.5f
        val riskLevel = when {
            combinedRisk >= 48f -> "Harmful"
            combinedRisk >= 28f -> "Moderate"
            else -> "Safe"
        }

        val confidence = (74 + (if (telemetry.avgBrightness in 55..205) 9 else 0) + (telemetry.darkSpotPercent / 10))
            .coerceIn(68, 92)

        val possibleReasons = listOf(
            "Optical scan recorded ${telemetry.darkSpotPercent}% shadowed crevices and ${telemetry.glarePercent}% moisture reflectance in $zone",
            "Warm organic hue (${telemetry.warmOrganicPercent}%) suggests potential surface residue accumulation",
            "Localized micro-humidity or reduced airflow around the scanned surface"
        )

        val cleaningSuggestions = when (zone) {
            "Refrigerator" -> listOf(
                "Wipe gaskets and shelves with 1:1 white vinegar & warm water",
                "Dry condensation moisture completely with a clean microfiber cloth",
                "Discard expired produce and sanitize crisper bins"
            )
            "Kitchen" -> listOf(
                "Spray food-safe disinfectant and allow 60 seconds contact time",
                "Degrease warm/organic patches before sanitizing",
                "Replace damp sponges or dishcloths with fresh sanitized ones"
            )
            "Bedroom" -> listOf(
                "Vacuum soft surfaces and corners with a HEPA-filtered vacuum",
                "Launder bedding at 60°C to eliminate dust mites",
                "Ventilate room to keep relative humidity under 50%"
            )
            else -> listOf(
                "Wipe high-touch surfaces with antimicrobial microfiber cloth",
                "Reduce standing moisture and increase cross-ventilation",
                "Schedule a targeted deep clean for dark corners"
            )
        }

        return ScanReport(
            title = "Optical Scan: $zone Surface Profile",
            zone = zone,
            riskLevel = riskLevel,
            confidence = confidence,
            breakdown = breakdown,
            weeklyTrend = buildTrendFromLoad(combinedRisk.roundToInt().coerceIn(15, 90)),
            possibleReasons = possibleReasons,
            cleaningSuggestions = cleaningSuggestions,
            maintenancePlan = "On-device optical telemetry recommends routine sanitization every 3–4 days in $zone.",
            realTimeSuggestions = telemetry.instantTips,
            environmentNature = inferMaterialNature(zone),
            unhealthyMaterials = listOf(
                if (telemetry.glarePercent >= 12) "Surface moisture film" else "Settled micro-dust",
                if (telemetry.warmOrganicPercent >= 15) "Organic residue" else "Shadowed crevice buildup"
            ),
            harmfulOrganisms = inferOrganismsForZone(zone),
            analysisSource = "On-Device Optical Scan",
            apiNotice = null
        )
    }

    private fun encodeBitmapJpeg(bitmap: Bitmap, maxDimension: Int, quality: Int): String {
        val w = bitmap.width
        val h = bitmap.height
        val scale = if (max(w, h) > maxDimension) maxDimension.toFloat() / max(w, h).toFloat() else 1f
        val targetBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (w * scale).roundToInt().coerceAtLeast(1),
                (h * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        val out = ByteArrayOutputStream()
        targetBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (targetBitmap !== bitmap) {
            targetBitmap.recycle()
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun classifyZoneFromTelemetry(telemetry: OpticalTelemetry): String {
        return "Unidentified Surface"
    }

    private fun riskHintFromTelemetry(telemetry: OpticalTelemetry): String {
        val score = telemetry.darkSpotPercent * 0.6f + telemetry.glarePercent * 0.4f + telemetry.warmOrganicPercent * 0.4f
        return when {
            score >= 34f -> "Harmful"
            score >= 18f -> "Moderate"
            else -> "Safe"
        }
    }

    private fun normalizeRiskLevel(raw: String): String {
        return when (raw.trim().lowercase()) {
            "harmful", "high", "critical" -> "Harmful"
            "safe", "low", "clean" -> "Safe"
            else -> "Moderate"
        }
    }

    private fun normalizeBreakdown(items: List<MicrobialBreakdown>): List<MicrobialBreakdown> {
        if (items.isEmpty()) {
            return listOf(MicrobialBreakdown("Clean / Unknown", 100f, Color(0xFF10B981)))
        }
        val total = items.sumOf { it.percentage.toDouble() }.toFloat().coerceAtLeast(1f)
        return items.map { item ->
            val pct = ((item.percentage / total) * 100f).coerceAtLeast(1f)
            item.copy(percentage = pct)
        }
    }

    private fun buildTrendFromLoad(currentLoad: Int): List<WeeklyTrend> {
        val load = currentLoad.coerceIn(15, 92)
        return listOf(
            WeeklyTrend("Mon", (load + 10).coerceAtMost(95)),
            WeeklyTrend("Tue", (load + 6).coerceAtMost(92)),
            WeeklyTrend("Wed", load),
            WeeklyTrend("Thu", (load - 6).coerceAtLeast(14)),
            WeeklyTrend("Fri", (load - 12).coerceAtLeast(12)),
            WeeklyTrend("Sat", (load - 18).coerceAtLeast(10)),
            WeeklyTrend("Sun", (load - 22).coerceAtLeast(10))
        )
    }

    private fun stripMarkdownFences(text: String): String {
        val trimmed = text.trim()
        if (trimmed.startsWith("```")) {
            val firstNewline = trimmed.indexOf('\n')
            val lastFence = trimmed.lastIndexOf("```")
            if (firstNewline != -1 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim()
            }
        }
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        return if (firstBrace != -1 && lastBrace > firstBrace) {
            trimmed.substring(firstBrace, lastBrace + 1)
        } else {
            trimmed
        }
    }

    private fun inferMaterialNature(zone: String): String {
        val z = zone.lowercase()
        return when {
            z.contains("sofa") || z.contains("couch") || z.contains("bed") -> "Porous woven textile & cushion fiber surface"
            z.contains("spoon") || z.contains("utensil") || z.contains("fork") -> "Non-porous food-contact metal or utensil surface"
            z.contains("tub") || z.contains("bath") || z.contains("sink") -> "Damp glazed ceramic & silicone grout wet zone"
            z.contains("fridge") || z.contains("refrigerator") -> "Cold sealed plastic shelf & rubber gasket zone"
            z.contains("kitchen") || z.contains("counter") -> "Food-preparation laminate, stone, or steel surface"
            else -> "Indoor household surface exposed to ambient particulates"
        }
    }

    private fun inferOrganismsForZone(zone: String): List<String> {
        val z = zone.lowercase()
        return when {
            z.contains("sofa") || z.contains("bed") -> listOf("Dust mites", "Skin flora (Staphylococcus)", "Allergen spores")
            z.contains("spoon") || z.contains("utensil") -> listOf("Foodborne bacteria (E. coli)", "Oral streptococci", "Organic biofilm")
            z.contains("tub") || z.contains("bath") || z.contains("sink") -> listOf("Pseudomonas biofilm", "Black mold (Cladosporium)", "Mildew")
            z.contains("fridge") || z.contains("refrigerator") -> listOf("Aspergillus mold spores", "Listeria", "E. coli")
            z.contains("kitchen") || z.contains("counter") -> listOf("Salmonella", "E. coli", "Yeast & organic biofilm")
            else -> listOf("Surface bacteria", "Dust particulates", "Airborne fungal spores")
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i -> arr.optString(i, "").trim() }.filter { it.isNotBlank() }
    }
}
