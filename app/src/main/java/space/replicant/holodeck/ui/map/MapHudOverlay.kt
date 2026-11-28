package space.replicant.holodeck.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.replicant.holodeck.R
import space.replicant.holodeck.data.ResourceType
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.cdText
import space.replicant.holodeck.data.devMiningProgress
import space.replicant.holodeck.data.deviceOperationalPercent
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.formatCompactCount
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.statusAccentColor
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.timerKindColor
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.EtaSummaryText
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloProgressBar
import space.replicant.holodeck.ui.theme.GlassBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCutShape
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.InputBg
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState
import java.text.NumberFormat
import kotlin.math.max

@Composable
fun HudTopBar(
    state: HoloUiState,
    onCenterMap: () -> Unit,
    onOpenInbox: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rep = state.rep
    val meta = state.myRepMeta()
    val who = "${rep?.str("name") ?: meta?.str("name") ?: "—"} · ${state.code}"
    val starName = state.system?.obj("star")?.str("name") ?: state.star ?: meta?.str("current_star") ?: "—"
    val tr = state.activeTravel()
    val locLine = if (tr != null) {
        "→ ${tr.destination}"
    } else {
        "◆ ${rep?.str("location") ?: meta?.str("current_location") ?: "—"} · ${rep?.str("status") ?: ""}"
    }
    val xp = state.me?.intVal("experience_points_total") ?: rep?.intVal("experience_points") ?: 0
    val xpFormatted = NumberFormat.getIntegerInstance().format(xp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = who.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = MuteText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = starName,
                style = MaterialTheme.typography.titleLarge.copy(color = HoloCyan),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = locLine,
                style = MaterialTheme.typography.bodySmall.copy(color = InkText.copy(alpha = 0.85f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (state.isLive) HoloOk else HoloBad)
                    )
                    Text(
                        text = "XP",
                        style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                    )
                }
                Text(
                    text = xpFormatted,
                    style = MaterialTheme.typography.labelLarge.copy(color = HoloAmber, fontSize = 13.sp)
                )
            }
            HudIconButton(
                icon = Icons.Outlined.MyLocation,
                contentDescription = stringResource(R.string.cd_center_vessel),
                onClick = onCenterMap,
                testTag = "hud_center_button"
            )
            HudIconButton(
                icon = Icons.Outlined.MailOutline,
                contentDescription = stringResource(R.string.cd_inbox),
                badgeCount = state.unreadCount,
                onClick = onOpenInbox,
                testTag = "hud_inbox_button"
            )
        }
    }
}

