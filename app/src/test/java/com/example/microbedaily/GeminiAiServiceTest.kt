package com.example.microbedaily

import com.example.microbedaily.data.GeminiAiService
import com.example.microbedaily.data.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiAiServiceTest {
    @Test
    fun apiKeyFormatValidation_rejectsBlankAndShortKeys() {
        assertFalse(GeminiAiService.hasValidKeyFormat(""))
        assertFalse(GeminiAiService.hasValidKeyFormat("   "))
        assertFalse(GeminiAiService.hasValidKeyFormat("AQ.short"))
    }

    @Test
    fun apiKeyFormatValidation_acceptsAqAndAiStudioKeys() {
        assertTrue(GeminiAiService.hasValidKeyFormat("AQ.DummyTestKeyFormat1234567890abcdefghij"))
        assertTrue(GeminiAiService.hasValidKeyFormat("AIzaSyDummyValidLengthKey123456789012345"))
    }

    @Test
    fun mobileValidation_normalizesAndChecksDigitBounds() {
        assertEquals("+919876543210", UserSession.normalizeMobile(" +91 98765-43210 "))
        assertTrue(UserSession.isValidMobile("98765 43210"))
        assertFalse(UserSession.isValidMobile("12345"))
        assertFalse(UserSession.isValidMobile("abc1234567"))
    }
}
