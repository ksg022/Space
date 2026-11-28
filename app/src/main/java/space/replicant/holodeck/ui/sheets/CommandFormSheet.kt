package space.replicant.holodeck.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import space.replicant.holodeck.data.COMMAND_SPECS
import space.replicant.holodeck.data.DANGER_COMMANDS
import space.replicant.holodeck.data.DIRECTIVE_TEMPLATES
import space.replicant.holodeck.data.ResourceType
import space.replicant.holodeck.data.holoJson
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloChip
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.components.ResourcePicker
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.InputBg
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.viewmodel.HoloUiState
import space.replicant.holodeck.viewmodel.HoloViewModel
import space.replicant.holodeck.viewmodel.SheetState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandFormSheetContent(
    sheet: SheetState.CommandForm,
    state: HoloUiState,
    vm: HoloViewModel
) {
    val dev = sheet.device
    val devCode = dev.str("device_code") ?: ""
    val devType = dev.str("device_type") ?: ""
    val cmd = sheet.command
    val spec = COMMAND_SPECS[cmd].orEmpty()
    val isDanger = cmd in DANGER_COMMANDS

    val textValues = remember(devCode, cmd) {
        mutableStateMapOf<String, String>().apply {
            spec.forEach { f ->
                if (f.type == "bp") {
                    put(f.key, state.blueprints.firstOrNull()?.str("device_type") ?: "")
                }
            }
        }
    }
    val selectedRes = remember(devCode, cmd) { mutableStateMapOf<String, String>() }
    val selectedDevs = remember(devCode, cmd) { mutableStateMapOf<String, Set<String>>() }
    val resMapValues = remember(devCode, cmd) { mutableStateMapOf<String, MutableMap<String, String>>() }
    var extraJson by remember(devCode, cmd) { mutableStateOf("") }
    var showExtra by remember(devCode, cmd) { mutableStateOf(false) }

    val locations = remember(state.system, state.star) { state.allLocations() }
    val otherDevices = remember(state.devices, devCode) {
        state.devices.filter { it.str("device_code") != devCode }
    }
    val directives = remember(devType, state.blueprints) {
        val bpDirs = state.blueprint(devType)?.strList("directives").orEmpty()
        if (bpDirs.isNotEmpty()) bpDirs else DIRECTIVE_TEMPLATES.keys.toList()
    }

    if (isDanger) {
        HoloCard(tone = HoloCardTone.DANGER) {
            Text(
                text = "⚠ ${titleCase(cmd)} is destructive or hard to undo. Confirm below.",
                style = MaterialTheme.typography.bodyMedium.copy(color = HoloBad, fontWeight = FontWeight.SemiBold)
            )
        }
    }

    spec.forEach { field ->
        val lbl = titleCase(field.key) + if (field.optional) " (optional)" else ""
        when (field.type) {
            "loc" -> {
                val cur = textValues[field.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    if (locations.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            locations.take(18).forEach { loc ->
                                HoloChip(
                                    label = loc.code.substringAfter("-").ifBlank { loc.code },
                                    selected = cur == loc.code,
                                    onClick = { textValues[field.key] = loc.code }
                                )
                            }
                        }
                    }
                    HoloTextField(
                        value = cur,
                        onValueChange = { textValues[field.key] = it },
                        placeholder = "Type or pick location designation (e.g. star or planet)",
                        testTag = "cmd_field_${field.key}"
                    )
                }
            }

            "res" -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    ResourcePicker(
                        selected = selectedRes[field.key],
                        onSelect = { selectedRes[field.key] = it }
                    )
                }
            }

            "dev" -> {
                val cur = textValues[field.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (field.optional) {
                            HoloChip(
                                label = "Default",
                                selected = cur.isBlank(),
                                onClick = { textValues[field.key] = "" }
                            )
                        }
                        otherDevices.forEach { d ->
                            val c = d.str("device_code") ?: return@forEach
                            HoloChip(
                                label = "$c · ${titleCase(d.str("device_type"))}",
                                selected = cur == c,
                                onClick = { textValues[field.key] = c }
                            )
                        }
                    }
                    HoloTextField(
                        value = cur,
                        onValueChange = { textValues[field.key] = it },
                        placeholder = "Or enter device code",
                        testTag = "cmd_field_${field.key}"
                    )
                }
            }

            "devs" -> {
                val curSet = selectedDevs[field.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    if (otherDevices.isEmpty()) {
                        Text("No other devices available.", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InputBg)
                                .border(1.dp, LineColor)
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            otherDevices.forEach { d ->
                                val c = d.str("device_code") ?: return@forEach
                                val checked = c in curSet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedDevs[field.key] = if (checked) curSet - c else curSet + c
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedDevs[field.key] = if (isChecked) curSet + c else curSet - c
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = HoloCyan, uncheckedColor = MuteText)
                                    )
                                    Text(
                                        text = "$c · ${titleCase(d.str("device_type"))}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = InkText)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "bp" -> {
                val cur = textValues[field.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        state.blueprints.forEach { b ->
                            val dt = b.str("device_type") ?: return@forEach
                            HoloChip(
                                label = titleCase(dt),
                                selected = cur == dt,
                                onClick = { textValues[field.key] = dt }
                            )
                        }
                    }
                }
            }

            "directive" -> {
                val cur = textValues[field.key].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        directives.forEach { dir ->
                            HoloChip(
                                label = titleCase(dir),
                                selected = cur == dir,
                                onClick = {
                                    textValues[field.key] = dir
                                    DIRECTIVE_TEMPLATES[dir]?.let { tpl ->
                                        textValues["configuration"] = tpl
                                    }
                                }
                            )
                        }
                    }
                    HoloTextField(
                        value = cur,
                        onValueChange = { textValues[field.key] = it },
                        placeholder = "Directive name",
                        testTag = "cmd_field_${field.key}"
                    )
                }
            }

            "resmap" -> {
                val map = resMapValues.getOrPut(field.key) { mutableStateMapOf() }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lbl.uppercase(), style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    ResourceType.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { res ->
                                HoloTextField(
                                    value = map[res.key].orEmpty(),
                                    onValueChange = { v -> map[res.key] = v.filter { it.isDigit() } },
                                    label = titleCase(res.key),
                                    placeholder = "0",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            "int" -> {
                HoloTextField(
                    value = textValues[field.key].orEmpty(),
                    onValueChange = { v -> textValues[field.key] = v.filter { it.isDigit() } },
                    label = lbl,
                    placeholder = field.placeholder.ifBlank { "number" },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "cmd_field_${field.key}"
                )
            }

            "json", "textarea" -> {
                HoloTextField(
                    value = textValues[field.key].orEmpty(),
                    onValueChange = { textValues[field.key] = it },
                    label = lbl,
                    placeholder = field.placeholder.ifBlank { if (field.type == "json") "{}" else "" },
                    singleLine = false,
                    minLines = 3,
                    testTag = "cmd_field_${field.key}"
                )
            }

            else -> {
                HoloTextField(
                    value = textValues[field.key].orEmpty(),
                    onValueChange = { textValues[field.key] = it },
                    label = lbl,
                    placeholder = field.placeholder,
                    testTag = "cmd_field_${field.key}"
                )
            }
        }
    }

    // Extra JSON args toggle
    Text(
        text = if (showExtra) "▾ EXTRA JSON ARGUMENTS" else "▸ EXTRA JSON ARGUMENTS",
        style = MaterialTheme.typography.labelSmall.copy(color = MuteText, fontSize = 11.sp),
        modifier = Modifier
            .clickable { showExtra = !showExtra }
            .padding(vertical = 4.dp)
    )
    if (showExtra) {
        HoloTextField(
            value = extraJson,
            onValueChange = { extraJson = it },
            placeholder = """{"key": "value"}""",
            singleLine = false,
            minLines = 3,
            testTag = "cmd_extra_json"
        )
    }

    HoloButton(
        text = if (isDanger) "CONFIRM ${cmd.replace("_", " ").uppercase()}" else "RUN ${cmd.replace("_", " ").uppercase()}",
        onClick = {
            val args = mutableMapOf<String, JsonElement>()
            for (f in spec) {
                when (f.type) {
                    "res" -> {
                        val v = selectedRes[f.key]
                        if (v.isNullOrBlank()) {
                            if (!f.optional) {
                                vm.showToast("Pick a resource first", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            args[f.key] = JsonPrimitive(v)
                        }
                    }

                    "devs" -> {
                        val set = selectedDevs[f.key].orEmpty()
                        if (set.isEmpty()) {
                            if (!f.optional) {
                                vm.showToast("Select at least one device", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            args[f.key] = buildJsonArray { set.forEach { add(JsonPrimitive(it)) } }
                        }
                    }

                    "resmap" -> {
                        val map = resMapValues[f.key].orEmpty()
                        val entries = map.mapNotNull { (k, v) ->
                            val n = v.toIntOrNull()
                            if (n != null && n > 0) k to n else null
                        }
                        if (entries.isEmpty()) {
                            if (!f.optional) {
                                vm.showToast("Enter at least one resource amount", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            args[f.key] = buildJsonObject { entries.forEach { (k, n) -> put(k, JsonPrimitive(n)) } }
                        }
                    }

                    "int" -> {
                        val raw = textValues[f.key]?.trim().orEmpty()
                        if (raw.isEmpty()) {
                            if (!f.optional) {
                                vm.showToast("Enter ${titleCase(f.key)}", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            val n = raw.toIntOrNull()
                            if (n == null) {
                                vm.showToast("${titleCase(f.key)} must be a number", "Command", HoloBad)
                                return@HoloButton
                            }
                            args[f.key] = JsonPrimitive(n)
                        }
                    }

                    "json" -> {
                        val raw = textValues[f.key]?.trim().orEmpty()
                        if (raw.isEmpty()) {
                            if (!f.optional) {
                                vm.showToast("Enter ${titleCase(f.key)}", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            try {
                                args[f.key] = holoJson.parseToJsonElement(raw)
                            } catch (_: Exception) {
                                vm.showToast("Invalid JSON in ${titleCase(f.key)}", "Command", HoloBad)
                                return@HoloButton
                            }
                        }
                    }

                    else -> {
                        val raw = textValues[f.key]?.trim().orEmpty()
                        if (raw.isEmpty()) {
                            if (!f.optional) {
                                vm.showToast("Enter ${titleCase(f.key)}", "Command", HoloBad)
                                return@HoloButton
                            }
                        } else {
                            args[f.key] = JsonPrimitive(raw)
                        }
                    }
                }
            }

            if (extraJson.isNotBlank()) {
                try {
                    val el = holoJson.parseToJsonElement(extraJson)
                    val obj = el as? JsonObject ?: throw IllegalArgumentException("Expected JSON object")
                    obj.forEach { (k, v) -> args[k] = v }
                } catch (_: Exception) {
                    vm.showToast("Extra arguments must be a valid JSON object", "Command", HoloBad)
                    return@HoloButton
                }
            }

            vm.runDeviceCommand(dev, cmd, args)
        },
        style = if (isDanger) HoloButtonStyle.DANGER else HoloButtonStyle.HOT,
        busy = sheet.busy,
        modifier = Modifier.fillMaxWidth(),
        testTag = "cmd_submit_button"
    )
}