@Composable
fun HudIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    testTag: String? = null
) {
    Box(
        modifier = Modifier
            .let { if (testTag != null) it.testTag(testTag) else it }
            .size(44.dp)
            .background(GlassBg)
            .border(1.dp, LineColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = InkText,
            modifier = Modifier.size(20.dp)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(HoloMagenta)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = VoidBg,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun ObjectiveCard(
    state: HoloUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tut = state.tutDetail
    val allDone = tut == null && state.tutorials.isNotEmpty() && state.tutorials.all { it.boolVal("completed") == true }
    if (tut == null && !allDone) return

    Row(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(HoloCutShape)
            .background(GlassBg)
            .border(1.dp, LineColor, HoloCutShape)
            .clickable(onClick = onClick)
            .testTag("hud_objective_card")
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tut != null) {
            val steps = tut.objList("steps")
            val cur = steps.find { it.boolVal("current") == true } ?: steps.find { it.boolVal("completed") != true }
            val done = steps.count { it.boolVal("completed") == true }
            val tot = max(1, steps.size)
            val remaining = tot - done

            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(Color.White.copy(alpha = 0.1f), style = stroke)
                    drawArc(
                        color = HoloAmber,
                        startAngle = -90f,
                        sweepAngle = 360f * (done.toFloat() / tot.toFloat()),
                        useCenter = false,
                        style = stroke
                    )
                }
                Text(
                    text = remaining.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(color = HoloAmber, fontSize = 11.sp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tut.str("name") ?: "Mission"} · $done/$tot".uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(color = MuteText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cur?.str("description") ?: "Complete",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = InkText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("›", style = MaterialTheme.typography.titleMedium.copy(color = HoloAmber))
        } else {
            Text("✓", style = MaterialTheme.typography.titleLarge.copy(color = HoloOk))
            Column(modifier = Modifier.weight(1f)) {
                Text("TUTORIALS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                Text(
                    "Released into the galaxy",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Text("›", style = MaterialTheme.typography.titleMedium.copy(color = MuteText))
        }
    }
}

@Composable
fun ActiveTimerBar(
    state: HoloUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeTimers().filter { it.endMs > state.nowMs - 5000L }
    val first = active.firstOrNull() ?: return
    val col = timerKindColor(first.kind)
    val more = active.size - 1
    val progress = ((state.nowMs - first.startMs).toFloat() / max(1L, first.endMs - first.startMs).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(HoloCutShape)
            .background(GlassBg)
            .border(1.dp, LineColor, HoloCutShape)
            .clickable(onClick = onClick)
            .testTag("hud_timer_bar")
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⏱ ${first.label}" + if (more > 0) " +$more" else "",
                style = MaterialTheme.typography.bodySmall.copy(color = InkText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = cdText(first.endMs, state.nowMs),
                style = MaterialTheme.typography.labelMedium.copy(color = col)
            )
        }
        HoloProgressBar(progress = progress, color = col, height = 3.dp)
    }
}

@Composable
fun MapZoomControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onCenterVessel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HudIconButton(Icons.Outlined.Add, stringResource(R.string.cd_zoom_in), onZoomIn, testTag = "map_zoom_in")
        HudIconButton(Icons.Outlined.Remove, stringResource(R.string.cd_zoom_out), onZoomOut, testTag = "map_zoom_out")
        HudIconButton(Icons.Outlined.MyLocation, stringResource(R.string.cd_center_vessel), onCenterVessel, testTag = "map_zoom_vessel")
    }
}

@Composable
fun DeckPanel(
    state: HoloUiState,
    onPickTarget: () -> Unit,
    onPrint: (String) -> Unit,
    onToggleOpen: () -> Unit,
    onOpenDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bp = state.trackedBlueprint()
    val inv = state.hereInv()
    val loc = state.rep?.str("location")
    val hosted = state.rep?.str("hosted_device_code")
    val hereDevices = state.devices.filter {
        it.str("location") == loc && it.str("stowed_in_device_code").isNullOrBlank() && it.str("device_code") != hosted
    }
    val vessel = state.vessel()
    val pt = vessel?.str("device_code")?.let { state.timers["print:$it"] }
    val printing = (state.rep?.str("status")?.contains("print", true) == true) ||
        (vessel?.objList("print_queue")?.isNotEmpty() == true) ||
        (pt != null && pt.endMs > state.nowMs)

    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .background(GlassBg)
            .border(1.dp, LineColor)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (bp != null) {
            val bpType = bp.str("device_type") ?: "mining_drone"
            val canAfford = state.affordable(bp, inv)
            val eta = state.affordEta(bp, loc)
            val bpResources = normItems(bp["resources"])

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onPickTarget)
                        .testTag("deck_target_button")
                        .padding(vertical = 2.dp)
                ) {
                    Text("FORGE ▾", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    Text(
                        text = titleCase(bpType),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                when {
                    canAfford -> HoloPill("ready", HoloOk)
                    eta.missing.isNotEmpty() -> HoloPill(
                        "no ${eta.missing.joinToString("/") { ResourceType.abbrFor(it) }} miner",
                        HoloBad
                    )
                    else -> HoloPill("~${fmtDur(eta.secs)}", HoloAmber)
                }
                HoloButton(
                    text = if (printing) stringResource(R.string.action_queue) else stringResource(R.string.action_print),
                    onClick = { onPrint(bpType) },
                    style = if (canAfford) HoloButtonStyle.HOT else HoloButtonStyle.DEFAULT,
                    small = true,
                    enabled = canAfford,
                    testTag = "deck_print_button"
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(1.dp, LineColor)
                        .clickable(onClick = onToggleOpen)
                        .testTag("deck_toggle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.deckOpen) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_toggle_deck),
                        tint = MuteText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Mini resource progress row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bpResources.forEach { (r, need) ->
                    val have = inv[r] ?: 0
                    val ok = have >= need
                    val col = if (ok) HoloOk else ResourceType.colorFor(r)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ResourceType.abbrFor(r),
                                style = MaterialTheme.typography.labelSmall.copy(color = ResourceType.colorFor(r), fontSize = 9.sp)
                            )
                            Text(
                                text = "${formatCompactCount(have)}/$need",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (ok) HoloOk else InkText,
                                    fontSize = 9.sp
                                )
                            )
                        }
                        HoloProgressBar(
                            progress = if (need > 0) have.toFloat() / need.toFloat() else 1f,
                            color = col,
                            height = 3.dp
                        )
                    }
                }
            }

            if (state.deckOpen) {
                EtaSummaryText(state = state, bp = bp, loc = loc)
            }
        }

        // Horizontal deployed devices strip
        if (hereDevices.isEmpty()) {
            Text(
                text = stringResource(R.string.empty_no_deployed_here),
                style = MaterialTheme.typography.bodySmall.copy(color = MuteText),
                modifier = Modifier.padding(vertical = 2.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hereDevices.forEach { d ->
                    val dc = d.str("device_code") ?: return@forEach
                    val st = d.str("status") ?: ""
                    val sc = statusAccentColor(st)
                    val progress = devMiningProgress(d, state.miningMap[dc], state.nowMs)
                    val fallbackCap = ((deviceOperationalPercent(d) ?: 100.0) / 100.0).toFloat()
                    val displayStatus = st.replace(Regex("^mining \\((.+)\\)$"), "⛏ $1")

                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .clip(HoloCutShape)
                            .background(InputBg)
                            .border(1.dp, LineColor, HoloCutShape)
                            .clickable { onOpenDevice(dc) }
                            .testTag("deck_device_$dc")
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = dc,
                            style = MaterialTheme.typography.labelMedium.copy(color = InkText),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayStatus.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = sc, fontSize = 9.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        HoloProgressBar(
                            progress = progress ?: fallbackCap,
                            color = if (progress != null) sc else HoloCyan.copy(alpha = 0.35f),
                            height = 3.dp
                        )
                    }
                }
            }
        }
    }
}
