package space.replicant.holodeck.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import space.replicant.holodeck.BuildConfig
import space.replicant.holodeck.data.CONSOLE_ENDPOINTS
import space.replicant.holodeck.data.agoText
import space.replicant.holodeck.data.arr
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.ui.components.CostChips
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloChip
import space.replicant.holodeck.ui.components.HoloKeyValue
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.components.JsonCodeBlock
import space.replicant.holodeck.ui.theme.BodyText
import space.replicant.holodeck.ui.theme.CardBg
import space.replicant.holodeck.ui.theme.DeepBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCutShape
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.JetBrainsMonoFamily
import space.replicant.holodeck.ui.theme.LineBright
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.PanelBg
import space.replicant.holodeck.ui.theme.StarBlue
import space.replicant.holodeck.ui.theme.StarOrange
import space.replicant.holodeck.ui.theme.StarRed
import space.replicant.holodeck.ui.theme.StarWhite
import space.replicant.holodeck.ui.theme.StarYellow
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState
import space.replicant.holodeck.viewmodel.MoreSubScreen
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private fun tileIcon(s: MoreSubScreen): ImageVector = when (s) {
    MoreSubScreen.MISSIONS -> Icons.Outlined.Assignment
    MoreSubScreen.CIV -> Icons.Outlined.Public
    MoreSubScreen.GALAXY -> Icons.Outlined.Explore
    MoreSubScreen.MARKET -> Icons.Outlined.Storefront
    MoreSubScreen.STATIONS -> Icons.Outlined.Hub
    MoreSubScreen.SEASON -> Icons.Outlined.AutoAwesome
    MoreSubScreen.ACHIEVEMENTS -> Icons.Outlined.EmojiEvents
    MoreSubScreen.BLOG -> Icons.Outlined.Article
    MoreSubScreen.PROFILE -> Icons.Outlined.Person
    MoreSubScreen.SETTINGS -> Icons.Outlined.Settings
    MoreSubScreen.CONSOLE -> Icons.Outlined.Terminal
}

@Composable
fun MoreScreen(
    state: HoloUiState,
    onSelectSubScreen: (MoreSubScreen?) -> Unit,
    onResolveCivEvent: (String, String) -> Unit,
    onOpenStar: (JsonObject) -> Unit,
    onOpenShop: (String, JsonObject) -> Unit,
    onOpenStation: (String) -> Unit,
    onOpenBlogPost: (String) -> Unit,
    onNewBlogPost: () -> Unit,
    onSwitchReplicant: (String) -> Unit,
    onSaveSettings: (muted: String, digest: Int, tz: String) -> Unit,
    onSendFeedback: (type: String, body: String, onSent: () -> Unit) -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onForgetApiKey: () -> Unit,
    onRunConsole: (method: String, path: String, body: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sub = state.moreScreen

    if (sub != null) {
        BackHandler { onSelectSubScreen(null) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VoidBg.copy(alpha = 0.86f), DeepBg.copy(alpha = 0.96f)))
            )
    ) {
        if (sub == null) {
            Text(
                text = "MORE",
                style = MaterialTheme.typography.headlineMedium.copy(color = HoloCyan),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cols = if (maxWidth >= 600.dp) 3 else 2
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MoreSubScreen.entries, key = { it.name }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp)
                                .clip(HoloCutShape)
                                .background(CardBg)
                                .border(1.dp, LineColor, HoloCutShape)
                                .clickable { onSelectSubScreen(item) }
                                .testTag("more_tile_${item.name.lowercase()}")
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = tileIcon(item),
                                contentDescription = item.title,
                                tint = HoloCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 10.sp))
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HoloButton("‹ BACK", { onSelectSubScreen(null) }, small = true, testTag = "more_back_button")
                Text(sub.title.uppercase(), style = MaterialTheme.typography.headlineMedium.copy(color = HoloCyan))
                Box(modifier = Modifier.size(1.dp))
            }

            if (state.moreLoading && sub !in listOf(MoreSubScreen.SETTINGS, MoreSubScreen.CONSOLE)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyCard("Loading…", loading = true)
                }
            } else if (state.moreError != null && sub !in listOf(MoreSubScreen.SETTINGS, MoreSubScreen.CONSOLE)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyCard(state.moreError)
                }
            } else {
                when (sub) {
                    MoreSubScreen.MISSIONS -> MissionsBody(state)
                    MoreSubScreen.CIV -> CivBody(state, onResolveCivEvent)
                    MoreSubScreen.GALAXY -> GalaxyBody(state, onOpenStar)
                    MoreSubScreen.MARKET -> MarketBody(state, onOpenShop)
                    MoreSubScreen.STATIONS -> StationsBody(state, onOpenStation)
                    MoreSubScreen.SEASON -> SeasonBody(state)
                    MoreSubScreen.ACHIEVEMENTS -> AchievementsBody(state)
                    MoreSubScreen.BLOG -> BlogBody(state, onOpenBlogPost, onNewBlogPost)
                    MoreSubScreen.SETTINGS -> SettingsBody(
                        state = state,
                        onSwitchReplicant = onSwitchReplicant,
                        onSaveSettings = onSaveSettings,
                        onSendFeedback = onSendFeedback,
                        onSaveUpdateUrl = onSaveUpdateUrl,
                        onForgetApiKey = onForgetApiKey
                    )
                    MoreSubScreen.CONSOLE -> ConsoleBody(state, onRunConsole)
                    MoreSubScreen.PROFILE -> Unit
                }
            }
        }
    }
}

