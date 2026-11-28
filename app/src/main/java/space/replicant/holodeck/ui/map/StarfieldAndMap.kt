package space.replicant.holodeck.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.JsonObject
import space.replicant.holodeck.data.boolVal
import space.replicant.holodeck.data.doubleVal
import space.replicant.holodeck.data.fnvHash
import space.replicant.holodeck.data.intVal
import space.replicant.holodeck.data.obj
import space.replicant.holodeck.data.objList
import space.replicant.holodeck.data.parseIsoMs
import space.replicant.holodeck.data.str
import space.replicant.holodeck.ui.theme.DeepBg
import space.replicant.holodeck.ui.theme.HoloAmber
import space.replicant.holodeck.ui.theme.HoloBad
import space.replicant.holodeck.ui.theme.HoloCyan
import space.replicant.holodeck.ui.theme.HoloOk
import space.replicant.holodeck.ui.theme.HoloPeriwinkle
import space.replicant.holodeck.ui.theme.JetBrainsMonoFamily
import space.replicant.holodeck.ui.theme.LineColor
import space.replicant.holodeck.ui.theme.MoonColor
import space.replicant.holodeck.ui.theme.MuteText
import space.replicant.holodeck.ui.theme.PlanetDwarf
import space.replicant.holodeck.ui.theme.PlanetGas
import space.replicant.holodeck.ui.theme.PlanetIce
import space.replicant.holodeck.ui.theme.PlanetRocky
import space.replicant.holodeck.ui.theme.RadialTopBg
import space.replicant.holodeck.ui.theme.ResSilicates
import space.replicant.holodeck.ui.theme.SunCore
import space.replicant.holodeck.ui.theme.SunHalo
import space.replicant.holodeck.ui.theme.SunMid
import space.replicant.holodeck.ui.theme.VoidBg
import space.replicant.holodeck.viewmodel.HoloUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val KUIPER_R = 214f
private const val OORT_R = 238f

private data class StarDot(
    val x: Float,
    val y: Float,
    val r: Float,
    val phase0: Float,
    val speed: Float,
    val color: Color
)

private fun auR(au: Double): Float = (30.0 + sqrt(max(0.0, au)) * 70.0).toFloat()

private fun bodyAngle(code: String, au: Double, elapsedSec: Float): Double {
    val period = 90.0 * max(au, 0.2).pow(1.5) + 30.0
    return fnvHash(code) * PI * 2.0 + elapsedSec * PI * 2.0 / period
}

private fun planetColor(p: JsonObject): Color {
    if (p.boolVal("in_habitable_zone") == true) return HoloOk
    val t = p.str("type")?.lowercase() ?: ""
    return when {
        t.contains("gas") -> PlanetGas
        t.contains("ice") -> PlanetIce
        t.contains("dwarf") -> PlanetDwarf
        t.contains("super") -> HoloCyan
        else -> PlanetRocky
    }
}

