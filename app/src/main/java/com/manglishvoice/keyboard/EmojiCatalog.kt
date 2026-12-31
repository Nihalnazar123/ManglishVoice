package com.manglishvoice.keyboard

/**
 * Familiar emoji categories for the built-in Manglish Voice emoji picker.
 */
enum class EmojiCategory(val label: String) {
    RECENT("Recent"),
    SMILEYS("Smileys"),
    PEOPLE("Hands"),
    HEARTS("Hearts"),
    FOOD("Food"),
    ANIMALS("Animals"),
    TRAVEL("Travel"),
    SYMBOLS("Symbols")
}

object EmojiCatalog {
    val CATEGORIES: Map<EmojiCategory, List<String>> = linkedMapOf(
        EmojiCategory.SMILEYS to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "🙃", "😉", "😊", "😇", "🥰", "😍", "🤩",
            "😘", "😗", "😋", "😛", "😜", "🤪", "😝", "🤗",
            "🤭", "🤫", "🤔", "🤐", "😐", "😑", "😶", "😏",
            "😒", "🙄", "😬", "😌", "😔", "😪", "😴", "😷",
            "🤒", "🤕", "🤢", "🤧", "🥵", "🥶", "😵", "🤯",
            "🤠", "🥳", "😎", "🤓", "😕", "😟", "😮", "😲",
            "😳", "🥺", "😢", "😭", "😱", "😞", "😓", "😩",
            "😤", "😡", "🤬", "😈", "💀", "💩", "🤡", "👻"
        ),
        EmojiCategory.PEOPLE to listOf(
            "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🤟",
            "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️", "✋",
            "🤚", "🖐️", "🖖", "👋", "👏", "🙌", "👐", "🤲",
            "🤝", "🙏", "💪", "✍️", "👀", "👁️", "🫶", "👊"
        ),
        EmojiCategory.HEARTS to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
            "💘", "💝", "💟", "❤️‍🔥", "✨", "⭐", "🌟", "💫",
            "🎉", "🎊", "🎈", "🎁", "🎂", "🌹", "🌸", "🌺"
        ),
        EmojiCategory.FOOD to listOf(
            "☕", "🍵", "🥛", "🧃", "🥤", "🍺", "🍻", "🥂",
            "🍚", "🍛", "🍜", "🍝", "🍕", "🍔", "🍟", "🌭",
            "🥪", "🌮", "🌯", "🥗", "🍗", "🍖", "🍤", "🥚",
            "🍳", "🥞", "🍞", "🥐", "🍌", "🥭", "🍎", "🍇",
            "🍉", "🍓", "🍒", "🥥", "🍰", "🧁", "🍩", "🍪"
        ),
        EmojiCategory.ANIMALS to listOf(
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🙈",
            "🙉", "🙊", "🐔", "🐧", "🐦", "🦅", "🦆", "🦉",
            "🐘", "🐪", "🐎", "🐢", "🐬", "🐳", "🦋", "🐝"
        ),
        EmojiCategory.TRAVEL to listOf(
            "🏠", "🏡", "🏢", "🏫", "🏥", "🏦", "⛪", "🕌",
            "🛕", "🚗", "🚕", "🚌", "🚆", "✈️", "🚀", "🛵",
            "🚲", "⛵", "🏖️", "🌴", "⛰️", "🌄", "🌅", "🌙",
            "☀️", "⛅", "🌧️", "⛈️", "🌈", "🔥", "💧", "🌊"
        ),
        EmojiCategory.SYMBOLS to listOf(
            "✅", "❌", "⭕", "❗", "❓", "‼️", "⁉️", "💯",
            "🔥", "⚡", "💡", "📌", "📍", "🔔", "🔕", "🎵",
            "🎶", "📱", "💻", "📷", "🎧", "⏰", "📅", "💰",
            "💸", "🏆", "🥇", "⚽", "🏏", "🇮🇳", "➕", "➖"
        )
    )

    fun emojisFor(category: EmojiCategory, recents: List<String>): List<String> {
        return if (category == EmojiCategory.RECENT) {
            recents
        } else {
            CATEGORIES[category].orEmpty()
        }
    }

    fun mergeRecent(existing: List<String>, selected: String, maxCount: Int = 24): List<String> {
        if (selected.isBlank()) return existing.take(maxCount)
        return (listOf(selected) + existing.filter { it != selected }).take(maxCount)
    }
}
