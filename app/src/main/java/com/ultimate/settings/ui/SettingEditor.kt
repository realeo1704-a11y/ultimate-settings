package com.ultimate.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ultimate.designsystem.AccessPill
import com.ultimate.designsystem.DetailRow
import com.ultimate.designsystem.InfoBanner
import com.ultimate.designsystem.LocalUltimateAccents
import com.ultimate.designsystem.RiskPill
import com.ultimate.designsystem.SecondaryButton
import com.ultimate.designsystem.UltimateSheet
import com.ultimate.model.SettingDefinition
import com.ultimate.model.SettingValueState
import com.ultimate.model.SettingValueType
import kotlin.math.roundToInt

@Composable
fun SettingEditorSheet(
    state: SettingValueState,
    writing: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
    onNavigateShizuku: () -> Unit,
    onNavigateHistory: () -> Unit
) {
    val definition = state.definition
    val capabilityNote = state.capabilityNote
    val warning = definition.warning
    var draft by remember(definition.id, state.rawValue) { mutableStateOf(state.rawValue.orEmpty()) }
    var showConfirm by remember { mutableStateOf(false) }
    val numericValue = draft.toFloatOrNull()
    val min = definition.minValue ?: 0f
    val max = definition.maxValue ?: 100f
    val needsPrivilege = state.isAvailable && definition.writable && !state.canWrite
    val canApply = state.isAvailable && state.canWrite && !writing &&
        draft != state.rawValue.orEmpty()

    fun requestApply() {
        if (definition.riskRequiresConfirmation()) showConfirm = true else onApply(draft)
    }

    UltimateSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccessPill(state.accessTier)
                    RiskPill(definition.risk)
                }
                Spacer(Modifier.weight(1f))
                if (definition.isHiddenGem) {
                    Text("HIDDEN GEM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(definition.title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                definition.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(Modifier.padding(16.dp)) {
                    DetailRow("Current value", state.displayValue)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    DetailRow("Framework key", definition.technicalName, mono = true)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    DetailRow("Access", state.accessNote)
                    if (definition.isDeveloperOption) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        DetailRow("Class", "Developer option")
                    }
                }
            }

            if (capabilityNote != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(capabilityNote)
            }
            if (warning != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(warning, tone = com.ultimate.designsystem.BannerTone.WARNING)
            }
            if (!state.isPresent && state.isAvailable) {
                Spacer(Modifier.height(12.dp))
                InfoBanner("Android stores no value for this key right now. Applying creates it and reads it back; the verification proves storage, not that the OEM honours the key.")
            }
            if (needsPrivilege) {
                Spacer(Modifier.height(12.dp))
                AccessRequiredCard(
                    onSetUpShizuku = {
                        onDismiss()
                        onNavigateShizuku()
                    }
                )
            }

            if (state.isAvailable && definition.writable && definition.type != SettingValueType.READ_ONLY) {
                Spacer(Modifier.height(20.dp))
                Text("New value", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                when (definition.type) {
                    SettingValueType.BOOLEAN -> BooleanEditor(
                        value = draft == "1" || draft == "true",
                        onChange = { draft = if (it) "1" else "0" }
                    )
                    SettingValueType.CHOICE -> ChoiceEditor(
                        definition = definition,
                        selected = draft,
                        onSelect = { draft = it }
                    )
                    SettingValueType.INTEGER, SettingValueType.FLOAT -> {
                        if (definition.minValue != null && definition.maxValue != null) {
                            SliderEditor(
                                definition = definition,
                                draft = draft,
                                value = (numericValue ?: min).coerceIn(min, max),
                                onChange = { raw ->
                                    draft = if (definition.type == SettingValueType.INTEGER) {
                                        raw.roundToInt().toString()
                                    } else {
                                        val step = definition.step
                                        if (step != null && step > 0f) {
                                            val rounded = (raw / step).roundToInt() * step
                                            String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
                                        } else raw.toString()
                                    }
                                }
                            )
                        } else {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                label = { Text(definition.type.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (definition.type == SettingValueType.INTEGER) KeyboardType.Number else KeyboardType.Decimal
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    SettingValueType.TEXT -> OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Value") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SettingValueType.READ_ONLY -> Unit
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (definition.writable && definition.defaultForReset != null) {
                    OutlinedButton(
                        onClick = { draft = definition.defaultForReset.orEmpty() },
                        shape = CircleShape,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Default")
                    }
                }
                Button(
                    onClick = { requestApply() },
                    enabled = canApply,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    if (writing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(if (definition.riskRequiresConfirmation()) "Review & apply" else "Apply & verify")
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onNavigateHistory, modifier = Modifier.fillMaxWidth()) {
                Text("Open change history")
            }
            if (!state.isAvailable) {
                Spacer(Modifier.height(6.dp))
                InfoBanner("This key is not supported on this Android build or hardware. Ultimate Settings will not invent a fallback value.")
            }
        }
    }

    if (showConfirm) {
        RiskConfirmationDialog(
            definition = definition,
            current = state.displayValue,
            target = if (draft.isBlank()) "(empty)" else definition.formatStoredValue(draft),
            onDismiss = { showConfirm = false },
            onConfirm = {
                showConfirm = false
                onApply(draft)
            }
        )
    }
}

@Composable
private fun BooleanEditor(value: Boolean, onChange: (Boolean) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (value) "Enabled" else "Disabled", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (value) "The framework value will be written as 1." else "The framework value will be written as 0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = value, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun ChoiceEditor(
    definition: SettingDefinition,
    selected: String,
    onSelect: (String) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            definition.choices.forEach { choice ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == choice.value,
                        onClick = { onSelect(choice.value) }
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(choice.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            choice.value.ifBlank { "(empty)" },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderEditor(
    definition: SettingDefinition,
    draft: String,
    value: Float,
    onChange: (Float) -> Unit
) {
    val min = definition.minValue ?: 0f
    val max = definition.maxValue ?: 100f
    val steps = definition.step?.takeIf { it > 0f }?.let {
        (((max - min) / it).roundToInt() - 1).coerceIn(0, 1000)
    } ?: 0
    Column {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Selected value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        (if (definition.type == SettingValueType.FLOAT) value.toString() else value.roundToInt().toString()) +
                            definition.unit.let { if (it.isBlank()) "" else "  " + it },
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Text(draft, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = min..max,
            steps = steps,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatBound(min), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(formatBound(max), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatBound(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else value.toString()

@Composable
private fun AccessRequiredCard(onSetUpShizuku: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Privileged write required", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                "Android protects this namespace. Grant WRITE_SECURE_SETTINGS once through ADB, or connect Shizuku to write through the shell identity. Both are explained on the access screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(10.dp))
            SecondaryButton(text = "Set up access", onClick = onSetUpShizuku, icon = Icons.Rounded.ArrowForward)
        }
    }
}

@Composable
fun RiskConfirmationDialog(
    definition: SettingDefinition,
    current: String,
    target: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val accents = LocalUltimateAccents.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = accents.warning) },
        title = { Text("Review this change") },
        text = {
            Column {
                Text(
                    "“${definition.title}” is classified as ${definition.risk.label.lowercase()} risk.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(Modifier.padding(12.dp)) {
                        DetailRow("Current", current)
                        DetailRow("Requested", target.ifBlank { "(empty)" })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    definition.warning ?: "The framework may enforce this globally. You can restore the captured previous value from Change history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Recovery: every successful write stores its previous value locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = accents.success
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Apply anyway", color = accents.danger) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
