package space.replicant.holodeck.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import space.replicant.holodeck.data.agoText
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.describeEvent
import space.replicant.holodeck.data.eventCategoryColor
import space.replicant.holodeck.data.hhmm
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.strList
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloButtonStyle
import space.replicant.holodeck.ui.components.HoloCard
import space.replicant.holodeck.ui.components.HoloCardTone
import space.replicant.holodeck.ui.components.HoloChip
import space.replicant.holodeck.ui.components.HoloPill
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.components.HoloTextField
import space.replicant.holodeck.ui.theme.BodyText
import space.replicant.holodeck.ui.theme.CardBg
import space.replicant.holodeck.ui.theme.DeepBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.CommsSubTab
import space.replicant.holodeck.viewmodel.HoloUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommsScreen(
    state: HoloUiState,
    onSubTabChange: (CommsSubTab) -> Unit,
    onFeedCatChange: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onSearchCrew: (String) -> Unit,
    onAddFriend: (name: String, code: String, lastLoc: String?, isNpc: Boolean) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onRefreshFriend: (String) -> Unit,
    onMessageFriend: (String) -> Unit,
    onRouteToStar: (String) -> Unit,
    onEditProfile: () -> Unit,
    onSelectChannel: (String) -> Unit,
    onSubscribeChannel: (String) -> Unit,
    onSendBobnet: (channel: String, text: String, onSent: () -> Unit) -> Unit,
    onClearDraft: () -> Unit,
    onToggleNpcs: (Boolean) -> Unit,
    onToggleAllChannels: (Boolean) -> Unit,
    onBrowseChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(VoidBg.copy(alpha = 0.86f), DeepBg.copy(alpha = 0.96f)))
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("COMMS", style = MaterialTheme.typography.headlineMedium.copy(color = HoloCyan))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (state.isLive) HoloOk else HoloBad)
                )
                Text(
                    text = if (state.isLive) "LIVE" else "OFFLINE",
                    style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CommsSubTab.entries.forEach { tab ->
                val label = if (tab == CommsSubTab.INBOX && state.unreadCount > 0) {
                    "${tab.label} · ${state.unreadCount}"
                } else tab.label
                HoloChip(
                    label = label,
                    selected = state.commsTab == tab,
                    onClick = { onSubTabChange(tab) },
                    testTag = "comms_tab_${tab.name.lowercase()}"
                )
            }
        }

        when (state.commsTab) {
            CommsSubTab.FEED -> FeedBody(state, onFeedCatChange)
            CommsSubTab.INBOX -> InboxBody(state, onMarkAllRead, onMarkRead)
            CommsSubTab.CREW -> CrewBody(
                state = state,
                onSearchCrew = onSearchCrew,
                onAddFriend = onAddFriend,
                onRemoveFriend = onRemoveFriend,
                onRefreshFriend = onRefreshFriend,
                onMessageFriend = onMessageFriend,
                onRouteToStar = onRouteToStar,
                onEditProfile = onEditProfile
            )
            CommsSubTab.BOBNET -> BobnetBody(
                state = state,
                onSelectChannel = onSelectChannel,
                onSubscribeChannel = onSubscribeChannel,
                onSendBobnet = onSendBobnet,
                onClearDraft = onClearDraft,
                onToggleNpcs = onToggleNpcs,
                onToggleAllChannels = onToggleAllChannels,
                onBrowseChannels = onBrowseChannels
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedBody(state: HoloUiState, onFeedCatChange: (String) -> Unit) {
    val cats = state.events.mapNotNull { it.str("category") ?: it.str("event")?.substringBefore(".") }.distinct()
    val filtered = state.events
        .filter { state.feedCat == "all" || (it.str("category") ?: it.str("event")?.substringBefore(".")) == state.feedCat }
        .takeLast(150)
        .reversed()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HoloChip("All", state.feedCat == "all", { onFeedCatChange("all") })
                cats.forEach { c ->
                    HoloChip(c, state.feedCat == c, { onFeedCatChange(c) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyCard("No events yet. Everything your devices do shows up here live.") }
        } else {
            items(filtered, key = { it.str("id") ?: it.hashCode() }) { ev ->
                val cat = ev.str("category") ?: ev.str("event")?.substringBefore(".") ?: ""
                val loc = ev.str("location")
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = hhmm(ev.str("created_at")),
                            style = MaterialTheme.typography.bodySmall.copy(color = MuteText),
                            modifier = Modifier.width(46.dp)
                        )
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .heightIn(min = 34.dp)
                                    .background(eventCategoryColor(cat))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (ev.str("event") ?: "").uppercase() + if (!loc.isNullOrBlank()) " · $loc" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MuteText, fontSize = 9.sp)
                                )
                                Text(
                                    text = describeEvent(ev),
                                    style = MaterialTheme.typography.bodyMedium.copy(color = InkText)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = LineColor.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
private fun InboxBody(
    state: HoloUiState,
    onMarkAllRead: () -> Unit,
    onMarkRead: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when {
            state.inboxLoading -> item { EmptyCard("Loading inbox…", loading = true) }
            state.inboxError != null -> item { EmptyCard(state.inboxError) }
            else -> {
                item {
                    HoloButton("MARK ALL READ", onMarkAllRead, small = true, testTag = "inbox_mark_all_read")
                }
                if (state.inboxMessages.isEmpty()) {
                    item { EmptyCard("Inbox empty.") }
                } else {
                    items(state.inboxMessages, key = { it.str("id") ?: it.hashCode() }) { m ->
                        val unread = m.boolVal("is_read") != true
                        val idLong = m.str("id")?.toLongOrNull()
                        HoloCard(tone = if (unread) HoloCardTone.DANGER else HoloCardTone.DEFAULT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${m.str("category") ?: ""} · ${m.str("subcategory") ?: m.str("message_type") ?: ""}".uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                                )
                                Text(
                                    text = agoText(m.str("created_at"), state.nowMs),
                                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                )
                            }
                            Text(m.str("title") ?: "", style = MaterialTheme.typography.titleMedium)
                            Text(m.str("body") ?: "", style = MaterialTheme.typography.bodyMedium.copy(color = BodyText))
                            if (unread && idLong != null) {
                                HoloButton("MARK READ", { onMarkRead(idLong) }, small = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrewBody(
    state: HoloUiState,
    onSearchCrew: (String) -> Unit,
    onAddFriend: (String, String, String?, Boolean) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onRefreshFriend: (String) -> Unit,
    onMessageFriend: (String) -> Unit,
    onRouteToStar: (String) -> Unit,
    onEditProfile: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val othersInSys = state.system?.obj("replicants")?.entries
        ?.mapNotNull { (n, v) -> (v as? JsonObject)?.let { n to it } }
        ?.filter { (_, r) -> r.str("replicant_code") != state.code }
        .orEmpty()
    val mpArrivals = state.events.filter { it.str("event")?.startsWith("multiplayer.") == true }.takeLast(10).reversed()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloCard(tone = HoloCardTone.CYAN) {
                Text("FIND A PLAYER", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoloTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "search by replicant name",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearchCrew(query) }),
                        testTag = "crew_search_input"
                    )
                    HoloButton(
                        text = "SEARCH",
                        onClick = { onSearchCrew(query) },
                        style = HoloButtonStyle.HOT,
                        busy = state.crewSearchLoading,
                        testTag = "crew_search_button"
                    )
                }
                state.crewSearchError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.copy(color = HoloBad))
                }
                state.crewSearchResults?.let { results ->
                    if (results.isEmpty()) {
                        Text("No replicants match \"$query\".", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    } else {
                        results.forEach { r ->
                            val rCode = r.str("replicant_code") ?: ""
                            val rName = r.str("name") ?: ""
                            val isNpc = r.boolVal("is_npc") == true
                            val lastLoc = r.str("last_location")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rName + if (isNpc) " [NPC]" else "", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "$rCode · ${lastLoc ?: "location unknown"}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                                    )
                                }
                                when {
                                    rCode == state.code -> HoloPill("you", HoloAmber)
                                    state.friends.any { it.replicantCode == rCode } -> HoloPill("added", HoloOk)
                                    else -> HoloButton(
                                        text = "ADD",
                                        onClick = { onAddFriend(rName, rCode, lastLoc, isNpc) },
                                        style = HoloButtonStyle.HOT,
                                        small = true
                                    )
                                }
                            }
                            HorizontalDivider(color = LineColor.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }

        item { HoloSectionHeader("Your crew · ${state.friends.size}") }
        if (state.friends.isEmpty()) {
            item {
                EmptyCard("Search for your friend's replicant name and add them. You'll see where they were last seen, their public profile, and a route to their star when it's within range.")
            }
        } else {
            items(state.friends, key = { it.replicantCode }) { f ->
                val here = state.isReplicantInSystem(f.replicantCode)
                val dist = state.starDistance(f.lastLocation)
                HoloCard(tone = if (here) HoloCardTone.AMBER else HoloCardTone.DEFAULT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.titleMedium)
                            val checkedStr = if (!f.checked.isNullOrBlank()) " · checked ${agoText(f.checked, state.nowMs)}" else ""
                            Text(
                                "${f.replicantCode} · last seen ${f.lastLocation ?: "unknown"}$checkedStr",
                                style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                            )
                        }
                        when {
                            here -> HoloPill("in your system", HoloAmber)
                            f.isNpc -> HoloPill("NPC")
                            else -> HoloPill("crew", HoloMagenta)
                        }
                    }
                    f.profile?.let { prof ->
                        val summary = listOfNotNull(prof.pronouns?.takeIf { it.isNotBlank() }, prof.description?.takeIf { it.isNotBlank() })
                            .joinToString(" · ")
                            .ifEmpty { "No public profile yet." }
                        Text(summary, style = MaterialTheme.typography.bodyMedium.copy(color = MuteText))
                        if (!prof.plan.isNullOrBlank()) Text("Plan: ${prof.plan}", style = MaterialTheme.typography.bodyMedium.copy(color = BodyText))
                        if (!prof.project.isNullOrBlank()) Text("Project: ${prof.project}", style = MaterialTheme.typography.bodyMedium.copy(color = BodyText))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HoloButton("REFRESH", { onRefreshFriend(f.replicantCode) }, small = true)
                        HoloButton("MESSAGE", { onMessageFriend(f.name) }, small = true)
                        if (dist != null && !f.lastLocation.isNullOrBlank()) {
                            HoloButton("ROUTE · $dist", { onRouteToStar(f.lastLocation) }, style = HoloButtonStyle.HOT, small = true)
                        }
                        HoloButton("REMOVE", { onRemoveFriend(f.replicantCode) }, style = HoloButtonStyle.DANGER, small = true)
                    }
                }
            }
        }

        item { HoloSectionHeader("In your system now") }
        if (othersInSys.isEmpty()) {
            item {
                EmptyCard("No other players in ${state.star ?: "this system"}. Starter systems are private; players meet up after the final tutorial sends you to SOL.")
            }
        } else {
            items(othersInSys, key = { it.second.str("replicant_code") ?: it.first }) { (name, r) ->
                val rc = r.str("replicant_code") ?: ""
                HoloCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${r.str("location") ?: ""} · ${agoText(r.str("last_active"), state.nowMs)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                            )
                        }
                        HoloButton("ADD", { onAddFriend(name, rc, state.star, false) }, small = true)
                    }
                }
            }
        }

        if (mpArrivals.isNotEmpty()) {
            item { HoloSectionHeader("Recent arrivals") }
            items(mpArrivals, key = { "mp_${it.str("id") ?: it.hashCode()}" }) { ev ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(hhmm(ev.str("created_at")), style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                    Text(describeEvent(ev), style = MaterialTheme.typography.bodyMedium.copy(color = InkText))
                }
            }
        }

        item { HoloSectionHeader("Your public profile") }
        item {
            HoloCard(onClick = onEditProfile) {
                Text("Edit how other players see you", style = MaterialTheme.typography.titleMedium)
                Text("description, plan, project, pronouns", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BobnetBody(
    state: HoloUiState,
    onSelectChannel: (String) -> Unit,
    onSubscribeChannel: (String) -> Unit,
    onSendBobnet: (String, String, () -> Unit) -> Unit,
    onClearDraft: () -> Unit,
    onToggleNpcs: (Boolean) -> Unit,
    onToggleAllChannels: (Boolean) -> Unit,
    onBrowseChannels: () -> Unit
) {
    val relays = state.activeRelays()
    val subs = state.me?.strList("bobnet_channels").orEmpty()
    var addChan by rememberSaveable { mutableStateOf("") }
    var targetChan by rememberSaveable(state.chatChannel) { mutableStateOf(state.chatChannel) }
    var msgText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.chatDraft) {
        if (state.chatDraft.isNotBlank()) {
            msgText = state.chatDraft
            onClearDraft()
        }
    }

    val liveBobnet = state.events.filter { it.str("event") == "bobnet.new" }.takeLast(20).reversed()
    val filteredRelayMsgs = state.bobnetMessages.filter { m ->
        state.bobnetShowAllChannels || state.chatChannel.isBlank() || m.str("channel") == state.chatChannel
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (relays.isEmpty()) {
            val safeName = (state.rep?.str("name") ?: "crew").lowercase().replace(Regex("[^a-z0-9]"), "")
            item {
                HoloCard(tone = HoloCardTone.AMBER) {
                    Text("BobNet offline", style = MaterialTheme.typography.titleMedium.copy(color = HoloAmber))
                    Text(
                        "BobNet is the galaxy-wide chat. It rides on the FTL relay network, so you need an active FTL relay (activated at an L4/L5 Lagrange point) or a system hub in your current system. Until then you can't send or read chat, but you can set up your channels below so you're ready.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = BodyText)
                    )
                    Text(
                        "Tip: agree on a private channel name with your friend, e.g. #$safeName-crew. Sending to a channel auto-subscribes you.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText)
                    )
                }
            }
        }

        item {
            HoloCard {
                Text("SUBSCRIBED CHANNELS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subs.forEach { ch ->
                        HoloChip(ch, ch == state.chatChannel, { onSelectChannel(ch) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoloTextField(
                        value = addChan,
                        onValueChange = { addChan = it },
                        placeholder = "#new-channel",
                        modifier = Modifier.weight(1f)
                    )
                    HoloButton(
                        text = "SUBSCRIBE",
                        onClick = {
                            onSubscribeChannel(addChan)
                            addChan = ""
                        },
                        small = true
                    )
                }
            }
        }

        item {
            HoloCard(tone = HoloCardTone.CYAN) {
                HoloTextField(
                    value = targetChan,
                    onValueChange = { targetChan = it },
                    placeholder = "#general",
                    modifier = Modifier.fillMaxWidth(0.55f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoloTextField(
                        value = msgText,
                        onValueChange = { if (it.length <= 500) msgText = it },
                        placeholder = if (relays.isNotEmpty()) "message" else "needs an active relay",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (relays.isNotEmpty()) onSendBobnet(targetChan, msgText) { msgText = "" }
                        }),
                        testTag = "bobnet_message_input"
                    )
                    HoloButton(
                        text = "SEND",
                        onClick = { onSendBobnet(targetChan, msgText) { msgText = "" } },
                        style = HoloButtonStyle.HOT,
                        enabled = relays.isNotEmpty() && msgText.isNotBlank(),
                        testTag = "bobnet_send_button"
                    )
                }
            }
        }

        if (relays.isNotEmpty()) {
            val r0 = relays.first()
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "VIA ${r0.str("device_code") ?: ""} · ${r0.str("location") ?: ""}",
                        style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.bobnetIncludeNpcs,
                            onCheckedChange = onToggleNpcs,
                            colors = CheckboxDefaults.colors(checkedColor = HoloCyan, uncheckedColor = MuteText)
                        )
                        Text("NPCS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.bobnetShowAllChannels,
                        onCheckedChange = onToggleAllChannels,
                        colors = CheckboxDefaults.colors(checkedColor = HoloCyan, uncheckedColor = MuteText)
                    )
                    Text("SHOW ALL CHANNELS", style = MaterialTheme.typography.labelSmall.copy(color = MuteText))
                }
            }
            when {
                state.bobnetLoading -> item { EmptyCard("Reading relay log…", loading = true) }
                state.bobnetError != null -> item { EmptyCard(state.bobnetError) }
                filteredRelayMsgs.isEmpty() -> item {
                    Text("No messages on ${state.chatChannel} yet.", style = MaterialTheme.typography.bodySmall.copy(color = MuteText))
                }
                else -> items(filteredRelayMsgs) { m ->
                    val isMe = m.str("replicant_code") == state.code
                    ChatBubble(
                        sender = m.str("replicant_name") ?: "",
                        meta = "${m.str("channel") ?: ""} · ${m.str("current_star") ?: ""} · ${hhmm(m.str("time"))}",
                        text = m.str("message") ?: "",
                        accent = if (isMe) HoloAmber else HoloCyan
                    )
                }
            }
            item {
                HoloButton("BROWSE ALL CHANNELS", onBrowseChannels, small = true)
            }
        }

        if (liveBobnet.isNotEmpty()) {
            item { HoloSectionHeader("Live") }
            items(liveBobnet, key = { "live_${it.str("id") ?: it.hashCode()}" }) { ev ->
                val p = ev.obj("payload") ?: JsonObject(emptyMap())
                ChatBubble(
                    sender = p.str("replicant_name") ?: "",
                    meta = "${p.str("channel") ?: ""} · ${p.str("current_star") ?: ""} · ${hhmm(ev.str("created_at"))}",
                    text = p.str("message") ?: "",
                    accent = HoloCyan
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(sender: String, meta: String, text: String, accent: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .heightIn(min = 44.dp)
                .background(accent)
        )
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sender, style = MaterialTheme.typography.labelMedium.copy(color = InkText, fontWeight = FontWeight.Bold))
                Text(meta, style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 10.sp))
            }
            Text(text, style = MaterialTheme.typography.bodyMedium.copy(color = InkText))
        }
    }
}