fun computeLocationPosition(
    code: String?,
    sys: JsonObject?,
    fallbackStar: String?,
    elapsedSec: Float
): Offset? {
    if (code.isNullOrBlank() || sys == null) return null
    val star = sys.obj("star")?.str("designation") ?: fallbackStar ?: return null
    if (code == star) return Offset.Zero
    if (!code.startsWith("$star-")) return null
    val rest = code.removePrefix("$star-").split("-")
    when (rest[0]) {
        "BELT" -> {
            val b = sys.obj("asteroid_belt")?.objList("belts")?.find { it.str("designation") == code }
            val r = auR(((b?.doubleVal("inner_radius_au") ?: 2.5) + (b?.doubleVal("outer_radius_au") ?: 3.5)) / 2.0)
            val a = fnvHash(code) * 6.283185
            return Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
        }
        "KUIPER" -> {
            val a = fnvHash(code) * 6.283185
            return Offset((cos(a) * KUIPER_R).toFloat(), (sin(a) * KUIPER_R).toFloat())
        }
        "OORT" -> {
            val a = fnvHash(code) * 6.283185
            return Offset((cos(a) * OORT_R).toFloat(), (sin(a) * OORT_R).toFloat())
        }
        "OBJ" -> {
            val o = sys.objList("system_objects").find { (it.str("designation") ?: it.str("location")) == code }
            val r = o?.doubleVal("orbital_distance_au")?.let { auR(it) } ?: 196f
            val a = fnvHash(code) * 6.283185
            return Offset((cos(a) * r).toFloat(), (sin(a) * r).toFloat())
        }
    }
    val pcode = "$star-${rest[0]}"
    val p = sys.objList("planets").find { it.str("designation") == pcode } ?: return null
    val au = p.doubleVal("orbital_distance_au") ?: 1.0
    val r = auR(au)
    val a = bodyAngle(pcode, au, elapsedSec)
    val px = (cos(a) * r).toFloat()
    val py = (sin(a) * r).toFloat()
    if (rest.size == 1) return Offset(px, py)
    val sub = rest[1]
    if (Regex("^L[1-5]$").matches(sub)) {
        val n = sub[1].digitToInt()
        if (n == 1 || n == 2) {
            val rr = r + if (n == 1) -12f else 12f
            return Offset((cos(a) * rr).toFloat(), (sin(a) * rr).toFloat())
        }
        val da = when (n) {
            3 -> PI
            4 -> PI / 3.0
            else -> -PI / 3.0
        }
        return Offset((cos(a + da) * r).toFloat(), (sin(a + da) * r).toFloat())
    }
    if (sub.all { it.isDigit() }) {
        val m = sub.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val ma = elapsedSec * (0.6 / m) + m * 2.1
        val mr = 9f + m * 4f
        return Offset(px + (cos(ma) * mr).toFloat(), py + (sin(ma) * mr).toFloat())
    }
    return Offset(px, py)
}

fun computeVesselPosition(state: HoloUiState, elapsedSec: Float): Offset? {
    val tr = state.activeTravel()
    if (tr != null) {
        val a = computeLocationPosition(tr.origin, state.system, state.star, elapsedSec)
        val b = computeLocationPosition(tr.destination, state.system, state.star, elapsedSec)
        val t0 = parseIsoMs(tr.departedAt)
        val t1 = parseIsoMs(tr.arrivesAt)
        if (a != null && b != null && t0 != null && t1 != null && t1 > t0) {
            val f = ((state.nowMs - t0).toFloat() / (t1 - t0).toFloat()).coerceIn(0f, 1f)
            return Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
        }
        if (b != null) return b
    }
    return computeLocationPosition(state.rep?.str("location"), state.system, state.star, elapsedSec)
}

class MapViewportState {
    var centerX by mutableFloatStateOf(0f)
    var centerY by mutableFloatStateOf(0f)
    var viewWidth by mutableFloatStateOf(460f)

    fun zoom(factor: Float) {
        viewWidth = (viewWidth * factor).coerceIn(70f, 900f)
    }

    fun centerOn(pos: Offset, width: Float? = null) {
        centerX = pos.x
        centerY = pos.y
        if (width != null) viewWidth = width.coerceIn(70f, 900f)
    }
}

@Composable
fun StarfieldCanvas(
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(42)
        List(170) {
            val roll = rng.nextFloat()
            val col = when {
                roll < 0.15f -> Color(0xFFAEEFFF)
                roll < 0.25f -> Color(0xFFFFB2E2)
                else -> Color(0xFFC8DCFF)
            }
            StarDot(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                r = rng.nextFloat() * 1.4f + 0.4f,
                phase0 = rng.nextFloat() * 6.28f,
                speed = rng.nextFloat() * 1.4f + 0.35f,
                color = col
            )
        }
    }

    var animSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var firstNs = -1L
        while (true) {
            withFrameNanos { ns ->
                if (firstNs < 0L) firstNs = ns
                animSec = (ns - firstNs) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val maxDim = max(size.width, size.height)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to RadialTopBg,
                    0.55f to DeepBg,
                    1.0f to VoidBg
                ),
                center = Offset(size.width * 0.5f, size.height * 0.4f),
                radius = maxDim
            )
        )
        for (s in stars) {
            val alpha = 0.3f + 0.7f * abs(sin(s.phase0 + animSec * s.speed))
            drawCircle(
                color = s.color.copy(alpha = alpha),
                radius = s.r * density,
                center = Offset(s.x * size.width, s.y * size.height)
            )
        }
    }
}

