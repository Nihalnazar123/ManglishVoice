package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorClassifierTest {

    @Test
    fun `detects all standard password variations as sensitive`() {
        assertTrue(
            EditorClassifier.isSensitiveInput(
                EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_VARIATION_PASSWORD
            )
        )
        assertTrue(
            EditorClassifier.isSensitiveInput(
                EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            )
        )
        assertTrue(
            EditorClassifier.isSensitiveInput(
                EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        )
        assertTrue(
            EditorClassifier.isSensitiveInput(
                EditorClassifier.TYPE_CLASS_NUMBER or EditorClassifier.TYPE_NUMBER_VARIATION_PASSWORD
            )
        )
    }

    @Test
    fun `normal text and plain numbers are not sensitive`() {
        assertFalse(EditorClassifier.isSensitiveInput(EditorClassifier.TYPE_CLASS_TEXT))
        assertFalse(
            EditorClassifier.isSensitiveInput(
                EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_FLAG_MULTI_LINE
            )
        )
        assertFalse(EditorClassifier.isSensitiveInput(EditorClassifier.TYPE_CLASS_NUMBER))
        assertFalse(EditorClassifier.isSensitiveInput(0))
    }

    @Test
    fun `resolves explicit editor actions accurately`() {
        val singleLine = EditorClassifier.TYPE_CLASS_TEXT
        assertEquals(EditorAction.GO, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_GO))
        assertEquals(EditorAction.SEARCH, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_SEARCH))
        assertEquals(EditorAction.SEND, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_SEND))
        assertEquals(EditorAction.NEXT, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_NEXT))
        assertEquals(EditorAction.DONE, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_DONE))
        assertEquals(EditorAction.CUSTOM, EditorClassifier.resolveAction(singleLine, 0, actionId = 42))
        assertEquals(EditorAction.NONE, EditorClassifier.resolveAction(singleLine, EditorClassifier.IME_ACTION_NONE))
    }

    @Test
    fun `multiline editor prefers newline when no action or no enter action flag`() {
        val multiLine = EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_FLAG_MULTI_LINE
        assertEquals(EditorAction.NEWLINE, EditorClassifier.resolveAction(multiLine, EditorClassifier.IME_ACTION_NONE))
        assertEquals(
            EditorAction.NEWLINE,
            EditorClassifier.resolveAction(
                multiLine,
                EditorClassifier.IME_ACTION_SEND or EditorClassifier.IME_FLAG_NO_ENTER_ACTION
            )
        )
        assertEquals(EditorAction.SEND, EditorClassifier.resolveAction(multiLine, EditorClassifier.IME_ACTION_SEND))
    }

    @Test
    fun `shouldAutoCapitalize handles sentences words chars and passwords`() {
        val capSentences = EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_FLAG_CAP_SENTENCES
        assertTrue(EditorClassifier.shouldAutoCapitalize(capSentences, ""))
        assertTrue(EditorClassifier.shouldAutoCapitalize(capSentences, "Hello. "))
        assertTrue(EditorClassifier.shouldAutoCapitalize(capSentences, "Hi!\n"))
        assertFalse(EditorClassifier.shouldAutoCapitalize(capSentences, "Hello "))
        assertFalse(EditorClassifier.shouldAutoCapitalize(capSentences, "Hello."))

        val capWords = EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_FLAG_CAP_WORDS
        assertTrue(EditorClassifier.shouldAutoCapitalize(capWords, ""))
        assertTrue(EditorClassifier.shouldAutoCapitalize(capWords, "john "))
        assertFalse(EditorClassifier.shouldAutoCapitalize(capWords, "john"))

        val capChars = EditorClassifier.TYPE_CLASS_TEXT or EditorClassifier.TYPE_TEXT_FLAG_CAP_CHARACTERS
        assertTrue(EditorClassifier.shouldAutoCapitalize(capChars, "ab"))

        val passwordCap = EditorClassifier.TYPE_CLASS_TEXT or
            EditorClassifier.TYPE_TEXT_VARIATION_PASSWORD or
            EditorClassifier.TYPE_TEXT_FLAG_CAP_SENTENCES
        assertFalse(EditorClassifier.shouldAutoCapitalize(passwordCap, ""))
    }
}
