package com.example.microbedaily

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.microbedaily.data.GeminiAiService
import com.example.microbedaily.data.OpticalTelemetry
import com.example.microbedaily.data.ScanHistoryRepository
import com.example.microbedaily.data.User
import com.example.microbedaily.data.UserSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GeminiIntegrationTest {
    @Test
    fun parseGeminiReportJson_parsesAreaMaterialOrganismsAndGuardsZeroWeights() {
        val raw = """
            ```json
            {
              "title": "Fabric Sofa Dust & Microbes",
              "detectedArea": "Sofa",
              "environmentNature": "Porous woven fabric upholstery in a living room",
              "unhealthyMaterials": ["Settled fine dust", "Pet dander"],
              "harmfulOrganisms": ["Dust mites", "Staphylococcus skin flora"],
              "riskLevel": "Moderate",
              "confidence": 93,
              "breakdown": [
                {"label": "Dust Mites", "percentage": 55, "category": "pathogen"},
                {"label": "Organic Dander", "percentage": 35, "category": "organic"},
                {"label": "Clean", "percentage": 0, "category": "clean"}
              ],
              "realTimeSuggestions": ["Vacuum crevices with HEPA nozzle", "Air out cushion covers"],
              "possibleReasons": ["Trapped lint and body oils"],
              "cleaningSuggestions": ["Steam clean upholstery gently"],
              "maintenancePlan": "Vacuum weekly with upholstery brush."
            }
            ```
        """.trimIndent()

        val telemetry = OpticalTelemetry(120, 15, 10, 12, "Optimal Light", listOf("Hold steady"))
        val report = GeminiAiService.parseGeminiReportJson(raw, "Kitchen", "gemini-3.5-flash-lite", telemetry)

        assertNotNull(report)
        report!!
        assertEquals("Fabric Sofa Dust & Microbes", report.title)
        assertEquals("Sofa", report.zone)
        assertEquals("Porous woven fabric upholstery in a living room", report.environmentNature)
        assertEquals(listOf("Settled fine dust", "Pet dander"), report.unhealthyMaterials)
        assertEquals(listOf("Dust mites", "Staphylococcus skin flora"), report.harmfulOrganisms)
        assertEquals("Moderate", report.riskLevel)
        assertEquals(93, report.confidence)
        assertEquals("Gemini AI (gemini-3.5-flash-lite)", report.analysisSource)
        assertEquals(2, report.realTimeSuggestions.size)
        assertTrue(report.breakdown.all { it.percentage >= 1f })
    }

    @Test
    fun parseLiveSuggestionJson_extractsObjectMaterialAndOrganisms() {
        val raw = """
            {
              "detectedArea": "Stainless Steel Spoon",
              "environmentNature": "Non-porous food-contact metal utensil",
              "detectedOrganisms": ["Food oil film", "E. coli"],
              "riskHint": "Moderate",
              "suggestions": ["Wash with hot soapy water", "Dry thoroughly before storing"]
            }
        """.trimIndent()
        val telemetry = OpticalTelemetry(140, 8, 22, 10, "Optimal Light", listOf("Hold steady"))
        val live = GeminiAiService.parseLiveSuggestionJson(raw, "Auto-Detect", telemetry)
        assertNotNull(live)
        live!!
        assertEquals("Stainless Steel Spoon", live.detectedZone)
        assertEquals("Non-porous food-contact metal utensil", live.environmentNature)
        assertEquals(listOf("Food oil film", "E. coli"), live.detectedOrganisms)
        assertEquals("Moderate", live.riskHint)
    }

    @Test
    fun opticalTelemetry_analyzesRealBitmapPixels() {
        val darkBitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(20, 20, 20))
        }
        val telemetry = GeminiAiService.analyzeOpticalTelemetry(darkBitmap)
        assertTrue(telemetry.avgBrightness < 40)
        assertTrue(telemetry.darkSpotPercent > 90)
        assertTrue(telemetry.instantTips.isNotEmpty())
        darkBitmap.recycle()
    }

    @Test
    fun analyzeEnvironment_doesNotFakeRefrigeratorWhenApiUnavailable() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        GeminiAiService.init(context)
        val originalKey = GeminiAiService.apiKey
        GeminiAiService.updateApiKey("")
        val darkBitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.rgb(20, 20, 20))
        }
        val report = GeminiAiService.analyzeEnvironment(darkBitmap, "Auto-Detect")
        assertNotEquals("Refrigerator", report.zone)
        assertEquals("Scanned Surface", report.zone)
        assertTrue(report.realTimeSuggestions.isNotEmpty())
        darkBitmap.recycle()
        GeminiAiService.updateApiKey(originalKey)
    }

    @Test
    fun scanHistoryRepository_initializesAndPersists() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ScanHistoryRepository.init(context)
        assertTrue(ScanHistoryRepository.getAllReports().isNotEmpty())
    }

    @Test
    fun userSession_supportsAutoLoginSignupAndGuestFlow() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        UserSession.init(context)
        val uniqueMobile = "90000${System.currentTimeMillis() % 100000}"
        assertTrue(UserSession.register(User("Test User", uniqueMobile, "secret123"), rememberSession = true))
        assertTrue(UserSession.isLoggedIn())
        assertEquals("Test User", UserSession.currentUser?.name)

        UserSession.logout()
        assertFalse(UserSession.isLoggedIn())

        assertTrue(UserSession.login(uniqueMobile, "secret123", rememberMe = false))
        assertTrue(UserSession.isLoggedIn())

        UserSession.logout()
        UserSession.loginAsGuest(rememberMe = false)
        assertTrue(UserSession.isLoggedIn())
        assertTrue(UserSession.currentUser?.isGuest == true)
        UserSession.logout()
    }
}
