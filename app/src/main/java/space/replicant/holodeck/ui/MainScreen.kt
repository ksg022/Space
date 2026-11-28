package space.replicant.holodeck.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import space.replicant.holodeck.R
import space.replicant.holodeck.data.MainTab
import space.replicant.holodeck.ui.components.ToastOverlay
import space.replicant.holodeck.ui.map.ActiveTimerBar
import space.replicant.holodeck.ui.map.DeckPanel
import space.replicant.holodeck.ui.map.HudTopBar
import space.replicant.holodeck.ui.map.MapViewportState
import space.replicant.holodeck.ui.map.MapZoomControls
import space.replicant.holodeck.ui.map.ObjectiveCard
import space.replicant.holodeck.ui.map.StarfieldCanvas
import space.replicant.holodeck.ui.map.SystemMapCanvas
import space.replicant.holodeck.ui.screens.CommsScreen
import space.replicant.holodeck.ui.screens.FleetScreen
import space.replicant.holodeck.ui.screens.ForgeScreen
import space.replicant.holodeck.ui.screens.MoreScreen
import space.replicant.holodeck.ui.screens.SetupScreen
import space.replicant.holodeck.ui.sheets.HoloSheetHost
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.PanelBg
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState
import space.replicant.holodeck.viewmodel.HoloViewModel

private data class NavItemSpec(
    val tab: MainTab,
    val labelRes: Int,
    val icon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(MainTab.MAP, R.string.nav_map, Icons.Outlined.Public),
    NavItemSpec(MainTab.FLEET, R.string.nav_fleet, Icons.Outlined.RocketLaunch),
    NavItemSpec(MainTab.FORGE, R.string.nav_forge, Icons.Outlined.Build),
    NavItemSpec(MainTab.COMMS, R.string.nav_comms, Icons.Outlined.ChatBubbleOutline),
    NavItemSpec(MainTab.MORE, R.string.nav_more, Icons.Outlined.GridView)
)

