package space.replicant.holodeck.data

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.HoloPeriwinkle
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.ResCarbon
import space.replicant.holodeck.ui.theme.ResConductive
import space.replicant.holodeck.ui.theme.ResRares
import space.replicant.holodeck.ui.theme.ResSilicates
import space.replicant.holodeck.ui.theme.ResStructural
import space.replicant.holodeck.ui.theme.ResVolatiles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToLong

val holoJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    prettyPrint = true
}

enum class ResourceType(val key: String, val abbr: String, val color: Color) {
    STRUCTURAL("structural", "STR", ResStructural),
    CONDUCTIVE("conductive", "CND", ResConductive),
    SILICATES("silicates", "SIL", ResSilicates),
    CARBON("carbon", "CRB", ResCarbon),
    VOLATILES("volatiles", "VOL", ResVolatiles),
    RARES("rares", "RAR", ResRares);

    companion object {
        fun fromKey(key: String): ResourceType? = entries.find { it.key.equals(key, ignoreCase = true) }
        fun colorFor(key: String): Color = fromKey(key)?.color ?: HoloCyan
        fun abbrFor(key: String): String = fromKey(key)?.abbr ?: key.take(3).uppercase()
    }
}

enum class MainTab(val route: String) {
    MAP("map"),
    FLEET("fleet"),
    FORGE("forge"),
    COMMS("comms"),
    MORE("more")
}

@Serializable
data class TravelState(
    val origin: String? = null,
    val destination: String,
    val departedAt: String? = null,
    val arrivesAt: String? = null
)

@Serializable
data class FriendProfile(
    val pronouns: String? = null,
    val description: String? = null,
    val plan: String? = null,
    val project: String? = null
)

@Serializable
data class FriendEntry(
    val name: String,
    val replicantCode: String,
    val lastLocation: String? = null,
    val isNpc: Boolean = false,
    val checked: String? = null,
    val profile: FriendProfile? = null
)

data class ActiveTimer(
    val key: String,
    val label: String,
    val kind: String,
    val startMs: Long,
    val endMs: Long,
    val deviceCode: String? = null,
    val deviceType: String? = null
)

data class QueueEntry(
    val label: String,
    val startMs: Long,
    val endMs: Long,
    val isNow: Boolean = false
)

data class AffordEta(
    val secs: Double,
    val missing: List<String>,
    val ready: Boolean
)

data class MapLocation(
    val code: String,
    val kind: String,
    val label: String
)

data class ToastItem(
    val id: Long,
    val text: String,
    val kicker: String = "",
    val color: Color = HoloCyan
)

data class CommandField(
    val key: String,
    val type: String, // loc, res, dev, devs, bp, directive, resmap, int, json, textarea, text
    val optional: Boolean = false,
    val placeholder: String = ""
)

val COMMAND_SPECS: Map<String, List<CommandField>> = mapOf(
    "travel" to listOf(CommandField("destination", "loc")),
    "start_mining" to listOf(
        CommandField("resource_type", "res"),
        CommandField("target", "text", optional = true, placeholder = "site code (optional), e.g. ...-SITE-0 or ...-SAL-1")
    ),
    "retarget" to listOf(CommandField("resource_type", "res")),
    "stow" to listOf(CommandField("target", "dev", optional = true)),
    "attach" to listOf(CommandField("targets", "devs")),
    "detach" to listOf(CommandField("targets", "devs", optional = true)),
    "adopt" to listOf(CommandField("targets", "devs")),
    "release" to listOf(CommandField("targets", "devs")),
    "collect_resources" to listOf(CommandField("resources", "resmap")),
    "deposit_resources" to listOf(CommandField("resources", "resmap", optional = true)),
    "enqueue_print" to listOf(
        CommandField("device_type", "bp"),
        CommandField("quantity", "int", optional = true)
    ),
    "dequeue_print" to listOf(CommandField("index", "int")),
    "repair" to listOf(CommandField("target", "dev")),
    "replicate" to listOf(CommandField("target", "dev")),
    "set_directive" to listOf(
        CommandField("directive", "directive"),
        CommandField("configuration", "json", optional = true)
    ),
    "change_owner" to listOf(CommandField("target", "text", placeholder = "replicant code (your own)")),
    "rename" to listOf(
        CommandField("designation", "loc"),
        CommandField("new_name", "text")
    ),
    "set_welcome_message" to listOf(CommandField("message", "textarea")),
    "message" to listOf(
        CommandField("channel", "text", placeholder = "#general"),
        CommandField("text", "textarea")
    ),
    "comment" to listOf(CommandField("message", "textarea")),
    "detonate" to listOf(
        CommandField("destination", "loc"),
        CommandField("target", "text")
    ),
    "prospect" to listOf(CommandField("direction", "json", optional = true, placeholder = "[x, y, z]")),
    "triangulate" to listOf(
        CommandField("signature", "text"),
        CommandField("target", "json", placeholder = "[x, y, z]")
    ),
    "stellar_census" to listOf(
        CommandField("page", "int", optional = true),
        CommandField("per_page", "int", optional = true)
    )
)

