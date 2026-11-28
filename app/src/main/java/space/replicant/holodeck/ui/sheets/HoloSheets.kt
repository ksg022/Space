package space.replicant.holodeck.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import space.replicant.holodeck.R
import space.replicant.holodeck.data.agoText
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.CostChips
import space.replicant.holodeck.ui.components.DeviceRow
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloKeyValue
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.components.ResourcePicker
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.PanelBg
import space.replicant.holodeck.viewmodel.HoloUiState
import space.replicant.holodeck.viewmodel.HoloViewModel
import space.replicant.holodeck.viewmodel.SheetState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HoloSheetHost(
    state: HoloUiState,
    vm: HoloViewModel
) {
    val sheet = state.sheet ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BackHandler { vm.closeSheet() }

    val (kicker, title) = sheetHeader(sheet)

    ModalBottomSheet(
        onDismissRequest = { vm.closeSheet() },
        sheetState = sheetState,
        containerColor = PanelBg,
        contentColor = InkText,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(max = 640.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kicker.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(color = HoloCyan)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, LineColor)
                        .clickable { vm.closeSheet() }
                        .testTag("sheet_close_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = InkText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = LineColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    is SheetState.Location -> LocationSheetContent(sheet, state, vm)
                    is SheetState.Device -> DeviceSheetContent(sheet, state, vm)
                    is SheetState.CommandForm -> CommandFormSheetContent(sheet, state, vm)
                    is SheetState.TravelPreview -> TravelPreviewContent(sheet, vm)
                    SheetState.PickForgeTarget -> PickForgeTargetContent(state, vm)
                    is SheetState.VesselMine -> VesselMineContent(sheet, vm)
                    is SheetState.SendDevice -> SendDeviceContent(sheet, state, vm)
                    is SheetState.ForeignDevices -> ForeignDevicesContent(sheet)
                    is SheetState.BlueprintInfo -> BlueprintInfoContent(sheet, state)
                    is SheetState.EditProfile -> EditProfileContent(sheet, vm)
                    is SheetState.StarDetail -> StarDetailContent(sheet, vm)
                    is SheetState.ShopDetail -> ShopDetailContent(sheet, vm)
                    is SheetState.StationDetail -> StationDetailContent(sheet, vm)
                    is SheetState.BlogPost -> BlogPostContent(sheet, state)
                    is SheetState.NewBlogPost -> NewBlogPostContent(sheet, vm)
                    is SheetState.BobnetChannels -> BobnetChannelsContent(sheet, vm)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun sheetHeader(sheet: SheetState): Pair<String, String> = when (sheet) {
    is SheetState.Location -> sheet.kindLabel to sheet.code
    is SheetState.Device -> (sheet.data?.str("device_type")?.let(::titleCase) ?: "Device") to sheet.code
    is SheetState.CommandForm -> (sheet.device.str("device_code") ?: "Device") to titleCase(sheet.command)
    is SheetState.TravelPreview -> "Route preview" to sheet.destination
    SheetState.PickForgeTarget -> "Forge target" to "Track blueprint"
    is SheetState.VesselMine -> "Heaven vessel" to "Mine resource"
    is SheetState.SendDevice -> "Dispatch device" to sheet.location
    is SheetState.ForeignDevices -> "System scan" to "Foreign devices"
    is SheetState.BlueprintInfo -> "Blueprint" to titleCase(sheet.blueprint.str("device_type"))
    is SheetState.EditProfile -> "Public profile" to "Edit replicant"
    is SheetState.StarDetail -> "Star system" to (sheet.star.str("name") ?: sheet.star.str("designation") ?: "Star")
    is SheetState.ShopDetail -> "Market trader" to (sheet.meta?.str("name") ?: sheet.controllerCode)
    is SheetState.StationDetail -> "Station" to (sheet.station?.str("name") ?: titleCase(sheet.slug))
    is SheetState.BlogPost -> "Galactic blog" to (sheet.post?.str("subject") ?: "Post")
    is SheetState.NewBlogPost -> "Galactic blog" to "New post"
    is SheetState.BobnetChannels -> "BobNet" to "Channels"
}

@Composable
private fun TravelPreviewContent(sheet: SheetState.TravelPreview, vm: HoloViewModel) {
    when {
        sheet.loading -> EmptyCard("Calculating route…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        sheet.preview == null -> EmptyCard("No route data returned.")
        else -> {
            val prev = sheet.preview
            val totalSec = prev.doubleVal("total_time_seconds") ?: prev.doubleVal("travel_time_seconds") ?: 0.0
            val distLy = prev.doubleVal("distance_ly")
            val legs = prev.objList("legs") + prev.objList("route")

            HoloCard(tone = HoloCardTone.AMBER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ESTIMATED TRANSIT", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                        Text(fmtDur(totalSec), style = MaterialTheme.typography.headlineMedium.copy(color = HoloAmber))
                    }
                    if (distLy != null && distLy > 0.0) {
                        HoloPill(String.format(Locale.US, "%.2f LY", distLy), HoloCyan)
                    }
                }
                HoloKeyValue(prev, listOf("origin", "destination", "mode", "arrives_at"))
            }

            if (legs.isNotEmpty()) {
                HoloSectionHeader("Route legs")
                legs.forEachIndexed { idx, leg ->
                    val from = leg.str("origin") ?: leg.str("from") ?: ""
                    val to = leg.str("destination") ?: leg.str("to") ?: ""
                    val sec = leg.doubleVal("time_seconds") ?: leg.doubleVal("duration_seconds")
                    HoloCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${idx + 1}. $from → $to", style = MaterialTheme.typography.bodyMedium)
                            if (sec != null) {
                                Text(fmtDur(sec), style = MaterialTheme.typography.bodySmall.copy(color = HoloAmber))
                            }
                        }
                    }
                }
            }

            HoloButton(
                text = stringResource(R.string.action_engage),
                onClick = { vm.engageTravel(sheet.destination) },
                style = HoloButtonStyle.HOT,
                busy = sheet.engaging,
                modifier = Modifier.fillMaxWidth(),
                testTag = "travel_engage_button"
            )
        }
    }
}