@Composable
fun MainScreen(vm: HoloViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()

    if (!state.initialized) {
        Box(modifier = Modifier.fillMaxSize().background(VoidBg))
        return
    }

    if (!state.isAuthenticated) {
        Box(modifier = Modifier.fillMaxSize().background(VoidBg)) {
            StarfieldCanvas(animate = true)
            SetupScreen(
                connecting = state.connecting,
                message = state.setupMessage,
                onConnect = { vm.connectWithKey(it) }
            )
            ToastOverlay(
                toasts = state.toasts,
                onDismiss = { vm.dismissToast(it) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
        return
    }

    val viewport = remember { MapViewportState() }

    BackHandler(enabled = state.currentTab != MainTab.MAP && state.moreScreen == null && state.sheet == null) {
        vm.selectTab(MainTab.MAP)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        val useRail = maxWidth >= 600.dp

        StarfieldCanvas(animate = state.currentTab == MainTab.MAP)

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                HoloNavRail(
                    currentTab = state.currentTab,
                    commsBadge = state.newCommsCount,
                    onSelect = { vm.selectTab(it) }
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MainContentArea(state = state, vm = vm, viewport = viewport)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    MainContentArea(state = state, vm = vm, viewport = viewport)
                }
                HoloBottomBar(
                    currentTab = state.currentTab,
                    commsBadge = state.newCommsCount,
                    onSelect = { vm.selectTab(it) }
                )
            }
        }

        ToastOverlay(
            toasts = state.toasts,
            onDismiss = { vm.dismissToast(it) },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )

        HoloSheetHost(state = state, vm = vm)
    }
}

@Composable
private fun MainContentArea(
    state: HoloUiState,
    vm: HoloViewModel,
    viewport: MapViewportState
) {
    val isMap = state.currentTab == MainTab.MAP

    // Keep system map mounted behind tabs for smooth instant return
    SystemMapCanvas(
        state = state,
        viewport = viewport,
        isVisible = isMap,
        onTapLocation = { vm.openLocation(it) },
        onTapVessel = { vm.openVessel() }
    )

    if (isMap) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle top gradient for HUD readability
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(VoidBg.copy(alpha = 0.88f), Color.Transparent))
                    )
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HudTopBar(
                    state = state,
                    onCenterMap = { vm.triggerCenterMap() },
                    onOpenInbox = { vm.openInbox() }
                )
                ObjectiveCard(
                    state = state,
                    onClick = { vm.openMissionsFromHud() }
                )
                ActiveTimerBar(
                    state = state,
                    onClick = { vm.openQueueFromHud() }
                )
            }

            MapZoomControls(
                onZoomIn = { viewport.zoom(0.75f) },
                onZoomOut = { viewport.zoom(1.33f) },
                onCenterVessel = { vm.triggerCenterMap() },
                modifier = Modifier.align(Alignment.CenterEnd)
            )

            DeckPanel(
                state = state,
                onPickTarget = { vm.openPickForgeTarget() },
                onPrint = { vm.doPrint(it) },
                onToggleOpen = { vm.toggleDeckOpen() },
                onOpenDevice = { vm.openDevice(it) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    } else {
        val padMod = Modifier
            .fillMaxSize()
            .statusBarsPadding()

        when (state.currentTab) {
            MainTab.FLEET -> FleetScreen(
                state = state,
                onFilterChange = { vm.setFleetFilter(it) },
                onRefresh = { vm.refreshCore() },
                onOpenDevice = { vm.openDevice(it) },
                modifier = padMod
            )

            MainTab.FORGE -> ForgeScreen(
                state = state,
                onSubTabChange = { vm.setForgeTab(it) },
                onPrint = { vm.doPrint(it) },
                onTrackOnMap = { vm.selectForgeTarget(it, switchToMap = true) },
                onBlueprintInfo = { vm.openBlueprintInfo(it) },
                onCancelPrint = { vm.cancelPrint(it) },
                onOpenDevice = { vm.openDevice(it) },
                modifier = padMod
            )

            MainTab.COMMS -> CommsScreen(
                state = state,
                onSubTabChange = { vm.setCommsTab(it) },
                onFeedCatChange = { vm.setFeedCat(it) },
                onMarkAllRead = { vm.markAllMessagesRead() },
                onMarkRead = { vm.markMessageRead(it) },
                onSearchCrew = { vm.searchCrew(it) },
                onAddFriend = { name, code, loc, isNpc -> vm.addFriend(name, code, loc, isNpc) },
                onRemoveFriend = { vm.removeFriend(it) },
                onRefreshFriend = { vm.refreshFriend(it) },
                onMessageFriend = { vm.messageFriend(it) },
                onRouteToStar = { vm.openTravelPreview(it) },
                onEditProfile = { vm.openEditProfile() },
                onSelectChannel = { vm.setChatChannel(it) },
                onSubscribeChannel = { vm.subscribeChannel(it) },
                onSendBobnet = { ch, txt, onSent -> vm.sendBobnetMessage(ch, txt, onSent) },
                onClearDraft = { vm.clearChatDraft() },
                onToggleNpcs = { vm.toggleBobnetNpcs(it) },
                onToggleAllChannels = { vm.toggleBobnetAllChannels(it) },
                onBrowseChannels = { vm.openBobnetChannels() },
                modifier = padMod
            )

            MainTab.MORE -> MoreScreen(
                state = state,
                onSelectSubScreen = { vm.openMoreScreen(it) },
                onResolveCivEvent = { loc, des -> vm.resolveCivEvent(loc, des) },
                onOpenStar = { vm.openStarDetail(it) },
                onOpenShop = { code, meta -> vm.openShop(code, meta) },
                onOpenStation = { vm.openStation(it) },
                onOpenBlogPost = { vm.openBlogPost(it) },
                onNewBlogPost = { vm.openNewBlogPost() },
                onSwitchReplicant = { vm.switchReplicant(it) },
                onSaveSettings = { m, d, tz -> vm.saveAccountSettings(m, d, tz) },
                onSendFeedback = { type, body, onSent -> vm.sendFeedback(type, body, onSent) },
                onSaveUpdateUrl = { vm.saveUpdateUrl(it) },
                onForgetApiKey = { vm.forgetApiKey() },
                onRunConsole = { method, path, body -> vm.executeConsoleRequest(method, path, body) },
                modifier = padMod
            )

            MainTab.MAP -> Unit
        }
    }
}

@Composable
private fun HoloBottomBar(
    currentTab: MainTab,
    commsBadge: Int,
    onSelect: (MainTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelBg)
            .border(1.dp, LineColor)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NAV_ITEMS.forEach { item ->
            val selected = currentTab == item.tab
            val badge = if (item.tab == MainTab.COMMS) commsBadge else 0
            NavTabButton(
                spec = item,
                selected = selected,
                badge = badge,
                onClick = { onSelect(item.tab) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HoloNavRail(
    currentTab: MainTab,
    commsBadge: Int,
    onSelect: (MainTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(76.dp)
            .background(PanelBg)
            .border(1.dp, LineColor)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NAV_ITEMS.forEach { item ->
            val selected = currentTab == item.tab
            val badge = if (item.tab == MainTab.COMMS) commsBadge else 0
            NavTabButton(
                spec = item,
                selected = selected,
                badge = badge,
                onClick = { onSelect(item.tab) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NavTabButton(
    spec: NavItemSpec,
    selected: Boolean,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val col = if (selected) HoloCyan else MuteText
    val label = stringResource(spec.labelRes)
    Box(
        modifier = modifier
            .testTag("nav_${spec.tab.route}")
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = label,
                    tint = col,
                    modifier = Modifier.size(22.dp)
                )
                if (badge > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(HoloMagenta)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (badge > 99) "99+" else badge.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = VoidBg,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = col,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            )
        }
    }
}
