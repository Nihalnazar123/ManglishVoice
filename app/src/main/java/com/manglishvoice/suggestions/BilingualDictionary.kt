package com.manglishvoice.suggestions

/**
 * Curated offline English and Manglish dictionaries for responsive, zero-network suggestions.
 *
 * Design notes:
 * - Manglish entries are Romanized Malayalam (never English translations).
 * - Zero remote calls and zero user-data logging.
 */
object BilingualDictionary {

    val ENGLISH_WORDS: List<String> = listOf(
        "about", "after", "again", "all", "also", "always", "and", "answer", "any", "app",
        "are", "around", "back", "bad", "be", "because", "been", "before", "best", "better",
        "big", "book", "both", "bus", "busy", "but", "buy", "by", "call", "can",
        "car", "check", "class", "clean", "close", "coffee", "college", "come", "coming", "contact",
        "cool", "could", "data", "day", "dear", "details", "did", "done", "don't", "down",
        "email", "end", "enough", "even", "evening", "ever", "every", "family", "fast", "file",
        "find", "fine", "first", "food", "for", "free", "friend", "from", "full", "fun",
        "get", "give", "go", "going", "good", "got", "great", "group", "happy", "have",
        "he", "hello", "help", "here", "hey", "hi", "home", "hope", "hospital", "hour",
        "how", "idea", "if", "important", "in", "info", "inside", "is", "it", "job",
        "join", "just", "keep", "know", "late", "later", "leave", "let", "life", "like",
        "link", "list", "live", "location", "long", "look", "love", "lunch", "mail", "make",
        "many", "may", "me", "meet", "meeting", "message", "minute", "miss", "mobile", "money",
        "more", "morning", "most", "movie", "much", "must", "my", "name", "near", "need",
        "new", "news", "next", "nice", "night", "no", "not", "note", "now", "number",
        "office", "ok", "okay", "old", "on", "one", "only", "open", "or", "order",
        "other", "our", "out", "over", "part", "pay", "people", "phone", "photo", "place",
        "plan", "please", "point", "post", "problem", "project", "put", "question", "quick", "rain",
        "reach", "read", "ready", "real", "reply", "report", "rest", "right", "room", "run",
        "safe", "same", "save", "say", "school", "see", "send", "share", "shop", "short",
        "should", "show", "sir", "sleep", "small", "so", "some", "soon", "sorry", "sound",
        "start", "stay", "still", "stop", "study", "sure", "take", "talk", "tea", "team",
        "tell", "test", "text", "thank", "thanks", "that", "the", "their", "them", "then",
        "there", "these", "they", "thing", "think", "this", "time", "to", "today", "together",
        "tomorrow", "too", "train", "travel", "try", "turn", "two", "update", "up", "us",
        "use", "very", "video", "visit", "wait", "want", "was", "water", "way", "we",
        "week", "welcome", "well", "went", "were", "what", "when", "where", "which", "who",
        "why", "will", "with", "work", "working", "would", "write", "wrong", "year", "yes",
        "yesterday", "you", "your"
    )

    val MANGLISH_WORDS: List<String> = listOf(
        "aanu", "achan", "achhan", "aduthu", "allathe", "amma", "angane", "appol", "ariyilla", "avide",
        "avan", "aval", "ayachu", "ayirunnu", "bhakshanam", "chaaya", "chaya", "chetta", "chechi", "cheyyam",
        "cheyyanam", "cheythu", "da", "de", "engane", "enganeyundu", "enikku", "enne", "ente", "entha",
        "enthaanu", "etha", "ethi", "evide", "evideya", "evideyaanu", "ithu", "ippo", "ippol", "illa",
        "innu", "innale", "ini", "ivide", "kaanaam", "kanam", "kadal", "kandu", "kazhichu", "kazhinju",
        "kittum", "kitti", "kochi", "kollam", "kshamikkuka", "kurachu", "macha", "machane", "mathi", "mazha",
        "mone", "naadu", "naale", "nallathu", "nalla", "namaskaaram", "namaskaram", "nammal", "nanni", "nee",
        "ningal", "ninte", "njan", "njaan", "nokkam", "office-il", "onnum", "oru", "paranjathu", "paranju",
        "parayam", "pattilla", "pattum", "poyi", "pokam", "pokunnu", "pookunnu", "raathri", "ravile", "samayam",
        "santhosham", "scene", "shari", "seri", "shubharaathri", "suhruthu", "sukham", "sukhamaano", "tharanam", "tharumo",
        "thudangum", "und", "undo", "undu", "usthaad", "va", "vaa", "varilla", "varum", "varumo",
        "varunnu", "veedu", "veettil", "vellam", "venam", "venda", "vilikkaam", "vilikkam", "visheesham", "vishayam"
    )

