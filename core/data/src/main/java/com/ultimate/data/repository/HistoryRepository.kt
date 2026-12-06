package com.ultimate.data.repository

import com.ultimate.data.db.ChangeRecordEntity
import com.ultimate.data.db.HistoryDao
import com.ultimate.model.BackupHistoryEntry
import com.ultimate.model.SettingDefinition
import com.ultimate.system.settings.SettingWriteResult
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: HistoryDao) {

    fun observeAll(): Flow<List<ChangeRecordEntity>> = dao.observeAll()

    fun observeRecent(limit: Int = 8): Flow<List<ChangeRecordEntity>> = dao.observeRecent(limit)

    suspend fun record(
        definition: SettingDefinition?,
        namespace: String,
        key: String,
        title: String,
        previous: String?,
        newValue: String,
        method: String,
        success: Boolean,
        message: String
    ): Long = dao.insert(
        ChangeRecordEntity(
            timestamp = System.currentTimeMillis(),
            settingId = definition?.id,
            namespace = namespace,
            key = key,
            title = title,
            previousValue = previous,
            newValue = newValue,
            method = method,
            success = success,
            message = message
        )
    )

    suspend fun record(result: SettingWriteResult): Long = record(
        definition = result.definition,
        namespace = result.definition.namespace.folder,
        key = result.definition.key,
        title = result.definition.title,
        previous = result.previousValue,
        newValue = result.requestedValue,
        method = result.method,
        success = result.success,
        message = result.message
    )

    suspend fun recordCommand(
        title: String,
        namespace: String,
        key: String,
        previous: String?,
        newValue: String,
        method: String,
        success: Boolean,
        message: String
    ): Long = record(null, namespace, key, title, previous, newValue, method, success, message)

    suspend fun find(id: Long): ChangeRecordEntity? = dao.find(id)

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun clear() = dao.clear()

    suspend fun canRestore(record: ChangeRecordEntity): Boolean =
        record.success && record.previousValue != null && record.settingId != null

    suspend fun exportRows(): List<BackupHistoryEntry> = dao.getAll().map {
        BackupHistoryEntry(
            timestamp = it.timestamp,
            settingId = it.settingId,
            title = it.title,
            namespace = it.namespace,
            key = it.key,
            previousValue = it.previousValue,
            newValue = it.newValue,
            method = it.method,
            success = it.success,
            message = it.message
        )
    }
}
