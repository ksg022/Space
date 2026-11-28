package space.replicant.holodeck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import space.replicant.holodeck.R
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.components.DeviceRow
import space.replicant.holodeck.ui.components.EmptyCard
import space.replicant.holodeck.ui.components.HoloButton
import space.replicant.holodeck.ui.components.HoloChip
import space.replicant.holodeck.ui.components.HoloSectionHeader
import space.replicant.holodeck.ui.theme.DeepBg
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState

@Composable
fun FleetScreen(
    state: HoloUiState,
    onFilterChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val types = state.devices.mapNotNull { it.str("device_type") }.distinct()
    val filtered = state.devices.filter { state.fleetFilter == "all" || it.str("device_type") == state.fleetFilter }
    val grouped = filtered.groupBy { d ->
        val stowed = d.str("stowed_in_device_code")
        if (!stowed.isNullOrBlank()) "Stowed in $stowed" else d.str("location") ?: "Unknown"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VoidBg.copy(alpha = 0.86f), DeepBg.copy(alpha = 0.96f))
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FLEET",
                style = MaterialTheme.typography.headlineMedium.copy(color = HoloCyan)
            )
            HoloButton(
                text = stringResource(R.string.action_refresh),
                onClick = onRefresh,
                small = true,
                busy = state.isRefreshing,
                testTag = "fleet_refresh_button"
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HoloChip(
                label = "All ${state.devices.size}",
                selected = state.fleetFilter == "all",
                onClick = { onFilterChange("all") },
                testTag = "fleet_filter_all"
            )
            types.forEach { t ->
                val cnt = state.devices.count { it.str("device_type") == t }
                HoloChip(
                    label = "${titleCase(t)} $cnt",
                    selected = state.fleetFilter == t,
                    onClick = { onFilterChange(t) },
                    testTag = "fleet_filter_$t"
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (grouped.isEmpty()) {
                item { EmptyCard(stringResource(R.string.empty_no_devices)) }
            } else {
                grouped.forEach { (groupTitle, devs) ->
                    item(key = "hdr_$groupTitle") {
                        HoloSectionHeader(groupTitle)
                    }
                    items(devs, key = { it.str("device_code") ?: it.hashCode() }) { d ->
                        val code = d.str("device_code") ?: ""
                        DeviceRow(device = d, onClick = { onOpenDevice(code) })
                    }
                }
            }
        }
    }
}
