package space.replicant.holodeck.viewmodel

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import space.replicant.holodeck.data.ActiveTimer
import space.replicant.holodeck.data.AffordEta
import space.replicant.holodeck.data.FriendEntry
import space.replicant.holodeck.data.MainTab
import space.replicant.holodeck.data.MapLocation
import space.replicant.holodeck.data.QueueEntry
import space.replicant.holodeck.data.ToastItem
import space.replicant.holodeck.data.TravelState
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.extractLocations
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.parseIsoMs
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.titleCase
import kotlin.math.max

enum class ForgeSubTab(val label: String) {
    BUILD("Blueprints"),
    STOCK("Stockpiles"),
    QUEUE("Queue & timers")
}

enum class CommsSubTab(val label: String) {
    FEED("Live feed"),
    INBOX("Inbox"),
    CREW("Crew"),
    BOBNET("BobNet")
}

enum class MoreSubScreen(val title: String, val subtitle: String) {
    MISSIONS("Missions", "tutorials & objectives"),
    CIV("Civilisations", "location events"),
    GALAXY("Galaxy", "nearby stars & routes"),
    MARKET("Market", "shops & trades"),
    STATIONS("Stations", "factions & jobs"),
    SEASON("Season", "story & events"),
    ACHIEVEMENTS("Achievements", "your XP trail"),
    BLOG("Blog", "galactic news"),
    PROFILE("Profile", "public profile"),
    SETTINGS("Settings", "account & key"),
    CONSOLE("API console", "every endpoint")
}

sealed interface SheetState {
    data class Location(
        val code: String,
        val kindLabel: String,
        val loading: Boolean = true,
        val data: JsonObject? = null,
        val error: String? = null
    ) : SheetState

    data class Device(
        val code: String,
        val loading: Boolean = true,
        val data: JsonObject? = null,
        val error: String? = null,
        val logsLoading: Boolean = false,
        val logs: List<JsonObject>? = null,
        val logsError: String? = null
    ) : SheetState

    data class CommandForm(
        val device: JsonObject,
        val command: String,
        val busy: Boolean = false
    ) : SheetState

    data class TravelPreview(
        val destination: String,
        val loading: Boolean = true,
        val preview: JsonObject? = null,
        val error: String? = null,
        val engaging: Boolean = false
    ) : SheetState

    data object PickForgeTarget : SheetState

    data class VesselMine(val busy: Boolean = false) : SheetState

    data class SendDevice(
        val location: String,
        val salvageCode: String? = null,
        val busyDevice: String? = null
    ) : SheetState

    data class ForeignDevices(
        val loading: Boolean = true,
        val data: JsonObject? = null,
        val error: String? = null
    ) : SheetState

    data class BlueprintInfo(val blueprint: JsonObject) : SheetState

    data class EditProfile(
        val loading: Boolean = true,
        val replicant: JsonObject? = null,
        val error: String? = null,
        val saving: Boolean = false
    ) : SheetState

    data class StarDetail(val star: JsonObject) : SheetState

    data class ShopDetail(
        val controllerCode: String,
        val meta: JsonObject?,
        val loading: Boolean = true,
        val trades: List<JsonObject> = emptyList(),
        val error: String? = null
    ) : SheetState

    data class StationDetail(
        val slug: String,
        val loading: Boolean = true,
        val station: JsonObject? = null,
        val jobs: List<JsonObject> = emptyList(),
        val jobsError: String? = null,
        val error: String? = null
    ) : SheetState

    data class BlogPost(
        val postId: String,
        val loading: Boolean = true,
        val post: JsonObject? = null,
        val error: String? = null
    ) : SheetState

    data class NewBlogPost(val busy: Boolean = false) : SheetState

    data class BobnetChannels(
        val loading: Boolean = true,
        val channels: List<JsonObject> = emptyList(),
        val error: String? = null
    ) : SheetState
}

data class ConsoleResult(
    val ok: Boolean,
    val statusLine: String,
    val body: JsonElement?
)

