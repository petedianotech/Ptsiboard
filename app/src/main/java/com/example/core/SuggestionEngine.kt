package com.example.core

import kotlin.math.abs

/**
 * Gboard-style fast prediction engine combining:
 * 1) Personal learned trigrams & bigrams (highest priority)
 * 2) Built-in conversational & developer trigrams/bigrams
 * 3) Frequency-weighted prefix completion
 * 4) Smart contraction & common typo autocorrect (plus edit-distance-1 fallback)
 */
object SuggestionEngine {
    private val commonTypos: Map<String, String> = mapOf(
        "teh" to "the", "hte" to "the", "adn" to "and", "nad" to "and",
        "taht" to "that", "waht" to "what", "wiht" to "with", "yuor" to "your",
        "recieve" to "receive", "beleive" to "believe", "seperate" to "separate",
        "definately" to "definitely", "untill" to "until", "tomorow" to "tomorrow",
        "tommorow" to "tomorrow", "becuase" to "because", "beacuse" to "because",
        "gonna" to "going to", "im" to "I'm", "ive" to "I've", "ill" to "I'll",
        "id" to "I'd", "dont" to "don't", "cant" to "can't", "wont" to "won't",
        "didnt" to "didn't", "doesnt" to "doesn't", "isnt" to "isn't",
        "arent" to "aren't", "wasnt" to "wasn't", "werent" to "weren't",
        "couldnt" to "couldn't", "wouldnt" to "wouldn't", "shouldnt" to "shouldn't",
        "youre" to "you're", "theyre" to "they're", "whats" to "what's",
        "thats" to "that's", "theres" to "there's", "lets" to "let's",
        "shiping" to "shipping", "runing" to "running", "writting" to "writing",
        "mesage" to "message", "adress" to "address", "occured" to "occurred",
        "thx" to "thanks", "pls" to "please", "plz" to "please", "u" to "you",
        "r" to "are", "btw" to "by the way", "idk" to "I don't know"
    )

    private val baseWords: List<String> = listOf(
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
        "running", "shipping", "testing", "fixing", "writing", "reading", "sending",
        "waiting", "calling", "meeting", "planning", "checking", "updating", "sharing",
        "friend", "family", "team", "project", "meeting", "schedule", "plan", "home",
        "later", "soon", "almost", "everything", "anything", "something", "nothing",
        "everyone", "someone", "understand", "remember", "believe", "receive", "separate",
        "definitely", "tomorrow", "tonight", "weekend", "Monday", "Tuesday", "Wednesday",
        "Thursday", "Friday", "Saturday", "Sunday", "minutes", "hours", "right", "left",
        "launch", "release", "version", "install", "download", "upload", "connect",
        "account", "password", "privacy", "security", "support", "question", "answer",
        "problem", "issue", "solution", "amazing", "beautiful", "modern", "fresh",
        // Developer & tech
        "android", "kotlin", "compose", "gradle", "github", "actions", "commit",
        "branch", "merge", "deploy", "workflow", "debug", "function", "class", "object",
        "interface", "sealed", "coroutines", "stateflow", "viewmodel", "repository",
        "database", "okhttp", "json", "schema", "api", "token", "gemini", "model",
        "prompt", "vector", "drawable", "material", "layout", "padding", "modifier",
        "surface", "card", "button", "sheet", "dialog", "async", "await", "suspend",
        "flow", "lambda", "nullable", "return", "override", "private", "public",
        "import", "package", "string", "boolean", "integer", "float", "error",
        "exception", "timeout", "retry", "cache", "memory", "thread", "worker",
        "ptsiboard", "petediano", "intelligence", "grammar", "social", "post",
        "translate", "summary", "polish", "clipboard", "snippet", "shortcut", "emoji",
        "haptic", "voice", "signed", "keystore", "fingerprint", "secret", "push",
        // Contractions
        "I'm", "I've", "I'll", "I'd", "you're", "we're", "they're", "can't", "don't",
        "won't", "it's", "that's", "there's", "what's", "let's", "didn't", "couldn't",
        "wouldn't", "shouldn't", "isn't", "aren't", "wasn't", "doesn't"
    ).distinct()

    private val baseWordsLower: List<String> = baseWords.map { it.lowercase() }
    private val baseWordsLowerMap: Map<String, String> = baseWordsLower.zip(baseWords).toMap()

    private val trigramMap: Map<String, List<String>> = mapOf(
        "on my" to listOf("way", "phone", "side"),
        "i am" to listOf("going", "working", "ready"),
        "i will" to listOf("check", "send", "be"),
        "thank you" to listOf("so", "for", "very"),
        "you so" to listOf("much", "much!", "fast"),
        "let me" to listOf("know", "check", "see"),
        "how are" to listOf("you", "things", "we"),
        "can you" to listOf("please", "send", "check"),
        "see you" to listOf("soon", "tomorrow", "later"),
        "talk to" to listOf("you", "me", "him"),
        "good morning" to listOf("everyone", "team", "friend"),
        "have a" to listOf("great", "good", "nice"),
        "going to" to listOf("be", "do", "check"),
        "want to" to listOf("be", "go", "make"),
        "looking forward" to listOf("to", "for", "it"),
        "right now" to listOf("I'm", "and", "please"),
        "in the" to listOf("morning", "app", "same"),
        "at the" to listOf("moment", "same", "end"),
        "push to" to listOf("github", "main", "production"),
        "build the" to listOf("release", "app", "apk")
    )

