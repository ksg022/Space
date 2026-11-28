package space.replicant.holodeck.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import okhttp3.sse.EventSource
import space.replicant.holodeck.data.ActiveTimer
import space.replicant.holodeck.data.ApiException
import space.replicant.holodeck.data.FriendEntry
import space.replicant.holodeck.data.FriendProfile
import space.replicant.holodeck.data.HoloStore
import space.replicant.holodeck.data.MainTab
import space.replicant.holodeck.data.ReplicantApi
import space.replicant.holodeck.data.ToastItem
import space.replicant.holodeck.data.TravelState
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.describeEvent
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.eventCategoryColor
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.holoJson
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.normItems
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.parseIsoMs
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min

class HoloViewModel(application: Application) : AndroidViewModel(application) {

    private val store = HoloStore(application.applicationContext)
    private val api = ReplicantApi(onUnreadCount = { count ->
        _state.update { it.copy(unreadCount = count) }
    })

    private val _state = MutableStateFlow(HoloUiState())
    val state: StateFlow<HoloUiState> = _state.asStateFlow()

    private var lastEventId: String? = null
    private var sseJob: Job? = null
    private var activeEventSource: EventSource? = null
    private var refreshSoonJob: Job? = null
    private var refreshTutSoonJob: Job? = null
    private var periodicRefreshJob: Job? = null
    private var toastSeq = 0L

    private val toastyRegex = Regex(
        "^(travel\\.arrived|print\\.completed|message\\.new|bobnet\\.new|multiplayer\\.|event\\.discovered|blueprint\\.unlocked|scan\\.completed|salvage\\.discovered|trade\\.completed|teleport\\.|system\\.impact|search\\.completed)"
    )

    init {
        startClockTicker()
        viewModelScope.launch {
            val saved = store.load()
            lastEventId = saved.lastEventId
            _state.update {
                it.copy(
                    initialized = true,
                    apiKey = saved.apiKey,
                    code = saved.replicantCode,
                    travel = saved.travel,
                    friends = saved.friends,
                    forgeTarget = saved.forgeTarget,
                    chatChannel = saved.chatChannel,
                    deckOpen = saved.deckOpen,
                    starsCache = saved.starsCache,
                    updateUrl = saved.updateUrl
                )
            }
            if (saved.apiKey.isNotBlank()) {
                boot()
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _state.update { it.copy(nowMs = System.currentTimeMillis()) }
            }
        }
    }

