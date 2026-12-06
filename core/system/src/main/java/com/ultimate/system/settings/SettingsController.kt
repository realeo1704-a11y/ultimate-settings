package com.ultimate.system.settings

import android.Manifest
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.ultimate.model.AccessTier
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingNamespace
import com.ultimate.model.SettingValueState
import com.ultimate.model.SettingValueType
import com.ultimate.system.shizuku.ShizukuManager
import com.ultimate.system.shizuku.ShellCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class SettingWriteResult(
    val definition: SettingDefinition,
    val previousValue: String?,
    val requestedValue: String,
    val actualValue: String?,
    val success: Boolean,
    val verified: Boolean,
    val method: String,
    val message: String,
    val commandOutput: String = ""
)

class SettingsController(
    private val context: Context,
    private val shizuku: ShizukuManager
) {
    private val resolver: ContentResolver = context.contentResolver

    fun read(def: SettingDefinition): String? = try {
        when (def.namespace) {
            SettingNamespace.SYSTEM -> Settings.System.getString(resolver, def.key)
            SettingNamespace.GLOBAL -> Settings.Global.getString(resolver, def.key)
            SettingNamespace.SECURE -> Settings.Secure.getString(resolver, def.key)
        }
    } catch (_: Throwable) {
        null
    }

    fun readRaw(namespace: SettingNamespace, key: String): String? = try {
        when (namespace) {
            SettingNamespace.SYSTEM -> Settings.System.getString(resolver, key)
            SettingNamespace.GLOBAL -> Settings.Global.getString(resolver, key)
            SettingNamespace.SECURE -> Settings.Secure.getString(resolver, key)
        }
    } catch (_: Throwable) {
        null
    }

    suspend fun readNamespace(namespace: SettingNamespace): Map<String, String?> = withContext(Dispatchers.IO) {
        val uri = Uri.parse("content://settings/${namespace.folder}")
        val values = LinkedHashMap<String, String?>()
        try {
            resolver.query(uri, arrayOf("name", "value"), null, null, "name ASC")?.use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                val valueIndex = cursor.getColumnIndex("value")
                while (cursor.moveToNext()) {
                    if (nameIndex < 0) continue
                    val name = cursor.getString(nameIndex) ?: continue
                    values[name] = if (valueIndex >= 0 && !cursor.isNull(valueIndex)) {
                        cursor.getString(valueIndex)
                    } else null
                }
            }
        } catch (_: Throwable) {
        }
        values
    }

    suspend fun states(): Map<String, SettingValueState> = withContext(Dispatchers.IO) {
        val maps = SettingNamespace.entries.associateWith { readNamespace(it) }
        com.ultimate.model.SettingCatalog.entries.associate { def ->
            val map = maps[def.namespace].orEmpty()
            val present = map.containsKey(def.key)
            val available = def.supportsApi(android.os.Build.VERSION.SDK_INT) &&
                featureAvailable(def)
            val state = SettingValueState(
                definition = def,
                rawValue = map[def.key],
                isReadable = true,
                isAvailable = available,
                isPresent = present,
                accessTier = accessTier(def),
                accessNote = accessNote(def),
                canWrite = canWriteNow(def),
                capabilityNote = capabilityNote(def)
            )
            def.id to state
        }
    }

    suspend fun statesFor(definitions: List<SettingDefinition>): Map<String, SettingValueState> {
        val maps = SettingNamespace.entries.associateWith { readNamespace(it) }
        return definitions.associate { def ->
            val map = maps[def.namespace].orEmpty()
            def.id to SettingValueState(
                definition = def,
                rawValue = map[def.key],
                isReadable = true,
                isAvailable = def.supportsApi(android.os.Build.VERSION.SDK_INT) &&
                    featureAvailable(def),
                isPresent = map.containsKey(def.key),
                accessTier = accessTier(def),
                accessNote = accessNote(def),
                canWrite = canWriteNow(def),
                capabilityNote = capabilityNote(def)
            )
        }
    }

    suspend fun write(def: SettingDefinition, requested: String): SettingWriteResult =
        withContext(Dispatchers.IO) {
            val previous = read(def)
            if (!def.writable || def.type == SettingValueType.READ_ONLY) {
                return@withContext failure(def, previous, requested, "This setting is read-only in the catalog.")
            }
            if (!def.supportsApi(android.os.Build.VERSION.SDK_INT)) {
                return@withContext failure(def, previous, requested, "Android API level is not supported.")
            }
            if (!featureAvailable(def)) {
                return@withContext failure(def, previous, requested, "Required hardware feature is not present.")
            }
            validate(def, requested)?.let { error ->
                return@withContext failure(def, previous, requested, error)
            }

            var method = "none"
            var commandOutput = ""
            var executed = false

            val shizukuReady = shizuku.status.value.ready
            if (shizukuReady) {
                val command = ShellCommand.settingsPut(def.namespace.folder, def.key, requested)
                val result = shizuku.execute(command)
                commandOutput = result.output
                executed = result.success
                method = "Shizuku / ADB"
                if (!result.success) {
                    return@withContext SettingWriteResult(
                        def, previous, requested, read(def), false, false, method,
                        result.output.ifBlank { "The privileged command failed." }, commandOutput
                    )
                }
            } else if (canWriteDirect(def.namespace)) {
                executed = try {
                    when (def.namespace) {
                        SettingNamespace.SYSTEM -> Settings.System.putString(resolver, def.key, requested)
                        SettingNamespace.GLOBAL -> Settings.Global.putString(resolver, def.key, requested)
                        SettingNamespace.SECURE -> Settings.Secure.putString(resolver, def.key, requested)
                    }
                } catch (_: Throwable) {
                    false
                }
                method = if (def.namespace == SettingNamespace.SYSTEM) "WRITE_SETTINGS" else "WRITE_SECURE_SETTINGS"
                if (!executed) {
                    return@withContext failure(def, previous, requested, "Android rejected the write.")
                }
            } else {
                return@withContext SettingWriteResult(
                    def, previous, requested, previous, false, false, "Privileged write required",
                    "Grant WRITE_SECURE_SETTINGS through one-time ADB or connect Shizuku to apply this ${def.namespace.label} value.",
                    ""
                )
            }

            if (executed) {
                var actual: String? = null
                for (attempt in 0 until 4) {
                    delay(120L * (attempt + 1))
                    actual = read(def)
                    if (valuesEquivalent(requested, actual)) break
                }
                val verified = valuesEquivalent(requested, actual)
                val message = if (verified) {
                    "Applied and verified."
                } else if (actual == null) {
                    "The command completed but Android did not expose a readable value to verify."
                } else {
                    "The framework normalised or rejected the requested value."
                }
                SettingWriteResult(
                    definition = def,
                    previousValue = previous,
                    requestedValue = requested,
                    actualValue = actual,
                    success = verified,
                    verified = verified,
                    method = method,
                    message = message,
                    commandOutput = commandOutput
                )
            } else {
                failure(def, previous, requested, "The write could not be executed.")
            }
        }

    suspend fun runCommand(command: String): com.ultimate.system.shizuku.ShellResult =
        shizuku.execute(command)

    fun validationError(def: SettingDefinition, value: String): String? = validate(def, value)

    private fun validate(def: SettingDefinition, value: String): String? {
        if (value.length > 2048) return "Value is too long."
        if (value.contains('\n') || value.contains('\r')) return "Line breaks are not supported."
        return when (def.type) {
            SettingValueType.BOOLEAN -> if (value !in setOf("0", "1", "true", "false")) {
                "Expected an on/off value."
            } else null
            SettingValueType.INTEGER -> {
                val parsed = value.toLongOrNull()
                val min = def.minValue
                val max = def.maxValue
                when {
                    parsed == null -> "Expected a whole number."
                    min != null && parsed < min -> "Value is below the supported minimum."
                    max != null && parsed > max -> "Value is above the supported maximum."
                    else -> null
                }
            }
            SettingValueType.FLOAT -> {
                val parsed = value.toFloatOrNull()
                val min = def.minValue
                val max = def.maxValue
                when {
                    parsed == null -> "Expected a decimal number."
                    min != null && parsed < min -> "Value is below the supported minimum."
                    max != null && parsed > max -> "Value is above the supported maximum."
                    else -> null
                }
            }
            SettingValueType.CHOICE -> {
                if (def.choices.isNotEmpty() && def.choices.none { it.value == value }) {
                    "Choose one of the supported values."
                } else null
            }
            SettingValueType.TEXT -> null
            SettingValueType.READ_ONLY -> "Read-only setting."
        }
    }

    private fun valuesEquivalent(expected: String, actual: String?): Boolean =
        com.ultimate.model.settingsValuesEquivalent(expected, actual)

    private fun featureAvailable(def: SettingDefinition): Boolean {
        val feature = def.requiresFeature ?: return true
        return context.packageManager.hasSystemFeature(feature)
    }

    fun canWriteNow(def: SettingDefinition): Boolean =
        def.writable && (shizuku.status.value.ready || canWriteDirect(def.namespace))

    private fun canWriteDirect(namespace: SettingNamespace): Boolean = when (namespace) {
        SettingNamespace.SYSTEM -> Settings.System.canWrite(context)
        SettingNamespace.GLOBAL, SettingNamespace.SECURE ->
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
    }

    private fun accessTier(def: SettingDefinition): AccessTier = when {
        !def.writable -> AccessTier.STANDARD
        shizuku.status.value.ready -> AccessTier.SHIZUKU
        canWriteDirect(def.namespace) -> AccessTier.SPECIAL_PERMISSION
        else -> AccessTier.SHIZUKU
    }

    private fun accessNote(def: SettingDefinition): String = when {
        !def.writable -> "Read only"
        shizuku.status.value.ready -> "Shizuku connected · writable"
        canWriteDirect(def.namespace) && def.namespace == SettingNamespace.SYSTEM ->
            "WRITE_SETTINGS granted · direct write"
        canWriteDirect(def.namespace) ->
            "WRITE_SECURE_SETTINGS granted · direct write"
        def.namespace == SettingNamespace.SYSTEM ->
            "Needs WRITE_SETTINGS (special app access) or Shizuku"
        else ->
            "Needs WRITE_SECURE_SETTINGS (one-time ADB) or Shizuku"
    }

    private fun capabilityNote(def: SettingDefinition): String? = when {
        !def.supportsApi(android.os.Build.VERSION.SDK_INT) ->
            "Requires Android API ${def.minSdk}+"
        !featureAvailable(def) -> "Required hardware is not present"
        def.readOnlyReason != null -> def.readOnlyReason
        else -> null
    }

    private fun failure(
        def: SettingDefinition,
        previous: String?,
        requested: String,
        message: String
    ) = SettingWriteResult(def, previous, requested, previous, false, false, "none", message)
}