package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardStateTest {

    @Test
    fun `initial state is lowercase alpha`() {
        val state = KeyboardState()
        assertEquals(KeyboardMode.ALPHA, state.mode)
        assertEquals(ShiftState.OFF, state.shiftState)
        assertFalse(state.isUppercase())
        assertEquals("a", state.resolveKeyText("a"))
        assertEquals(KeyboardLayout.ALPHA_ROW_1, state.currentRows().first)
    }

    @Test
    fun `shift cycles off to on to locked to off`() {
        val s1 = KeyboardState().onShiftTapped()
        assertEquals(ShiftState.ON, s1.shiftState)
        assertTrue(s1.isUppercase())
        assertEquals("A", s1.resolveKeyText("a"))

        val s2 = s1.onShiftTapped()
        assertEquals(ShiftState.LOCKED, s2.shiftState)
        assertTrue(s2.isUppercase())

        val s3 = s2.onShiftTapped()
        assertEquals(ShiftState.OFF, s3.shiftState)
        assertFalse(s3.isUppercase())
    }

    @Test
    fun `single shift resets after one character while locked persists`() {
        val singleShift = KeyboardState(shiftState = ShiftState.ON)
        assertEquals(ShiftState.OFF, singleShift.onCharacterCommitted().shiftState)

        val locked = KeyboardState(shiftState = ShiftState.LOCKED)
        assertEquals(ShiftState.LOCKED, locked.onCharacterCommitted().shiftState)
    }

    @Test
    fun `mode toggle switches between alpha and symbols and resets shift`() {
        val alphaUpper = KeyboardState(mode = KeyboardMode.ALPHA, shiftState = ShiftState.ON)
        val symbols = alphaUpper.onToggleMode()
        assertEquals(KeyboardMode.SYMBOLS, symbols.mode)
        assertEquals(ShiftState.OFF, symbols.shiftState)
        assertFalse(symbols.isUppercase())
        assertEquals(KeyboardLayout.SYMBOLS_ROW_1, symbols.currentRows().first)
        assertEquals("1", symbols.resolveKeyText("1"))

        val ignoredShift = symbols.onShiftTapped()
        assertEquals(ShiftState.OFF, ignoredShift.shiftState)

        val backToAlpha = symbols.onToggleMode()
        assertEquals(KeyboardMode.ALPHA, backToAlpha.mode)
        assertEquals(ShiftState.OFF, backToAlpha.shiftState)
    }

    @Test
    fun `secondary symbols page toggles cleanly and returns to alpha`() {
        val sym1 = KeyboardState(mode = KeyboardMode.SYMBOLS)
        assertTrue(sym1.currentRows().second.contains("$"))
        assertTrue(sym1.currentRows().second.contains("₹"))
        assertTrue(sym1.currentRows().second.contains("%"))

        val sym2 = sym1.onToggleMoreSymbols()
        assertEquals(KeyboardMode.SYMBOLS_MORE, sym2.mode)
        assertEquals(KeyboardLayout.SYMBOLS_MORE_ROW_1, sym2.currentRows().first)

        val backToSym1 = sym2.onToggleMoreSymbols()
        assertEquals(KeyboardMode.SYMBOLS, backToSym1.mode)

        val alpha = sym2.onToggleMode()
        assertEquals(KeyboardMode.ALPHA, alpha.mode)
    }

    @Test
    fun `applyAutoCap respects caps lock and alpha mode`() {
        assertEquals(ShiftState.ON, KeyboardState().applyAutoCap(true).shiftState)
        assertEquals(ShiftState.OFF, KeyboardState(shiftState = ShiftState.ON).applyAutoCap(false).shiftState)
        assertEquals(ShiftState.LOCKED, KeyboardState(shiftState = ShiftState.LOCKED).applyAutoCap(false).shiftState)
        assertEquals(ShiftState.OFF, KeyboardState(mode = KeyboardMode.SYMBOLS).applyAutoCap(true).shiftState)
    }

    @Test
    fun `doubleSpacePeriodHelper converts only valid rapid double spaces`() {
        assertTrue(DoubleSpacePeriodHelper.shouldConvert(true, false, 1200L, 1000L, "hello "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(false, false, 1200L, 1000L, "hello "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(true, true, 1200L, 1000L, "hello "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(true, false, 1800L, 1000L, "hello "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(true, false, 1200L, 1000L, "hello. "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(true, false, 1200L, 1000L, "hello  "))
        assertFalse(DoubleSpacePeriodHelper.shouldConvert(true, false, 1200L, 1000L, "hello"))
    }
}
