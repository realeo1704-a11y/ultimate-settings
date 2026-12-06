package com.ultimate.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingValuesTest {

    @Test
    fun booleansMatchAcrossFrameworkSpellings() {
        assertTrue(settingsValuesEquivalent("1", "true"))
        assertTrue(settingsValuesEquivalent("0", "false"))
        assertFalse(settingsValuesEquivalent("1", "0"))
        assertFalse(settingsValuesEquivalent("on", "1"))
    }

    @Test
    fun numbersIgnoreHarmlessPrecision() {
        assertTrue(settingsValuesEquivalent("1.0", "1"))
        assertTrue(settingsValuesEquivalent("0.5", "0.500"))
        assertFalse(settingsValuesEquivalent("0.5", "1.0"))
    }

    @Test
    fun whitespaceAndMissingValuesAreHandled() {
        assertTrue(settingsValuesEquivalent(" 1 ", "1"))
        assertTrue(settingsValuesEquivalent(null, null))
        assertTrue(settingsValuesEquivalent(null, "  "))
        assertFalse(settingsValuesEquivalent(null, "1"))
    }

    @Test
    fun choicesStayExact() {
        assertTrue(settingsValuesEquivalent("adaptive", "adaptive"))
        assertFalse(settingsValuesEquivalent("Adaptive", "adaptive"))
    }
}
