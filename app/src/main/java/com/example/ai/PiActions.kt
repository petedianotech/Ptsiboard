package com.example.ai

enum class PiAction(
    val id: String,
    val title: String,
    val subtitle: String
) {
    FIX_GRAMMAR(
        id = "fix_grammar",
        title = "Fix Grammar",
        subtitle = "Clean spelling & flow"
    ),
    CHOOSE_TONE(
        id = "choose_tone",
        title = "Choose Tone",
        subtitle = "Pick voice & style"
    ),
    SOCIAL_POST(
        id = "social_post",
        title = "Social Post",
        subtitle = "Rewrite with hook & tags"
    ),
    MAKE_SHORTER(
        id = "make_shorter",
        title = "Make Shorter",
        subtitle = "Keep key points crisp"
    ),
    EXPAND_IDEAS(
        id = "expand_ideas",
        title = "Expand Ideas",
        subtitle = "Turn notes into a message"
    ),
    SMART_REPLY(
        id = "smart_reply",
        title = "Smart Reply",
        subtitle = "Draft a natural reply"
    ),
    TRANSLATE(
        id = "translate",
        title = "Translate",
        subtitle = "Convert to another language"
    ),
    DEV_POLISH(
        id = "dev_polish",
        title = "Dev Polish",
        subtitle = "Clean commit or PR note"
    );

    companion object {
        val tones = listOf("Professional", "Friendly", "Casual", "Bold", "Polite", "Concise")
        val languages = listOf("Spanish", "French", "Swahili", "German", "Arabic", "Portuguese", "Japanese")
    }
}

sealed interface PiUiState {
    data object Idle : PiUiState
    data class Loading(val action: PiAction, val detail: String = "") : PiUiState
    data class Streaming(val action: PiAction, val text: String, val originalText: String) : PiUiState
    data class Success(val action: PiAction, val result: String, val originalText: String) : PiUiState
    data class Error(val action: PiAction, val message: String) : PiUiState
}