    private val bigramMap: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("working", "on", "ready"),
        "i'll" to listOf("be", "send", "check"),
        "thank" to listOf("you", "god", "you!"),
        "thanks" to listOf("for", "so", "a lot"),
        "how" to listOf("are", "is", "to"),
        "what" to listOf("is", "are", "about"),
        "good" to listOf("morning", "idea", "evening"),
        "see" to listOf("you", "that", "it"),
        "let" to listOf("me", "us", "know"),
        "let's" to listOf("go", "build", "check"),
        "on" to listOf("my", "the", "this"),
        "in" to listOf("the", "a", "my"),
        "to" to listOf("the", "be", "get"),
        "please" to listOf("check", "let", "send"),
        "can" to listOf("you", "we", "I"),
        "hey" to listOf("there", "how", "I'm"),
        "my" to listOf("phone", "app", "friend"),
        "your" to listOf("app", "message", "time"),
        "git" to listOf("commit", "push", "status"),
        "build" to listOf("release", "the", "apk"),
        "is" to listOf("the", "working", "ready"),
        "are" to listOf("you", "we", "they"),
        "have" to listOf("a", "to", "you"),
        "just" to listOf("wanted", "pushed", "finished"),
        "really" to listOf("good", "nice", "fast")
    )

    private val starterSuggestions = listOf("I", "Hey", "Thanks")

    fun suggest(
        currentWord: String,
        previousWord: String,
        secondPreviousWord: String = "",
        learnedWords: List<String> = emptyList(),
        personalNextWords: List<String> = emptyList(),
        maxResults: Int = 3
    ): List<String> {
        val prefix = currentWord.trim()

        // CASE 1: Between words -> predict NEXT word like Gboard!
        if (prefix.isEmpty()) {
            val prev = previousWord.trim().lowercase()
            val prev2 = secondPreviousWord.trim().lowercase()
            val trigramKey = if (prev2.isNotEmpty() && prev.isNotEmpty()) "$prev2 $prev" else ""

            val merged = LinkedHashSet<String>()
            // Highest priority: user's own habits from Room!
            merged.addAll(personalNextWords)
            if (trigramKey.isNotEmpty()) {
                trigramMap[trigramKey]?.let { merged.addAll(it) }
            }
            bigramMap[prev]?.let { merged.addAll(it) }
            if (merged.isEmpty()) merged.addAll(starterSuggestions)
            return merged.take(maxResults)
        }

        val lowerPrefix = prefix.lowercase()
        val isCapitalized = prefix.first().isUpperCase()
        val isAllCaps = prefix.length > 1 && prefix.all { it.isUpperCase() }

        val merged = LinkedHashSet<String>()

        // 1. Typo / contraction correction first!
        commonTypos[lowerPrefix]?.let { fix ->
            merged.add(if (fix.startsWith("I")) fix else applyCase(fix, isCapitalized, isAllCaps))
        }

        // 2. Personal next-word matches that also start with what the user is typing!
        personalNextWords.forEach { word ->
            if (word.lowercase().startsWith(lowerPrefix)) {
                merged.add(applyCase(word, isCapitalized, isAllCaps))
            }
        }

        // 3. Learned user vocabulary prefix match
        learnedWords.forEach { word ->
            if (word.lowercase().startsWith(lowerPrefix)) {
                merged.add(applyCase(word, isCapitalized, isAllCaps))
            }
        }

        // 4. Built-in dictionary exact + prefix matches (zero per-word lowercase allocations)
        baseWordsLowerMap[lowerPrefix]?.let { exact ->
            merged.add(applyCase(exact, isCapitalized, isAllCaps))
        }

        for (i in baseWords.indices) {
            if (merged.size >= maxResults) break
            if (baseWordsLower[i].startsWith(lowerPrefix)) {
                merged.add(applyCase(baseWords[i], isCapitalized, isAllCaps))
            }
        }

        // 5. Fuzzy typo fallback (edit distance 1) for words length >= 3
        if (merged.size < maxResults && lowerPrefix.length >= 3) {
            val prefixLen = lowerPrefix.length
            for (i in baseWords.indices) {
                if (merged.size >= maxResults) break
                val wl = baseWordsLower[i]
                if (abs(wl.length - prefixLen) <= 1 && isEditDistanceOne(lowerPrefix, wl)) {
                    merged.add(applyCase(baseWords[i], isCapitalized, isAllCaps))
                }
            }
        }

        return merged.take(maxResults)
    }

    private fun isEditDistanceOne(a: String, b: String): Boolean {
        if (a == b) return false
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > 1) return false

        // Transposition check ("hte" -> "the")
        if (lenA == lenB) {
            var diff = 0
            var i = 0
            while (i < lenA) {
                if (a[i] != b[i]) {
                    if (i + 1 < lenA && a[i] == b[i + 1] && a[i + 1] == b[i]) {
                        diff++
                        i += 2
                        continue
                    }
                    diff++
                    if (diff > 1) return false
                }
                i++
            }
            return diff == 1
        }

        // Insertion / deletion check
        val shorter = if (lenA < lenB) a else b
        val longer = if (lenA < lenB) b else a
        var i = 0
        var j = 0
        var skipped = false
        while (i < shorter.length && j < longer.length) {
            if (shorter[i] == longer[j]) {
                i++
                j++
            } else {
                if (skipped) return false
                skipped = true
                j++
            }
        }
        return true
    }

    private fun applyCase(word: String, capitalized: Boolean, allCaps: Boolean): String = when {
        allCaps -> word.uppercase()
        capitalized -> word.replaceFirstChar { it.uppercase() }
        else -> word
    }
}
