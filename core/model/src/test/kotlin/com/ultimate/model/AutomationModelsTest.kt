package com.ultimate.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationModelsTest {

    @Test
    fun settingActionUsesHumanTitle() {
        val rule = AutomationRule(
            name = "Test",
            conditionType = AutomationConditionType.BATTERY_ABOVE,
            actionType = AutomationActionType.SET_SETTING,
            settingId = "doze_always_on",
            actionValue = "1"
        )
        assertEquals("Set Always-on display", rule.actionLabel())
    }

    @Test
    fun unknownSettingFallsBackToItsId() {
        val rule = AutomationRule(
            name = "Test",
            conditionType = AutomationConditionType.CHARGING,
            actionType = AutomationActionType.SET_SETTING,
            settingId = "not_in_catalog",
            actionValue = "1"
        )
        assertEquals("Set not_in_catalog", rule.actionLabel())
    }

    @Test
    fun conditionLabelsCoverThresholdsAndTime() {
        val battery = AutomationRule(
            name = "Battery",
            conditionType = AutomationConditionType.BATTERY_BELOW,
            threshold = 15,
            actionType = AutomationActionType.WIFI_OFF
        )
        assertEquals("Battery < 15%", battery.conditionLabel())

        val overnight = AutomationRule(
            name = "Night",
            conditionType = AutomationConditionType.TIME_WINDOW,
            startMinute = 22 * 60 + 30,
            endMinute = 7 * 60,
            actionType = AutomationActionType.WIFI_OFF
        )
        assertTrue(overnight.conditionLabel().contains("22:30"))
        assertTrue(overnight.conditionLabel().contains("07:00"))
    }
}