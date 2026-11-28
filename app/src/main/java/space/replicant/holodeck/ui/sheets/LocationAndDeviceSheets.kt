package space.replicant.holodeck.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import space.replicant.holodeck.R
import space.replicant.holodeck.data.DANGER_COMMANDS
import space.replicant.holodeck.data.ResourceType
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.describeEvent
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.hhmm
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.statusAccentColor
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.BandBars
import space.replicant.holodeck.ui.components.DeviceIcon
import space.replicant.holodeck.ui.components.DeviceRow
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloKeyValue
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloProgressBar
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.components.JsonCodeBlock
import space.replicant.holodeck.ui.components.ResourceBars
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.viewmodel.HoloUiState
import space.replicant.holodeck.viewmodel.HoloViewModel
import space.replicant.holodeck.viewmodel.SheetState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationSheetContent(
    sheet: SheetState.Location,
    state: HoloUiState,
    vm: HoloViewModel
) {
    if (sheet.loading) {
        EmptyCard("Loading location telemetry…", loading = true)
        return
    }
    if (sheet.error != null) {
        EmptyCard(sheet.error)
        return
    }
    val data = sheet.data ?: run {
        EmptyCard("No location details returned.")
        return
    }

    val code = sheet.code
    val starCode = state.system?.obj("star")?.str("designation") ?: state.star
    val isStar = code == starCode
    val isHere = state.rep?.str("location") == code
    val inv = state.invAt(code)
    val hereDevs = state.devices.filter {
        it.str("location") == code && it.str("stowed_in_device_code").isNullOrBlank()
    }
    val planet = state.planetOf(code)
    var showRaw by remember(code) { mutableStateOf(false) }

    if (isHere) {
        HoloPill("Your vessel is here", HoloAmber)
    }

    if (isStar) {
        HoloCard {
            HoloKeyValue(
                data.obj("star") ?: data,
                listOf("name", "spectral_type", "luminosity", "mass_solar", "radius_solar", "age_gyr", "entry_point")
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HoloButton(
                text = stringResource(R.string.action_scan_system),
                onClick = { vm.doScan() },
                style = HoloButtonStyle.HOT,
                small = true,
                testTag = "loc_scan_system_button"
            )
            HoloButton(
                text = "FOREIGN DEVICES",
                onClick = { vm.openForeignDevices() },
                small = true,
                testTag = "loc_foreign_devices_button"
            )
        }
        val beacons = data.objList("info_beacons")
        if (beacons.isNotEmpty()) {
            HoloSectionHeader("Info beacons")
            beacons.forEach { b ->
                HoloCard(tone = HoloCardTone.CYAN) {
                    Text(
                        text = b.str("title") ?: b.str("name") ?: "Beacon",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = b.str("message") ?: b.str("welcome_message") ?: b.str("content") ?: "",
                        style = MaterialTheme.typography.bodyMedium.copy(color = MuteText)
                    )
                }
            }
        }
    }

    // Belt / resource profile bands
    val bands = data.obj("resources")
        ?: data.obj("resource_profile")
        ?: planet?.obj("resources")
        ?: state.system?.obj("asteroid_belt")?.objList("belts")
            ?.find { it.str("designation") == code }?.obj("resources")
    if (bands != null) {
        HoloSectionHeader("Resource density")
        HoloCard { BandBars(bands) }
    }

    // Planet / moon specs
    val specSource = planet ?: data.obj("planet") ?: data
    if (!isStar) {
        HoloCard {
            HoloKeyValue(
                specSource,
                listOf(
                    "name", "type", "orbital_distance_au", "mass_earth", "radius_earth",
                    "surface_gravity", "atmosphere", "in_habitable_zone", "moon_count",
                    "density", "inner_radius_au", "outer_radius_au"
                )
            )
        }
    }

    // Salvage
    val salvage = (data.objList("salvage") + (planet?.objList("salvage").orEmpty()))
        .distinctBy { it.str("code") ?: it.str("designation") ?: it.toString() }
    if (salvage.isNotEmpty()) {
        HoloSectionHeader("Salvage")
        salvage.forEach { s ->
            val depleted = s.boolVal("depleted") == true
            val salCode = s.str("code") ?: s.str("designation")
            HoloCard(tone = if (depleted) HoloCardTone.DEFAULT else HoloCardTone.AMBER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.str("name") ?: salCode ?: "Salvage", style = MaterialTheme.typography.titleMedium)
                        salCode?.let { Text(it, style = MaterialTheme.typography.bodySmall.copy(color = MuteText)) }
                    }
                    HoloPill(if (depleted) "depleted" else "active", if (depleted) MuteText else HoloAmber)
                }
                if (!depleted) {
                    HoloButton(
                        text = "SEND MINING DRONE",
                        onClick = { vm.openSendDevice(code, salCode) },
                        style = HoloButtonStyle.HOT,
                        small = true
                    )
                }
            }
        }
    }

    // Resource sites
    val sites = data.objList("sites") + data.objList("resource_sites")
    if (sites.isNotEmpty()) {
        HoloSectionHeader("Resource sites")
        sites.forEach { site ->
            val res = site.str("resource_type") ?: "structural"
            val rem = site.doubleVal("remaining_percent")
                ?: site.doubleVal("remaining_pct")
                ?: site.doubleVal("remaining")?.let { if (it <= 1.0) it * 100.0 else it }
            val col = ResourceType.colorFor(res)
            HoloCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(site.str("code") ?: site.str("designation") ?: titleCase(res), style = MaterialTheme.typography.titleMedium)
                        Text(titleCase(res), style = MaterialTheme.typography.bodySmall.copy(color = col))
                    }
                    if (rem != null) {
                        HoloPill("${rem.roundToInt()}%", col)
                    }
                }
                if (rem != null) {
                    HoloProgressBar(progress = (rem / 100.0).toFloat(), color = col)
                }
            }
        }
    }

    // System objects
    val objects = data.objList("system_objects")
    if (objects.isNotEmpty()) {
        HoloSectionHeader("System objects")
        objects.forEach { o ->
            HoloCard(tone = HoloCardTone.DANGER) {
                Text(o.str("designation") ?: o.str("name") ?: "Object", style = MaterialTheme.typography.titleMedium)
                HoloKeyValue(o, listOf("object_type", "type", "orbital_distance_au", "impact_target", "impact_eta"))
            }
        }
    }

    // Megastructure
    data.obj("megastructure")?.let { mega ->
        HoloSectionHeader("Megastructure")
        JsonCodeBlock(mega)
    }

    // Stockpile here
    if (inv.values.any { it > 0 }) {
        HoloSectionHeader("Stockpile here")
        HoloCard { ResourceBars(inv) }
    }

    // Devices here
    if (hereDevs.isNotEmpty()) {
        HoloSectionHeader("Devices here (${hereDevs.size})")
        hereDevs.forEach { d ->
            val dc = d.str("device_code") ?: return@forEach
            DeviceRow(device = d, onClick = { vm.openDevice(dc) })
        }
    }

    // Actions
    HoloSectionHeader("Actions")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isHere) {
            HoloButton(
                text = "TRAVEL VESSEL HERE",
                onClick = { vm.openTravelPreview(code) },
                style = HoloButtonStyle.HOT,
                small = true,
                testTag = "loc_travel_here_button"
            )
        }
        HoloButton(
            text = "SEND A DEVICE",
            onClick = { vm.openSendDevice(code) },
            small = true,
            testTag = "loc_send_device_button"
        )
        if (isHere) {
            HoloButton(
                text = "VESSEL MINE",
                onClick = { vm.openVesselMine() },
                style = HoloButtonStyle.HOT,
                small = true,
                testTag = "loc_vessel_mine_button"
            )
        }
    }

    RawJsonToggle(show = showRaw, onToggle = { showRaw = !showRaw }, data = data)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceSheetContent(
    sheet: SheetState.Device,
    state: HoloUiState,
    vm: HoloViewModel
) {
    if (sheet.loading) {
        EmptyCard("Loading device telemetry…", loading = true)
        return
    }
    if (sheet.error != null) {
        EmptyCard(sheet.error)
        return
    }
    val d = sheet.data ?: run {
        EmptyCard("Device not found.")
        return
    }

    val code = d.str("device_code") ?: sheet.code
    val devType = d.str("device_type") ?: "device"
    val status = d.str("status") ?: ""
    val features = d.strList("features")
    val cmds = d.strList("available_commands")
    val stowedDevs = state.devices.filter { it.str("stowed_in_device_code") == code }
    val printQueue = d.objList("print_queue")
    val initialTags = remember(code, d) {
        d.obj("configuration")?.strList("tags")?.joinToString(", ").orEmpty()
    }
    var tagsInput by remember(code, initialTags) { mutableStateOf(initialTags) }
    var showLogs by remember(code) { mutableStateOf(false) }
    var showRaw by remember(code) { mutableStateOf(false) }

    HoloCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                DeviceIcon(devType)
                Column {
                    Text(titleCase(devType), style = MaterialTheme.typography.titleMedium)
                    Text(code, style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                }
            }
            HoloPill(status, statusAccentColor(status))
        }
        HoloKeyValue(
            d,
            listOf(
                "location", "stowed_in_device_code", "operational_capacity",
                "directive", "replicant_code", "size", "speed"
            )
        )
        if (features.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                features.forEach { f -> HoloPill(titleCase(f), HoloCyan) }
            }
        }
    }

    // Mining details
    d.obj("mining")?.let { m ->
        HoloSectionHeader("Active mining")
        HoloCard(tone = HoloCardTone.CYAN) {
            HoloKeyValue(m, listOf("resource_type", "site", "quantity_mined", "cycle_time_seconds", "started_at"))
        }
    }

    // Stowed devices inside
    if (stowedDevs.isNotEmpty()) {
        HoloSectionHeader("Stowed inside (${stowedDevs.size})")
        stowedDevs.forEach { sd ->
            val sc = sd.str("device_code") ?: return@forEach
            DeviceRow(device = sd, onClick = { vm.openDevice(sc) })
        }
    }

    // Print queue
    if (printQueue.isNotEmpty()) {
        HoloSectionHeader("Print queue (${printQueue.size})")
        HoloCard {
            printQueue.forEachIndexed { idx, item ->
                val t = item.str("device_type") ?: item.str("type") ?: "item"
                val q = item.intVal("quantity") ?: 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${idx + 1}. ${titleCase(t)}" + if (q > 1) " ×$q" else "", style = MaterialTheme.typography.bodyMedium)
                    item.str("completes_at")?.let {
                        Text(hhmm(it), style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    }
                }
            }
        }
    }

    // Commands
    if (cmds.isNotEmpty()) {
        HoloSectionHeader("Commands")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            cmds.forEach { cmd ->
                val style = when {
                    cmd in DANGER_COMMANDS -> HoloButtonStyle.DANGER
                    cmd in setOf("start_mining", "travel", "deploy", "scan", "enqueue_print", "set_directive") -> HoloButtonStyle.HOT
                    else -> HoloButtonStyle.DEFAULT
                }
                HoloButton(
                    text = cmd.replace("_", " "),
                    onClick = { vm.openCommandForm(d, cmd) },
                    style = style,
                    small = true,
                    testTag = "dev_cmd_$cmd"
                )
            }
        }
    }

    // Tags editor
    HoloSectionHeader("Tags")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        HoloTextField(
            value = tagsInput,
            onValueChange = { tagsInput = it },
            placeholder = "miner, alpha, standby",
            modifier = Modifier.weight(1f),
            testTag = "dev_tags_input"
        )
        HoloButton(
            text = stringResource(R.string.action_save),
            onClick = { vm.saveDeviceTags(code, tagsInput) },
            small = true,
            testTag = "dev_tags_save_button"
        )
    }

    // Device Log
    Text(
        text = if (showLogs) "▾ DEVICE LOG" else "▸ DEVICE LOG",
        style = MaterialTheme.typography.labelSmall.copy(color = HoloCyan, fontSize = 11.sp),
        modifier = Modifier
            .clickable {
                showLogs = !showLogs
                if (showLogs && sheet.logs == null && !sheet.logsLoading) {
                    vm.loadDeviceLogs(code)
                }
            }
            .padding(vertical = 4.dp)
            .testTag("dev_logs_toggle")
    )
    if (showLogs) {
        when {
            sheet.logsLoading -> EmptyCard("Loading device log…", loading = true)
            sheet.logsError != null -> EmptyCard(sheet.logsError)
            sheet.logs.isNullOrEmpty() -> EmptyCard("No recent log entries.")
            else -> {
                HoloCard {
                    sheet.logs.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = hhmm(ev.str("created_at")),
                                style = MaterialTheme.typography.bodySmall.copy(color = MuteText),
                                modifier = Modifier.width(46.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = describeEvent(ev),
                                style = MaterialTheme.typography.bodySmall.copy(color = InkText),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    RawJsonToggle(show = showRaw, onToggle = { showRaw = !showRaw }, data = d)
}

@Composable
fun RawJsonToggle(show: Boolean, onToggle: () -> Unit, data: JsonObject) {
    Text(
        text = if (show) "▾ RAW JSON" else "▸ RAW JSON",
        style = MaterialTheme.typography.labelSmall.copy(color = MuteText, fontSize = 11.sp),
        modifier = Modifier
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
    )
    if (show) {
        JsonCodeBlock(data)
    }
}