val DANGER_COMMANDS = setOf("decommission", "change_owner", "detonate", "clear_queue", "deactivate")

val DIRECTIVE_TEMPLATES: Map<String, String> = mapOf(
    "survey_system" to """{"planets": "all", "moons": "all", "recall": true}""",
    "gather_resources" to """{"carbon": 25, "conductive": 50, "silicates": 25, "structural": 100}""",
    "maintain_ratios" to """{"structural": 0.4, "conductive": 0.2, "silicates": 0.15, "carbon": 0.15, "volatiles": 0.05, "rares": 0.05}""",
    "gather_salvage" to """{"location": "", "recall": true}""",
    "delivery" to """{"route": {"collect": "", "deliver": ""}, "requirement": {"carbon": 50}}""",
    "shuttle" to """{"collect": "", "deliver": "", "priority": ["carbon"]}""",
    "ferry" to """{"collect": "", "deliver": "", "priority": []}""",
    "consolidate" to """{"deliver": "", "priority": []}""",
    "trade" to """{"name": "My Shop", "description": "", "announcement": ""}"""
)

val CONSOLE_ENDPOINTS = listOf(
    "/accounts/me",
    "/replicants/{code}",
    "/replicants/{code}/inventory",
    "/devices",
    "/inventory",
    "/blueprints",
    "/tutorials",
    "/messages",
    "/events?limit=20",
    "/overview",
    "/stations",
    "/jobs",
    "/replicants?latest=true",
    "/replicants/{code}/stars",
    "/replicants/{code}/traders",
    "/replicants/{code}/scan/devices",
    "/accounts/achievements",
    "/accounts/reputation",
    "/accounts/events",
    "/species",
    "/locations",
    "/blog",
    "/leaderboards/simulations",
    "/stars"
)

// JSON extension helpers
fun JsonObject.str(key: String): String? {
    val el = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.content
}

