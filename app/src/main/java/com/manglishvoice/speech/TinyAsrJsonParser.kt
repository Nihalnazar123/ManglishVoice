package com.manglishvoice.speech

/**
 * Parsed events returned by TinyASR `tinyasr_session_push` and `tinyasr_session_finish`.
 */
data class TinyAsrEvents(
    val committedWords: List<String> = emptyList(),
    val replacedWords: List<String>? = null,
    val partialWords: List<String> = emptyList(),
    val endOfUtterance: Boolean = false
)

/**
 * Dependency-free parser for TinyASR UTF-8 JSON event arrays.
 *
 * Designed to run cleanly in JVM unit tests without Android's `org.json` stub and to fail closed
 * (returning empty [TinyAsrEvents]) on malformed or unexpected input.
 */
object TinyAsrJsonParser {

    fun parseEvents(json: String?): TinyAsrEvents {
        if (json.isNullOrBlank()) return TinyAsrEvents()

        val committed = mutableListOf<String>()
        var replaced: MutableList<String>? = null
        val partial = mutableListOf<String>()
        var eou = false

        try {
            val reader = JsonReader(json)
            reader.skipWhitespace()
            if (!reader.consume('[')) return TinyAsrEvents()
            reader.skipWhitespace()
            if (reader.consume(']')) return TinyAsrEvents()

            while (true) {
                reader.skipWhitespace()
                val obj = reader.readObject() ?: break
                val type = obj["type"] as? String
                when (type) {
                    "commit" -> {
                        extractWordTexts(obj["words"], committed)
                    }
                    "replace" -> {
                        val list = mutableListOf<String>()
                        extractWordTexts(obj["words"], list)
                        replaced = list
                    }
                    "partial" -> {
                        partial.clear()
                        extractWordTexts(obj["open"], partial)
                        extractWordTexts(obj["tail"], partial)
                    }
                    "eou" -> {
                        val p = obj["p"] as? Double
                        if (p != null && p > 0.5) {
                            eou = true
                        }
                    }
                }
                reader.skipWhitespace()
                if (reader.consume(',')) continue
                reader.consume(']')
                break
            }
        } catch (_: Exception) {
            return TinyAsrEvents()
        }

        return TinyAsrEvents(
            committedWords = committed,
            replacedWords = replaced,
            partialWords = partial,
            endOfUtterance = eou
        )
    }

    /**
     * Joins TinyASR word tokens into a readable sentence without inserting spaces before closing
     * punctuation or producing repeated whitespace.
     */
    fun joinWords(words: List<String>): String {
        if (words.isEmpty()) return ""
        val sb = StringBuilder()
        for (raw in words) {
            val token = raw.trim()
            if (token.isEmpty()) continue
            if (sb.isNotEmpty() && !isClosingPunctuation(token)) {
                sb.append(' ')
            }
            sb.append(token)
        }
        return sb.toString()
            .replace(Regex("([.?!])'+$"), "$1")
            .trim()
    }

    private fun isClosingPunctuation(token: String): Boolean {
        if (token.length != 1) return false
        return token[0] in charArrayOf('.', ',', '!', '?', ';', ':', ')', ']', '}')
    }

    @Suppress("UNCHECKED_CAST")
    private fun extractWordTexts(value: Any?, out: MutableList<String>) {
        val list = value as? List<Any?> ?: return
        for (item in list) {
            val map = item as? Map<String, Any?> ?: continue
            val text = map["text"] as? String ?: continue
            if (text.isNotBlank()) out.add(text)
        }
    }

    private class JsonReader(private val src: String) {
        private var pos = 0

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun consume(expected: Char): Boolean {
            if (pos < src.length && src[pos] == expected) {
                pos++
                return true
            }
            return false
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (val ch = src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> if (matchLiteral("true")) true else null
                'f' -> if (matchLiteral("false")) false else null
                'n' -> if (matchLiteral("null")) null else null
                '-', in '0'..'9' -> readNumber()
                else -> error("Unexpected char: $ch")
            }
        }

        fun readObject(): Map<String, Any?>? {
            skipWhitespace()
            if (!consume('{')) return null
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (consume('}')) return map
            while (pos < src.length) {
                skipWhitespace()
                val key = readString() ?: break
                skipWhitespace()
                if (!consume(':')) error("Expected :")
                map[key] = readValue()
                skipWhitespace()
                if (consume(',')) continue
                if (!consume('}')) error("Expected }")
                break
            }
            return map
        }

        private fun readArray(): List<Any?> {
            consume('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (consume(']')) return list
            while (pos < src.length) {
                list.add(readValue())
                skipWhitespace()
                if (consume(',')) continue
                if (!consume(']')) error("Expected ]")
                break
            }
            return list
        }

        private fun readString(): String? {
            if (!consume('"')) return null
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) error("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun readNumber(): Double? {
            val start = pos
            if (pos < src.length && src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            return src.substring(start, pos).toDoubleOrNull()
        }

        private fun matchLiteral(literal: String): Boolean {
            if (src.startsWith(literal, pos)) {
                pos += literal.length
                return true
            }
            return false
        }
    }
}