    /**
     * Common Manglish spelling variants grouped so typing one surfaces related forms.
     */
    val MANGLISH_VARIANT_GROUPS: List<List<String>> = listOf(
        listOf("njan", "njaan"),
        listOf("naale", "nale"),
        listOf("evide", "evideya", "evideyaanu"),
        listOf("entha", "enthaanu"),
        listOf("engane", "enganeyundu"),
        listOf("sukham", "sukhamaano"),
        listOf("kaanaam", "kanam"),
        listOf("vilikkaam", "vilikkam"),
        listOf("chaaya", "chaya"),
        listOf("shari", "seri"),
        listOf("ippo", "ippol"),
        listOf("namaskaaram", "namaskaram"),
        listOf("macha", "machane"),
        listOf("achan", "achhan"),
        listOf("oopheesil", "office-il"),
        listOf("hoospittalil", "hospital-il"),
        listOf("skoolil", "school-il"),
        listOf("meettingil", "meeting-il"),
        listOf("phoonil", "phone-il")
    )

    /**
     * High-frequency next-word predictions keyed by normalized previous word.
     */
    val NEXT_WORD_BIGRAMS: Map<String, List<Pair<String, SuggestionLanguage>>> = mapOf(
        "njan" to listOf(
            "office-il" to SuggestionLanguage.MANGLISH,
            "varum" to SuggestionLanguage.MANGLISH,
            "veettil" to SuggestionLanguage.MANGLISH,
            "ready" to SuggestionLanguage.ENGLISH
        ),
        "njaan" to listOf(
            "office-il" to SuggestionLanguage.MANGLISH,
            "varum" to SuggestionLanguage.MANGLISH,
            "veettil" to SuggestionLanguage.MANGLISH,
            "ready" to SuggestionLanguage.ENGLISH
        ),
        "naale" to listOf(
            "kaanam" to SuggestionLanguage.MANGLISH,
            "varum" to SuggestionLanguage.MANGLISH,
            "office-il" to SuggestionLanguage.MANGLISH,
            "meeting" to SuggestionLanguage.ENGLISH
        ),
        "ningal" to listOf(
            "evideyaanu" to SuggestionLanguage.MANGLISH,
            "varumo" to SuggestionLanguage.MANGLISH,
            "sukhamaano" to SuggestionLanguage.MANGLISH
        ),
        "enikku" to listOf(
            "chaya" to SuggestionLanguage.MANGLISH,
            "venam" to SuggestionLanguage.MANGLISH,
            "ariyilla" to SuggestionLanguage.MANGLISH
        ),
        "entha" to listOf(
            "visheesham" to SuggestionLanguage.MANGLISH,
            "mone" to SuggestionLanguage.MANGLISH,
            "plan" to SuggestionLanguage.ENGLISH
        ),
        "good" to listOf(
            "morning" to SuggestionLanguage.ENGLISH,
            "night" to SuggestionLanguage.ENGLISH,
            "evening" to SuggestionLanguage.ENGLISH,
            "job" to SuggestionLanguage.ENGLISH
        ),
        "thank" to listOf(
            "you" to SuggestionLanguage.ENGLISH,
            "so" to SuggestionLanguage.ENGLISH
        ),
        "how" to listOf(
            "are" to SuggestionLanguage.ENGLISH,
            "is" to SuggestionLanguage.ENGLISH,
            "much" to SuggestionLanguage.ENGLISH
        ),
        "i" to listOf(
            "am" to SuggestionLanguage.ENGLISH,
            "will" to SuggestionLanguage.ENGLISH,
            "have" to SuggestionLanguage.ENGLISH,
            "need" to SuggestionLanguage.ENGLISH
        ),
        "see" to listOf(
            "you" to SuggestionLanguage.ENGLISH,
            "naale" to SuggestionLanguage.MANGLISH
        ),
        "ok" to listOf(
            "thanks" to SuggestionLanguage.ENGLISH,
            "shari" to SuggestionLanguage.MANGLISH,
            "naale" to SuggestionLanguage.MANGLISH
        ),
        "shari" to listOf(
            "appol" to SuggestionLanguage.MANGLISH,
            "kaanaam" to SuggestionLanguage.MANGLISH,
            "ok" to SuggestionLanguage.ENGLISH
        ),
        "please" to listOf(
            "check" to SuggestionLanguage.ENGLISH,
            "send" to SuggestionLanguage.ENGLISH,
            "share" to SuggestionLanguage.ENGLISH,
            "confirm" to SuggestionLanguage.ENGLISH
        ),
        "check" to listOf(
            "this" to SuggestionLanguage.ENGLISH,
            "the" to SuggestionLanguage.ENGLISH,
            "attached" to SuggestionLanguage.ENGLISH,
            "your" to SuggestionLanguage.ENGLISH
        ),
        "we" to listOf(
            "are" to SuggestionLanguage.ENGLISH,
            "will" to SuggestionLanguage.ENGLISH,
            "can" to SuggestionLanguage.ENGLISH
        ),
        "on" to listOf(
            "the" to SuggestionLanguage.ENGLISH,
            "my" to SuggestionLanguage.ENGLISH,
            "time" to SuggestionLanguage.ENGLISH
        )
    )

