package com.example.core

enum class KeyboardPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMERIC
}

enum class ShiftState {
    LOWER,
    SHIFTED,
    CAPS_LOCK
}

object KeyboardLayouts {
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val lettersRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val lettersRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val lettersRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    val symbols1Row1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val symbols1Row2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    val symbols1Row3 = listOf("*", "\"", "'", ":", ";", "!", "?")

    val symbols2Row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "{", "}")
    val symbols2Row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "[", "]", "\\")
    val symbols2Row3 = listOf("%", "©", "®", "™", "✓", "<", ">")

    val numericRows = listOf(
        listOf("1", "2", "3", "-"),
        listOf("4", "5", "6", " "),
        listOf("7", "8", "9", "⌫"),
        listOf("*", "0", "#", ".")
    )

    val keyHintDigits: Map<String, String> = mapOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
    )

    val longPressAlternates: Map<String, List<String>> = mapOf(
        "q" to listOf("1"),
        "w" to listOf("2"),
        "e" to listOf("3", "é", "è", "ê", "ë", "ē"),
        "r" to listOf("4"),
        "t" to listOf("5"),
        "y" to listOf("6", "ÿ"),
        "u" to listOf("7", "ú", "ù", "û", "ü", "ū"),
        "i" to listOf("8", "í", "ì", "î", "ï", "ī"),
        "o" to listOf("9", "ó", "ò", "ô", "ö", "õ", "ø"),
        "p" to listOf("0"),
        "a" to listOf("@", "á", "à", "â", "ä", "ã", "å", "æ"),
        "s" to listOf("#", "ß", "ś", "š"),
        "d" to listOf("$"),
        "f" to listOf("_"),
        "g" to listOf("&"),
        "h" to listOf("-"),
        "j" to listOf("+"),
        "k" to listOf("("),
        "l" to listOf(")"),
        "z" to listOf("*"),
        "x" to listOf("\""),
        "c" to listOf("'", "ç", "ć", "č"),
        "v" to listOf(":"),
        "b" to listOf(";"),
        "n" to listOf("!", "ñ", "ń"),
        "m" to listOf("?"),
        "." to listOf(",", "?", "!", "@", "/", "-", "_", ":", ";", ".com", "..."),
        "," to listOf(";", ":", "!", "?"),
        "-" to listOf("_", "—", "–"),
        "$" to listOf("€", "£", "¥", "¢", "₹")
    )

    data class EmojiCategory(val title: String, val icon: String, val emojis: List<String>)

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            "Smileys", "😀",
            listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉",
                "😊", "😇", "🥰", "😍", "🤩", "😘", "😋", "😛", "🤪", "😎",
                "🥳", "😏", "😌", "🤔", "🤗", "🤭", "🤫", "😐", "😴", "😮",
                "😲", "🥺", "😢", "😭", "😤", "😡", "🤯", "😱", "😬", "🙏"
            )
        ),
        EmojiCategory(
            "Hands", "👋",
            listOf(
                "👋", "🤚", "🖐️", "✋", "👌", "🤌", "🤏", "✌️", "🤞", "🤟",
                "🤘", "🤙", "👈", "👉", "👆", "👇", "👍", "👎", "✊", "👊",
                "👏", "🙌", "🤝", "💪", "✍️", "💅", "👀", "🧠", "🫀", "⭐"
            )
        ),
        EmojiCategory(
            "Tech", "💻",
            listOf(
                "💻", "📱", "⌨️", "🖥️", "🚀", "⚡", "🔥", "✨", "🤖", "🧠",
                "💡", "🔧", "⚙️", "🛠️", "📦", "🔒", "🔑", "📡", "🌐", "📊",
                "📈", "🎯", "🧪", "🐛", "✅", "❌", "⚠️", "💬", "📌", "📎"
            )
        ),
        EmojiCategory(
            "Hearts", "❤️",
            listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
                "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "🎉", "🎊",
                "🌟", "🌈", "☀️", "🌙", "☕", "🍕", "🎵", "🎧", "🏆", "👑"
            )
        )
    )
}