fun JsonObject.intVal(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
fun JsonObject.longVal(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
fun JsonObject.doubleVal(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
fun JsonObject.boolVal(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
fun JsonObject.arr(key: String): List<JsonElement> = (this[key] as? JsonArray)?.toList() ?: emptyList()
fun JsonObject.objList(key: String): List<JsonObject> = arr(key).mapNotNull { it as? JsonObject }
fun JsonObject.strList(key: String): List<String> = arr(key).mapNotNull { (it as? JsonPrimitive)?.content }

fun normItems(el: JsonElement?): Map<String, Int> {
    if (el == null || el is JsonNull) return emptyMap()
    return when (el) {
        is JsonArray -> el.mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            val r = o.str("resource_type") ?: return@mapNotNull null
            val q = o.intVal("quantity") ?: 0
            r to q
        }.toMap()
        is JsonObject -> el.entries.mapNotNull { (k, v) ->
            val q = (v as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            k to q
        }.toMap()
        else -> emptyMap()
    }
}

fun titleCase(s: String?): String {
    if (s.isNullOrBlank()) return ""
    return s.replace("_", " ").split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
    }
}

fun fnvHash(s: String): Double {
    var h = 2166136261u
    for (c in s) {
        h = h xor c.code.toUInt()
        h *= 16777619u
    }
    return h.toDouble() / 4294967295.0
}

fun parseIsoMs(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd HH:mm:ss"
    )
    // Trim fractional seconds beyond 3 digits for SimpleDateFormat compatibility on API 24+
    val normalized = iso.replace(Regex("\\.(\\d{3})\\d+"), ".$1")
        .replace(Regex("\\+00:00$"), "Z")
    for (p in patterns) {
        try {
            val sdf = SimpleDateFormat(p, Locale.US)
            if (p.endsWith("'Z'") || p == "yyyy-MM-dd HH:mm:ss") {
                sdf.timeZone = TimeZone.getTimeZone("UTC")
            }
            val d = sdf.parse(normalized)
            if (d != null) return d.time
        } catch (_: Exception) {
        }
    }
    return null
}

fun fmtDur(seconds: Double): String {
    val s = max(0L, seconds.roundToLong())
    if (s < 60) return "${s}s"
    val m = s / 60
    val r = s % 60
    if (m < 60) return "${m}m" + if (r > 0) " ${r}s" else ""
    val h = m / 60
    if (h < 48) return "${h}h ${m % 60}m"
    return "${h / 24}d ${h % 24}h"
}

fun fmtDur(seconds: Long): String = fmtDur(seconds.toDouble())

fun hhmm(iso: String?): String {
    val ms = parseIsoMs(iso) ?: return ""
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(ms))
}

fun clockText(ms: Long): String {
    val nowFmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val sameDay = nowFmt.format(Date(ms)) == nowFmt.format(Date())
    val pattern = if (sameDay) "h:mm a" else "EEE h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}

fun agoText(iso: String?, nowMs: Long = System.currentTimeMillis()): String {
    val ms = parseIsoMs(iso) ?: return ""
    val diffSec = (nowMs - ms) / 1000.0
    return if (diffSec < 60) "just now" else "${fmtDur(diffSec)} ago"
}

fun cdText(endMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val s = (endMs - nowMs) / 1000.0
    return if (s > 0) fmtDur(s) else "done"
}

fun eventCategoryColor(cat: String): Color = when (cat) {
    "mining", "scan" -> HoloCyan
    "travel", "experience", "salvage" -> HoloAmber
    "print", "trade", "event" -> HoloOk
    "message", "bobnet", "multiplayer", "teleport" -> HoloMagenta
    "device" -> HoloPeriwinkle
    "system" -> HoloBad
    else -> HoloCyan
}

fun timerKindColor(kind: String): Color = when (kind) {
    "print" -> HoloOk
    "travel" -> HoloAmber
    "scan" -> HoloCyan
    "build" -> HoloPeriwinkle
    "danger" -> HoloBad
    "cool" -> HoloMagenta
    else -> HoloCyan
}

fun statusAccentColor(status: String?): Color {
    val st = status?.lowercase() ?: ""
    return when {
        st.contains("mining") -> HoloCyan
        st.contains("print") || st.contains("scan") || st.contains("survey") || st.contains("search") -> HoloAmber
        st.contains("travel") || st.contains("cruis") || st.contains("surg") -> HoloMagenta
        st.contains("idle") || st.contains("stationary") -> MuteText
        else -> HoloPeriwinkle
    }
}

fun describeEvent(e: JsonObject): String {
    val ev = e.str("event") ?: ""
    val p = e.obj("payload") ?: JsonObject(emptyMap())
    val dc = e.str("device_code")
    val dt = e.str("device_type") ?: "device"
    val d = if (!dc.isNullOrBlank()) "${titleCase(dt)} $dc" else ""
    return when (ev) {
        "mining.started" -> "$d started mining ${p.str("resource_type") ?: ""} at ${p.str("site") ?: p.str("location") ?: ""}"
        "mining.stopped" -> "$d stopped mining ${p.str("resource_type") ?: ""}" +
            (p.intVal("quantity_mined")?.let { " · $it mined" } ?: "")
        "mining.retargeted" -> "$d switched ${p.str("old_resource") ?: ""} → ${p.str("new_resource") ?: ""}"
        "mining.relocated" -> "$d moved to ${p.str("new_site") ?: ""}"
        "travel.departed" -> "$d departed ${p.str("origin") ?: ""} → ${p.str("destination") ?: ""} · ETA ${fmtDur(p.doubleVal("travel_time_seconds") ?: 0.0)}"
        "travel.arrived" -> "$d arrived at ${p.str("destination") ?: ""}"
        "travel.cancelled" -> "$d travel cancelled"
        "print.started" -> "Printing ${titleCase(p.str("device_type"))} · done ${hhmm(p.str("completes_at"))}"
        "print.completed" -> "Printed ${titleCase(p.str("device_type"))} ${p.str("new_device_code") ?: ""}".trim()
        "print.cancelled" -> "Print cancelled: ${titleCase(p.str("device_type"))}"
        "experience.gained" -> "+${p.intVal("amount") ?: 0} XP · ${titleCase(p.str("source"))}"
        "message.new" -> "✉ ${p.str("title") ?: "New message"}"
        "blueprint.unlocked" -> "Blueprint unlocked: ${titleCase(p.str("device_type"))}"
        "bobnet.new" -> {
            val rawCh = p.str("channel") ?: ""
            val ch = if (rawCh.startsWith("#")) rawCh else "#$rawCh"
            "[$ch] ${p.str("replicant_name") ?: ""}: ${p.str("message") ?: ""}"
        }
        "multiplayer.replicant_entered" -> "${p.str("replicant_name") ?: ""} (${p.str("replicant_code") ?: ""}) entered your system"
        "multiplayer.replicant_left" -> "${p.str("replicant_name") ?: ""} left your system"
        "scan.started" -> "Scanning ${p.str("scan_target") ?: ""} · ${fmtDur(p.doubleVal("eta_seconds") ?: 0.0)}"
        "scan.completed" -> "Scan complete: ${p.str("scan_target") ?: ""}"
        "search.completed" -> "Search found ${p.obj("report")?.str("site") ?: "a site"}"
        "salvage.discovered" -> "Salvage found: ${p.str("name") ?: ""} at ${p.str("location") ?: ""}"
        "event.discovered" -> "Civilisation event: ${p.str("title") ?: ""} at ${p.str("location") ?: ""}"
        "event.completed" -> "Event resolved at ${p.str("location") ?: ""}"
        "device.deployed" -> "$d deployed"
        "device.stowed" -> "$d stowed"
        "trade.completed" -> "Trade ${p.str("trade_name") ?: p.str("trade_code") ?: ""} completed (${p.str("role") ?: ""})"
        "teleport.completed" -> "Teleport complete → ${p.str("destination_star") ?: ""}"
        "site.depleted" -> "Site depleted: ${p.str("site") ?: ""}"
        "system.impact_warning" -> "⚠ Impact warning at ${p.str("destination") ?: ""} · ${hhmm(p.str("impact_eta"))}"
        else -> titleCase(ev) + if (d.isNotEmpty()) " · $d" else ""
    }
}

fun extractLocations(sys: JsonObject?, fallbackStar: String?): List<MapLocation> {
    if (sys == null) return emptyList()
    val out = mutableListOf<MapLocation>()
    sys.obj("asteroid_belt")?.objList("belts")?.forEach { b ->
        val code = b.str("designation") ?: return@forEach
        out.add(MapLocation(code, "belt", "Asteroid belt · ${b.str("density") ?: ""}"))
    }
    sys.objList("planets").forEach { p ->
        val code = p.str("designation") ?: return@forEach
        val name = p.str("name") ?: ""
        val type = titleCase(p.str("type"))
        val au = p.doubleVal("orbital_distance_au") ?: 0.0
        out.add(MapLocation(code, "planet", "$name $type · $au AU".trim()))
        val moons = p.intVal("moon_count") ?: 0
        for (m in 1..moons) {
            out.add(MapLocation("$code-$m", "moon", "Moon"))
        }
        for (l in listOf("L4", "L5", "L1", "L2", "L3")) {
            val stable = if (l == "L4" || l == "L5") " · stable" else ""
            out.add(MapLocation("$code-$l", "lagrange", "Lagrange point $l$stable"))
        }
    }
    sys.obj("outer_system")?.obj("kuiper")?.str("designation")?.let {
        out.add(MapLocation(it, "kuiper", "Kuiper belt"))
    }
    sys.obj("outer_system")?.obj("oort")?.str("designation")?.let {
        out.add(MapLocation(it, "oort", "Oort cloud"))
    }
    sys.objList("system_objects").forEach { o ->
        val code = o.str("designation") ?: o.str("location") ?: return@forEach
        val kindLabel = titleCase(o.str("object_type") ?: o.str("type") ?: "object")
        out.add(MapLocation(code, "object", kindLabel))
    }
    return out
}

fun formatCompactCount(n: Int): String = if (n > 999) String.format(Locale.US, "%.1fk", n / 1000.0) else n.toString()

fun prettyJson(el: JsonElement?): String {
    if (el == null) return "null"
    return try {
        holoJson.encodeToString(JsonElement.serializer(), el)
    } catch (_: Exception) {
        el.toString()
    }
}

fun deviceOperationalPercent(dev: JsonObject): Double? {
    val raw = dev.doubleVal("operational_capacity") ?: return null
    return if (raw <= 1.0) raw * 100.0 else raw
}

fun devMiningProgress(dev: JsonObject, miningObj: JsonObject?, nowMs: Long): Float? {
    val m = miningObj ?: dev.obj("mining") ?: return null
    val startMs = parseIsoMs(m.str("started_at")) ?: return null
    val cycleSec = m.doubleVal("cycle_time_seconds") ?: return null
    if (cycleSec <= 0.0) return null
    val elapsedSec = max(0.0, (nowMs - startMs) / 1000.0)
    val frac = (elapsedSec % cycleSec) / cycleSec
    return frac.toFloat().coerceIn(0f, 1f)
}
