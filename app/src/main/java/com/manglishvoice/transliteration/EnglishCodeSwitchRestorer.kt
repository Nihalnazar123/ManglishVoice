package com.manglishvoice.transliteration

/**
 * Restores English words that Malayalam-script speech recognizers (TinyASR / Android `ml-IN`)
 * wrote phonetically in Malayalam script, while keeping genuine Malayalam words in Manglish and
 * leaving already-English/Latin tokens completely untouched.
 *
 * Uses a two-stage strategy:
 * 1. Exact/suffixed match against high-confidence English loanwords, IT/job terminology, and
 *    Kerala/global company, park, and product names.
 * 2. Phonetic-skeleton normalization (e.g., `ph`→`f`, `oo`→`o`, `ee`→`e`, `tt`→`t`, `b`↔`p`,
 *    `ch`↔`j`, `v`↔`w`, trailing half-vowel `u` drop) so minor transliteration spelling variants
 *    (`inphoobaarkkil` / `inphoparkkil`, `soophttveyar` / `sophtveyar`, `enchineeyar` /
 *    `enjineeyar`) all restore cleanly without enumerating every possible vowel-doubling variant.
 *
 * Ambiguous tokens and native Malayalam words are never rewritten.
 */
object EnglishCodeSwitchRestorer {

    private val TOKEN_REGEX = Regex("[A-Za-z]+(?:-[A-Za-z]+)*")

