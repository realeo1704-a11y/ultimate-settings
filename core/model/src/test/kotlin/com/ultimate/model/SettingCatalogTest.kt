package com.ultimate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingCatalogTest {

    @Test
    fun idsAreUnique() {
        val duplicates = SettingCatalog.entries.groupBy { it.id }.filterValues { it.size > 1 }
        assertTrue("Duplicate ids: ${duplicates.keys}", duplicates.isEmpty())
    }

    @Test
    fun namespaceKeysAreUnique() {
        val duplicates = SettingCatalog.entries
            .groupBy { it.namespace to it.key }
            .filterValues { it.size > 1 }
        assertTrue("Duplicate namespace/key pairs: ${duplicates.keys}", duplicates.isEmpty())
    }

    @Test
    fun readOnlyEntriesAreNeverWritable() {
        val invalid = SettingCatalog.entries.filter {
            it.type == SettingValueType.READ_ONLY && it.writable
        }
        assertTrue("Read-only entries marked writable: ${invalid.map { it.id }}", invalid.isEmpty())
    }

    @Test
    fun choicesAreUniqueAndWellFormed() {
        SettingCatalog.entries.filter { it.type == SettingValueType.CHOICE }.forEach { definition ->
            assertTrue("${definition.id} needs choices", definition.choices.isNotEmpty())
            val values = definition.choices.map { it.value }
            assertEquals("${definition.id} has duplicate choice values", values.size, values.toSet().size)
            assertTrue("${definition.id} has a blank choice label", definition.choices.none { it.label.isBlank() })
        }
    }

    @Test
    fun numericRangesAreOrdered() {
        SettingCatalog.entries.forEach { definition ->
            val min = definition.minValue
            val max = definition.maxValue
            if (min != null && max != null) {
                assertTrue("${definition.id} has an inverted range", min <= max)
            }
            if (definition.step != null) assertTrue("${definition.id} has a non-positive step", definition.step!! > 0f)
        }
    }

    @Test
    fun technicalNameContainsNamespaceAndKey() {
        SettingCatalog.entries.forEach { definition ->
            assertTrue(definition.technicalName.contains(definition.namespace.label))
            assertTrue(definition.technicalName.endsWith(definition.key))
        }
    }

    @Test
    fun formattedValuesUseKnownLabels() {
        val timeout = SettingCatalog.find("screen_off_timeout")!!
        assertEquals("1 minute", timeout.formatStoredValue("60000"))
        assertEquals("Never", timeout.formatStoredValue("2147483647"))
        assertEquals("Not set", timeout.formatStoredValue(null))

        val brightness = SettingCatalog.find("screen_brightness")!!
        assertEquals("175 /255", brightness.formatStoredValue("175"))

        val developer = SettingCatalog.find("development_settings_enabled")!!
        assertEquals("On", developer.formatStoredValue("1"))
        assertFalse(developer.formatStoredValue("0") == "On")
    }

    @Test
    fun confirmationIsRequiredForMediumAndAboveWrites() {
        val high = SettingCatalog.entries.first { it.risk == RiskLevel.HIGH && it.writable }
        assertTrue(high.riskRequiresConfirmation())
        val low = SettingCatalog.find("screen_brightness")!!
        assertFalse(low.riskRequiresConfirmation())
    }
}