@Composable
private fun PickForgeTargetContent(state: HoloUiState, vm: HoloViewModel) {
    val inv = state.hereInv()
    if (state.blueprints.isEmpty()) {
        EmptyCard("No blueprints unlocked yet.")
        return
    }
    state.blueprints.forEach { bp ->
        val dt = bp.str("device_type") ?: return@forEach
        val ok = state.affordable(bp, inv)
        val selected = dt == state.forgeTarget
        HoloCard(
            tone = if (selected) HoloCardTone.CYAN else HoloCardTone.DEFAULT,
            onClick = { vm.selectForgeTarget(dt) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(titleCase(dt), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selected) HoloPill("tracking", HoloCyan)
                    if (ok) HoloPill("ready", HoloOk)
                }
            }
            CostChips(normItems(bp["resources"]), inv)
        }
    }
}

@Composable
private fun VesselMineContent(sheet: SheetState.VesselMine, vm: HoloViewModel) {
    var picked by remember { mutableStateOf<String?>(null) }
    Text(
        "Choose a resource for your vessel to mine at its current location.",
        style = MaterialTheme.typography.bodyMedium.copy(color = MuteText)
    )
    ResourcePicker(selected = picked, onSelect = { picked = it })
    HoloButton(
        text = "START MINING",
        onClick = { picked?.let { vm.startVesselMine(it) } },
        style = HoloButtonStyle.HOT,
        enabled = picked != null,
        busy = sheet.busy,
        modifier = Modifier.fillMaxWidth(),
        testTag = "vessel_mine_start_button"
    )
}

@Composable
private fun SendDeviceContent(sheet: SheetState.SendDevice, state: HoloUiState, vm: HoloViewModel) {
    val eligible = state.devices.filter { d ->
        d.str("stowed_in_device_code").isNullOrBlank() && "travel" in d.strList("available_commands")
    }
    if (!sheet.salvageCode.isNullOrBlank()) {
        HoloCard(tone = HoloCardTone.AMBER) {
            Text(
                "Target salvage: ${sheet.salvageCode}. Dispatch a mining drone here first.",
                style = MaterialTheme.typography.bodySmall.copy(color = HoloAmber)
            )
        }
    }
    if (eligible.isEmpty()) {
        EmptyCard("No deployed devices can travel right now.")
        return
    }
    eligible.forEach { d ->
        val dc = d.str("device_code") ?: return@forEach
        DeviceRow(
            device = d,
            busy = sheet.busyDevice == dc,
            onClick = { vm.dispatchDevice(dc, sheet.location) }
        )
    }
}