    /**
     * Exact lowercase phonetic-to-English mappings (handles irregular phonetic renderings where
     * skeleton matching alone would be too fuzzy or ambiguous).
     */
    private val EXACT_RESTORE_MAP: Map<String, String> = mapOf(
        // Exact user-reported variants
        "inphoobaarkk" to "Infopark",
        "inphopaarkk" to "Infopark",
        "infopaarkk" to "Infopark",
        "inphopark" to "Infopark",
        "soophttveyar" to "software",
        "soophttuveyar" to "software",
        "soophtveyar" to "software",
        "soophtuveyar" to "software",
        "sophttveyar" to "software",
        "sophttuveyar" to "software",
        "sophtveyar" to "software",
        "softveyar" to "software",
        "softweyar" to "software",
        "enchineeyar" to "engineer",
        "enjineeyar" to "engineer",
        "enjeneeyar" to "engineer",
        "inchineeyar" to "engineer",
        "testtar" to "tester",
        "testter" to "tester",
        "testtu" to "test",
        "testt" to "test",
        "varkku" to "work",
        "varkk" to "work",
        "verkku" to "work",
        // Common workplace / IT / daily loanwords
        "oophees" to "office",
        "ofees" to "office",
        "ophis" to "office",
        "hoospittal" to "hospital",
        "hospittal" to "hospital",
        "skool" to "school",
        "koollej" to "college",
        "koolleej" to "college",
        "meetting" to "meeting",
        "meettig" to "meeting",
        "phoon" to "phone",
        "kambani" to "company",
        "kompani" to "company",
        "kamppani" to "company",
        "proojektt" to "project",
        "projektt" to "project",
        "proojekt" to "project",
        "devalappar" to "developer",
        "devlappar" to "developer",
        "maanaejar" to "manager",
        "manejar" to "manager",
        "maanejar" to "manager",
        "diseinar" to "designer",
        "disainar" to "designer",
        "sista" to "system",
        "sisttam" to "system",
        "sistam" to "system",
        "aapp" to "app",
        "aap" to "app",
        "kompyuttar" to "computer",
        "kampyuuttar" to "computer",
        "kampyuttar" to "computer",
        "laapttopp" to "laptop",
        "laapttoopp" to "laptop",
        "inṭarnet" to "internet",
        "inttarnett" to "internet",
        "intarnett" to "internet",
        "inṭarnett" to "internet",
        "vebsaitt" to "website",
        "vebsaittu" to "website",
        "sarvar" to "server",
        "daattaabeys" to "database",
        "daattabeys" to "database",
        "bakkend" to "backend",
        "phranttend" to "frontend",
        "phrondend" to "frontend",
        "klauḍ" to "cloud",
        "klowd" to "cloud",
        "kodd" to "code",
        "kood" to "code",
        "bag" to "bug",
        "ripoortt" to "report",
        "rippoorṭ" to "report",
        "maeyil" to "mail",
        "imeyil" to "email",
        "eemeeyil" to "email",
        "messej" to "message",
        "mesej" to "message",
        "koall" to "call",
        "kool" to "call",
        "viidiyoo" to "video",
        "vidiyoo" to "video",
        "oodiyoo" to "audio",
        "teem" to "team",
        "teemu" to "team",
        "klaayant" to "client",
        "klaayantt" to "client",
        "onlain" to "online",
        "oonlain" to "online",
        "oophlain" to "offline",
        "oflain" to "offline",
        "aanddrooyd" to "Android",
        "androoyd" to "Android",
        "aandrooyid" to "Android",
        "vaattssapp" to "WhatsApp",
        "vaattsapp" to "WhatsApp",
        "vaattsaapp" to "WhatsApp",
        "insttagraam" to "Instagram",
        "instagraam" to "Instagram",
        "teligraam" to "Telegram",
        "gugil" to "Google",
        "googgil" to "Google",
        "guugil" to "Google",
        "yoottyuub" to "YouTube",
        "yuutyuub" to "YouTube",
        "tekknoopaarkk" to "Technopark",
        "tekknoopark" to "Technopark",
        "saibarpaarkk" to "Cyberpark",
        "saibarpark" to "Cyberpark",
        // Real-device spoken variants (v2)
        "projaktu" to "project",
        "projakt" to "project",
        "proojaktu" to "project",
        "kampleettu" to "complete",
        "kampleett" to "complete",
        "kamplitt" to "complete",
        "apdeettu" to "update",
        "apdeett" to "update",
        "apdettu" to "update",
        "koonphigreeshan" to "configuration",
        "konphigreeshan" to "configuration",
        "konphigareshan" to "configuration",
        "koonfigareshan" to "configuration",
        "cheenchu" to "change",
        "cheench" to "change",
        "chenj" to "change",
        "cheenj" to "change",
        "testtimgu" to "testing",
        "testting" to "testing",
        "testtimg" to "testing",
        "aandu" to "and",
        "oottoomeeshan" to "automation",
        "oottoomeshan" to "automation",
        "ottoomeshan" to "automation",
        "ottomeeshan" to "automation",
        "klayant" to "client",
        "klayanteyoo" to "client-inu",
        "klayantinu" to "client-inu",
        "klayanttinu" to "client-inu",
        "devalappeezhsu" to "developer",
        "devalapparsu" to "developers",
        "bagu" to "bug",
        "baksu" to "bugs",
        "phiksu" to "fix",
        "phiks" to "fix",
        "sheyar" to "share",
        "rippoorttu" to "report",
        "rippoortt" to "report",
        "meyil" to "mail",
        "aplikkeeshan" to "application",
        "aaplikkeeshan" to "application",
        "aplikeeshan" to "application",
        "ooppan" to "open",
        "oppan" to "open",
        "nyoo" to "new",
        "nyuu" to "new",
        "ran" to "run",
        "erar" to "error",
        "eraru" to "error",
        "prodakshan" to "production",
        "rileesu" to "release",
        "rilees" to "release",
        "prippayar" to "prepare",
        "kanakshan" to "connection",
        "konekshan" to "connection",
        "mood" to "mode",
        "vooyisu" to "voice",
        "vooyis" to "voice",
        "reganishan" to "recognition",
        "rekagnishan" to "recognition",
        "kanveerttadu" to "converted",
        "kanveertted" to "converted",
        "teksttu" to "text",
        "tekstt" to "text",
        "dayarakttu" to "directly",
        "dairekttu" to "direct",
        "messeeju" to "message",
        "messeej" to "message",
        "books" to "box",
        "booksu" to "box",
        "insedu" to "insert",
        "insertt" to "insert",
        "inserttu" to "insert"
    )