    private fun startPeriodicRefresh() {
        periodicRefreshJob?.cancel()
        periodicRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(20_000L)
                if (_state.value.isAuthenticated) {
                    refreshCore()
                }
            }
        }
    }

    fun showToast(text: String, kicker: String = "", color: Color = HoloCyan) {
        val id = ++toastSeq
        val item = ToastItem(id, text, kicker, color)
        _state.update { s -> s.copy(toasts = (listOf(item) + s.toasts).take(3)) }
        viewModelScope.launch {
            delay(4200L)
            dismissToast(id)
        }
    }

    fun dismissToast(id: Long) {
        _state.update { s -> s.copy(toasts = s.toasts.filterNot { it.id == id }) }
    }

    private fun handleApiError(e: Throwable, quiet: Boolean = false) {
        if (quiet) return
        if (e is ApiException) {
            val kicker = when (e.status) {
                429 -> "Slow down · 429"
                null -> "Network"
                else -> "Error ${e.status}"
            }
            showToast(e.message, kicker, HoloBad)
        } else {
            showToast(e.message ?: "Request failed", "Error", HoloBad)
        }
    }

    fun connectWithKey(rawKey: String) {
        val key = rawKey.trim()
        if (key.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(connecting = true, setupMessage = "Connecting…") }
            try {
                api.requestObject("/accounts/me", apiKey = key)
                store.saveApiKey(key)
                _state.update { it.copy(apiKey = key, connecting = false, setupMessage = "") }
                boot()
            } catch (e: ApiException) {
                val msg = if (e.status == 401 || e.status == 403) {
                    "Key rejected. Check you copied all of it."
                } else {
                    "Couldn't connect: ${e.message}"
                }
                _state.update { it.copy(connecting = false, setupMessage = msg) }
            } catch (e: Exception) {
                _state.update { it.copy(connecting = false, setupMessage = "Couldn't connect: ${e.message}") }
            }
        }
    }

    fun forgetApiKey() {
        stopStream()
        periodicRefreshJob?.cancel()
        viewModelScope.launch {
            store.saveApiKey("")
            store.saveTravel(null)
            _state.value = HoloUiState(initialized = true)
        }
    }

    fun switchReplicant(newCode: String) {
        viewModelScope.launch {
            store.saveCode(newCode)
            store.saveTravel(null)
            _state.update { it.copy(code = newCode, system = null, star = null, travel = null) }
            boot()
        }
    }

    fun boot() {
        val key = _state.value.apiKey
        if (key.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isBooting = true) }
            try {
                loadMe()
            } catch (e: ApiException) {
                if (e.status == 401 || e.status == 403) {
                    store.saveApiKey("")
                    _state.update {
                        it.copy(
                            apiKey = "",
                            isBooting = false,
                            setupMessage = "That key was rejected. Paste it again."
                        )
                    }
                    return@launch
                }
                showToast("Couldn't load your account. Retrying…", "", HoloBad)
                _state.update { it.copy(isBooting = false) }
                delay(5000L)
                if (_state.value.apiKey.isNotBlank()) boot()
                return@launch
            } catch (_: Exception) {
                showToast("Couldn't load your account. Retrying…", "", HoloBad)
                _state.update { it.copy(isBooting = false) }
                delay(5000L)
                if (_state.value.apiKey.isNotBlank()) boot()
                return@launch
            }

            coroutineScope {
                listOf(
                    async { runCatching { loadRep() } },
                    async { runCatching { loadDevices() } },
                    async { runCatching { loadInv() } },
                    async { runCatching { loadBlueprints() } },
                    async { runCatching { loadTutorials() } }
                ).awaitAll()
            }
            runCatching { loadMining() }
            runCatching { loadSystem(force = true) }
            _state.update { it.copy(isBooting = false) }

            startPeriodicRefresh()
            loadRecentEvents()
            startStream()

            if (_state.value.starsCache == null && _state.value.code.isNotBlank()) {
                runCatching {
                    val d = api.requestObject("/replicants/${_state.value.code}/stars?per_page=50", key)
                    store.saveStarsCache(d)
                    _state.update { it.copy(starsCache = d) }
                }
            }
        }
    }

    private suspend fun loadMe() {
        val key = _state.value.apiKey
        val me = api.requestObject("/accounts/me", key)
        val reps = me.objList("replicants")
        var code = _state.value.code
        if (code.isBlank() || reps.none { it.str("replicant_code") == code }) {
            code = reps.firstOrNull()?.str("replicant_code") ?: ""
            store.saveCode(code)
        }
        _state.update { it.copy(me = me, code = code) }
    }

    private suspend fun loadRep() {
        val s = _state.value
        if (s.code.isBlank()) return
        val rep = api.requestObject("/replicants/${s.code}", s.apiKey)
        _state.update { it.copy(rep = rep) }
    }

    private suspend fun loadDevices() {
        val key = _state.value.apiKey
        val devs = api.apiAll("/devices?limit=50", "devices", key)
        _state.update { it.copy(devices = devs) }
    }

    private suspend fun loadInv() {
        val key = _state.value.apiKey
        val locs = api.apiAll("/inventory?limit=50", "locations", key)
        val invMap = mutableMapOf<String, Map<String, Int>>()
        for (l in locs) {
            val loc = l.str("location") ?: continue
            invMap[loc] = normItems(l["items"])
        }
        _state.update { it.copy(inventory = invMap) }
    }

    private suspend fun loadSystem(force: Boolean) {
        val s = _state.value
        val star = s.myRepMeta()?.str("current_star")
            ?: s.rep?.str("location")?.substringBefore("-")
            ?: return
        if (!force && s.system != null && s.star == star) return
        val sys = runCatching { api.requestObject("/locations/$star", s.apiKey) }.getOrNull()
        _state.update { it.copy(star = star, system = sys) }
    }

    private suspend fun loadTutorials() {
        val key = _state.value.apiKey
        val d = api.requestObject("/tutorials", key)
        val tuts = d.objList("tutorials")
        val cur = tuts.sortedBy { it.intVal("order") ?: 999 }.firstOrNull { it.boolVal("completed") != true }
        val detail = cur?.str("slug")?.let { slug ->
            runCatching { api.requestObject("/tutorials/$slug", key) }.getOrNull()
        }
        _state.update { it.copy(tutorials = tuts, tutDetail = detail) }
    }

    private suspend fun loadBlueprints() {
        val key = _state.value.apiKey
        val d = api.requestObject("/blueprints", key)
        _state.update { it.copy(blueprints = d.objList("blueprints")) }
    }

    private suspend fun loadMining() {
        val s = _state.value
        val hosted = s.rep?.str("hosted_device_code")
        val repMining = s.rep?.str("status")?.contains("mining", ignoreCase = true) == true
        val miningDevs = s.devices.filter { d ->
            val st = d.str("status") ?: ""
            st.contains("mining", ignoreCase = true) || (d.str("device_code") == hosted && repMining)
        }
        val next = mutableMapOf<String, JsonObject>()
        coroutineScope {
            miningDevs.map { d ->
                async {
                    val dc = d.str("device_code") ?: return@async
                    val detail = runCatching { api.requestObject("/devices/$dc", s.apiKey) }.getOrNull()
                    val m = detail?.obj("mining")
                    if (m != null) synchronized(next) { next[dc] = m }
                }
            }.awaitAll()
        }
        _state.update { it.copy(miningMap = next) }
    }

    fun refreshCore() {
        val s = _state.value
        if (s.apiKey.isBlank() || s.code.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            coroutineScope {
                listOf(
                    async { runCatching { loadRep() } },
                    async { runCatching { loadDevices() } },
                    async { runCatching { loadInv() } }
                ).awaitAll()
            }
            runCatching { loadMining() }
            runCatching {
                val me = api.requestObject("/accounts/me", s.apiKey)
                _state.update { it.copy(me = me) }
            }
            runCatching { loadSystem(force = false) }
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    private fun refreshSoon() {
        refreshSoonJob?.cancel()
        refreshSoonJob = viewModelScope.launch {
            delay(1200L)
            refreshCore()
        }
    }

    private fun refreshTutSoon() {
        refreshTutSoonJob?.cancel()
        refreshTutSoonJob = viewModelScope.launch {
            delay(2500L)
            runCatching { loadTutorials() }
        }
    }

    private suspend fun loadRecentEvents() {
        val key = _state.value.apiKey
        if (key.isBlank()) return
        runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val after = sdf.format(Date(System.currentTimeMillis() - 36L * 3600_000L))
            val d = api.requestObject(
                "/events?limit=100&after=${URLEncoder.encode(after, "UTF-8")}",
                key
            )
            val list = d.objList("events").sortedBy { it.str("id") ?: "" }
            for (ev in list) onEvent(ev, live = false)
            val last = _state.value.events.lastOrNull()?.str("id")
            if (last != null && lastEventId == null) {
                lastEventId = last
                store.saveLastEventId(last)
            }
        }
    }

    fun startStream() {
        stopStream()
        val key = _state.value.apiKey
        if (key.isBlank()) return
        sseJob = viewModelScope.launch {
            var backoff = 2000L
            while (isActive && _state.value.apiKey.isNotBlank()) {
                var closed = false
                val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
                activeEventSource = api.openEventStream(
                    apiKey = _state.value.apiKey,
                    lastEventId = lastEventId,
                    onOpen = {
                        backoff = 2000L
                        _state.update { it.copy(isLive = true) }
                    },
                    onEvent = { id, ev ->
                        val eventWithId = if (ev.str("id") == null && !id.isNullOrBlank()) {
                            JsonObject(ev + ("id" to JsonPrimitive(id)))
                        } else ev
                        if (!id.isNullOrBlank()) {
                            lastEventId = id
                            viewModelScope.launch { store.saveLastEventId(id) }
                        }
                        onEvent(eventWithId, live = true)
                    },
                    onClosedOrError = {
                        if (!closed) {
                            closed = true
                            _state.update { it.copy(isLive = false) }
                            gate.complete(Unit)
                        }
                    }
                )
                gate.await()
                activeEventSource?.cancel()
                activeEventSource = null
                delay(backoff)
                backoff = min(30_000L, (backoff * 1.6).toLong())
            }
        }
    }

    private fun stopStream() {
        sseJob?.cancel()
        sseJob = null
        activeEventSource?.cancel()
        activeEventSource = null
        _state.update { it.copy(isLive = false) }
    }

    private fun onEvent(e: JsonObject, live: Boolean) {
        val evName = e.str("event") ?: return
        val id = e.str("id")
        _state.update { s ->
            if (id != null && s.events.any { it.str("id") == id }) return@update s
            val nextEvents = (s.events + e).takeLast(400)
            val nextTimers = applyTimerEvent(s.timers, e)
            val nextComms = if (live && s.currentTab != MainTab.COMMS) s.newCommsCount + 1 else s.newCommsCount
            s.copy(events = nextEvents, timers = nextTimers, newCommsCount = nextComms)
        }

        if (!live) return
        val cat = e.str("category") ?: evName.substringBefore(".")
        if (toastyRegex.containsMatchIn(evName)) {
            showToast(describeEvent(e), titleCase(cat), eventCategoryColor(cat))
        }
        val p = e.obj("payload") ?: JsonObject(emptyMap())
        val hosted = _state.value.rep?.str("hosted_device_code")
        if (evName == "travel.departed" && e.str("device_code") == hosted) {
            val tr = TravelState(
                origin = p.str("origin"),
                destination = p.str("destination") ?: "",
                departedAt = e.str("created_at"),
                arrivesAt = p.str("arrives_at")
            )
            _state.update { it.copy(travel = tr) }
            viewModelScope.launch { store.saveTravel(tr) }
        }
        if (evName == "travel.arrived" && e.str("device_code") == hosted) {
            _state.update { it.copy(travel = null) }
            viewModelScope.launch { store.saveTravel(null) }
        }
        if (evName.startsWith("scan.completed") || evName.startsWith("salvage.") || evName.startsWith("system.")) {
            viewModelScope.launch { runCatching { loadSystem(force = true) } }
        }
        if (evName == "blueprint.unlocked") {
            viewModelScope.launch { runCatching { loadBlueprints() } }
        }
        refreshSoon()
        refreshTutSoon()
    }

    private fun applyTimerEvent(current: Map<String, ActiveTimer>, e: JsonObject): Map<String, ActiveTimer> {
        val out = current.toMutableMap()
        val ev = e.str("event") ?: return out
        val p = e.obj("payload") ?: JsonObject(emptyMap())
        val d = e.str("device_code") ?: ""
        val nm = "${titleCase(e.str("device_type") ?: "device")} $d".trim()
        val startMs = parseIsoMs(e.str("created_at")) ?: System.currentTimeMillis()
        fun set(key: String, endIso: String?, label: String, kind: String, devType: String? = null) {
            val endMs = parseIsoMs(endIso) ?: return
            out[key] = ActiveTimer(key, label, kind, startMs, endMs, d.ifBlank { null }, devType)
        }
        when (ev) {
            "print.started" -> set("print:$d", p.str("completes_at"), "Printing ${titleCase(p.str("device_type"))}", "print", p.str("device_type"))
            "print.completed", "print.cancelled" -> out.remove("print:$d")
            "travel.departed" -> set("travel:$d", p.str("arrives_at"), "$nm → ${p.str("destination") ?: ""}", "travel")
            "travel.arrived", "travel.cancelled" -> out.remove("travel:$d")
            "scan.started" -> set("scan:$d", p.str("completes_at"), "Scan ${p.str("scan_target") ?: ""}", "scan")
            "scan.completed" -> out.remove("scan:$d")
            "search.started" -> set("search:$d", p.str("completes_at"), "Search ${p.str("search_target") ?: ""}", "scan")
            "search.completed", "search.failed" -> out.remove("search:$d")
            "device.compacting" -> set("mod:$d", p.str("completes_at"), "$nm compacting", "build")
            "device.unfurling" -> set("mod:$d", p.str("completes_at"), "$nm unfurling", "build")
            "device.compacted", "device.unfurled" -> out.remove("mod:$d")
            "triangulation.started" -> set("tri:${p.str("signature")}", p.str("completes_at"), "Triangulating ${p.str("signature") ?: ""}", "scan")
            "triangulation.complete", "triangulation.failed" -> out.remove("tri:${p.str("signature")}")
            "teleport.started" -> set("tp:${e.str("replicant_code")}", p.str("completes_at"), "Teleport → ${p.str("destination_star") ?: ""}", "travel")
            "teleport.completed", "teleport.failed" -> out.remove("tp:${e.str("replicant_code")}")
            "system.object_detected" -> set("impact:${p.str("object_designation")}", p.str("impact_eta"), "Impact ${p.str("object_designation") ?: ""} → ${p.str("impact_target") ?: ""}", "danger")
            "system.object_diverted", "system.object_impacted", "system.object_off_target" -> out.remove("impact:${p.str("object_designation")}")
        }
        return out
    }

    // Navigation & HUD actions
    fun selectTab(tab: MainTab) {
        _state.update {
            it.copy(
                currentTab = tab,
                newCommsCount = if (tab == MainTab.COMMS) 0 else it.newCommsCount
            )
        }
        when (tab) {
            MainTab.COMMS -> {
                if (_state.value.commsTab == CommsSubTab.INBOX) loadInbox()
                if (_state.value.commsTab == CommsSubTab.BOBNET) loadBobnetMessages()
            }
            MainTab.FORGE -> {
                if (_state.value.forgeTab == ForgeSubTab.QUEUE) loadStationJobsCooldown()
            }
            MainTab.MORE -> {
                _state.value.moreScreen?.let { loadMoreData(it) }
            }
            else -> Unit
        }
    }

    fun openInbox() {
        _state.update { it.copy(commsTab = CommsSubTab.INBOX, currentTab = MainTab.COMMS, newCommsCount = 0) }
        loadInbox()
    }

    fun openMissionsFromHud() {
        _state.update { it.copy(currentTab = MainTab.MORE, moreScreen = MoreSubScreen.MISSIONS) }
        loadMoreData(MoreSubScreen.MISSIONS)
    }

    fun openQueueFromHud() {
        _state.update { it.copy(currentTab = MainTab.FORGE, forgeTab = ForgeSubTab.QUEUE) }
        loadStationJobsCooldown()
    }

    fun triggerCenterMap() {
        _state.update { it.copy(mapCenterTrigger = it.mapCenterTrigger + 1) }
    }

    fun toggleDeckOpen() {
        val next = !_state.value.deckOpen
        _state.update { it.copy(deckOpen = next) }
        viewModelScope.launch { store.saveDeckOpen(next) }
    }

    fun setFleetFilter(filter: String) {
        _state.update { it.copy(fleetFilter = filter) }
    }

    fun setForgeTab(tab: ForgeSubTab) {
        _state.update { it.copy(forgeTab = tab) }
        if (tab == ForgeSubTab.QUEUE) loadStationJobsCooldown()
    }

    fun setCommsTab(tab: CommsSubTab) {
        _state.update { it.copy(commsTab = tab) }
        if (tab == CommsSubTab.INBOX) loadInbox()
        if (tab == CommsSubTab.BOBNET) loadBobnetMessages()
    }

    fun setFeedCat(cat: String) {
        _state.update { it.copy(feedCat = cat) }
    }

    fun openMoreScreen(screen: MoreSubScreen?) {
        if (screen == MoreSubScreen.PROFILE) {
            _state.update { it.copy(moreScreen = null) }
            openEditProfile()
            return
        }
        _state.update { it.copy(moreScreen = screen, moreError = null) }
        if (screen != null) loadMoreData(screen)
    }

    fun closeSheet() {
        _state.update { it.copy(sheet = null) }
    }

    // Core Gameplay Actions
    fun doPrint(deviceType: String) {
        val s = _state.value
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/replicants/${s.code}/print",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject { put("device_type", JsonPrimitive(deviceType)) }
                )
                showToast("Queued ${titleCase(deviceType)} on your vessel printer", "Forge", HoloOk)
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun cancelPrint(clearQueue: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/replicants/${s.code}/print",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject { put("command", JsonPrimitive(if (clearQueue) "clear_queue" else "cancel")) }
                )
                showToast(if (clearQueue) "Queue cleared" else "Print cancelled")
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun doScan() {
        val s = _state.value
        viewModelScope.launch {
            try {
                val d = api.requestObject("/replicants/${s.code}/scan", s.apiKey, method = "POST")
                val merged = JsonObject((s.system ?: JsonObject(emptyMap())) + d)
                _state.update { it.copy(system = merged) }
                loadSystem(force = true)
                showToast("System scan complete", "Scan", HoloCyan)
                refreshTutSoon()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun openPickForgeTarget() {
        _state.update { it.copy(sheet = SheetState.PickForgeTarget) }
    }

    fun selectForgeTarget(deviceType: String, switchToMap: Boolean = false) {
        _state.update {
            it.copy(
                forgeTarget = deviceType,
                sheet = null,
                currentTab = if (switchToMap) MainTab.MAP else it.currentTab
            )
        }
        viewModelScope.launch { store.saveForgeTarget(deviceType) }
    }

    fun openBlueprintInfo(bp: JsonObject) {
        _state.update { it.copy(sheet = SheetState.BlueprintInfo(bp)) }
    }

    // Location & Vessel Sheets
    fun openVessel() {
        val vc = _state.value.vessel()?.str("device_code") ?: return
        openDevice(vc)
    }

    fun openLocation(code: String) {
        if (code == "__you") {
            openVessel()
            return
        }
        val s = _state.value
        val isStar = code == (s.system?.obj("star")?.str("designation") ?: s.star)
        val meta = s.allLocations().find { it.code == code }
        val kindLabel = if (isStar) "Star" else titleCase(meta?.kind ?: "location")
        _state.update { it.copy(sheet = SheetState.Location(code, kindLabel, loading = true)) }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/locations/$code", s.apiKey)
                _state.update { st ->
                    if ((st.sheet as? SheetState.Location)?.code == code) {
                        st.copy(sheet = SheetState.Location(code, kindLabel, loading = false, data = d))
                    } else st
                }
            } catch (e: Exception) {
                _state.update { st ->
                    if ((st.sheet as? SheetState.Location)?.code == code) {
                        st.copy(sheet = SheetState.Location(code, kindLabel, loading = false, error = e.message))
                    } else st
                }
            }
        }
    }

    fun openTravelPreview(destination: String) {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.TravelPreview(destination, loading = true)) }
        viewModelScope.launch {
            try {
                val prev = api.requestObject(
                    "/replicants/${s.code}/travel",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject {
                        put("destination", JsonPrimitive(destination))
                        put("dry_run", JsonPrimitive(true))
                    }
                )
                _state.update { st ->
                    if ((st.sheet as? SheetState.TravelPreview)?.destination == destination) {
                        st.copy(sheet = SheetState.TravelPreview(destination, loading = false, preview = prev))
                    } else st
                }
            } catch (e: Exception) {
                _state.update { st ->
                    if ((st.sheet as? SheetState.TravelPreview)?.destination == destination) {
                        st.copy(sheet = SheetState.TravelPreview(destination, loading = false, error = e.message))
                    } else st
                }
            }
        }
    }

    fun engageTravel(destination: String) {
        val s = _state.value
        _state.update { st ->
            val cur = st.sheet as? SheetState.TravelPreview ?: return@update st
            st.copy(sheet = cur.copy(engaging = true))
        }
        viewModelScope.launch {
            try {
                val r = api.requestObject(
                    "/replicants/${s.code}/travel",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject { put("destination", JsonPrimitive(destination)) }
                )
                val tr = TravelState(
                    origin = r.str("origin") ?: s.rep?.str("location"),
                    destination = r.str("destination") ?: destination,
                    departedAt = r.str("departed_at"),
                    arrivesAt = r.str("arrives_at")
                )
                store.saveTravel(tr)
                val dur = r.doubleVal("total_time_seconds")
                    ?: run {
                        val a = parseIsoMs(tr.arrivesAt)
                        val d = parseIsoMs(tr.departedAt)
                        if (a != null && d != null) (a - d) / 1000.0 else 0.0
                    }
                _state.update { it.copy(travel = tr, sheet = null) }
                showToast("En route to $destination · ${fmtDur(dur)}", "Travel", HoloAmber)
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { st ->
                    val cur = st.sheet as? SheetState.TravelPreview ?: return@update st
                    st.copy(sheet = cur.copy(engaging = false))
                }
            }
        }
    }

    fun openSendDevice(location: String, salvageCode: String? = null) {
        _state.update { it.copy(sheet = SheetState.SendDevice(location, salvageCode)) }
    }

    fun dispatchDevice(deviceCode: String, destination: String) {
        val s = _state.value
        _state.update { st ->
            val cur = st.sheet as? SheetState.SendDevice ?: return@update st
            st.copy(sheet = cur.copy(busyDevice = deviceCode))
        }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/devices/$deviceCode",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject {
                        put("command", JsonPrimitive("travel"))
                        put("destination", JsonPrimitive(destination))
                    }
                )
                showToast("$deviceCode → $destination", "Dispatch", HoloAmber)
                _state.update { it.copy(sheet = null) }
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { st ->
                    val cur = st.sheet as? SheetState.SendDevice ?: return@update st
                    st.copy(sheet = cur.copy(busyDevice = null))
                }
            }
        }
    }

    fun openVesselMine() {
        _state.update { it.copy(sheet = SheetState.VesselMine()) }
    }

    fun startVesselMine(resourceType: String) {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.VesselMine(busy = true)) }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/replicants/${s.code}/mine",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject { put("resource_type", JsonPrimitive(resourceType)) }
                )
                showToast("Vessel mining $resourceType", "Mining", HoloCyan)
                _state.update { it.copy(sheet = null) }
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { it.copy(sheet = SheetState.VesselMine(busy = false)) }
            }
        }
    }

    fun openForeignDevices() {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.ForeignDevices(loading = true)) }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/replicants/${s.code}/scan/devices?limit=50", s.apiKey)
                _state.update { it.copy(sheet = SheetState.ForeignDevices(loading = false, data = d)) }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.ForeignDevices(loading = false, error = e.message)) }
            }
        }
    }

    // Device Sheet & Commands
    fun openDevice(code: String) {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.Device(code, loading = true)) }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/devices/$code", s.apiKey)
                _state.update { st ->
                    val updatedList = st.devices.map { if (it.str("device_code") == code) JsonObject(it + d) else it }
                    val nextSheet = if ((st.sheet as? SheetState.Device)?.code == code) {
                        SheetState.Device(code, loading = false, data = d)
                    } else st.sheet
                    st.copy(devices = updatedList, sheet = nextSheet)
                }
            } catch (e: Exception) {
                _state.update { st ->
                    if ((st.sheet as? SheetState.Device)?.code == code) {
                        st.copy(sheet = SheetState.Device(code, loading = false, error = e.message))
                    } else st
                }
            }
        }
    }

    fun loadDeviceLogs(code: String) {
        val s = _state.value
        _state.update { st ->
            val cur = st.sheet as? SheetState.Device ?: return@update st
            if (cur.code != code) return@update st
            st.copy(sheet = cur.copy(logsLoading = true, logsError = null))
        }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/devices/$code/logs?latest=true&limit=25", s.apiKey)
                _state.update { st ->
                    val cur = st.sheet as? SheetState.Device ?: return@update st
                    if (cur.code != code) return@update st
                    st.copy(sheet = cur.copy(logsLoading = false, logs = d.objList("events")))
                }
            } catch (e: Exception) {
                _state.update { st ->
                    val cur = st.sheet as? SheetState.Device ?: return@update st
                    if (cur.code != code) return@update st
                    st.copy(sheet = cur.copy(logsLoading = false, logsError = e.message))
                }
            }
        }
    }

    fun saveDeviceTags(code: String, rawTags: String) {
        val s = _state.value
        val tags = rawTags.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/devices/$code",
                    s.apiKey,
                    method = "PATCH",
                    body = buildJsonObject {
                        put("configuration", buildJsonObject {
                            put("tags", buildJsonArray { tags.forEach { add(JsonPrimitive(it)) } })
                        })
                    }
                )
                showToast("Tags saved", "Device", HoloOk)
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun openCommandForm(device: JsonObject, command: String) {
        val spec = space.replicant.holodeck.data.COMMAND_SPECS[command].orEmpty()
        val isDanger = command in space.replicant.holodeck.data.DANGER_COMMANDS
        if (spec.isEmpty() && !isDanger) {
            runDeviceCommand(device, command, emptyMap())
        } else {
            _state.update { it.copy(sheet = SheetState.CommandForm(device, command)) }
        }
    }

    fun runDeviceCommand(device: JsonObject, command: String, args: Map<String, JsonElement>) {
        val s = _state.value
        val code = device.str("device_code") ?: return
        val devType = device.str("device_type") ?: "device"
        _state.update { st ->
            val cur = st.sheet as? SheetState.CommandForm
            if (cur != null) st.copy(sheet = cur.copy(busy = true)) else st
        }
        viewModelScope.launch {
            try {
                val payload = JsonObject(args + ("command" to JsonPrimitive(command)))
                val r = api.requestObject("/devices/$code", s.apiKey, method = "POST", body = payload)
                showToast("$code: ${command.replace("_", " ")} → ${r.str("status") ?: "ok"}", titleCase(devType), HoloOk)
                if (command == "travel" && code == s.rep?.str("hosted_device_code") && r.str("arrives_at") != null) {
                    val dest = (args["destination"] as? JsonPrimitive)?.content ?: ""
                    val tr = TravelState(
                        origin = device.str("location"),
                        destination = dest,
                        departedAt = r.str("departed_at"),
                        arrivesAt = r.str("arrives_at")
                    )
                    store.saveTravel(tr)
                    _state.update { it.copy(travel = tr) }
                }
                refreshSoon()
                delay(700L)
                openDevice(code)
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { st ->
                    val cur = st.sheet as? SheetState.CommandForm
                    if (cur != null) st.copy(sheet = cur.copy(busy = false)) else st
                }
            }
        }
    }

    // Comms: Inbox, Crew, BobNet
    fun loadInbox() {
        val key = _state.value.apiKey
        if (key.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(inboxLoading = true, inboxError = null) }
            try {
                val d = api.requestObject("/messages?latest=true&limit=40", key)
                _state.update { it.copy(inboxLoading = false, inboxMessages = d.objList("messages")) }
            } catch (e: Exception) {
                _state.update { it.copy(inboxLoading = false, inboxError = e.message) }
            }
        }
    }

    fun markMessageRead(id: Long) {
        val key = _state.value.apiKey
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/messages/read",
                    key,
                    method = "POST",
                    body = buildJsonObject { put("ids", buildJsonArray { add(JsonPrimitive(id)) }) }
                )
                _state.update { s ->
                    s.copy(inboxMessages = s.inboxMessages.map { m ->
                        if (m.str("id")?.toLongOrNull() == id) JsonObject(m + ("is_read" to JsonPrimitive(true))) else m
                    })
                }
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun markAllMessagesRead() {
        val key = _state.value.apiKey
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/messages/read",
                    key,
                    method = "POST",
                    body = buildJsonObject { put("mark_all", JsonPrimitive(true)) }
                )
                _state.update { it.copy(unreadCount = 0) }
                loadInbox()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun searchCrew(query: String) {
        val key = _state.value.apiKey
        val q = query.trim()
        viewModelScope.launch {
            _state.update { it.copy(crewSearchLoading = true, crewSearchError = null) }
            try {
                val suffix = if (q.isEmpty()) "&latest=true" else ""
                val d = api.requestObject("/replicants?name=${URLEncoder.encode(q, "UTF-8")}&limit=25$suffix", key)
                _state.update { it.copy(crewSearchLoading = false, crewSearchResults = d.objList("replicants")) }
            } catch (e: Exception) {
                _state.update { it.copy(crewSearchLoading = false, crewSearchError = e.message) }
            }
        }
    }

    fun addFriend(name: String, repCode: String, lastLoc: String?, isNpc: Boolean = false) {
        val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val existing = _state.value.friends
        if (existing.none { it.replicantCode == repCode }) {
            val next = existing + FriendEntry(name, repCode, lastLoc, isNpc, isoNow)
            _state.update { it.copy(friends = next) }
            viewModelScope.launch { store.saveFriends(next) }
        }
        showToast("$name added to your crew", "Crew", HoloMagenta)
        refreshFriend(repCode)
    }

    fun removeFriend(repCode: String) {
        val next = _state.value.friends.filterNot { it.replicantCode == repCode }
        _state.update { it.copy(friends = next) }
        viewModelScope.launch { store.saveFriends(next) }
    }

    fun refreshFriend(repCode: String) {
        val key = _state.value.apiKey
        val target = _state.value.friends.find { it.replicantCode == repCode } ?: return
        viewModelScope.launch {
            var profile = target.profile
            var lastLoc = target.lastLocation
            var name = target.name
            runCatching {
                val p = api.requestObject("/replicants/$repCode", key)
                profile = FriendProfile(
                    pronouns = p.str("pronouns"),
                    description = p.str("description"),
                    plan = p.str("plan"),
                    project = p.str("project")
                )
            }
            runCatching {
                val d = api.requestObject("/replicants?name=${URLEncoder.encode(name, "UTF-8")}&limit=10", key)
                val hit = d.objList("replicants").find { it.str("replicant_code") == repCode }
                if (hit != null) {
                    lastLoc = hit.str("last_location") ?: lastLoc
                    name = hit.str("name") ?: name
                }
            }
            val isoNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
            val next = _state.value.friends.map { f ->
                if (f.replicantCode == repCode) f.copy(name = name, lastLocation = lastLoc, profile = profile, checked = isoNow)
                else f
            }
            _state.update { it.copy(friends = next) }
            store.saveFriends(next)
        }
    }

    fun messageFriend(name: String) {
        _state.update { it.copy(chatDraft = "@$name ", commsTab = CommsSubTab.BOBNET) }
        loadBobnetMessages()
    }

    fun setChatChannel(channel: String) {
        _state.update { it.copy(chatChannel = channel) }
        viewModelScope.launch { store.saveChatChannel(channel) }
        loadBobnetMessages()
    }

    fun clearChatDraft() {
        _state.update { it.copy(chatDraft = "") }
    }

    fun toggleBobnetNpcs(include: Boolean) {
        _state.update { it.copy(bobnetIncludeNpcs = include) }
        loadBobnetMessages()
    }

    fun toggleBobnetAllChannels(all: Boolean) {
        _state.update { it.copy(bobnetShowAllChannels = all) }
    }

    fun subscribeChannel(rawChannel: String) {
        val trimmed = rawChannel.trim()
        if (trimmed.isEmpty()) return
        val ch = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        val s = _state.value
        val subs = (s.me?.strList("bobnet_channels").orEmpty() + ch).distinct()
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/accounts/me",
                    s.apiKey,
                    method = "PATCH",
                    body = buildJsonObject {
                        put("bobnet_channels", buildJsonArray { subs.forEach { add(JsonPrimitive(it)) } })
                    }
                )
                val me = api.requestObject("/accounts/me", s.apiKey)
                store.saveChatChannel(ch)
                _state.update { it.copy(me = me, chatChannel = ch) }
                showToast("Subscribed to $ch", "BobNet", HoloMagenta)
                loadBobnetMessages()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun sendBobnetMessage(rawChannel: String, rawText: String, onSent: () -> Unit) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val trimmedCh = rawChannel.trim().ifEmpty { "#general" }
        val ch = if (trimmedCh.startsWith("#")) trimmedCh else "#$trimmedCh"
        val s = _state.value
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/replicants/${s.code}/message",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject {
                        put("channel", JsonPrimitive(ch))
                        put("text", JsonPrimitive(text))
                    }
                )
                onSent()
                showToast("Sent to $ch", "BobNet", HoloMagenta)
                delay(900L)
                loadBobnetMessages()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun loadBobnetMessages() {
        val s = _state.value
        val relay = s.activeRelays().firstOrNull() ?: return
        val dc = relay.str("device_code") ?: return
        viewModelScope.launch {
            _state.update { it.copy(bobnetLoading = true, bobnetError = null) }
            try {
                val d = api.requestObject(
                    "/devices/$dc/messages?latest=true&limit=40&include_npcs=${s.bobnetIncludeNpcs}",
                    s.apiKey
                )
                _state.update { it.copy(bobnetLoading = false, bobnetMessages = d.objList("messages").reversed()) }
            } catch (e: Exception) {
                _state.update { it.copy(bobnetLoading = false, bobnetError = e.message) }
            }
        }
    }

    fun openBobnetChannels() {
        val s = _state.value
        val relay = s.activeRelays().firstOrNull() ?: return
        val dc = relay.str("device_code") ?: return
        _state.update { it.copy(sheet = SheetState.BobnetChannels(loading = true)) }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/devices/$dc/channels", s.apiKey)
                _state.update { it.copy(sheet = SheetState.BobnetChannels(loading = false, channels = d.objList("channels"))) }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.BobnetChannels(loading = false, error = e.message)) }
            }
        }
    }

    // Forge Queue Station Jobs Cooldown
    fun loadStationJobsCooldown() {
        val key = _state.value.apiKey
        if (key.isBlank()) return
        viewModelScope.launch {
            try {
                val d = api.requestObject("/jobs", key)
                _state.update { it.copy(stationJobsSummary = d, stationJobsError = null) }
            } catch (e: Exception) {
                _state.update { it.copy(stationJobsError = e.message) }
            }
        }
    }

    // Profile
    fun openEditProfile() {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.EditProfile(loading = true)) }
        viewModelScope.launch {
            try {
                val r = api.requestObject("/replicants/${s.code}", s.apiKey)
                _state.update { it.copy(sheet = SheetState.EditProfile(loading = false, replicant = r)) }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.EditProfile(loading = false, error = e.message)) }
            }
        }
    }

    fun saveProfile(name: String, pronouns: String, description: String, plan: String, project: String) {
        val s = _state.value
        val orig = (s.sheet as? SheetState.EditProfile)?.replicant ?: return
        val fields = mapOf(
            "name" to name.trim(),
            "pronouns" to pronouns.trim(),
            "description" to description.trim(),
            "plan" to plan.trim(),
            "project" to project.trim()
        )
        val changed = fields.filter { (k, v) -> v != (orig.str(k) ?: "") }
        if (changed.isEmpty()) {
            closeSheet()
            return
        }
        _state.update { st ->
            val cur = st.sheet as? SheetState.EditProfile ?: return@update st
            st.copy(sheet = cur.copy(saving = true))
        }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/replicants/${s.code}",
                    s.apiKey,
                    method = "PATCH",
                    body = JsonObject(changed.mapValues { JsonPrimitive(it.value) })
                )
                showToast("Profile saved", "Profile", HoloOk)
                closeSheet()
                refreshSoon()
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { st ->
                    val cur = st.sheet as? SheetState.EditProfile ?: return@update st
                    st.copy(sheet = cur.copy(saving = false))
                }
            }
        }
    }

    // More sub-screens
    fun loadMoreData(screen: MoreSubScreen) {
        val s = _state.value
        if (screen == MoreSubScreen.SETTINGS || screen == MoreSubScreen.CONSOLE || screen == MoreSubScreen.PROFILE) {
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(moreLoading = true, moreError = null) }
            try {
                when (screen) {
                    MoreSubScreen.MISSIONS -> {
                        val d = api.requestObject("/tutorials", s.apiKey)
                        val tuts = d.objList("tutorials").sortedBy { it.intVal("order") ?: 999 }
                        val firstIncomplete = tuts.firstOrNull { it.boolVal("completed") != true }
                        val pairs = coroutineScope {
                            tuts.map { t ->
                                async {
                                    val shouldFetch = t.boolVal("completed") == true ||
                                        (t.intVal("current_step") ?: 0) > 0 ||
                                        t == firstIncomplete
                                    val det = if (shouldFetch) {
                                        t.str("slug")?.let { slug ->
                                            runCatching { api.requestObject("/tutorials/$slug", s.apiKey) }.getOrNull()
                                        }
                                    } else null
                                    t to det
                                }
                            }.awaitAll()
                        }
                        _state.update { it.copy(moreLoading = false, missionsData = pairs) }
                    }
                    MoreSubScreen.CIV -> {
                        val d = api.requestObject("/accounts/events?limit=50", s.apiKey)
                        _state.update { it.copy(moreLoading = false, civEvents = d.objList("events")) }
                    }
                    MoreSubScreen.GALAXY -> {
                        val d = api.requestObject("/replicants/${s.code}/stars?per_page=50", s.apiKey)
                        store.saveStarsCache(d)
                        _state.update { it.copy(moreLoading = false, galaxyData = d, starsCache = d) }
                    }
                    MoreSubScreen.MARKET -> {
                        val d = api.requestObject("/replicants/${s.code}/traders", s.apiKey)
                        _state.update { it.copy(moreLoading = false, marketTraders = d.objList("traders")) }
                    }
                    MoreSubScreen.STATIONS -> {
                        val d = api.requestObject("/stations", s.apiKey)
                        val jobs = runCatching { api.requestObject("/jobs", s.apiKey) }.getOrNull()
                        _state.update { it.copy(moreLoading = false, stationsList = d.objList("stations"), myJobsData = jobs) }
                    }
                    MoreSubScreen.SEASON -> {
                        val d = api.requestObject("/overview", s.apiKey)
                        _state.update { it.copy(moreLoading = false, seasonOverview = d) }
                    }
                    MoreSubScreen.ACHIEVEMENTS -> {
                        val mine = api.requestObject("/accounts/achievements", s.apiKey)
                        val all = runCatching { api.requestObject("/achievements", s.apiKey) }.getOrNull()
                        _state.update {
                            it.copy(
                                moreLoading = false,
                                earnedAchievements = mine.objList("achievements"),
                                allAchievements = all?.objList("achievements").orEmpty()
                            )
                        }
                    }
                    MoreSubScreen.BLOG -> {
                        val d = api.requestObject("/blog?latest=true&limit=20", s.apiKey)
                        _state.update { it.copy(moreLoading = false, blogPosts = d.objList("posts")) }
                    }
                    else -> _state.update { it.copy(moreLoading = false) }
                }
            } catch (e: ApiException) {
                val prefix = if (e.status == 403) "Locked for now: " else ""
                _state.update { it.copy(moreLoading = false, moreError = prefix + e.message) }
            } catch (e: Exception) {
                _state.update { it.copy(moreLoading = false, moreError = e.message) }
            }
        }
    }

    fun resolveCivEvent(location: String, designation: String) {
        val key = _state.value.apiKey
        viewModelScope.launch {
            try {
                val r = api.requestObject("/locations/$location/events/$designation", key, method = "POST", body = JsonObject(emptyMap()))
                val xp = r.obj("rewards")?.intVal("xp") ?: 0
                showToast("Resolved! +$xp XP", "Civilisation", HoloOk)
                loadMoreData(MoreSubScreen.CIV)
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun openStarDetail(star: JsonObject) {
        _state.update { it.copy(sheet = SheetState.StarDetail(star)) }
    }

    fun openShop(controllerCode: String, meta: JsonObject?) {
        val key = _state.value.apiKey
        _state.update { it.copy(sheet = SheetState.ShopDetail(controllerCode, meta, loading = true)) }
        viewModelScope.launch {
            try {
                val d = api.requestObject("/devices/$controllerCode/trades", key)
                _state.update { it.copy(sheet = SheetState.ShopDetail(controllerCode, meta, loading = false, trades = d.objList("trades"))) }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.ShopDetail(controllerCode, meta, loading = false, error = e.message)) }
            }
        }
    }

    fun executeTrade(controllerCode: String, tradeCode: String, meta: JsonObject?) {
        val key = _state.value.apiKey
        viewModelScope.launch {
            try {
                api.requestObject("/devices/$controllerCode/trades/$tradeCode", key, method = "POST")
                showToast("Trade complete", "Market", HoloOk)
                openShop(controllerCode, meta)
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun openStation(slug: String) {
        val key = _state.value.apiKey
        _state.update { it.copy(sheet = SheetState.StationDetail(slug, loading = true)) }
        viewModelScope.launch {
            try {
                val st = api.requestObject("/stations/$slug", key)
                var jobs: List<JsonObject> = emptyList()
                var jobsErr: String? = null
                try {
                    jobs = api.requestObject("/stations/$slug/jobs", key).objList("jobs")
                } catch (je: Exception) {
                    jobsErr = je.message
                }
                _state.update {
                    it.copy(sheet = SheetState.StationDetail(slug, loading = false, station = st, jobs = jobs, jobsError = jobsErr))
                }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.StationDetail(slug, loading = false, error = e.message)) }
            }
        }
    }

    fun acceptStationJob(jobId: String) {
        val key = _state.value.apiKey
        viewModelScope.launch {
            try {
                api.requestObject("/jobs/$jobId/accept", key, method = "POST")
                showToast("Job accepted", "Station", HoloOk)
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun openBlogPost(postId: String) {
        val key = _state.value.apiKey
        _state.update { it.copy(sheet = SheetState.BlogPost(postId, loading = true)) }
        viewModelScope.launch {
            try {
                val p = api.requestObject("/blog/$postId", key)
                _state.update { it.copy(sheet = SheetState.BlogPost(postId, loading = false, post = p)) }
            } catch (e: Exception) {
                _state.update { it.copy(sheet = SheetState.BlogPost(postId, loading = false, error = e.message)) }
            }
        }
    }

    fun openNewBlogPost() {
        _state.update { it.copy(sheet = SheetState.NewBlogPost()) }
    }

    fun publishBlogPost(subject: String, content: String) {
        val s = _state.value
        _state.update { it.copy(sheet = SheetState.NewBlogPost(busy = true)) }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/blog",
                    s.apiKey,
                    method = "POST",
                    body = buildJsonObject {
                        s.rep?.str("name")?.let { put("replicant_name", JsonPrimitive(it)) }
                        put("subject", JsonPrimitive(subject))
                        put("content", JsonPrimitive(content))
                    }
                )
                showToast("Posted", "Blog", HoloOk)
                closeSheet()
                loadMoreData(MoreSubScreen.BLOG)
            } catch (e: Exception) {
                handleApiError(e)
                _state.update { it.copy(sheet = SheetState.NewBlogPost(busy = false)) }
            }
        }
    }

    // Settings & Feedback & Update URL
    fun saveAccountSettings(mutedRaw: String, digestInterval: Int, timezone: String) {
        val key = _state.value.apiKey
        val muted = mutedRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/accounts/me",
                    key,
                    method = "PATCH",
                    body = buildJsonObject {
                        put("events", buildJsonObject {
                            put("muted", buildJsonArray { muted.forEach { add(JsonPrimitive(it)) } })
                            put("ami_digest_interval", JsonPrimitive(digestInterval.coerceIn(1, 30)))
                        })
                        put("timezone", JsonPrimitive(timezone.trim()))
                    }
                )
                val me = api.requestObject("/accounts/me", key)
                _state.update { it.copy(me = me) }
                showToast("Settings saved", "", HoloOk)
                startStream()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun sendFeedback(type: String, body: String, onSent: () -> Unit) {
        val key = _state.value.apiKey
        if (body.isBlank()) return
        viewModelScope.launch {
            try {
                api.requestObject(
                    "/feedback",
                    key,
                    method = "POST",
                    body = buildJsonObject {
                        put("type", JsonPrimitive(type))
                        put("body", JsonPrimitive(body))
                    }
                )
                showToast("Feedback sent", "", HoloOk)
                onSent()
            } catch (e: Exception) {
                handleApiError(e)
            }
        }
    }

    fun saveUpdateUrl(url: String) {
        val clean = url.trim()
        _state.update { it.copy(updateUrl = clean) }
        viewModelScope.launch { store.saveUpdateUrl(clean) }
        showToast("Update link saved", "Updates", HoloOk)
    }

    // API Console
    fun executeConsoleRequest(method: String, rawPath: String, rawBody: String) {
        val s = _state.value
        val path = rawPath.trim().replace("{code}", s.code)
        val parsedBody: JsonElement? = if (method != "GET" && rawBody.isNotBlank()) {
            try {
                holoJson.parseToJsonElement(rawBody)
            } catch (_: Exception) {
                showToast("Body isn't valid JSON", "", HoloBad)
                return
            }
        } else null

        viewModelScope.launch {
            _state.update { it.copy(consoleBusy = true) }
            val t0 = System.currentTimeMillis()
            try {
                val res = api.request(
                    path = if (path.startsWith("/")) path else "/$path",
                    apiKey = s.apiKey,
                    method = method,
                    body = parsedBody
                )
                val elapsed = System.currentTimeMillis() - t0
                _state.update {
                    it.copy(
                        consoleBusy = false,
                        consoleResult = ConsoleResult(true, "200-ish · ${elapsed}ms", res)
                    )
                }
                refreshSoon()
            } catch (e: ApiException) {
                _state.update {
                    it.copy(
                        consoleBusy = false,
                        consoleResult = ConsoleResult(false, "${e.status ?: ""} ${e.message}".trim(), e.data)
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        consoleBusy = false,
                        consoleResult = ConsoleResult(false, e.message ?: "Error", null)
                    )
                }
            }
        }
    }

    override fun onCleared() {
        stopStream()
        periodicRefreshJob?.cancel()
        super.onCleared()
    }
}