data class HoloUiState(
    val initialized: Boolean = false,
    val apiKey: String = "",
    val code: String = "",
    val connecting: Boolean = false,
    val setupMessage: String = "",
    val isBooting: Boolean = false,
    val isRefreshing: Boolean = false,
    val me: JsonObject? = null,
    val rep: JsonObject? = null,
    val devices: List<JsonObject> = emptyList(),
    val inventory: Map<String, Map<String, Int>> = emptyMap(),
    val system: JsonObject? = null,
    val star: String? = null,
    val tutorials: List<JsonObject> = emptyList(),
    val tutDetail: JsonObject? = null,
    val blueprints: List<JsonObject> = emptyList(),
    val events: List<JsonObject> = emptyList(),
    val timers: Map<String, ActiveTimer> = emptyMap(),
    val miningMap: Map<String, JsonObject> = emptyMap(),
    val unreadCount: Int = 0,
    val newCommsCount: Int = 0,
    val isLive: Boolean = false,
    val travel: TravelState? = null,
    val friends: List<FriendEntry> = emptyList(),
    val forgeTarget: String = "mining_drone",
    val deckOpen: Boolean = false,
    val chatChannel: String = "#general",
    val chatDraft: String = "",
    val starsCache: JsonObject? = null,
    val updateUrl: String = "",

    // Tabs & sub-navigation
    val currentTab: MainTab = MainTab.MAP,
    val fleetFilter: String = "all",
    val forgeTab: ForgeSubTab = ForgeSubTab.BUILD,
    val commsTab: CommsSubTab = CommsSubTab.FEED,
    val feedCat: String = "all",
    val moreScreen: MoreSubScreen? = null,

    // Async sub-screen data
    val inboxLoading: Boolean = false,
    val inboxMessages: List<JsonObject> = emptyList(),
    val inboxError: String? = null,
    val crewSearchLoading: Boolean = false,
    val crewSearchResults: List<JsonObject>? = null,
    val crewSearchError: String? = null,
    val bobnetIncludeNpcs: Boolean = true,
    val bobnetShowAllChannels: Boolean = false,
    val bobnetLoading: Boolean = false,
    val bobnetMessages: List<JsonObject> = emptyList(),
    val bobnetError: String? = null,
    val stationJobsSummary: JsonObject? = null,
    val stationJobsError: String? = null,

    // More sub-screen async state
    val moreLoading: Boolean = false,
    val moreError: String? = null,
    val missionsData: List<Pair<JsonObject, JsonObject?>> = emptyList(),
    val civEvents: List<JsonObject> = emptyList(),
    val galaxyData: JsonObject? = null,
    val marketTraders: List<JsonObject> = emptyList(),
    val stationsList: List<JsonObject> = emptyList(),
    val myJobsData: JsonObject? = null,
    val seasonOverview: JsonObject? = null,
    val earnedAchievements: List<JsonObject> = emptyList(),
    val allAchievements: List<JsonObject> = emptyList(),
    val blogPosts: List<JsonObject> = emptyList(),
    val consoleBusy: Boolean = false,
    val consoleResult: ConsoleResult? = null,

    // Live UI
    val sheet: SheetState? = null,
    val toasts: List<ToastItem> = emptyList(),
    val nowMs: Long = System.currentTimeMillis(),
    val mapCenterTrigger: Int = 0
) {
    val isAuthenticated: Boolean get() = apiKey.isNotBlank()

    fun vessel(): JsonObject? {
        val hosted = rep?.str("hosted_device_code")
        return devices.find { it.str("device_code") == hosted }
            ?: devices.find { it.str("device_type") == "heaven_vessel" && it.str("replicant_code") == code }
    }

    fun myRepMeta(): JsonObject? =
        me?.objList("replicants")?.find { it.str("replicant_code") == code }

    fun invAt(loc: String?): Map<String, Int> = if (loc == null) emptyMap() else inventory[loc].orEmpty()

    fun hereInv(): Map<String, Int> = invAt(rep?.str("location"))

    fun activeTravel(): TravelState? {
        val t = travel ?: return null
        val end = parseIsoMs(t.arrivesAt)
        if (end != null && nowMs > end + 15_000L) return null
        return t
    }

    fun blueprint(type: String?): JsonObject? = blueprints.find { it.str("device_type") == type }

    fun trackedBlueprint(): JsonObject? = blueprint(forgeTarget) ?: blueprint("mining_drone") ?: blueprints.firstOrNull()

    fun allLocations(): List<MapLocation> = extractLocations(system, star)

    fun planetOf(locCode: String): JsonObject? =
        system?.objList("planets")?.find { it.str("designation") == locCode }

    fun activeTimers(): List<ActiveTimer> {
        val out = timers.values.filter { it.endMs >= nowMs - 90_000L }.toMutableList()
        val vc = rep?.str("hosted_device_code")
        val tr = activeTravel()
        if (tr != null && vc != null && !timers.containsKey("travel:$vc")) {
            val end = parseIsoMs(tr.arrivesAt)
            if (end != null) {
                out.add(
                    ActiveTimer(
                        key = "travel:$vc",
                        label = "Vessel → ${tr.destination}",
                        kind = "travel",
                        startMs = parseIsoMs(tr.departedAt) ?: nowMs,
                        endMs = end,
                        deviceCode = vc
                    )
                )
            }
        }
        return out.sortedBy { it.endMs }
    }

    fun miningRates(loc: String?): Map<String, Double> {
        val rates = mutableMapOf<String, Double>()
        for (d in devices) {
            val dc = d.str("device_code") ?: continue
            val m = miningMap[dc] ?: continue
            if (loc != null && d.str("location") != loc) continue
            val startMs = parseIsoMs(m.str("started_at")) ?: continue
            val cycleSec = m.doubleVal("cycle_time_seconds") ?: 60.0
            val qty = m.doubleVal("quantity_mined") ?: 0.0
            val elapsed = (nowMs - startMs) / 1000.0
            if (elapsed < cycleSec || qty <= 0.0) continue
            val res = m.str("resource_type") ?: continue
            rates[res] = (rates[res] ?: 0.0) + qty / elapsed
        }
        return rates
    }

    fun affordable(bp: JsonObject?, inv: Map<String, Int>): Boolean {
        val res = normItems(bp?.get("resources"))
        return res.all { (r, n) -> (inv[r] ?: 0) >= n }
    }

    fun affordEta(bp: JsonObject?, loc: String?): AffordEta {
        val inv = invAt(loc)
        val rates = miningRates(loc)
        var secs = 0.0
        val missing = mutableListOf<String>()
        for ((r, n) in normItems(bp?.get("resources"))) {
            val def = n - (inv[r] ?: 0)
            if (def <= 0) continue
            val rt = rates[r] ?: 0.0
            if (rt <= 0.0) missing.add(r)
            else secs = max(secs, def / rt)
        }
        return AffordEta(secs = secs, missing = missing, ready = missing.isEmpty() && secs == 0.0)
    }

    fun queueTimeline(dev: JsonObject?): List<QueueEntry> {
        if (dev == null) return emptyList()
        val dc = dev.str("device_code") ?: return emptyList()
        val cur = timers["print:$dc"]
        var t = nowMs
        val out = mutableListOf<QueueEntry>()
        if (cur != null && cur.endMs > nowMs - 90_000L) {
            t = cur.endMs
            out.add(QueueEntry(cur.label, cur.startMs, cur.endMs, isNow = true))
        }
        var q = dev.objList("print_queue")
        if (cur != null && q.isNotEmpty()) {
            val firstType = q[0].str("device_type") ?: q[0].str("type")
            if (firstType == cur.deviceType && q[0].str("completes_at") == null) {
                q = q.drop(1)
            }
        }
        for (it in q) {
            val type = it.str("device_type") ?: it.str("type") ?: "item"
            val qty = it.intVal("quantity") ?: 1
            val start = t
            val completes = parseIsoMs(it.str("completes_at"))
            val printSec = it.doubleVal("print_time") ?: blueprint(type)?.doubleVal("print_time") ?: 0.0
            t = completes ?: (t + (printSec * 1000.0 * qty).toLong())
            out.add(QueueEntry(titleCase(type) + if (qty > 1) " ×$qty" else "", start, t))
        }
        return out
    }

    fun printerFreeAt(dev: JsonObject?): Long = queueTimeline(dev).lastOrNull()?.endMs ?: nowMs

    fun activeRelays(): List<JsonObject> = devices.filter { d ->
        val dt = d.str("device_type") ?: ""
        val st = d.str("status") ?: ""
        (dt.contains("relay") || dt.contains("system_hub")) && (st.contains("relay") || st.contains("active"))
    }

    fun starDistance(starCode: String?): String? {
        if (starCode.isNullOrBlank()) return null
        val s = starsCache?.objList("stars")?.find { it.str("designation") == starCode }
        val dist = s?.doubleVal("distance_from_replicant") ?: return null
        if (dist <= 0.0) return null
        return String.format(java.util.Locale.US, "%.1f LY", dist)
    }

    fun isReplicantInSystem(repCode: String): Boolean {
        val reps = system?.obj("replicants") ?: return false
        return reps.values.any { (it as? JsonObject)?.str("replicant_code") == repCode }
    }
}