    /**
     * Canonical English words indexed by phonetic skeleton so transliteration variants
     * (`inphopaarkk`, `inphoobaarkk`, `soophtveyar`, `soophttveyar`, etc.) restore automatically.
     */
    private val CANONICAL_ENGLISH_WORDS: List<String> = listOf(
        // Tech, IT, engineering & job titles
        "software", "hardware", "engineer", "engineering", "tester", "testing", "test",
        "developer", "programmer", "manager", "designer", "analyst", "architect", "consultant",
        "intern", "internship", "admin", "support", "project", "product", "system", "network",
        "server", "database", "frontend", "backend", "fullstack", "devops", "security",
        "automation", "manual", "application", "mobile", "website", "internet", "online",
        "offline", "computer", "laptop", "keyboard", "screen", "camera", "microphone",
        "speaker", "battery", "charger", "update", "install", "download", "upload", "settings",
        "login", "logout", "password", "account", "profile", "backup", "release", "version",
        "branch", "commit", "merge", "deploy", "sprint", "review", "meeting", "deadline",
        "report", "ticket", "issue", "status", "client", "customer", "company", "office",
        "salary", "interview", "resume", "career", "work", "working", "team", "lead",
        "configuration", "configure", "change", "complete", "completed", "pending", "approved",
        "confirm", "confirmed", "finish", "finished", "submit", "build", "debug", "feature",
        "production", "staging", "environment", "script", "query", "document", "format",
        "browser", "window", "display", "connect", "disconnect", "refresh", "restart", "reset",
        "uninstall", "loading", "coding", "checking", "running", "billing", "booking", "invoice",
        "contact", "forward", "reply", "and",
        // Companies, tech parks, products & apps
        "Infopark", "Technopark", "Cyberpark", "Google", "Android", "WhatsApp", "Instagram",
        "Telegram", "YouTube", "Gmail", "Chrome", "GitHub", "Microsoft", "Apple", "Amazon",
        "Flipkart", "Infosys", "Wipro", "Accenture", "Cognizant", "Deloitte",
        // Everyday English words commonly code-switched in Kerala Malayalam
        "hello", "sorry", "please", "thanks", "thank", "welcome", "ready", "confirm",
        "cancel", "delete", "share", "copy", "paste", "check", "start", "stop", "open",
        "close", "send", "save", "edit", "search", "number", "email", "message", "phone",
        "video", "audio", "photo", "image", "file", "folder", "link", "address", "location",
        "morning", "evening", "night", "today", "tomorrow", "school", "college", "hospital",
        "doctor", "police", "station", "airport", "ticket", "hotel", "restaurant", "market",
        "bank", "payment", "order", "delivery", "service", "problem", "solution", "idea",
        "plan", "time", "minute", "second", "week", "month", "year", "family", "friend",
        "birthday", "wedding", "party", "travel", "driving", "licence", "traffic", "signal",
        "power", "current", "charge", "balance", "recharge", "offer", "discount", "price"
    )

    /**
     * Common Malayalam case/inflection suffixes attached directly to English stems in speech
     * (e.g., `office-il`, `Infopark-il`, `phone-kku`, `meeting-il`).
     * Ordered longest-first so `-iloode` matches before `-il`.
     */
    private val CASE_SUFFIXES: List<String> = listOf(
        "iloode", "ilninnum", "ilaanu", "aayittu", "aayaal", "kkum", "nte", "ode", "ile", "kku", "inu", "il", "nu"
    )

    /**
     * Verbal/copula suffixes that speakers often fuse directly onto an English word with no space
     * (e.g., `complete aayal` -> `kampleettaayaal`). Separated with a space instead of a hyphen.
     */
    private val FUSED_WORD_SUFFIXES: List<String> = listOf(
        "aayaal", "aayittu", "aayi", "aanu"
    )

    private val SKELETON_INDEX: Map<String, String> by lazy {
        val map = LinkedHashMap<String, String>()
        for (word in CANONICAL_ENGLISH_WORDS) {
            val skel = phoneticSkeleton(word)
            // Keep first canonical entry on rare collisions and ignore overly short skeletons
            // to avoid false positives on native Malayalam words.
            if (skel.length >= 4 && !map.containsKey(skel)) {
                map[skel] = word
            }
        }
        map
    }

    /**
     * Restores phonetically transliterated English words inside [text] while preserving existing
     * English/Latin words, Malayalam words, punctuation, whitespace, and word order.
     */
    fun restore(text: String): String {
        if (text.isBlank()) return text

        return TOKEN_REGEX.replace(text) { match ->
            val token = match.value
            // Preserve already-hyphenated code-switched forms like "Infopark-il" verbatim.
            if (token.contains('-')) {
                val parts = token.split('-', limit = 2)
                val restoredStem = restoreStem(parts[0])
                return@replace if (restoredStem != null) {
                    "${preserveCase(parts[0], restoredStem)}-${parts[1]}"
                } else {
                    token
                }
            }
            restoreWholeOrSuffixed(token)
        }
    }

