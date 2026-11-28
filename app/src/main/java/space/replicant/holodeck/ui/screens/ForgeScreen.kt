package space.replicant.holodeck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import space.replicant.holodeck.data.ResourceType
import space.replicant.holodeck.data.cdText
import space.replicant.holodeck.data.clockText
import space.replicant.holodeck.data.deviceOperationalPercent
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.parseIsoMs
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.timerKindColor
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.CostChips
import space.replicant.holodeck.ui.components.DeviceIcon
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.EtaSummaryText
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloChip
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloProgressBar
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.components.ResourceBars
import space.replicant.holodeck.ui.theme.DeepBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.LineBright
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.ForgeSubTab
import space.replicant.holodeck.viewmodel.HoloUiState
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForgeScreen(
    state: HoloUiState,
    onSubTabChange: (ForgeSubTab) -> Unit,
    onPrint: (String) -> Unit,
    onTrackOnMap: (String) -> Unit,
    onBlueprintInfo: (JsonObject) -> Unit,
    onCancelPrint: (Boolean) -> Unit,
    onOpenDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val inv = state.hereInv()
    val loc = state.rep?.str("location")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VoidBg.copy(alpha = 0.86f), DeepBg.copy(alpha = 0.96f)))
            )
    ) {
        Text(
            text = "FORGE",
            style = MaterialTheme.typography.headlineMedium.copy(color = HoloCyan),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ForgeSubTab.entries.forEach { tab ->
                HoloChip(
                    label = tab.label,
                    selected = state.forgeTab == tab,
                    onClick = { onSubTabChange(tab) },
                    testTag = "forge_tab_${tab.name.lowercase()}"
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.forgeTab) {
                ForgeSubTab.BUILD -> {
                    item {
                        Text(
                            text = "Costs are checked against your stockpile at ${loc ?: "your location"}. Your vessel prints one item at a time.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                        )
                    }
                    if (state.blueprints.isEmpty()) {
                        item { EmptyCard("No blueprints loaded.") }
                    } else {
                        items(state.blueprints, key = { it.str("device_type") ?: it.hashCode() }) { b ->
                            val type = b.str("device_type") ?: ""
                            val ok = state.affordable(b, inv)
                            val printTime = b.doubleVal("print_time") ?: 0.0
                            HoloCard(tone = if (ok) HoloCardTone.CYAN else HoloCardTone.DEFAULT) {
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
                                        DeviceIcon(type)
                                        Text(
                                            text = titleCase(type),
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HoloPill(fmtDur(printTime))
                                }
                                val desc = b.str("short_description")
                                if (!desc.isNullOrBlank()) {
                                    Text(desc, style = MaterialTheme.typography.bodyMedium.copy(color = MuteText))
                                }
                                CostChips(normItems(b["resources"]), inv)
                                EtaSummaryText(state, b, loc)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HoloButton(
                                        text = "PRINT",
                                        onClick = { onPrint(type) },
                                        style = if (ok) HoloButtonStyle.HOT else HoloButtonStyle.DEFAULT,
                                        enabled = ok,
                                        testTag = "forge_print_$type"
                                    )
                                    HoloButton(
                                        text = "TRACK ON MAP",
                                        onClick = { onTrackOnMap(type) },
                                        small = true,
                                        testTag = "forge_track_$type"
                                    )
                                    HoloButton(
                                        text = "INFO",
                                        onClick = { onBlueprintInfo(b) },
                                        small = true,
                                        testTag = "forge_info_$type"
                                    )
                                }
                            }
                        }
                    }
                }

                ForgeSubTab.STOCK -> {
                    val locs = state.inventory.keys.toList()
                    val totals = mutableMapOf<String, Int>()
                    locs.forEach { l ->
                        state.inventory[l]?.forEach { (r, n) -> totals[r] = (totals[r] ?: 0) + n }
                    }
                    val rates = state.miningRates(loc)

                    item {
                        HoloCard {
                            Text(
                                text = "MINING SPEED AT ${loc ?: ""} · PER HOUR",
                                style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                            )
                            if (rates.isEmpty()) {
                                Text(
                                    text = "No drones are mining here right now.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ResourceType.entries.filter { (rates[it.key] ?: 0.0) > 0.0 }.forEach { res ->
                                        val perHr = (rates[res.key] ?: 0.0) * 3600.0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = titleCase(res.key),
                                                style = MaterialTheme.typography.bodySmall.copy(color = res.color),
                                                modifier = Modifier.width(78.dp)
                                            )
                                            HoloProgressBar(
                                                progress = min(1f, (perHr / 400.0).toFloat()),
                                                color = res.color,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "+${perHr.roundToInt()}/h",
                                                style = MaterialTheme.typography.bodySmall.copy(color = MuteText),
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.width(58.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (locs.isEmpty()) {
                        item { EmptyCard("Nothing mined yet.") }
                    } else {
                        item {
                            HoloCard(tone = HoloCardTone.CYAN) {
                                Text("ALL LOCATIONS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                                ResourceBars(totals)
                            }
                        }
                        items(locs, key = { it }) { l ->
                            HoloCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(l, style = MaterialTheme.typography.titleMedium)
                                    if (l == loc) HoloPill("here", HoloAmber)
                                }
                                ResourceBars(state.inventory[l].orEmpty())
                            }
                        }
                    }
                }

                ForgeSubTab.QUEUE -> {
                    val vessel = state.vessel()
                    val printers = buildList {
                        if (vessel != null) add(vessel)
                        state.devices.forEach { d ->
                            if ("print" in d.strList("features") && d.str("device_code") != vessel?.str("device_code")) {
                                add(d)
                            }
                        }
                    }
                    items(printers, key = { "pr_${it.str("device_code")}" }) { pd ->
                        val tl = state.queueTimeline(pd)
                        val isV = pd.str("device_code") == vessel?.str("device_code")
                        val pdCode = pd.str("device_code") ?: ""
                        HoloCard(tone = if (tl.isNotEmpty()) HoloCardTone.CYAN else HoloCardTone.DEFAULT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isV) "Vessel printer" else "${titleCase(pd.str("device_type"))} $pdCode",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                HoloPill(
                                    text = if (tl.isNotEmpty()) "${tl.size} in queue" else "idle",
                                    color = if (tl.isNotEmpty()) HoloOk else MuteText
                                )
                            }
                            if (tl.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    tl.forEach { item ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(if (item.isNow) HoloAmber else DeepBg)
                                                    .border(2.dp, if (item.isNow) HoloAmber else HoloCyan, CircleShape)
                                            )
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(item.label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
                                                    Text(
                                                        text = if (item.isNow) cdText(item.endMs, state.nowMs) else "ready ${clockText(item.endMs)}",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            color = if (item.isNow) HoloOk else InkText
                                                        )
                                                    )
                                                }
                                                if (item.isNow) {
                                                    val p = ((state.nowMs - item.startMs).toFloat() / max(1L, item.endMs - item.startMs).toFloat())
                                                    HoloProgressBar(p, HoloOk)
                                                    Text("ready ${clockText(item.endMs)}", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                                                } else {
                                                    Text("starts ${clockText(item.startMs)}", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("QUEUE CLEARS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                                    Text(
                                        text = "${clockText(tl.last().endMs)} · ${cdText(tl.last().endMs, state.nowMs)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = HoloCyan)
                                    )
                                }
                            } else {
                                Text("Nothing printing. Pick a blueprint to start.", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                            }
                            if (isV) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HoloButton("CANCEL CURRENT", { onCancelPrint(false) }, style = HoloButtonStyle.DANGER, small = true, testTag = "forge_cancel_print")
                                    HoloButton("CLEAR QUEUE", { onCancelPrint(true) }, small = true, testTag = "forge_clear_queue")
                                }
                            } else {
                                HoloButton("OPEN", { onOpenDevice(pdCode) }, small = true)
                            }
                        }
                    }

                    val tms = state.activeTimers().filterNot { it.key.startsWith("print:") }
                    item { HoloSectionHeader("Countdowns") }
                    if (tms.isEmpty()) {
                        item { EmptyCard("No travel, scans or searches running.") }
                    } else {
                        items(tms, key = { "tm_${it.key}" }) { t ->
                            val col = timerKindColor(t.kind)
                            val p = ((state.nowMs - t.startMs).toFloat() / max(1L, t.endMs - t.startMs).toFloat())
                            HoloCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(t.label, style = MaterialTheme.typography.bodySmall.copy(color = InkText), modifier = Modifier.weight(1f))
                                    Text(cdText(t.endMs, state.nowMs), style = MaterialTheme.typography.labelMedium.copy(color = col))
                                }
                                HoloProgressBar(p, col)
                                Text("done ${clockText(t.endMs)}", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                            }
                        }
                    }

                    val miners = state.devices.filter { state.miningMap.containsKey(it.str("device_code")) }
                    item { HoloSectionHeader("Mining cycles") }
                    if (miners.isEmpty()) {
                        item { EmptyCard("No drones mining.") }
                    } else {
                        items(miners, key = { "mn_${it.str("device_code")}" }) { d ->
                            val dc = d.str("device_code") ?: ""
                            val m = state.miningMap[dc] ?: return@items
                            val res = m.str("resource_type") ?: "carbon"
                            val cycSec = (m.doubleVal("cycle_time_seconds") ?: 60.0).coerceAtLeast(1.0)
                            val cycMs = (cycSec * 1000.0).toLong()
                            val startMs = parseIsoMs(m.str("started_at")) ?: state.nowMs
                            val n = floor(max(0.0, (state.nowMs - startMs).toDouble()) / cycMs.toDouble()).toLong()
                            val nextMs = startMs + (n + 1L) * cycMs
                            val cycleStartMs = nextMs - cycMs
                            val progress = ((state.nowMs - cycleStartMs).toFloat() / cycMs.toFloat())
                            val elapsedSec = (state.nowMs - startMs) / 1000.0
                            val mined = m.intVal("quantity_mined") ?: 0
                            val rateSuffix = if (elapsedSec > 60.0) " · ~${(mined / elapsedSec * 3600.0).roundToInt()}/h" else ""

                            HoloCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$dc · $res",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, color = ResourceType.colorFor(res))
                                    )
                                    Text(
                                        text = "next ${cdText(nextMs, state.nowMs)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = InkText)
                                    )
                                }
                                HoloProgressBar(progress, ResourceType.colorFor(res))
                                Text(
                                    text = "${cycSec.roundToInt()}s cycles · $mined mined$rateSuffix",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                )
                            }
                        }
                    }

                    item { HoloSectionHeader("Cooldowns") }
                    item {
                        HoloCard {
                            val jobs = state.stationJobsSummary
                            val err = state.stationJobsError
                            when {
                                err != null -> Text("Station jobs: $err", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                                jobs == null -> Text("Checking station jobs…", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                                else -> {
                                    val st = jobs.obj("stats")
                                    val naMs = parseIsoMs(st?.str("next_available_at"))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Station jobs", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
                                        if (naMs != null && naMs > state.nowMs) {
                                            Text(cdText(naMs, state.nowMs), style = MaterialTheme.typography.labelMedium.copy(color = HoloMagenta))
                                        } else {
                                            HoloPill("available", HoloOk)
                                        }
                                    }
                                    val inWin = st?.intVal("jobs_in_window") ?: 0
                                    val winDays = st?.intVal("window_days") ?: 5
                                    val nextCd = st?.intVal("next_cooldown_hours") ?: 0
                                    val freeTxt = if (naMs != null) " · free at ${clockText(naMs)}" else ""
                                    Text(
                                        text = "$inWin jobs in the last $winDays days · next cooldown after a job: ${nextCd}h$freeTxt",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                    )
                                }
                            }
                        }
                    }

                    val worn = state.devices.filter { (deviceOperationalPercent(it) ?: 100.0) < 100.0 }
                    if (worn.isNotEmpty()) {
                        item {
                            HoloCard {
                                Text("DEVICE WEAR", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                                worn.forEach { d ->
                                    val cap = deviceOperationalPercent(d) ?: 100.0
                                    val dt = d.str("device_type") ?: ""
                                    val suffix = if (dt.contains("slingshot", true) && cap < 80.0) " · needs 80% to fire" else ""
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${titleCase(dt)} ${d.str("device_code") ?: ""}", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                                        Text(
                                            text = "${cap.roundToInt()}%$suffix",
                                            style = MaterialTheme.typography.bodySmall.copy(color = if (cap < 80.0) HoloBad else MuteText)
                                        )
                                    }
                                }
                                Text(
                                    "Devices wear with use. Maintenance drones repair them.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