    /**
     * Context-aware 2-word phrase predictions (checked before single-word bigrams).
     */
    val NEXT_WORD_TRIGRAMS: Map<String, List<Pair<String, SuggestionLanguage>>> = mapOf(
        "i am" to listOf(
            "going" to SuggestionLanguage.ENGLISH,
            "working" to SuggestionLanguage.ENGLISH,
            "doing" to SuggestionLanguage.ENGLISH,
            "coming" to SuggestionLanguage.ENGLISH
        ),
        "how are" to listOf(
            "you" to SuggestionLanguage.ENGLISH,
            "things" to SuggestionLanguage.ENGLISH
        ),
        "please check" to listOf(
            "this" to SuggestionLanguage.ENGLISH,
            "the" to SuggestionLanguage.ENGLISH,
            "attached" to SuggestionLanguage.ENGLISH
        ),
        "thank you" to listOf(
            "so" to SuggestionLanguage.ENGLISH,
            "for" to SuggestionLanguage.ENGLISH,
            "very" to SuggestionLanguage.ENGLISH
        ),
        "i will" to listOf(
            "send" to SuggestionLanguage.ENGLISH,
            "check" to SuggestionLanguage.ENGLISH,
            "update" to SuggestionLanguage.ENGLISH,
            "call" to SuggestionLanguage.ENGLISH
        ),
        "njan innu" to listOf(
            "office-il" to SuggestionLanguage.MANGLISH,
            "varum" to SuggestionLanguage.MANGLISH,
            "busy" to SuggestionLanguage.ENGLISH
        ),
        "let me" to listOf(
            "know" to SuggestionLanguage.ENGLISH,
            "check" to SuggestionLanguage.ENGLISH,
            "send" to SuggestionLanguage.ENGLISH
        )
    )
}
