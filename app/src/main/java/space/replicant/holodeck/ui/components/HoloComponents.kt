package space.replicant.holodeck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import space.replicant.holodeck.data.ResourceType
import space.replicant.holodeck.data.ToastItem
import space.replicant.holodeck.data.clockText
import space.replicant.holodeck.data.deviceOperationalPercent
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.fmtDur
import space.replicant.holodeck.data.prettyJson
import space.replicant.holodeck.data.statusAccentColor
import space.replicant.holodeck.data.str
import space.replicant.holodeck.data.titleCase
import space.replicant.holodeck.ui.theme.CardBg
import space.replicant.holodeck.ui.theme.GlassBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloButtonShape
import space.replicant.holodeck.ui.theme.HoloCutShape
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloCyanLight
import space.replicant.holodeck.ui.theme.HoloMagenta
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.HoloPeriwinkle
import space.replicant.holodeck.ui.theme.InkText
import space.replicant.holodeck.ui.theme.InputBg
import space.replicant.holodeck.ui.theme.JetBrainsMonoFamily
import space.replicant.holodeck.ui.theme.JsonText
import space.replicant.holodeck.ui.theme.LineBright
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.PanelBg
import space.replicant.holodeck.ui.theme.ResSilicates
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState
import java.text.NumberFormat
import kotlin.math.max

enum class HoloCardTone { DEFAULT, CYAN, AMBER, DANGER }
enum class HoloButtonStyle { DEFAULT, HOT, DANGER }

@Composable
fun HoloCard(
    modifier: Modifier = Modifier,
    tone: HoloCardTone = HoloCardTone.DEFAULT,
    cut: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderCol = when (tone) {
        HoloCardTone.DEFAULT -> LineColor
        HoloCardTone.CYAN -> HoloCyan.copy(alpha = 0.55f)
        HoloCardTone.AMBER -> HoloAmber
        HoloCardTone.DANGER -> HoloBad
    }
    val shape = if (cut) HoloCutShape else MaterialTheme.shapes.extraSmall
    val baseMod = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(CardBg)
        .border(1.dp, borderCol, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(12.dp)
    Column(
        modifier = baseMod,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun HoloButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HoloButtonStyle = HoloButtonStyle.DEFAULT,
    small: Boolean = false,
    enabled: Boolean = true,
    busy: Boolean = false,
    testTag: String? = null
) {
    val mod = modifier
        .let { if (testTag != null) it.testTag(testTag) else it }
        .heightIn(min = if (small) 38.dp else 48.dp)

    val bgBrush = when (style) {
        HoloButtonStyle.HOT -> Brush.horizontalGradient(listOf(HoloCyan, HoloCyanLight))
        HoloButtonStyle.DANGER -> Brush.horizontalGradient(listOf(HoloBad.copy(alpha = 0.1f), HoloBad.copy(alpha = 0.1f)))
        HoloButtonStyle.DEFAULT -> Brush.horizontalGradient(listOf(HoloCyan.copy(alpha = 0.1f), HoloCyan.copy(alpha = 0.1f)))
    }
    val border = when (style) {
        HoloButtonStyle.HOT -> null
        HoloButtonStyle.DANGER -> BorderStroke(1.dp, HoloBad)
        HoloButtonStyle.DEFAULT -> BorderStroke(1.dp, LineColor)
    }
    val textColor = when (style) {
        HoloButtonStyle.HOT -> VoidBg
        HoloButtonStyle.DANGER -> HoloBad
        HoloButtonStyle.DEFAULT -> InkText
    }
    val alpha = if (enabled && !busy) 1f else 0.42f

    Box(
        modifier = mod
            .clip(HoloButtonShape)
            .background(bgBrush, alpha = alpha)
            .let { if (border != null) it.border(border, HoloButtonShape) else it }
            .clickable(enabled = enabled && !busy, onClick = onClick)
            .padding(
                horizontal = if (small) 11.dp else 14.dp,
                vertical = if (small) 7.dp else 10.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = textColor
            )
        } else {
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (small) 11.sp else 12.sp,
                    color = textColor.copy(alpha = alpha)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HoloPill(
    text: String,
    color: Color = MuteText,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .border(1.dp, color.copy(alpha = 0.5f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                letterSpacing = 0.8.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HoloChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = HoloCyan,
    testTag: String? = null
) {
    val bg = if (selected) accentColor else InputBg
    val fg = if (selected) VoidBg else MuteText
    val borderCol = if (selected) accentColor else LineColor
    Box(
        modifier = modifier
            .let { if (testTag != null) it.testTag(testTag) else it }
            .heightIn(min = 38.dp)
            .background(bg)
            .border(1.dp, borderCol)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = fg,
                letterSpacing = 0.5.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun HoloSectionHeader(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = HoloCyan,
                letterSpacing = 1.6.sp
            )
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = LineColor
        )
    }
}

@Composable
fun HoloTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String? = null,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
    testTag: String? = null
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it },
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = MuteText.copy(alpha = 0.65f))
                )
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                color = InkText,
                fontFamily = JetBrainsMonoFamily
            ),
            singleLine = singleLine,
            minLines = minLines,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = InputBg,
                unfocusedContainerColor = InputBg,
                focusedBorderColor = HoloCyan,
                unfocusedBorderColor = LineColor,
                cursorColor = HoloCyan,
                focusedTextColor = InkText,
                unfocusedTextColor = InkText
            )
        )
    }
}

