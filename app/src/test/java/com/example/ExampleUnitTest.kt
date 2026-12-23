package com.example

import com.example.ai.PiAction
import com.example.core.KeyboardThemes
import com.example.core.SuggestionEngine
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
        assertTrue(PiAction.tones.size >= 6)
        assertTrue(PiAction.languages.size >= 6)
    }

    @Test
    fun suggestionEngine_returnsFastPrefixAndLearnedMatches() {
        val devMatches = SuggestionEngine.suggest(
            currentWord = "kot",
            previousWord = "using",
            learnedWords = listOf("kotlinflow")
        )
        assertTrue(devMatches.isNotEmpty())
        assertTrue(devMatches.any { it.startsWith("kot", ignoreCase = true) })

        val nextMatches = SuggestionEngine.suggest(currentWord = "", previousWord = "good")
        assertEquals(3, nextMatches.size)
    }
}
