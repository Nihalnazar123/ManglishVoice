package com.manglishvoice.suggestions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnglishDictionaryIndexTest {

    private fun loadBundledIndex(): EnglishDictionaryIndex {
        val candidates = listOf(
            File("src/main/assets/en_words.bin"),
            File("app/src/main/assets/en_words.bin")
        )
        val asset = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate en_words.bin asset from ${File(".").absolutePath}")
        return asset.inputStream().use { EnglishDictionaryIndex.fromGzipStream(it) }
    }

    @Test
    fun `bundled dictionary loads 370k plus clean English words`() {
        val index = loadBundledIndex()
        assertTrue("Expected >= 370000 words, got ${index.size}", index.size >= 370_000)
        assertTrue(index.contains("software"))
        assertTrue(index.contains("developer"))
        assertTrue(index.contains("development"))
        assertTrue(index.contains("application"))
        assertTrue(index.contains("applicable"))
        assertTrue(index.contains("architecture"))
        assertTrue(index.contains("algorithm"))
        assertTrue(index.contains("configuration"))
    }

    @Test
    fun `all 147 common technical and advanced test words exist and suggest cleanly`() {
        val index = loadBundledIndex()
        val testWords = """
            about above accept account action actually address after again against almost already always
            another answer anything anywhere application available beautiful because become before believe
            between business calendar carefully certain change check children comfortable company complete
            computer condition continue correct customer different difficult during education enough
            especially everything example experience explain family favorite finally following forgot
            friendly general government happened important information instead interest language learning
            message necessary nothing obviously opportunity probably problem professional quality question
            remember request response something sometimes straight success suggestion support technology
            together tomorrow understand usually whether without working yesterday
            accessibility asynchronous authentication authorization autocomplete benchmarking compatibility
            configuration cryptography cybersecurity decryption deployment dependency distributed encryption
            endpoint infrastructure integration interoperability Kubernetes microservice middleware monitoring
            observability orchestration performance provisioning regression reliability reproducibility
            scalability serialization troubleshooting virtualization verification vulnerability
            antidisestablishmentarianism characteristically compartmentalization conscientiousness
            counterproductive deinstitutionalization disproportionately electroencephalogram
            incomprehensible interdisciplinary misinterpretation misrepresentation otorhinolaryngology
            phenomenological professionalism representativeness responsibilities uncharacteristically
        """.trim().split(Regex("\\s+"))

        val missing = testWords.filterNot { index.contains(it.lowercase()) }
        assertTrue("Missing ${missing.size} words: $missing", missing.isEmpty())

        // Also confirm prefix lookup returns each exact word for a meaningful prefix.
        val engine = BilingualSuggestionEngine(englishIndexProvider = { index })
        val sampleLongWords = listOf(
            "antidisestablishmentarianism",
            "otorhinolaryngology",
            "compartmentalization",
            "interoperability",
            "observability",
            "kubernetes",
            "microservice",
            "virtualization",
            "authentication",
            "understand"
        )
        for (word in sampleLongWords) {
            val prefixLen = if (word.length >= 20) word.length - 6 else minOf(6, word.length - 1)
            val prefix = word.take(prefixLen)
            val suggestions = engine.suggest(prefix, null, 8).map { it.text.lowercase() }
            assertTrue("Prefix '$prefix' did not surface '$word': $suggestions", suggestions.contains(word))
        }
    }

    @Test
    fun `prefix completion matches required spec examples`() {
        val index = loadBundledIndex()
        val engine = BilingualSuggestionEngine(englishIndexProvider = { index })

        val soft = engine.suggest("soft", null, 8).map { it.text.lowercase() }
        assertTrue("Expected soft/software/softly in $soft", soft.containsAll(listOf("soft", "software", "softly")))

        val develop = engine.suggest("develop", null, 8).map { it.text.lowercase() }
        assertTrue("Expected develop/developer/development in $develop", develop.containsAll(listOf("develop", "developer", "development")))

        val test = engine.suggest("test", null, 8).map { it.text.lowercase() }
        assertTrue("Expected test/tester/testing in $test", test.containsAll(listOf("test", "tester", "testing")))

        val app = engine.suggest("app", null, 8).map { it.text.lowercase() }
        assertTrue("Expected app/application/applicable in $app", app.containsAll(listOf("app", "application", "applicable")))
    }

    @Test
    fun `context-aware 2-word predictions match spec examples`() {
        val engine = BilingualSuggestionEngine()

        val iam = engine.suggestWithContext("", previousWord = "am", earlierWord = "i", maxResults = 6)
            .map { it.text.lowercase() }
        assertEquals(listOf("going", "working", "doing", "coming"), iam)

        val howAre = engine.suggestWithContext("", previousWord = "are", earlierWord = "how", maxResults = 6)
            .map { it.text.lowercase() }
        assertEquals(listOf("you", "things"), howAre)

        val pleaseCheck = engine.suggestWithContext("", previousWord = "check", earlierWord = "please", maxResults = 6)
            .map { it.text.lowercase() }
        assertEquals(listOf("this", "the", "attached"), pleaseCheck)
    }

    @Test
    fun `unified bar mixes English and Manglish without duplicates`() {
        val index = loadBundledIndex()
        val engine = BilingualSuggestionEngine(englishIndexProvider = { index })

        val results = engine.suggest("a", null, 8)
        val langs = results.map { it.language }.toSet()
        assertTrue("Expected ENGLISH in $results", langs.contains(SuggestionLanguage.ENGLISH))
        assertTrue("Expected MANGLISH in $results", langs.contains(SuggestionLanguage.MANGLISH))
        assertEquals(results.size, results.map { it.text.lowercase() }.toSet().size)
    }

    @Test
    fun `personal dictionary and usage frequency boost ranking`() {
        val index = loadBundledIndex()
        val engine = BilingualSuggestionEngine(
            personalWordsProvider = { setOf("Kozhikode") },
            usageCountsProvider = { mapOf("softly" to 10) },
            englishIndexProvider = { index }
        )

        val personal = engine.suggest("kozh", null, 5).map { it.text }
        assertTrue(personal.contains("Kozhikode"))

        val boosted = engine.suggest("soft", null, 6).map { it.text.lowercase() }
        assertTrue("Expected softly boosted near top: $boosted", boosted.indexOf("softly") in 0..2)
    }

    @Test
    fun `misspelled English word returns near match correction`() {
        val index = loadBundledIndex()
        val near = index.lookupNearMatches("sofware", 3).map { it.first }
        assertTrue("Expected 'software' near 'sofware', got $near", near.contains("software"))
    }

    @Test
    fun `prefix lookup stays fast under 5ms average`() {
        val index = loadBundledIndex()
        val prefixes = listOf("a", "ap", "app", "co", "com", "dev", "in", "pro", "sof", "te", "tes", "wor")
        val startNs = System.nanoTime()
        repeat(10) {
            for (p in prefixes) {
                index.lookupPrefix(p, 8)
            }
        }
        val totalMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgMs = totalMs / (prefixes.size * 10)
        assertTrue("Expected avg prefix lookup < 5ms, was ${avgMs}ms", avgMs < 5.0)
    }
}
