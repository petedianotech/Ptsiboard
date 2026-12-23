package com.example.core

/**
 * Fast zero-allocation prefix matcher and next-word predictor combining
 * common everyday English words with developer terminology.
 */
object SuggestionEngine {
    private val baseWords: List<String> = listOf(
        // Top everyday English
        "the", "be", "to", "of", "and", "in", "that", "have", "it", "for",
        "not", "on", "with", "he", "as", "you", "do", "at", "this", "but",
        "his", "by", "from", "they", "we", "say", "her", "she", "or", "an",
        "will", "my", "one", "all", "would", "there", "their", "what", "so", "up",
        "out", "if", "about", "who", "get", "which", "go", "me", "when", "make",
        "can", "like", "time", "no", "just", "him", "know", "take", "people", "into",
        "year", "your", "good", "some", "could", "them", "see", "other", "than", "then",
        "now", "look", "only", "come", "its", "over", "think", "also", "back", "after",
        "use", "two", "how", "our", "work", "first", "well", "way", "even", "new",
        "want", "because", "any", "these", "give", "day", "most", "us", "hello", "hey",
        "thanks", "thank", "please", "sorry", "great", "awesome", "perfect", "cool",
        "nice", "sure", "okay", "yes", "yeah", "maybe", "today", "tomorrow", "tonight",
        "morning", "evening", "afternoon", "welcome", "happy", "ready", "done", "fast",
        "better", "best", "really", "always", "never", "still", "again", "already",
        "before", "between", "through", "without", "around", "should", "might", "must",
        "need", "help", "love", "send", "call", "meet", "check", "update", "share",
        "message", "reply", "write", "typing", "keyboard", "phone", "screen", "app",
        "feature", "settings", "theme", "design", "style", "dark", "light", "round",
        "smooth", "clean", "simple", "smart", "quick", "easy", "power", "speed",
        "build", "create", "change", "start", "finish", "working", "looking", "going",
        "coming", "doing", "making", "trying", "getting", "having", "feeling", "thinking",
        "please", "friend", "family", "team", "project", "meeting", "schedule", "plan",
        "launch", "release", "version", "install", "download", "upload", "connect",
        "account", "password", "privacy", "security", "support", "question", "answer",
        "problem", "issue", "solution", "amazing", "beautiful", "modern", "fresh",
        // Developer & tech terms
        "android", "kotlin", "compose", "gradle", "github", "actions", "commit",
        "branch", "merge", "deploy", "workflow", "build", "debug", "release",
        "function", "class", "object", "interface", "sealed", "coroutines", "stateflow",
        "viewmodel", "repository", "database", "retrofit", "okhttp", "json", "schema",
        "api", "token", "gemini", "model", "prompt", "vector", "drawable", "material",
        "layout", "padding", "modifier", "surface", "card", "button", "sheet", "dialog",
        "async", "await", "suspend", "flow", "lambda", "nullable", "return", "override",
        "private", "public", "import", "package", "string", "boolean", "integer", "float",
        "error", "exception", "timeout", "retry", "cache", "memory", "thread", "worker",
        "ptsiboard", "petediano", "intelligence", "grammar", "social", "post", "translate",
        "summary", "polish", "clipboard", "snippet", "shortcut", "emoji", "haptic",
        // Natural contractions & chat phrases
        "I'm", "you're", "we're", "they're", "can't", "don't", "won't", "it's",
        "that's", "there's", "what's", "let's", "didn't", "couldn't", "wouldn't"
    ).distinct()

    private val nextWordMap: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("working", "going", "ready"),
        "thank" to listOf("you", "god", "you!"),
        "thanks" to listOf("for", "so", "a lot"),
        "how" to listOf("are", "is", "to"),
        "what" to listOf("is", "are", "about"),
        "good" to listOf("morning", "evening", "idea"),
        "see" to listOf("you", "that", "it"),
        "let" to listOf("me", "us", "know"),
        "let's" to listOf("go", "build", "check"),
        "on" to listOf("my", "the", "this"),
        "in" to listOf("the", "a", "my"),
        "to" to listOf("the", "be", "get"),
        "please" to listOf("check", "let", "send"),
        "can" to listOf("you", "we", "I"),
        "git" to listOf("commit", "push", "status"),
        "build" to listOf("release", "the", "failed")
    )

    private val starterSuggestions = listOf("I", "Hey", "Thanks")

    fun suggest(
        currentWord: String,
        previousWord: String,
        learnedWords: List<String> = emptyList(),
        maxResults: Int = 3
    ): List<String> {
        val prefix = currentWord.trim()
        if (prefix.isEmpty()) {
            val prev = previousWord.trim().lowercase()
            return (nextWordMap[prev] ?: starterSuggestions).take(maxResults)
        }

        val lowerPrefix = prefix.lowercase()
        val isCapitalized = prefix.first().isUpperCase()
        val isAllCaps = prefix.length > 1 && prefix.all { it.isUpperCase() }

        val merged = LinkedHashSet<String>()

        // 1. User learned words first (highest priority)
        learnedWords.forEach { word ->
            if (word.lowercase().startsWith(lowerPrefix) && word.lowercase() != lowerPrefix) {
                merged.add(applyCase(word, isCapitalized, isAllCaps))
            }
        }

        // 2. Exact match first when typing quickly
        val exact = baseWords.firstOrNull { it.equals(lowerPrefix, ignoreCase = true) }
        if (exact != null) {
            merged.add(applyCase(exact, isCapitalized, isAllCaps))
        }

        // 3. Prefix matches from dictionary
        for (word in baseWords) {
            if (merged.size >= maxResults) break
            if (word.lowercase().startsWith(lowerPrefix)) {
                merged.add(applyCase(word, isCapitalized, isAllCaps))
            }
        }

        return merged.take(maxResults)
    }

    private fun applyCase(word: String, capitalized: Boolean, allCaps: Boolean): String = when {
        allCaps -> word.uppercase()
        capitalized -> word.replaceFirstChar { it.uppercase() }
        else -> word
    }
}
