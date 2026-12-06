package com.ultimate.data.repository

import com.ultimate.data.db.PresetDao
import com.ultimate.data.db.UserPresetEntity
import com.ultimate.model.PresetDefinition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class PresetRepository(
    private val dao: PresetDao
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    val customPresets: Flow<List<PresetDefinition>> = dao.observeAll().map { entities ->
        entities.mapNotNull { decode(it.payloadJson) }
    }

    suspend fun save(preset: PresetDefinition): PresetDefinition {
        require(preset.name.isNotBlank()) { "Preset name cannot be empty" }
        val saved = preset.copy(
            id = preset.id.ifBlank { "custom_${UUID.randomUUID()}" },
            builtIn = false
        )
        val now = System.currentTimeMillis()
        dao.upsert(
            UserPresetEntity(
                id = saved.id,
                name = saved.name,
                description = saved.description,
                payloadJson = json.encodeToString(saved),
                createdAt = if (preset.createdAt == 0L) now else preset.createdAt,
                updatedAt = now
            )
        )
        return saved
    }

    suspend fun upsertRaw(preset: PresetDefinition) {
        if (preset.builtIn) return
        val now = System.currentTimeMillis()
        dao.upsert(
            UserPresetEntity(
                id = preset.id,
                name = preset.name,
                description = preset.description,
                payloadJson = json.encodeToString(preset),
                createdAt = preset.createdAt.takeIf { it > 0 } ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun duplicate(preset: PresetDefinition): PresetDefinition {
        val copy = preset.copy(
            id = "custom_${UUID.randomUUID()}",
            name = "${preset.name} copy",
            builtIn = false,
            createdAt = System.currentTimeMillis()
        )
        return save(copy)
    }

    suspend fun find(id: String): PresetDefinition? =
        dao.find(id)?.let { decode(it.payloadJson) }

    suspend fun allCustom(): List<PresetDefinition> =
        dao.getAll().mapNotNull { decode(it.payloadJson) }

    fun encode(preset: PresetDefinition): String = json.encodeToString(preset)

    fun decode(jsonText: String): PresetDefinition? = try {
        json.decodeFromString<PresetDefinition>(jsonText).copy(builtIn = false)
    } catch (_: Throwable) {
        null
    }

    fun exportBundle(presets: List<PresetDefinition>): String =
        json.encodeToString(presets)
}