@Composable
private fun MissionsBody(state: HoloUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.missionsData, key = { it.first.str("slug") ?: it.hashCode() }) { (t, det) ->
            val completed = t.boolVal("completed") == true
            HoloCard(tone = if (!completed && det != null) HoloCardTone.AMBER else HoloCardTone.DEFAULT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${t.intVal("order") ?: 0}. ${t.str("name") ?: ""}", style = MaterialTheme.typography.titleMedium)
                    if (completed) HoloPill("complete", HoloOk)
                    else HoloPill(
                        "${t.intVal("current_step") ?: 0}/${t.intVal("total_steps") ?: 0}",
                        if (det != null) HoloAmber else MuteText
                    )
                }
                Text(t.str("description") ?: "", style = MaterialTheme.typography.bodyMedium.copy(color = MuteText))
                det?.objList("steps")?.forEach { s ->
                    val done = s.boolVal("completed") == true
                    val cur = s.boolVal("current") == true
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                                .background(if (done) HoloOk else Color.Transparent)
                                .border(1.dp, when { done -> HoloOk; cur -> HoloAmber; else -> LineBright }),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) Text("✓", style = MaterialTheme.typography.labelSmall.copy(color = VoidBg, fontSize = 10.sp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.str("description") ?: "",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (done) MuteText else InkText,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                )
                            )
                            val hint = s.str("hint")
                            if (cur && !hint.isNullOrBlank()) {
                                Text(hint, style = MaterialTheme.typography.bodySmall.copy(color = HoloCyan))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CivBody(state: HoloUiState, onResolve: (String, String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.civEvents.isEmpty()) {
            item { EmptyCard("No civilisation events discovered yet. Scan planets with life to find civilisations asking for help.") }
        } else {
            items(state.civEvents, key = { it.str("designation") ?: it.hashCode() }) { e ->
                val active = e.str("status") == "active"
                val loc = e.str("location") ?: ""
                val dsg = e.str("designation") ?: ""
                HoloCard(tone = if (active) HoloCardTone.AMBER else HoloCardTone.DEFAULT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(e.str("title") ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        HoloPill("${e.str("status") ?: ""} · T${e.str("tier") ?: ""}", if (active) HoloAmber else HoloOk)
                    }
                    Text("$loc · $dsg", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    Text(e.str("description") ?: e.str("broadcast_message") ?: "", style = MaterialTheme.typography.bodyMedium)
                    e.obj("criteria")?.let { crit ->
                        Text("NEEDS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                        CostChips(normItems(crit["resources"]), state.invAt(loc))
                        val devs = crit.arr("devices")
                        if (devs.isNotEmpty()) {
                            Text("Devices: $devs", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                        }
                    }
                    e.obj("rewards")?.let { rw ->
                        val civPts = rw.intVal("civilisation_points")?.let { " · $it civ pts" } ?: ""
                        Text("Rewards: ${rw.intVal("xp") ?: 0} XP$civPts", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    }
                    if (active) {
                        HoloButton("RESOLVE", { onResolve(loc, dsg) }, style = HoloButtonStyle.HOT, small = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun GalaxyBody(state: HoloUiState, onOpenStar: (JsonObject) -> Unit) {
    val d = state.galaxyData ?: state.starsCache
    val stars = d?.objList("stars").orEmpty()
    val maxDist = max(1.0, stars.maxOfOrNull { it.doubleVal("distance_from_replicant") ?: 0.0 } ?: 1.0)
    val pos = d?.obj("replicant_position")
    val px = pos?.doubleVal("x") ?: 0.0
    val py = pos?.doubleVal("y") ?: 0.0
    val friendLocs = state.friends.mapNotNull { it.lastLocation }.toSet()
    val measurer = rememberTextMeasurer()
    val lblStyle = remember { TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = MuteText) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (stars.isNotEmpty()) {
            item {
                HoloCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .aspectRatio(1f)
                            .align(Alignment.CenterHorizontally)
                            .pointerInput(stars) {
                                detectTapGestures { tap ->
                                    val cx = size.width * 0.5f
                                    val cy = size.height * 0.5f
                                    val rad = min(size.width, size.height) * 0.44f
                                    var best: JsonObject? = null
                                    var bestD = 32f * density
                                    for (s in stars) {
                                        val sp = s.obj("position") ?: continue
                                        val sx = cx + ((sp.doubleVal("x") ?: 0.0) - px).toFloat() / maxDist.toFloat() * rad
                                        val sy = cy + ((sp.doubleVal("y") ?: 0.0) - py).toFloat() / maxDist.toFloat() * rad
                                        val dist = hypot(sx - tap.x, sy - tap.y)
                                        if (dist < bestD) {
                                            bestD = dist
                                            best = s
                                        }
                                    }
                                    best?.let(onOpenStar)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val rad = min(size.width, size.height) * 0.44f
                            for (k in listOf(0.25f, 0.5f, 0.75f, 1f)) {
                                drawCircle(LineColor.copy(alpha = 0.4f), radius = rad * k, center = Offset(cx, cy), style = Stroke(1f * density))
                            }
                            for (s in stars) {
                                val sp = s.obj("position") ?: continue
                                val sx = cx + ((sp.doubleVal("x") ?: 0.0) - px).toFloat() / maxDist.toFloat() * rad
                                val sy = cy + ((sp.doubleVal("y") ?: 0.0) - py).toFloat() / maxDist.toFloat() * rad
                                val col = when (s.str("color")) {
                                    "Red" -> StarRed
                                    "Orange" -> StarOrange
                                    "Yellow" -> StarYellow
                                    "White" -> StarWhite
                                    "Blue" -> StarBlue
                                    else -> InkText
                                }
                                val r = if ((s.doubleVal("distance_from_replicant") ?: 1.0) == 0.0) 5f * density else 3.2f * density
                                drawCircle(col.copy(alpha = 0.25f), radius = r * 2f, center = Offset(sx, sy))
                                drawCircle(col, radius = r, center = Offset(sx, sy))
                                val des = s.str("designation") ?: ""
                                if (des in friendLocs) {
                                    drawCircle(HoloMagenta, radius = 7.5f * density, center = Offset(sx, sy), style = Stroke(1.3f * density))
                                }
                                val res = measurer.measure(des, lblStyle)
                                drawText(res, topLeft = Offset(sx + 5f * density, sy - res.size.height - 2f))
                            }
                        }
                    }
                    Text(
                        "Top-down view of the ${stars.size} nearest stars, scaled to ${String.format(java.util.Locale.US, "%.1f", maxDist)} LY. Pink rings mark where your crew was last seen.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                    )
                }
            }
            items(stars, key = { it.str("designation") ?: it.hashCode() }) { s ->
                val explored = s.boolVal("explored") == true
                HoloCard(onClick = { onOpenStar(s) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.str("designation") ?: "", style = MaterialTheme.typography.titleMedium)
                        HoloPill(if (explored) "explored" else "unexplored", if (explored) HoloOk else MuteText)
                    }
                    val extras = buildString {
                        if (s.boolVal("has_hub") == true) append(" · hub")
                        if (s.boolVal("has_ward") == true) append(" · ward")
                        s.str("region")?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                    }
                    Text(
                        "${s.str("color") ?: ""} ${s.str("spectral_type") ?: ""} · ${s.str("distance_from_replicant") ?: "0"} LY · ~${fmtDur(s.doubleVal("estimated_travel_time") ?: 0.0)} · ${s.str("estimated_planets") ?: "?"} planets$extras",
                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                    )
                }
            }
        } else {
            item { EmptyCard("No nearby stars loaded.") }
        }
    }
}

@Composable
private fun MarketBody(state: HoloUiState, onOpenShop: (String, JsonObject) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.marketTraders.isEmpty()) {
            item { EmptyCard("No shops visible. Shops are listed when their system has an active FTL relay. You'll see many more once you reach SOL.") }
        } else {
            items(state.marketTraders, key = { it.str("controller_code") ?: it.hashCode() }) { t ->
                val local = t.boolVal("is_local") == true
                val code = t.str("controller_code") ?: ""
                HoloCard(onClick = { onOpenShop(code, t) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.str("shop_name") ?: code, style = MaterialTheme.typography.titleMedium)
                        HoloPill(if (local) "local" else (t.str("star") ?: "remote"), if (local) HoloOk else MuteText)
                    }
                    Text(
                        "${t.str("owner_name") ?: ""} · ${t.intVal("trade_count") ?: 0} trades · stock ${t.intVal("total_stock") ?: 0}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                    )
                    t.str("description")?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StationsBody(state: HoloUiState, onOpenStation: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        state.myJobsData?.let { jobs ->
            item {
                HoloCard(tone = HoloCardTone.CYAN) {
                    Text("YOUR JOBS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    HoloKeyValue(jobs.obj("stats"), listOf("jobs_completed", "jobs_failed", "next_cooldown_hours", "next_available_at"))
                    jobs.objList("jobs").forEach { j ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(j.str("title") ?: "", style = MaterialTheme.typography.bodySmall.copy(color = InkText))
                            HoloPill(j.str("status") ?: "", HoloAmber)
                        }
                    }
                }
            }
        }
        items(state.stationsList, key = { it.str("slug") ?: it.hashCode() }) { s ->
            val slug = s.str("slug") ?: ""
            val factions = s.obj("factions")?.values?.mapNotNull { it as? JsonObject }
                ?.joinToString(" · ") { "${it.str("name") ?: ""} ${it.str("influence") ?: ""}".trim() }
                .orEmpty()
            HoloCard(onClick = { onOpenStation(slug) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.str("name") ?: slug, style = MaterialTheme.typography.titleMedium)
                    HoloPill(s.str("location") ?: "")
                }
                Text("${s.intVal("available_jobs") ?: 0} jobs · $factions", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
            }
        }
    }
}

@Composable
private fun SeasonBody(state: HoloUiState) {
    val d = state.seasonOverview
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (d == null) {
            item { EmptyCard("No season overview available.") }
        } else {
            d.obj("season")?.let { sec ->
                item {
                    HoloCard(tone = HoloCardTone.AMBER) {
                        Text(
                            "SEASON ${sec.str("number") ?: ""} · YEAR ${sec.str("in_game_year") ?: ""}",
                            style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                        )
                        Text(sec.str("title") ?: "", style = MaterialTheme.typography.titleLarge.copy(color = HoloAmber))
                        Text(sec.str("tagline") ?: "", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item { HoloSectionHeader("Storylines") }
            items(d.objList("storylines")) { s ->
                HoloCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.str("title") ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        HoloPill(s.str("status") ?: "")
                    }
                    Text(s.str("summary") ?: "", style = MaterialTheme.typography.bodyMedium)
                    s.str("action")?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    }
                }
            }
            val evs = d.objList("events")
            if (evs.isNotEmpty()) {
                item { HoloSectionHeader("Events") }
                items(evs) { e ->
                    HoloCard {
                        Text(e.str("title") ?: "", style = MaterialTheme.typography.titleMedium)
                        Text(e.str("summary") ?: "", style = MaterialTheme.typography.bodyMedium)
                        Text("${e.str("location") ?: ""} ${e.str("action") ?: ""}".trim(), style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    }
                }
            }
            val opps = d.arr("opportunities")
            if (opps.isNotEmpty()) {
                item { HoloSectionHeader("Opportunities") }
                items(opps) { o ->
                    HoloCard {
                        if (o is JsonPrimitive) Text(o.content, style = MaterialTheme.typography.bodyMedium)
                        else if (o is JsonObject) {
                            Text(o.str("title") ?: "", style = MaterialTheme.typography.titleMedium)
                            Text(o.str("summary") ?: o.toString(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            val npcs = d.obj("npcs")?.entries?.toList().orEmpty()
            if (npcs.isNotEmpty()) {
                item { HoloSectionHeader("Known NPCs") }
                items(npcs) { (name, desc) ->
                    HoloCard {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Text((desc as? JsonPrimitive)?.content ?: desc.toString(), style = MaterialTheme.typography.bodyMedium.copy(color = BodyText))
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementsBody(state: HoloUiState) {
    val got = state.earnedAchievements.mapNotNull { it.str("achievement_key") }.toSet()
    val remaining = state.allAchievements.filter { it.str("achievement_key") !in got }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { HoloSectionHeader("Earned · ${got.size}") }
        items(state.earnedAchievements, key = { "e_${it.str("achievement_key") ?: it.hashCode()}" }) { a ->
            HoloCard(tone = HoloCardTone.CYAN) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(a.str("title") ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    HoloPill("+${a.intVal("xp_reward") ?: 0} XP", HoloAmber)
                }
                Text(a.str("description") ?: "", style = MaterialTheme.typography.bodyMedium.copy(color = MuteText))
                Text(agoText(a.str("achieved_at"), state.nowMs), style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
            }
        }
        item { HoloSectionHeader("Still to earn") }
        items(remaining, key = { "r_${it.str("achievement_key") ?: it.hashCode()}" }) { a ->
            HoloCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(a.str("title") ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    HoloPill("+${a.intVal("xp_reward") ?: 0} XP")
                }
                Text(a.str("description") ?: "", style = MaterialTheme.typography.bodyMedium.copy(color = MuteText))
                Text("${a.str("category") ?: ""} · ${a.intVal("player_count") ?: 0} players", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
            }
        }
    }
}

@Composable
private fun BlogBody(state: HoloUiState, onOpenPost: (String) -> Unit, onNewPost: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloButton("WRITE A POST", onNewPost, style = HoloButtonStyle.HOT, modifier = Modifier.fillMaxWidth(), testTag = "blog_new_post")
        }
        items(state.blogPosts, key = { it.str("id") ?: it.hashCode() }) { p ->
            val id = p.str("id") ?: ""
            HoloCard(onClick = { onOpenPost(id) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(p.str("subject") ?: "", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(agoText(p.str("published_at") ?: p.str("created_at"), state.nowMs), style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                }
                val suffix = if (p.boolVal("is_player_content") == true) " · player" else ""
                Text("${p.str("replicant_name") ?: ""}$suffix", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                Text((p.str("content") ?: "").take(220) + "…", style = MaterialTheme.typography.bodyMedium.copy(color = BodyText))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsBody(
    state: HoloUiState,
    onSwitchReplicant: (String) -> Unit,
    onSaveSettings: (String, Int, String) -> Unit,
    onSendFeedback: (String, String, () -> Unit) -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onForgetApiKey: () -> Unit
) {
    val me = state.me
    val context = LocalContext.current
    var muted by rememberSaveable(me) { mutableStateOf(me?.obj("events")?.strList("muted")?.joinToString(", ") ?: "") }
    var digest by rememberSaveable(me) { mutableStateOf((me?.obj("events")?.intVal("ami_digest_interval") ?: 1).toString()) }
    var timezone by rememberSaveable(me) { mutableStateOf(me?.str("timezone") ?: "") }
    var fbType by rememberSaveable { mutableStateOf("idea") }
    var fbBody by rememberSaveable { mutableStateOf("") }
    var updateUrlInput by rememberSaveable(state.updateUrl) { mutableStateOf(state.updateUrl) }
    var repMenuOpen by remember { mutableStateOf(false) }

    val reps = me?.objList("replicants").orEmpty()
    val currentRep = reps.find { it.str("replicant_code") == state.code }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloCard {
                HoloKeyValue(me, listOf("name", "email", "timezone", "status", "replicant_cooperation", "experience_points_total"))
            }
        }
        if (reps.isNotEmpty()) {
            item {
                HoloCard {
                    Text("REPLICANT", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    Box {
                        HoloButton(
                            text = currentRep?.let { "${it.str("name")} · ${it.str("replicant_code")} · ${it.str("current_star")}" } ?: state.code,
                            onClick = { repMenuOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = repMenuOpen,
                            onDismissRequest = { repMenuOpen = false },
                            modifier = Modifier.background(PanelBg)
                        ) {
                            reps.forEach { r ->
                                val rc = r.str("replicant_code") ?: return@forEach
                                DropdownMenuItem(
                                    text = { Text("${r.str("name")} · $rc · ${r.str("current_star") ?: ""}", color = InkText) },
                                    onClick = {
                                        repMenuOpen = false
                                        if (rc != state.code) onSwitchReplicant(rc)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            HoloTextField(
                value = muted,
                onValueChange = { muted = it },
                label = "Muted events (comma separated, * wildcards)",
                placeholder = "experience.*"
            )
        }
        item {
            HoloTextField(
                value = digest,
                onValueChange = { digest = it.filter { c -> c.isDigit() } },
                label = "AMI digest interval (ticks, 1-30)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        item {
            HoloTextField(
                value = timezone,
                onValueChange = { timezone = it },
                label = "Timezone"
            )
        }
        item {
            HoloButton(
                text = "SAVE SETTINGS",
                onClick = { onSaveSettings(muted, digest.toIntOrNull() ?: 1, timezone) },
                style = HoloButtonStyle.HOT,
                modifier = Modifier.fillMaxWidth(),
                testTag = "settings_save_button"
            )
        }

        item { HoloSectionHeader("App Version & Updates") }
        item {
            HoloCard(tone = HoloCardTone.CYAN) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Installed build", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelMedium.copy(color = HoloCyan))
                }
                Text(
                    "To get new patches, open your app store listing or release page in the browser.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                )
                HoloTextField(
                    value = updateUrlInput,
                    onValueChange = { updateUrlInput = it },
                    label = "Release / Store URL (optional)",
                    placeholder = "https://..."
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoloButton(
                        text = "SAVE LINK",
                        onClick = { onSaveUpdateUrl(updateUrlInput) },
                        small = true
                    )
                    HoloButton(
                        text = "OPEN UPDATES PAGE",
                        onClick = {
                            val target = updateUrlInput.trim().ifBlank { "https://replicant.space" }
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target))
                                context.startActivity(intent)
                            }
                        },
                        style = HoloButtonStyle.HOT,
                        small = true,
                        testTag = "settings_open_updates_button"
                    )
                }
            }
        }

        item { HoloSectionHeader("Feedback to the developer") }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("idea", "bug", "typo").forEach { t ->
                    HoloChip(t, fbType == t, { fbType = t })
                }
            }
        }
        item {
            HoloTextField(
                value = fbBody,
                onValueChange = { if (it.length <= 2000) fbBody = it },
                placeholder = "what's on your mind",
                singleLine = false,
                minLines = 3
            )
        }
        item {
            HoloButton(
                text = "SEND FEEDBACK",
                onClick = { onSendFeedback(fbType, fbBody) { fbBody = "" } },
                modifier = Modifier.fillMaxWidth(),
                enabled = fbBody.isNotBlank()
            )
        }

        item { HoloSectionHeader("This device") }
        item {
            HoloButton(
                text = "FORGET API KEY ON THIS DEVICE",
                onClick = onForgetApiKey,
                style = HoloButtonStyle.DANGER,
                modifier = Modifier.fillMaxWidth(),
                testTag = "settings_forget_key_button"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsoleBody(
    state: HoloUiState,
    onRunConsole: (String, String, String) -> Unit
) {
    var method by rememberSaveable { mutableStateOf("GET") }
    var path by rememberSaveable { mutableStateOf("/accounts/me") }
    var body by rememberSaveable { mutableStateOf("") }
    var presetMenuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Send any request to the game API. {code} becomes your replicant code. Follow the docs at replicant.space/docs.",
                style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GET", "POST", "PATCH", "DELETE").forEach { m ->
                    HoloChip(m, method == m, { method = m }, testTag = "console_method_$m")
                }
                Box {
                    HoloButton("PRESETS ▾", { presetMenuOpen = true }, small = true)
                    DropdownMenu(
                        expanded = presetMenuOpen,
                        onDismissRequest = { presetMenuOpen = false },
                        modifier = Modifier.background(PanelBg)
                    ) {
                        CONSOLE_ENDPOINTS.forEach { ep ->
                            DropdownMenuItem(
                                text = { Text(ep, style = MaterialTheme.typography.bodySmall.copy(color = InkText)) },
                                onClick = {
                                    path = ep
                                    presetMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }
        item {
            HoloTextField(
                value = path,
                onValueChange = { path = it },
                label = "Endpoint",
                placeholder = "/accounts/me",
                testTag = "console_path_input"
            )
        }
        item {
            HoloTextField(
                value = body,
                onValueChange = { body = it },
                label = "JSON body",
                placeholder = """{"command": "deploy"}""",
                singleLine = false,
                minLines = 3,
                testTag = "console_body_input"
            )
        }
        item {
            HoloButton(
                text = "SEND",
                onClick = { onRunConsole(method, path, body) },
                style = HoloButtonStyle.HOT,
                busy = state.consoleBusy,
                modifier = Modifier.fillMaxWidth(),
                testTag = "console_send_button"
            )
        }
        state.consoleResult?.let { res ->
            item {
                Text(
                    text = res.statusLine,
                    style = MaterialTheme.typography.bodySmall.copy(color = if (res.ok) HoloOk else HoloBad)
                )
            }
            if (res.body != null) {
                item { JsonCodeBlock(res.body) }
            }
        }
    }
}
