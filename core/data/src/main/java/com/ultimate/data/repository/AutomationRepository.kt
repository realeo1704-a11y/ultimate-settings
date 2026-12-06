package com.ultimate.data.repository

import com.ultimate.data.db.AutomationDao
import com.ultimate.data.db.AutomationRuleEntity
import com.ultimate.model.AutomationActionType
import com.ultimate.model.AutomationConditionType
import com.ultimate.model.AutomationRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AutomationRepository(private val dao: AutomationDao) {

    val rules: Flow<List<AutomationRule>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun save(rule: AutomationRule): Long {
        require(rule.name.isNotBlank()) { "Automation name is required" }
        val entity = rule.toEntity()
        return if (rule.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity.copy(id = rule.id))
            rule.id
        }
    }

    suspend fun delete(rule: AutomationRule) = dao.delete(rule.toEntity())

    suspend fun getAll(): List<AutomationRule> = dao.getAll().map { it.toModel() }

    suspend fun find(id: Long): AutomationRule? = dao.find(id)?.toModel()

    suspend fun markRun(id: Long, message: String) {
        dao.markRun(id, System.currentTimeMillis(), message.take(500))
    }

    private fun AutomationRuleEntity.toModel() = AutomationRule(
        id = id,
        name = name,
        enabled = enabled,
        conditionType = runCatching { AutomationConditionType.valueOf(conditionType) }
            .getOrElse { AutomationConditionType.BATTERY_BELOW },
        threshold = threshold,
        startMinute = startMinute,
        endMinute = endMinute,
        actionType = runCatching { AutomationActionType.valueOf(actionType) }
            .getOrElse { AutomationActionType.OPEN_APP },
        settingId = settingId,
        actionValue = actionValue,
        createdAt = createdAt,
        lastRunAt = lastRunAt,
        lastResult = lastResult
    )

    private fun AutomationRule.toEntity() = AutomationRuleEntity(
        id = id,
        name = name,
        enabled = enabled,
        conditionType = conditionType.name,
        threshold = threshold,
        startMinute = startMinute,
        endMinute = endMinute,
        actionType = actionType.name,
        settingId = settingId,
        actionValue = actionValue,
        createdAt = createdAt,
        lastRunAt = lastRunAt,
        lastResult = lastResult
    )
}