@Composable
fun HoloProgressBar(
    progress: Float,
    color: Color = HoloCyan,
    height: Dp = 4.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .background(color)
        )
    }
}

@Composable
fun HoloKeyValue(obj: JsonObject?, keys: List<String>) {
    if (obj == null) return
    val rows = keys.mapNotNull { k ->
        val el = obj[k] ?: return@mapNotNull null
        if (el is JsonNull) return@mapNotNull null
        val str = if (el is JsonPrimitive) el.content else el.toString()
        if (str.isBlank()) return@mapNotNull null
        titleCase(k) to str
    }
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = k,
                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 12.sp),
                    modifier = Modifier.padding(end = 12.dp)
                )
                Text(
                    text = v,
                    style = MaterialTheme.typography.bodySmall.copy(color = InkText, fontSize = 12.sp),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
fun ResourceBars(items: Map<String, Int>, maxVal: Int? = null) {
    val vals = ResourceType.entries.map { it to (items[it.key] ?: 0) }
    val top = maxVal ?: max(1, vals.maxOf { it.second })
    val fmt = NumberFormat.getIntegerInstance()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        vals.forEach { (res, amount) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = titleCase(res.key),
                    style = MaterialTheme.typography.bodySmall.copy(color = res.color, fontSize = 11.sp),
                    modifier = Modifier.width(78.dp),
                    maxLines = 1
                )
                HoloProgressBar(
                    progress = amount.toFloat() / top.toFloat(),
                    color = res.color,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = fmt.format(amount),
                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 11.sp),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(52.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BandBars(resourcesObj: JsonObject?) {
    if (resourcesObj == null) return
    val levels = mapOf("scarce" to 0.12f, "low" to 0.28f, "moderate" to 0.55f, "high" to 0.80f, "rich" to 1.0f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ResourceType.entries.forEach { res ->
            val band = resourcesObj.str(res.key) ?: return@forEach
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = titleCase(res.key),
                    style = MaterialTheme.typography.bodySmall.copy(color = res.color, fontSize = 11.sp),
                    modifier = Modifier.width(78.dp)
                )
                HoloProgressBar(
                    progress = levels[band.lowercase()] ?: 0.4f,
                    color = res.color,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = band,
                    style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 11.sp),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(62.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CostChips(resources: Map<String, Int>, inventory: Map<String, Int>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        resources.forEach { (res, need) ->
            val ok = (inventory[res] ?: 0) >= need
            val color = if (ok) HoloOk else HoloBad
            Box(
                modifier = Modifier
                    .border(1.dp, color.copy(alpha = 0.45f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${ResourceType.abbrFor(res)} $need",
                    style = MaterialTheme.typography.labelSmall.copy(color = color)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResourcePicker(
    selected: String?,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { res ->
            HoloChip(
                label = titleCase(res.key),
                selected = selected == res.key,
                onClick = { onSelect(res.key) },
                accentColor = res.color,
                testTag = "res_chip_${res.key}"
            )
        }
    }
}

@Composable
fun DeviceIcon(deviceType: String?, modifier: Modifier = Modifier.size(22.dp)) {
    val t = deviceType?.lowercase() ?: ""
    val col = when {
        t.contains("vessel") -> HoloAmber
        t.contains("mining") || t.contains("rig") -> HoloCyan
        t.contains("survey") || t.contains("sensor") || t.contains("observ") -> ResSilicates
        t.contains("relay") || t.contains("beacon") || t.contains("hub") || t.contains("slingshot") -> HoloMagenta
        t.contains("transport") || t.contains("cargo") || t.contains("haul") -> HoloOk
        else -> HoloPeriwinkle
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        when {
            t.contains("vessel") -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.8f, h * 0.8f)
                    lineTo(w * 0.5f, h * 0.6f)
                    lineTo(w * 0.2f, h * 0.8f)
                    close()
                }
                drawPath(p, col, style = stroke)
            }
            t.contains("mining") || t.contains("rig") -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.85f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.9f)
                    lineTo(w * 0.15f, h * 0.5f)
                    close()
                }
                drawPath(p, col, style = stroke)
            }
            t.contains("survey") || t.contains("sensor") || t.contains("observ") -> {
                drawOval(col, topLeft = Offset(w * 0.1f, h * 0.28f), size = androidx.compose.ui.geometry.Size(w * 0.8f, h * 0.44f), style = stroke)
                drawCircle(col, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
            }
            t.contains("relay") || t.contains("beacon") -> {
                drawLine(col, Offset(w * 0.5f, h * 0.9f), Offset(w * 0.5f, h * 0.45f), strokeWidth = sw)
                drawCircle(col, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.42f))
                drawCircle(col.copy(alpha = 0.65f), radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.42f), style = stroke)
            }
            t.contains("slingshot") -> {
                drawCircle(col, radius = w * 0.36f, style = stroke)
                drawCircle(col, radius = w * 0.16f, style = stroke)
            }
            t.contains("matrix") -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.85f, h * 0.3f)
                    lineTo(w * 0.85f, h * 0.7f)
                    lineTo(w * 0.5f, h * 0.9f)
                    lineTo(w * 0.15f, h * 0.7f)
                    lineTo(w * 0.15f, h * 0.3f)
                    close()
                }
                drawPath(p, col, style = stroke)
            }
            else -> {
                drawRect(col, topLeft = Offset(w * 0.2f, h * 0.2f), size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.6f), style = stroke)
            }
        }
    }
}