    private fun restoreWholeOrSuffixed(token: String): String {
        val lower = token.lowercase()

        // 1. Direct whole-token lookup.
        restoreStem(lower)?.let { canonical ->
            return preserveCase(token, canonical)
        }

        // 2. Check fused English stem + Malayalam verbal suffix (e.g., "kampleettaayaal" -> "complete aayaal").
        for (fused in FUSED_WORD_SUFFIXES) {
            if (lower.length >= fused.length + 4 && lower.endsWith(fused)) {
                val stem = lower.removeSuffix(fused)
                val canonical = restoreStem(stem)
                if (canonical != null) {
                    return "${preserveCase(token, canonical)} $fused"
                }
            }
        }

        // 3. Check English stem + Malayalam case suffix (e.g., "inphoobaarkkil" -> "Infopark-il").
        for (suffix in CASE_SUFFIXES) {
            if (lower.length >= suffix.length + 4 && lower.endsWith(suffix)) {
                val stem = lower.removeSuffix(suffix)
                val canonical = restoreStem(stem)
                if (canonical != null) {
                    return "${preserveCase(token, canonical)}-$suffix"
                }
            }
        }

        return token
    }

    private fun restoreStem(rawLower: String): String? {
        val lower = rawLower.lowercase()
        EXACT_RESTORE_MAP[lower]?.let { return it }
        // Try dropping a single Malayalam trailing half-vowel "u" (e.g., "varkku" -> "varkk").
        val stripped = if (lower.length >= 5 && lower.endsWith('u')) {
            lower.dropLast(1)
        } else {
            lower
        }
        EXACT_RESTORE_MAP[stripped]?.let { return it }

        // Do not run fuzzy skeleton matching on short tokens (prevents false positives on Malayalam).
        if (stripped.length < 4) return null
        val skel = phoneticSkeleton(stripped)
        if (skel.length < 4) return null
        return SKELETON_INDEX[skel]
    }

    /**
     * Produces a coarse phonetic skeleton neutralizing Malayalam-to-English transliteration quirks:
     * `ph`->`f`, `oo/uu`->`o/u`, `ee`->`e`, `aa`->`a`, `ch/j/g`->`j`, `b/p`->`p`, `d/t`->`t`,
     * `v/w`->`v`, double consonants collapsed, and final half-vowel `u` removed.
     */
    internal fun phoneticSkeleton(word: String): String {
        if (word.isEmpty()) return ""
        var s = word.lowercase()
            .replace("ph", "f")
            .replace("th", "t")
            .replace("sh", "s")
            .replace("ch", "j")
            .replace("zh", "l")
            .replace("qu", "k")
            .replace("ck", "k")
            .replace("x", "ks")
            .replace("w", "v")
            .replace("z", "s")
            .replace("c", "k")
            .replace("g", "j")
            .replace("b", "p")
            .replace("d", "t")
            // Malayalam anusvara (ം) before velar/bilabial often transliterates as "mj"/"mp" instead of "ng"/"np".
            .replace("mj", "nj")
            .replace("tion", "san")
            .replace("shan", "san")
            .replace("au", "o")

        // Collapse long vowels & semivowel glides commonly inserted in Malayalam script.
        s = s.replace(Regex("a+"), "a")
            .replace(Regex("e+"), "e")
            .replace(Regex("i+"), "i")
            .replace(Regex("o+"), "o")
            .replace(Regex("u+"), "u")
            .replace("eya", "a")
            .replace("iya", "a")

        // Collapse consecutive duplicate letters (e.g., "tt" -> "t", "kk" -> "k").
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (sb.isEmpty() || sb[sb.length - 1] != ch) {
                sb.append(ch)
            }
        }
        var out = sb.toString()
        if (out.length >= 4 && out.endsWith('u')) {
            out = out.dropLast(1)
        }
        return out
    }

    private fun preserveCase(original: String, canonical: String): String {
        // Keep canonical capitalization for proper nouns/brands (e.g., Infopark, WhatsApp, Google).
        if (canonical.any { it.isUpperCase() }) return canonical
        return if (original.firstOrNull()?.isUpperCase() == true) {
            canonical.replaceFirstChar { it.uppercaseChar() }
        } else {
            canonical
        }
    }
}