@Composable
fun SystemMapCanvas(
    state: HoloUiState,
    viewport: MapViewportState,
    isVisible: Boolean,
    onTapLocation: (String) -> Unit,
    onTapVessel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isVisible) {
        if (!isVisible) return@LaunchedEffect
        var startNs = -1L
        val baseOffset = elapsedSec
        while (true) {
            withFrameNanos { ns ->
                if (startNs < 0L) startNs = ns
                elapsedSec = baseOffset + (ns - startNs) / 1_000_000_000f
            }
        }
    }

    // Handle external center trigger
    LaunchedEffect(state.mapCenterTrigger) {
        if (state.mapCenterTrigger > 0) {
            if (viewport.viewWidth < 300f) {
                viewport.centerOn(Offset.Zero, 480f)
            } else {
                val vp = computeVesselPosition(state, elapsedSec) ?: Offset.Zero
                viewport.centerOn(vp, 210f)
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = MuteText
        )
    }
    val gridLabelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = MuteText.copy(alpha = 0.55f)
        )
    }

    var canvasSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("system_map_canvas")
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val minDim = min(canvasSize.width, canvasSize.height).coerceAtLeast(1f)
                    val unitsPerPx = viewport.viewWidth / minDim
                    if (zoom != 1f && zoom > 0.01f) {
                        viewport.zoom(1f / zoom)
                    }
                    viewport.centerX -= pan.x * unitsPerPx
                    viewport.centerY -= pan.y * unitsPerPx
                }
            }
            .pointerInput(state.system, state.rep, state.devices, state.travel) {
                detectTapGestures { tapOffset ->
                    val sys = state.system ?: return@detectTapGestures
                    val minDim = min(canvasSize.width, canvasSize.height).coerceAtLeast(1f)
                    val scale = minDim / viewport.viewWidth
                    fun toScreen(world: Offset): Offset = Offset(
                        canvasSize.width * 0.5f + (world.x - viewport.centerX) * scale,
                        canvasSize.height * 0.5f + (world.y - viewport.centerY) * scale
                    )

                    val hitRadiusPx = 32f * density

                    // Check vessel first
                    computeVesselPosition(state, elapsedSec)?.let { vp ->
                        val sPos = toScreen(vp)
                        if (hypot(sPos.x - tapOffset.x, sPos.y - tapOffset.y) <= hitRadiusPx) {
                            onTapVessel()
                            return@detectTapGestures
                        }
                    }

                    // Collect all tappable bodies
                    val starCode = sys.obj("star")?.str("designation") ?: state.star
                    val candidates = mutableListOf<Pair<String, Offset>>()
                    if (!starCode.isNullOrBlank()) candidates.add(starCode to Offset.Zero)
                    sys.obj("asteroid_belt")?.objList("belts")?.forEach { b ->
                        val c = b.str("designation") ?: return@forEach
                        computeLocationPosition(c, sys, state.star, elapsedSec)?.let { candidates.add(c to it) }
                    }
                    sys.objList("planets").forEach { p ->
                        val c = p.str("designation") ?: return@forEach
                        computeLocationPosition(c, sys, state.star, elapsedSec)?.let { candidates.add(c to it) }
                        val moons = p.intVal("moon_count") ?: 0
                        for (m in 1..moons) {
                            val mc = "$c-$m"
                            computeLocationPosition(mc, sys, state.star, elapsedSec)?.let { candidates.add(mc to it) }
                        }
                        for (l in listOf("L4", "L5")) {
                            val lc = "$c-$l"
                            computeLocationPosition(lc, sys, state.star, elapsedSec)?.let { candidates.add(lc to it) }
                        }
                    }
                    sys.obj("outer_system")?.obj("kuiper")?.str("designation")?.let { c ->
                        computeLocationPosition(c, sys, state.star, elapsedSec)?.let { candidates.add(c to it) }
                    }
                    sys.obj("outer_system")?.obj("oort")?.str("designation")?.let { c ->
                        computeLocationPosition(c, sys, state.star, elapsedSec)?.let { candidates.add(c to it) }
                    }
                    sys.objList("system_objects").forEach { o ->
                        val c = o.str("designation") ?: o.str("location") ?: return@forEach
                        computeLocationPosition(c, sys, state.star, elapsedSec)?.let { candidates.add(c to it) }
                    }

                    var bestCode: String? = null
                    var bestDist = hitRadiusPx
                    for ((code, world) in candidates) {
                        val sp = toScreen(world)
                        val d = hypot(sp.x - tapOffset.x, sp.y - tapOffset.y)
                        if (d < bestDist) {
                            bestDist = d
                            bestCode = code
                        }
                    }
                    if (bestCode != null) onTapLocation(bestCode)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            canvasSize = size
            val sys = state.system
            val minDim = min(size.width, size.height).coerceAtLeast(1f)
            val scale = minDim / viewport.viewWidth

            fun toScreen(world: Offset): Offset = Offset(
                size.width * 0.5f + (world.x - viewport.centerX) * scale,
                size.height * 0.5f + (world.y - viewport.centerY) * scale
            )

            if (sys == null) {
                val msg = "No system data yet. Scan your system from the Map panel."
                val res = textMeasurer.measure(msg, labelStyle)
                drawText(
                    res,
                    topLeft = Offset((size.width - res.size.width) * 0.5f, (size.height - res.size.height) * 0.5f)
                )
                return@Canvas
            }

            val origin = toScreen(Offset.Zero)
            val starObj = sys.obj("star")

            // Habitable zone
            starObj?.obj("habitable_zone")?.let { hz ->
                val r1 = auR(hz.doubleVal("inner_au") ?: 0.9) * scale
                val r2 = auR(hz.doubleVal("outer_au") ?: 1.5) * scale
                drawCircle(
                    color = HoloOk.copy(alpha = 0.1f),
                    radius = (r1 + r2) * 0.5f,
                    center = origin,
                    style = Stroke(width = max(1f, r2 - r1))
                )
            }

            // AU reference grid
            val gridDash = PathEffect.dashPathEffect(floatArrayOf(4f * density, 10f * density))
            for (au in listOf(0.5, 1.0, 2.0, 4.0)) {
                val r = auR(au) * scale
                drawCircle(
                    color = LineColor.copy(alpha = 0.25f),
                    radius = r,
                    center = origin,
                    style = Stroke(width = 1f, pathEffect = gridDash)
                )
                val lbl = textMeasurer.measure("$au AU", gridLabelStyle)
                drawText(lbl, topLeft = Offset(origin.x + 4f * density, origin.y - r - lbl.size.height - 2f))
            }

            // Planet orbits
            val planets = sys.objList("planets")
            for (p in planets) {
                val r = auR(p.doubleVal("orbital_distance_au") ?: 1.0) * scale
                drawCircle(
                    color = LineColor.copy(alpha = 0.7f),
                    radius = r,
                    center = origin,
                    style = Stroke(width = 1f * density)
                )
            }

            // Asteroid belts
            val beltDash = PathEffect.dashPathEffect(floatArrayOf(2f * density, 5f * density))
            sys.obj("asteroid_belt")?.objList("belts")?.forEach { b ->
                val r1 = auR(b.doubleVal("inner_radius_au") ?: 2.5) * scale
                val r2 = auR(b.doubleVal("outer_radius_au") ?: 3.5) * scale
                drawCircle(
                    color = HoloCyan.copy(alpha = 0.22f),
                    radius = (r1 + r2) * 0.5f,
                    center = origin,
                    style = Stroke(width = max(2f, r2 - r1), pathEffect = beltDash)
                )
            }

            // Kuiper & Oort rings
            drawCircle(
                color = ResSilicates.copy(alpha = 0.25f),
                radius = KUIPER_R * scale,
                center = origin,
                style = Stroke(width = max(2f, 6f * scale), pathEffect = beltDash)
            )
            drawCircle(
                color = MuteText.copy(alpha = 0.18f),
                radius = OORT_R * scale,
                center = origin,
                style = Stroke(width = max(2f, 8f * scale), pathEffect = gridDash)
            )

            // Star halo + core
            val haloR = max(14f, 34f * scale)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to SunCore,
                        0.3f to SunMid,
                        1.0f to SunHalo.copy(alpha = 0f)
                    ),
                    center = origin,
                    radius = haloR
                ),
                radius = haloR,
                center = origin
            )
            drawCircle(color = SunCore, radius = max(5f, 8f * scale), center = origin)

            // Belt markers
            sys.obj("asteroid_belt")?.objList("belts")?.forEach { b ->
                val c = b.str("designation") ?: return@forEach
                val pos = computeLocationPosition(c, sys, state.star, elapsedSec)?.let(::toScreen) ?: return@forEach
                drawCircle(HoloCyan, radius = max(4f, 5f * scale), center = pos, style = Stroke(width = 1.4f * density))
                drawCircle(HoloCyan, radius = max(2f, 1.8f * scale), center = pos)
                val label = c.split("-").drop(1).joinToString("-")
                drawLabel(textMeasurer, label, pos, labelStyle, density)
            }

            // Planets, moons, L4/L5
            val entryPoint = sys.str("entry_point")
            for (p in planets) {
                val c = p.str("designation") ?: continue
                val pPos = computeLocationPosition(c, sys, state.star, elapsedSec)?.let(::toScreen) ?: continue
                val type = p.str("type") ?: ""
                val worldR = when {
                    type.contains("gas", true) || type.contains("giant", true) -> 7f
                    type.contains("super", true) -> 6f
                    type.contains("dwarf", true) -> 3.5f
                    else -> 4.5f
                }
                val pxR = max(4f, worldR * scale)
                val col = planetColor(p)
                drawCircle(col.copy(alpha = 0.28f), radius = pxR * 1.9f, center = pPos)
                drawCircle(col, radius = pxR, center = pPos)
                if (p.boolVal("in_habitable_zone") == true) {
                    drawCircle(HoloOk.copy(alpha = 0.45f), radius = pxR + 4f * scale, center = pPos, style = Stroke(width = 1.1f * density))
                }
                if (p.objList("salvage").any { it.boolVal("depleted") != true }) {
                    val sx = pPos.x + pxR + 3f * density
                    val sy = pPos.y + pxR + 3f * density
                    val tri = Path().apply {
                        moveTo(sx, sy)
                        lineTo(sx + 5f * density, sy)
                        lineTo(sx + 2.5f * density, sy - 4.5f * density)
                        close()
                    }
                    drawPath(tri, HoloAmber)
                }
                val label = p.str("name")?.takeIf { it.isNotBlank() } ?: ("P" + c.substringAfterLast("-"))
                drawLabel(textMeasurer, label, pPos, labelStyle, density)

                val moons = p.intVal("moon_count") ?: 0
                for (m in 1..moons) {
                    val mp = computeLocationPosition("$c-$m", sys, state.star, elapsedSec)?.let(::toScreen) ?: continue
                    drawCircle(MoonColor, radius = max(1.8f, 1.6f * scale), center = mp)
                }
                for (l in listOf("L4", "L5")) {
                    val lc = "$c-$l"
                    val lp = computeLocationPosition(lc, sys, state.star, elapsedSec)?.let(::toScreen) ?: continue
                    val isEp = lc == entryPoint
                    val d = max(3f, 3.2f * scale)
                    val diamond = Path().apply {
                        moveTo(lp.x, lp.y - d)
                        lineTo(lp.x + d, lp.y)
                        lineTo(lp.x, lp.y + d)
                        lineTo(lp.x - d, lp.y)
                        close()
                    }
                    drawPath(
                        diamond,
                        color = if (isEp) HoloAmber else HoloCyan.copy(alpha = 0.45f),
                        style = Stroke(width = 1.1f * density)
                    )
                    if (isEp) drawLabel(textMeasurer, "ENTRY", lp, labelStyle.copy(color = HoloAmber), density)
                }
            }

            // Kuiper / Oort / Objects
            sys.obj("outer_system")?.obj("kuiper")?.str("designation")?.let { c ->
                computeLocationPosition(c, sys, state.star, elapsedSec)?.let(::toScreen)?.let { pos ->
                    drawCircle(ResSilicates, radius = max(3f, 3f * scale), center = pos)
                    drawLabel(textMeasurer, "KUIPER", pos, labelStyle, density)
                }
            }
            sys.obj("outer_system")?.obj("oort")?.str("designation")?.let { c ->
                computeLocationPosition(c, sys, state.star, elapsedSec)?.let(::toScreen)?.let { pos ->
                    drawCircle(MuteText, radius = max(3f, 3f * scale), center = pos)
                    drawLabel(textMeasurer, "OORT", pos, labelStyle, density)
                }
            }
            sys.objList("system_objects").forEach { o ->
                val c = o.str("designation") ?: o.str("location") ?: return@forEach
                val pos = computeLocationPosition(c, sys, state.star, elapsedSec)?.let(::toScreen) ?: return@forEach
                val d = max(4f, 3.5f * scale)
                drawLine(HoloBad, Offset(pos.x - d, pos.y - d), Offset(pos.x + d, pos.y + d), strokeWidth = 1.6f * density)
                drawLine(HoloBad, Offset(pos.x + d, pos.y - d), Offset(pos.x - d, pos.y + d), strokeWidth = 1.6f * density)
                drawLabel(textMeasurer, "OBJ", pos, labelStyle.copy(color = HoloBad), density)
            }

            // Deployed device markers orbiting their locations
            val byLoc = state.devices
                .filter { !it.str("location").isNullOrBlank() && it.str("stowed_in_device_code").isNullOrBlank() && it.str("device_type") != "heaven_vessel" }
                .groupBy { it.str("location")!! }
            for ((loc, devs) in byLoc) {
                val base = computeLocationPosition(loc, sys, state.star, elapsedSec) ?: continue
                devs.forEachIndexed { idx, dev ->
                    val st = dev.str("status") ?: ""
                    val isMining = st.contains("mining", true)
                    val col = when {
                        isMining -> HoloCyan
                        st.contains("print", true) || st.contains("scan", true) || st.contains("survey", true) -> HoloAmber
                        else -> HoloPeriwinkle
                    }
                    val angle = (idx.toDouble() / devs.size) * 6.283185 + elapsedSec * 0.25
                    val wPos = Offset(base.x + (cos(angle) * 9.0).toFloat(), base.y + (sin(angle) * 9.0).toFloat())
                    val sPos = toScreen(wPos)
                    val pulse = if (isMining) (0.35f + 0.65f * abs(sin(elapsedSec * 2.2f + idx * 0.6f))) else 1f
                    drawCircle(col.copy(alpha = pulse), radius = max(2.5f, 2f * scale), center = sPos)
                }
            }

            // Player vessel marker
            computeVesselPosition(state, elapsedSec)?.let(::toScreen)?.let { vp ->
                val pulse = 0.35f + 0.55f * abs(sin(elapsedSec * 2.0f))
                drawCircle(
                    color = HoloAmber.copy(alpha = pulse),
                    radius = max(12f, 11f * scale),
                    center = vp,
                    style = Stroke(width = 1.4f * density)
                )
                val sz = max(7f, 6.5f * scale)
                val chevron = Path().apply {
                    moveTo(vp.x, vp.y - sz)
                    lineTo(vp.x + sz * 0.85f, vp.y + sz * 0.8f)
                    lineTo(vp.x, vp.y + sz * 0.35f)
                    lineTo(vp.x - sz * 0.85f, vp.y + sz * 0.8f)
                    close()
                }
                drawPath(chevron, HoloAmber)
            }
        }
    }
}

private fun DrawScope.drawLabel(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    pos: Offset,
    style: TextStyle,
    density: Float
) {
    val result = measurer.measure(text, style)
    drawText(result, topLeft = Offset(pos.x + 8f * density, pos.y - result.size.height - 2f * density))
}