@Composable
private fun ForeignDevicesContent(sheet: SheetState.ForeignDevices) {
    when {
        sheet.loading -> EmptyCard("Scanning system for foreign devices…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        else -> {
            val devs = sheet.data?.objList("devices").orEmpty()
            Text(
                "${devs.size} foreign device${if (devs.size == 1) "" else "s"} detected",
                style = MaterialTheme.typography.labelMedium.copy(color = HoloCyan)
            )
            if (devs.isEmpty()) {
                EmptyCard("No other players' devices detected in this system.")
            } else {
                devs.forEach { d ->
                    HoloCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(titleCase(d.str("device_type") ?: "device"), style = MaterialTheme.typography.titleMedium)
                            HoloPill(d.str("status") ?: "", HoloCyan)
                        }
                        HoloKeyValue(d, listOf("device_code", "owner", "replicant_code", "location"))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlueprintInfoContent(sheet: SheetState.BlueprintInfo, state: HoloUiState) {
    val bp = sheet.blueprint
    bp.str("description")?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = InkText))
    }
    HoloCard {
        HoloKeyValue(bp, listOf("device_type", "print_time", "size", "speed", "capacity", "mining_rate"))
    }
    val features = bp.strList("features")
    if (features.isNotEmpty()) {
        HoloSectionHeader("Features")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            features.forEach { HoloPill(titleCase(it), HoloCyan) }
        }
    }
    val directives = bp.strList("directives")
    if (directives.isNotEmpty()) {
        HoloSectionHeader("Directives")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            directives.forEach { HoloPill(titleCase(it), HoloMagenta) }
        }
    }
    HoloSectionHeader("Build cost")
    HoloCard {
        CostChips(normItems(bp["resources"]), state.hereInv())
    }
}