@Composable
fun DeviceRow(
    device: JsonObject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    val code = device.str("device_code") ?: ""
    val devType = device.str("device_type") ?: "device"
    val status = device.str("status") ?: ""
    val stowed = device.str("stowed_in_device_code")
    val loc = device.str("location")
    val sc = statusAccentColor(status)
    val cap = deviceOperationalPercent(device)

    HoloCard(
        modifier = modifier.testTag("device_row_$code"),
        onClick = if (busy) null else onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceIcon(devType)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleCase(devType),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = code + when {
                            !stowed.isNullOrBlank() -> " · stowed"
                            !loc.isNullOrBlank() -> " · $loc"
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = MuteText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = HoloCyan)
            } else {
                HoloPill(text = status, color = sc)
            }
        }
        if (cap != null) {
            HoloProgressBar(
                progress = (cap / 100.0).toFloat(),
                color = if (cap < 40.0) HoloBad else HoloOk.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun EmptyCard(text: String, loading: Boolean = false, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, LineColor.copy(alpha = 0.7f))
            .background(CardBg.copy(alpha = 0.35f))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = HoloCyan)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(color = MuteText)
        )
    }
}

@Composable
fun JsonCodeBlock(element: JsonElement?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(InputBg)
            .border(1.dp, LineColor)
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    ) {
        Text(
            text = prettyJson(element),
            style = MaterialTheme.typography.bodySmall.copy(
                color = JsonText,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        )
    }
}

@Composable
fun EtaSummaryText(state: HoloUiState, bp: JsonObject, loc: String?) {
    val a = state.affordEta(bp, loc)
    val printSec = bp.doubleVal("print_time") ?: 0.0
    val free = state.printerFreeAt(state.vessel())
    val startAt = max(state.nowMs + (a.secs * 1000.0).toLong(), free)
    val readyAt = startAt + (printSec * 1000.0).toLong()

    val annotated = buildAnnotatedString {
        append("⏱ Print ")
        withStyle(SpanStyle(color = InkText, fontWeight = FontWeight.SemiBold)) {
            append(fmtDur(printSec))
        }
        if (a.missing.isNotEmpty()) {
            append(" · ")
            withStyle(SpanStyle(color = HoloBad)) {
                append("nothing is mining ${a.missing.joinToString(", ")}")
            }
        } else {
            append(" · ")
            if (a.ready) {
                withStyle(SpanStyle(color = HoloOk, fontWeight = FontWeight.SemiBold)) {
                    append("affordable now")
                }
            } else {
                append("afford in ")
                withStyle(SpanStyle(color = InkText, fontWeight = FontWeight.SemiBold)) {
                    append("~${fmtDur(a.secs)}")
                }
            }
            if (free > state.nowMs + 1000L) {
                append(" · printer busy until ")
                withStyle(SpanStyle(color = InkText, fontWeight = FontWeight.SemiBold)) {
                    append(clockText(free))
                }
            }
            append(" · ready ~")
            withStyle(SpanStyle(color = InkText, fontWeight = FontWeight.SemiBold)) {
                append(clockText(readyAt))
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodySmall.copy(color = MuteText, fontSize = 11.sp, lineHeight = 17.sp)
    )
}

@Composable
fun ToastOverlay(
    toasts: List<ToastItem>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (toasts.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        toasts.forEach { t ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg)
                    .border(1.dp, LineBright)
                    .clickable { onDismiss(t.id) }
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .heightIn(min = 44.dp)
                        .background(t.color)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    if (t.kicker.isNotBlank()) {
                        Text(
                            text = t.kicker.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = MuteText)
                        )
                    }
                    Text(
                        text = t.text,
                        style = MaterialTheme.typography.bodyMedium.copy(color = InkText)
                    )
                }
            }
        }
    }
}
