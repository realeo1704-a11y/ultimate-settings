package com.ultimate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetCatalogTest {

    @Test
    fun presetIdsAreUnique() {
        val duplicates = PresetCatalog.builtIn.groupBy { it.id }.filterValues { it.size > 1 }
        assertTrue("Duplicate preset ids: ${duplicates.keys}", duplicates.isEmpty())
    }

    @Test
    fun everyPresetHasActionsAndADescription() {
        PresetCatalog.builtIn.forEach { preset ->
            assertTrue("${preset.id} has no actions", preset.actions.isNotEmpty())
            assertTrue("${preset.id} has no description", preset.description.isNotBlank())
        }
    }

    @Test
    fun everyActionReferencesARealCatalogEntry() {
        PresetCatalog.builtIn.flatMap { it.actions }.forEach { action ->
            val definition = SettingCatalog.find(action.settingId)
            assertTrue("Unknown setting in preset: ${action.settingId}", definition != null)
        }
    }

    @Test
    fun presetsInheritTheHighestRiskOfTheirSettings() {
        val original = PresetCatalog.find("original_android")
        assertTrue("Original Android preset is missing", original != null)
        assertEquals(RiskLevel.HIGH, original!!.riskLevel)
    }

    @Test
    fun numericTargetsStayInsideDeclaredRanges() {
        PresetCatalog.builtIn.flatMap { it.actions }.forEach { action ->
            val definition = SettingCatalog.find(action.settingId) ?: return@forEach
            when (definition.type) {
                SettingValueType.INTEGER -> {
                    val parsed = action.targetValue.toLongOrNull()
                    assertTrue("${definition.id} target is not an integer", parsed != null)
                    definition.minValue?.let { assertTrue("${definition.id} target below min", parsed!! >= it) }
                    definition.maxValue?.let { assertTrue("${definition.id} target above max", parsed!! <= it) }
                }
                SettingValueType.FLOAT -> {
                    val parsed = action.targetValue.toFloatOrNull()
                    assertTrue("${definition.id} target is not a float", parsed != null)
                    definition.minValue?.let { assertTrue("${definition.id} target below min", parsed!! >= it) }
                    definition.maxValue?.let { assertTrue("${definition.id} target above max", parsed!! <= it) }
                }
                SettingValueType.CHOICE -> {
                    if (definition.choices.isNotEmpty()) {
                        assertTrue(
                            "${definition.id} target is not a declared choice",
                            definition.choices.any { it.value == action.targetValue }
                        )
                    }
                }
                else -> Unit
            }
        }
    }
}