@Composable
private fun EditProfileContent(sheet: SheetState.EditProfile, vm: HoloViewModel) {
    when {
        sheet.loading -> EmptyCard("Loading profile…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        sheet.replicant == null -> EmptyCard("Profile unavailable.")
        else -> {
            val r = sheet.replicant
            var name by remember(r) { mutableStateOf(r.str("name").orEmpty()) }
            var pronouns by remember(r) { mutableStateOf(r.str("pronouns").orEmpty()) }
            var desc by remember(r) { mutableStateOf(r.str("description").orEmpty()) }
            var plan by remember(r) { mutableStateOf(r.str("plan").orEmpty()) }
            var project by remember(r) { mutableStateOf(r.str("project").orEmpty()) }

            HoloTextField(value = name, onValueChange = { name = it }, label = "Name", testTag = "profile_name_input")
            HoloTextField(value = pronouns, onValueChange = { pronouns = it }, label = "Pronouns", placeholder = "they/them")
            HoloTextField(value = desc, onValueChange = { desc = it }, label = "Description", singleLine = false, minLines = 3)
            HoloTextField(value = plan, onValueChange = { plan = it }, label = "Plan", singleLine = false, minLines = 2)
            HoloTextField(value = project, onValueChange = { project = it }, label = "Project")
            HoloButton(
                text = "SAVE PROFILE",
                onClick = { vm.saveProfile(name, pronouns, desc, plan, project) },
                style = HoloButtonStyle.HOT,
                busy = sheet.saving,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_save_button"
            )
        }
    }
}

@Composable
private fun StarDetailContent(sheet: SheetState.StarDetail, vm: HoloViewModel) {
    val s = sheet.star
    val code = s.str("designation") ?: ""
    val dist = s.doubleVal("distance_from_replicant") ?: 0.0
    HoloCard {
        HoloKeyValue(s, listOf("designation", "name", "spectral_type", "distance_from_replicant", "planet_count", "explored"))
    }
    if (dist > 0.0 && code.isNotBlank()) {
        HoloButton(
            text = "PLOT ROUTE",
            onClick = { vm.openTravelPreview(code) },
            style = HoloButtonStyle.HOT,
            modifier = Modifier.fillMaxWidth(),
            testTag = "star_plot_route_button"
        )
    } else {
        HoloPill("You are here", HoloAmber)
    }
}

@Composable
private fun ShopDetailContent(sheet: SheetState.ShopDetail, vm: HoloViewModel) {
    when {
        sheet.loading -> EmptyCard("Loading trader offers…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        sheet.trades.isEmpty() -> EmptyCard("This shop has no open trades right now.")
        else -> {
            sheet.trades.forEach { t ->
                val tradeCode = t.str("trade_code") ?: t.str("code") ?: ""
                val pay = normItems(t["cost"] ?: t["you_pay"] ?: t["input"])
                val get = normItems(t["offer"] ?: t["you_get"] ?: t["output"])
                HoloCard {
                    Text(t.str("name") ?: tradeCode, style = MaterialTheme.typography.titleMedium)
                    if (pay.isNotEmpty()) {
                        Text(
                            "You pay: " + pay.entries.joinToString(", ") { "${it.value} ${it.key}" },
                            style = MaterialTheme.typography.bodySmall.copy(color = HoloAmber)
                        )
                    }
                    if (get.isNotEmpty()) {
                        Text(
                            "You get: " + get.entries.joinToString(", ") { "${it.value} ${it.key}" },
                            style = MaterialTheme.typography.bodySmall.copy(color = HoloOk)
                        )
                    }
                    if (tradeCode.isNotBlank()) {
                        HoloButton(
                            text = "TRADE",
                            onClick = { vm.executeTrade(sheet.controllerCode, tradeCode, sheet.meta) },
                            style = HoloButtonStyle.HOT,
                            small = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationDetailContent(sheet: SheetState.StationDetail, vm: HoloViewModel) {
    when {
        sheet.loading -> EmptyCard("Loading station…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        else -> {
            val st = sheet.station
            st?.str("description")?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = MuteText)) }
            HoloCard {
                HoloKeyValue(st, listOf("location", "star", "faction", "reputation", "standing"))
            }
            st?.obj("reputation")?.let { repObj ->
                HoloSectionHeader("Reputation")
                HoloCard { HoloKeyValue(repObj, repObj.keys.toList()) }
            }
            HoloSectionHeader("Job board")
            when {
                sheet.jobsError != null -> EmptyCard(sheet.jobsError)
                sheet.jobs.isEmpty() -> EmptyCard("No open station jobs.")
                else -> {
                    sheet.jobs.forEach { j ->
                        val jobId = j.str("id") ?: j.str("job_id") ?: ""
                        HoloCard {
                            Text(j.str("title") ?: j.str("name") ?: "Job", style = MaterialTheme.typography.titleMedium)
                            j.str("description")?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                            }
                            if (jobId.isNotBlank()) {
                                HoloButton(
                                    text = "ACCEPT",
                                    onClick = { vm.acceptStationJob(jobId) },
                                    style = HoloButtonStyle.HOT,
                                    small = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlogPostContent(sheet: SheetState.BlogPost, state: HoloUiState) {
    when {
        sheet.loading -> EmptyCard("Loading post…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        sheet.post == null -> EmptyCard("Post not found.")
        else -> {
            val p = sheet.post
            Text(
                "${p.str("author_name") ?: p.str("replicant_name") ?: ""} · ${agoText(p.str("created_at"), state.nowMs)}",
                style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
            )
            HoloCard {
                Text(
                    text = p.str("content") ?: p.str("body") ?: "",
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkText)
                )
            }
        }
    }
}

@Composable
private fun NewBlogPostContent(sheet: SheetState.NewBlogPost, vm: HoloViewModel) {
    var subject by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    HoloTextField(value = subject, onValueChange = { subject = it }, label = "Subject", placeholder = "Headline", testTag = "blog_subject_input")
    HoloTextField(
        value = content,
        onValueChange = { content = it },
        label = "Content (Markdown)",
        placeholder = "Write your transmission…",
        singleLine = false,
        minLines = 6,
        testTag = "blog_content_input"
    )
    HoloButton(
        text = "PUBLISH",
        onClick = { vm.publishBlogPost(subject.trim(), content.trim()) },
        style = HoloButtonStyle.HOT,
        enabled = subject.isNotBlank() && content.isNotBlank(),
        busy = sheet.busy,
        modifier = Modifier.fillMaxWidth(),
        testTag = "blog_publish_button"
    )
}

@Composable
private fun BobnetChannelsContent(sheet: SheetState.BobnetChannels, vm: HoloViewModel) {
    when {
        sheet.loading -> EmptyCard("Loading BobNet channels…", loading = true)
        sheet.error != null -> EmptyCard(sheet.error)
        sheet.channels.isEmpty() -> EmptyCard("No channels found.")
        else -> {
            sheet.channels.forEach { c ->
                val name = c.str("channel") ?: c.str("name") ?: return@forEach
                HoloCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = HoloMagenta))
                            c.str("description")?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                            }
                        }
                        HoloButton(
                            text = "SUBSCRIBE",
                            onClick = {
                                vm.subscribeChannel(name)
                                vm.closeSheet()
                            },
                            style = HoloButtonStyle.HOT,
                            small = true
                        )
                    }
                }
            }
        }
    }
}
