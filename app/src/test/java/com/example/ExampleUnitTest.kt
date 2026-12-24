package com.example

import com.example.ai.PiAction
import com.example.core.KeyboardThemes
import com.example.core.SuggestionEngine
import com.example.data.KeyboardSettings
import com.example.data.ToolbarTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun themes_containsOverTenDarkThemes() {
        assertTrue("Expected at least 11 themes", KeyboardThemes.all.size >= 11)
        assertEquals(KeyboardThemes.all.size, KeyboardThemes.all.map { it.id }.distinct().size)
    }

    @Test
    fun piActions_containsGrammarToneSocialAndFiveMore() {
        assertEquals(8, PiAction.entries.size)
        assertTrue(PiAction.entries.contains(PiAction.FIX_GRAMMAR))
        assertTrue(PiAction.entries.contains(PiAction.CHOOSE_TONE))
        assertTrue(PiAction.entries.contains(PiAction.SOCIAL_POST))
    }

    @Test
    fun defaults_useSquareSoftCornersAndAllToolsEnabled() {
        val defaults = KeyboardSettings()
        assertTrue("Default key corner should be square-like <= 8dp", defaults.keyCornerRadiusDp <= 8f)
        assertEquals(ToolbarTool.entries.size, defaults.enabledToolbarTools.size)
    }

    @Test
    fun suggestionEngine_predictsTrigramsAndPersonalHabitsAndFixesTypos() {
        val trigram = SuggestionEngine.suggest(
            currentWord = "",
            previousWord = "my",
            secondPreviousWord = "on"
        )
        assertEquals("way", trigram.first())

        val personal = SuggestionEngine.suggest(
            currentWord = "",
            previousWord = "hey",
            personalNextWords = listOf("brother", "team")
        )
        assertEquals("brother", personal.first())

        val typoFix = SuggestionEngine.suggest(
            currentWord = "teh",
            previousWord = ""
        )
        assertEquals("the", typoFix.first())
    }
}
