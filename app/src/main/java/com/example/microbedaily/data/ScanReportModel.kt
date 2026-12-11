package com.example.microbedaily.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

data class MicrobialBreakdown(
    val label: String,
    val percentage: Float,
    val color: Color
)

data class WeeklyTrend(
    val day: String,
    val loadPercentage: Int
)

data class ScanReport(
    val title: String,
    val zone: String, // e.g., "Kitchen", "Bedroom", "Bathroom", "Sofa", "Spoon", "Tub", etc.
    val riskLevel: String, // "Harmful", "Moderate", "Safe"
    val confidence: Int,
    val breakdown: List<MicrobialBreakdown>,
    val weeklyTrend: List<WeeklyTrend>,
    val possibleReasons: List<String>,
    val cleaningSuggestions: List<String>,
    val maintenancePlan: String,
    val realTimeSuggestions: List<String> = emptyList(),
    val environmentNature: String = "",
    val unhealthyMaterials: List<String> = emptyList(),
    val harmfulOrganisms: List<String> = emptyList(),
    val analysisSource: String = "Baseline Telemetry",
    val apiNotice: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

object ScanReportHolder {
    var currentReport: ScanReport? = null
    var sourceScreen: String = "Dashboard"
    var selectedZone: String = "Auto-Detect"
}

object ScanHistoryRepository {
    private const val PREF_NAME = "MicrobeDailyHistoryPrefs"
    private const val KEY_REPORTS_JSON = "saved_reports_json"

    private var sharedPreferences: SharedPreferences? = null
    private val reports = mutableStateListOf<ScanReport>()

    init {
        seedDefaultReports()
    }

    fun init(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            loadSavedReports()
        }
    }

    private fun seedDefaultReports() {
        if (reports.isNotEmpty()) return
        reports.add(
            ScanReport(
                title = "Refrigerator Seal Mold & Spores",
                zone = "Refrigerator",
                riskLevel = "Harmful",
                confidence = 96,
                breakdown = listOf(
                    MicrobialBreakdown("Mold & Spores (Aspergillus)", 45f, Color(0xFFEF5350)),
                    MicrobialBreakdown("Pathogenic Bacteria (E. coli)", 30f, Color(0xFFFFB74D)),
                    MicrobialBreakdown("Dust & Particulates", 15f, Color(0xFF29B6F6)),
                    MicrobialBreakdown("Sterile / Clean Zone", 10f, Color(0xFF10B981))
                ),
                weeklyTrend = listOf(
                    WeeklyTrend("Mon", 75), WeeklyTrend("Tue", 82), WeeklyTrend("Wed", 68),
                    WeeklyTrend("Thu", 90), WeeklyTrend("Fri", 55), WeeklyTrend("Sat", 40), WeeklyTrend("Sun", 25)
                ),
                possibleReasons = listOf(
                    "High moisture retention on rubber door seals",
                    "Infrequent deep cleaning of crisper drawers"
                ),
                cleaningSuggestions = listOf(
                    "Wipe rubber gaskets with 1:1 white vinegar solution",
                    "Scrub removable shelves with warm baking soda paste"
                ),
                maintenancePlan = "Perform monthly gasket sanitization and keep temperature between 3°C and 4°C.",
                realTimeSuggestions = listOf(
                    "Inspect dark crevices along the lower door gasket",
                    "Dry condensation pools immediately to halt spore germination"
                ),
                environmentNature = "Cold, high-humidity rubber gasket & sealed plastic compartment",
                unhealthyMaterials = listOf("Condensation moisture film", "Organic food residue"),
                harmfulOrganisms = listOf("Aspergillus mold spores", "E. coli", "Listeria monocytogenes"),
                analysisSource = "Sample Baseline"
            )
        )
        reports.add(
            ScanReport(
                title = "Kitchen Counter Foodborne Pathogens",
                zone = "Kitchen",
                riskLevel = "Harmful",
                confidence = 98,
                breakdown = listOf(
                    MicrobialBreakdown("Pathogenic Bacteria", 50f, Color(0xFFEF5350)),
                    MicrobialBreakdown("Organic Residue", 25f, Color(0xFFFFB74D)),
                    MicrobialBreakdown("Dust", 15f, Color(0xFF29B6F6)),
                    MicrobialBreakdown("Sanitized", 10f, Color(0xFF10B981))
                ),
                weeklyTrend = listOf(
                    WeeklyTrend("Mon", 60), WeeklyTrend("Tue", 70), WeeklyTrend("Wed", 85),
                    WeeklyTrend("Thu", 50), WeeklyTrend("Fri", 40), WeeklyTrend("Sat", 35), WeeklyTrend("Sun", 20)
                ),
                possibleReasons = listOf(
                    "Cross-contamination from raw meat preparation",
                    "Damp cleaning sponges harboring coliform bacteria"
                ),
                cleaningSuggestions = listOf(
                    "Sanitize countertops with food-safe disinfectant spray",
                    "Replace or microwave damp sponges weekly"
                ),
                maintenancePlan = "Sanitize food preparation surfaces before and after every meal prep.",
                realTimeSuggestions = listOf(
                    "Separate raw produce boards from countertop prep areas",
                    "Allow disinfectant 60s dwell time before wiping dry"
                ),
                environmentNature = "Food-preparation countertop & damp sponge contact zone",
                unhealthyMaterials = listOf("Raw protein residue", "Grease biofilm", "Stagnant water"),
                harmfulOrganisms = listOf("Salmonella enterica", "Escherichia coli", "Coliform bacteria"),
                analysisSource = "Sample Baseline"
            )
        )
        reports.add(
            ScanReport(
                title = "Bedroom Dust & Allergens",
                zone = "Bedroom",
                riskLevel = "Moderate",
                confidence = 89,
                breakdown = listOf(
                    MicrobialBreakdown("Dust Mites & Allergens", 60f, Color(0xFFFFB74D)),
                    MicrobialBreakdown("Pollen", 20f, Color(0xFF29B6F6)),
                    MicrobialBreakdown("Clean Air", 20f, Color(0xFF10B981))
                ),
                weeklyTrend = listOf(
                    WeeklyTrend("Mon", 45), WeeklyTrend("Tue", 50), WeeklyTrend("Wed", 40),
                    WeeklyTrend("Thu", 55), WeeklyTrend("Fri", 48), WeeklyTrend("Sat", 30), WeeklyTrend("Sun", 25)
                ),
                possibleReasons = listOf(
                    "Infrequent washing of bed linens",
                    "Carpet particulate accumulation"
                ),
                cleaningSuggestions = listOf(
                    "Wash bed linens in hot water (>60°C)",
                    "Vacuum carpets and upholstery with a HEPA filter"
                ),
                maintenancePlan = "Wash linens weekly and run air purifier daily.",
                realTimeSuggestions = listOf(
                    "Increase cross-ventilation for 15 minutes",
                    "Keep indoor relative humidity between 40% and 50%"
                ),
                environmentNature = "Porous textile bedding & soft upholstery fibers",
                unhealthyMaterials = listOf("Settled fine dust", "Skin dander", "Airborne pollen"),
                harmfulOrganisms = listOf("Dermatophagoides dust mites", "Mold allergens"),
                analysisSource = "Sample Baseline"
            )
        )
    }

    fun getAllReports(): List<ScanReport> = reports.toList()

    fun addReport(report: ScanReport) {
        if (!reports.any { it.title == report.title && it.zone == report.zone && it.timestampMillis == report.timestampMillis }) {
            reports.add(0, report)
            persistReports()
        }
    }

    fun removeReport(report: ScanReport) {
        if (reports.remove(report)) {
            persistReports()
        }
    }

    private fun persistReports() {
        val prefs = sharedPreferences ?: return
        val array = JSONArray()
        reports.take(40).forEach { report ->
            array.put(reportToJson(report))
        }
        prefs.edit().putString(KEY_REPORTS_JSON, array.toString()).apply()
    }

    private fun loadSavedReports() {
        val raw = sharedPreferences?.getString(KEY_REPORTS_JSON, null) ?: return
        try {
            val array = JSONArray(raw)
            val loaded = mutableListOf<ScanReport>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                loaded.add(jsonToReport(obj))
            }
            if (loaded.isNotEmpty()) {
                reports.clear()
                reports.addAll(loaded)
            }
        } catch (_: Exception) {
            // Keep seeded defaults if corrupted
        }
    }

    private fun reportToJson(report: ScanReport): JSONObject {
        return JSONObject().apply {
            put("title", report.title)
            put("zone", report.zone)
            put("riskLevel", report.riskLevel)
            put("confidence", report.confidence)
            put("maintenancePlan", report.maintenancePlan)
            put("analysisSource", report.analysisSource)
            put("apiNotice", report.apiNotice ?: JSONObject.NULL)
            put("timestampMillis", report.timestampMillis)
            put("breakdown", JSONArray().apply {
                report.breakdown.forEach { b ->
                    put(JSONObject().apply {
                        put("label", b.label)
                        put("percentage", b.percentage.toDouble())
                        put("color", b.color.toArgb())
                    })
                }
            })
            put("weeklyTrend", JSONArray().apply {
                report.weeklyTrend.forEach { t ->
                    put(JSONObject().apply {
                        put("day", t.day)
                        put("loadPercentage", t.loadPercentage)
                    })
                }
            })
            put("possibleReasons", JSONArray(report.possibleReasons))
            put("cleaningSuggestions", JSONArray(report.cleaningSuggestions))
            put("realTimeSuggestions", JSONArray(report.realTimeSuggestions))
            put("environmentNature", report.environmentNature)
            put("unhealthyMaterials", JSONArray(report.unhealthyMaterials))
            put("harmfulOrganisms", JSONArray(report.harmfulOrganisms))
        }
    }

    private fun jsonToReport(obj: JSONObject): ScanReport {
        val breakdown = mutableListOf<MicrobialBreakdown>()
        val bArr = obj.optJSONArray("breakdown")
        if (bArr != null) {
            for (i in 0 until bArr.length()) {
                val item = bArr.optJSONObject(i) ?: continue
                breakdown.add(
                    MicrobialBreakdown(
                        label = item.optString("label", "Unknown"),
                        percentage = item.optDouble("percentage", 25.0).toFloat(),
                        color = Color(item.optInt("color", Color(0xFF29B6F6).toArgb()))
                    )
                )
            }
        }
        val weekly = mutableListOf<WeeklyTrend>()
        val wArr = obj.optJSONArray("weeklyTrend")
        if (wArr != null) {
            for (i in 0 until wArr.length()) {
                val item = wArr.optJSONObject(i) ?: continue
                weekly.add(
                    WeeklyTrend(
                        day = item.optString("day", "Day"),
                        loadPercentage = item.optInt("loadPercentage", 30)
                    )
                )
            }
        }
        fun stringList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
        }
        return ScanReport(
            title = obj.optString("title", "Environmental Scan"),
            zone = obj.optString("zone", "General"),
            riskLevel = obj.optString("riskLevel", "Moderate"),
            confidence = obj.optInt("confidence", 85),
            breakdown = breakdown,
            weeklyTrend = weekly,
            possibleReasons = stringList("possibleReasons"),
            cleaningSuggestions = stringList("cleaningSuggestions"),
            maintenancePlan = obj.optString("maintenancePlan", ""),
            realTimeSuggestions = stringList("realTimeSuggestions"),
            environmentNature = obj.optString("environmentNature", ""),
            unhealthyMaterials = stringList("unhealthyMaterials"),
            harmfulOrganisms = stringList("harmfulOrganisms"),
            analysisSource = obj.optString("analysisSource", "Saved Scan"),
            apiNotice = obj.optString("apiNotice").takeIf { it.isNotBlank() && it != "null" },
            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
        )
    }
}
