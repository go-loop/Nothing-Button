package com.nothingbutton.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

object NC {
    val Bg = Color(0xFF000000)
    val Card = Color(0xFF0E0E0E)
    val Card2 = Color(0xFF1A1A1A)
    val Line = Color(0xFF2B2B2B)
    val Text = Color(0xFFFFFFFF)
    val Dim = Color(0xFF8A8A8A)
    val Red = Color(0xFFD71921)
}

val ACCENTS = listOf(
    0xFFD71921L, 0xFFF2F2F2L, 0xFF3D7BFFL, 0xFF2EE66BL, 0xFFFFB300L, 0xFFFF3DCBL, 0xFF25E3F0L, 0xFFA66BFFL
)

val LocalAccent = compositionLocalOf { NC.Red }
val LocalRadius = compositionLocalOf { 22.dp }

/* ---------- 5x7 dot-matrix font (Nothing-style headings) ---------- */
object DotFont {
    private val g = HashMap<Char, IntArray>()

    private fun p(c: Char, vararg r: Int) { g[c] = r }

    init {
        p('A', 0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11)
        p('B', 0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E)
        p('C', 0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E)
        p('D', 0x1E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x1E)
        p('E', 0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F)
        p('F', 0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10)
        p('G', 0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F)
        p('H', 0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11)
        p('I', 0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E)
        p('J', 0x07, 0x02, 0x02, 0x02, 0x02, 0x12, 0x0C)
        p('K', 0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11)
        p('L', 0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F)
        p('M', 0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11)
        p('N', 0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11)
        p('O', 0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E)
        p('P', 0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10)
        p('Q', 0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D)
        p('R', 0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11)
        p('S', 0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E)
        p('T', 0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04)
        p('U', 0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E)
        p('V', 0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04)
        p('W', 0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11)
        p('X', 0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11)
        p('Y', 0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04)
        p('Z', 0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F)
        p('0', 0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E)
        p('1', 0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E)
        p('2', 0x0E, 0x11, 0x01, 0x02, 0x04, 0x08, 0x1F)
        p('3', 0x1F, 0x02, 0x04, 0x02, 0x01, 0x11, 0x0E)
        p('4', 0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02)
        p('5', 0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E)
        p('6', 0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E)
        p('7', 0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08)
        p('8', 0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E)
        p('9', 0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C)
        p('-', 0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00)
        p(':', 0x00, 0x04, 0x04, 0x00, 0x04, 0x04, 0x00)
        p('.', 0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C)
        p('+', 0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00)
        p('/', 0x01, 0x01, 0x02, 0x04, 0x08, 0x10, 0x10)
        p('%', 0x18, 0x19, 0x02, 0x04, 0x08, 0x13, 0x03)
        p('!', 0x04, 0x04, 0x04, 0x04, 0x04, 0x00, 0x04)
        p('?', 0x0E, 0x11, 0x01, 0x02, 0x04, 0x00, 0x04)
        p('_', 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x1F)
        p(' ', 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
    }

    fun glyph(c: Char): IntArray = g[c.uppercaseChar()] ?: g['?']!!
}

@Composable
fun DotText(
    text: String,
    dot: Dp = 3.dp,
    color: Color = Color.White,
    ghost: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cell = dot * 1.7f
    Canvas(modifier.size(cell * (6 * text.length), cell * 7)) {
        val d = dot.toPx()
        val c = cell.toPx()
        text.forEachIndexed { i, ch ->
            val rows = DotFont.glyph(ch)
            for (r in 0 until 7) {
                for (col in 0 until 5) {
                    val on = ((rows[r] shr (4 - col)) and 1) == 1
                    if (on || ghost) {
                        drawCircle(
                            color = if (on) color else color.copy(alpha = 0.09f),
                            radius = d / 2f,
                            center = Offset((i * 6 + col + 0.5f) * c, (r + 0.5f) * c)
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.dotGrid(spacing: Dp, alpha: Float, color: Color): Modifier = drawBehind {
    val s = spacing.toPx()
    val pts = ArrayList<Offset>()
    var y = s / 2f
    while (y < size.height) {
        var x = s / 2f
        while (x < size.width) {
            pts.add(Offset(x, y))
            x += s
        }
        y += s
    }
    drawPoints(pts, PointMode.Points, color.copy(alpha = alpha), 2.4f * density, StrokeCap.Round)
}


/* ============================ MOTION ============================ */

/** One shared feel for the whole app: soft, slightly springy, never abrupt. */
private val SoftSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 380f)

/** Press-in feedback: shrinks slightly on touch and springs back. Replaces the stock ripple. */
fun Modifier.press(onClick: (() -> Unit)?, scaleTo: Float = 0.96f): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed && onClick != null) scaleTo else 1f,
        spring(dampingRatio = 0.55f, stiffness = 520f), label = "press"
    )
    val m = this.graphicsLayer { scaleX = s; scaleY = s }
    if (onClick != null) m.clickable(interactionSource = src, indication = null, onClick = onClick) else m
}

/** Fade + rise in, staggered by index. */
@Composable
fun Modifier.stagger(i: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(minOf(i, 10) * 35L)
        a.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 28f
    }
}

/* ============================ BASICS ============================ */

@Composable
fun Mono(
    text: String,
    size: TextUnit = 13.sp,
    color: Color = NC.Text,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text, modifier = modifier, color = color, fontSize = size,
        fontFamily = FontFamily.Monospace, fontWeight = weight,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun NCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(LocalRadius.current)
    Column(
        modifier.fillMaxWidth()
            .press(onClick, 0.975f)
            .clip(shape).background(NC.Card).border(1.dp, NC.Line, shape)
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun NButton(text: String, filled: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val acc = LocalAccent.current
    val shape = RoundedCornerShape(50)
    val fg = if (filled) (if (acc.luminance() > 0.5f) Color.Black else Color.White) else NC.Text
    Box(
        modifier.press(onClick, 0.94f).clip(shape)
            .background(if (filled) acc else Color.Transparent)
            .border(1.dp, if (filled) acc else NC.Line, shape)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) { Mono(text.uppercase(), 12.sp, fg, FontWeight.Bold) }
}

@Composable
fun NChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val acc = LocalAccent.current
    val shape = RoundedCornerShape(50)
    val spec = tween<Color>(260, easing = FastOutSlowInEasing)
    val bg by animateColorAsState(if (selected) acc.copy(alpha = 0.18f) else NC.Card, spec, label = "chipBg")
    val br by animateColorAsState(if (selected) acc else NC.Line, spec, label = "chipBr")
    val fg by animateColorAsState(if (selected) NC.Text else NC.Dim, spec, label = "chipFg")
    Box(
        Modifier.press(onClick, 0.92f).clip(shape).background(bg).border(1.dp, br, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Mono(label.uppercase(), 11.sp, fg, FontWeight.Bold) }
}

/** Dot-thumb switch. The dot glides across with a spring. */
@Composable
fun NSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val acc = LocalAccent.current
    val haptic = LocalHapticFeedback.current
    val t by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 420f), label = "sw")
    val c = t.coerceIn(0f, 1f)
    val shape = CircleShape
    Box(
        Modifier.width(52.dp).height(30.dp).clip(shape)
            .background(lerp(NC.Card2, acc, c))
            .border(1.dp, lerp(NC.Line, acc, c), shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(!checked)
            }
            .padding(3.dp)
    ) {
        Box(
            Modifier.offset(x = 22.dp * t).size(24.dp).clip(CircleShape)
                .background(lerp(NC.Dim, Color.White, c))
        )
    }
}

/** Dot-matrix slider: a line of dots that swell around the thumb. */
@Composable
fun NSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    steps: Int = 0, unit: String = "", onChange: (Float) -> Unit
) {
    val acc = LocalAccent.current
    val span = range.endInclusive - range.start
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    val shown by animateFloatAsState(frac, spring(dampingRatio = 1f, stiffness = 900f), label = "slider")
    val cb by rememberUpdatedState(onChange)

    fun commit(x: Float, w: Int) {
        if (w <= 0) return
        var f = (x / w).coerceIn(0f, 1f)
        if (steps > 0) f = (f * (steps + 1)).roundToInt() / (steps + 1f)
        cb(range.start + f * span)
    }

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Mono(label.uppercase(), 11.sp, NC.Dim)
            Mono("${value.roundToInt()}$unit", 12.sp, NC.Text, FontWeight.Bold)
        }
        Canvas(
            Modifier.fillMaxWidth().height(40.dp)
                .pointerInput(Unit) { detectTapGestures { commit(it.x, size.width) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { commit(it.x, size.width) },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            commit(change.position.x, size.width)
                        }
                    )
                }
        ) {
            val n = 32
            val pad = 10.dp.toPx()
            val w = size.width - 2 * pad
            val cy = size.height / 2f
            val thumbX = pad + w * shown
            val base = 2.1.dp.toPx()
            val reach = 38.dp.toPx()
            for (i in 0..n) {
                val x = pad + w * i / n
                val q = (x - thumbX) / reach
                val bump = exp(-(q * q))
                val on = x <= thumbX
                drawCircle(
                    color = if (on) acc.copy(alpha = 0.5f + 0.5f * bump) else Color.White.copy(alpha = 0.14f + 0.2f * bump),
                    radius = base * (0.75f + 1.1f * bump),
                    center = Offset(x, cy)
                )
            }
            drawCircle(acc, 9.dp.toPx(), Offset(thumbX, cy))
            drawCircle(Color.Black, 3.5.dp.toPx(), Offset(thumbX, cy))
        }
    }
}

@Composable
fun NField(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val acc = LocalAccent.current
    var focused by remember { mutableStateOf(false) }
    val br by animateColorAsState(if (focused) acc else NC.Line, tween(220), label = "fieldBr")
    Box(
        modifier.fillMaxWidth().clip(shape).background(NC.Card2).border(1.dp, br, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) Mono(hint, 13.sp, NC.Dim)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = NC.Text, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(acc),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
        )
    }
}

enum class Ico { BACK, UP, DOWN, CLOSE }

@Composable
fun IconBtn(ico: Ico, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(38.dp).press(onClick, 0.86f).clip(CircleShape).border(1.dp, NC.Line, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(14.dp)) {
            val s = size.width
            val sw = 2.dp.toPx()
            fun l(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(Color.White, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), sw, StrokeCap.Round)
            when (ico) {
                Ico.BACK -> { l(0.95f, 0.5f, 0.1f, 0.5f); l(0.45f, 0.1f, 0.1f, 0.5f); l(0.45f, 0.9f, 0.1f, 0.5f) }
                Ico.UP -> { l(0.5f, 0.92f, 0.5f, 0.1f); l(0.1f, 0.48f, 0.5f, 0.1f); l(0.9f, 0.48f, 0.5f, 0.1f) }
                Ico.DOWN -> { l(0.5f, 0.08f, 0.5f, 0.9f); l(0.1f, 0.52f, 0.5f, 0.9f); l(0.9f, 0.52f, 0.5f, 0.9f) }
                Ico.CLOSE -> { l(0.12f, 0.12f, 0.88f, 0.88f); l(0.88f, 0.12f, 0.12f, 0.88f) }
            }
        }
    }
}

@Composable
fun DottedRule(modifier: Modifier = Modifier) {
    Canvas(modifier.height(6.dp)) {
        val gap = 7.dp.toPx()
        val pts = ArrayList<Offset>()
        var x = 0f
        while (x < size.width) {
            pts.add(Offset(x, size.height / 2f))
            x += gap
        }
        drawPoints(pts, PointMode.Points, Color.White.copy(alpha = 0.16f), 1.8.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
fun SectionLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(LocalAccent.current))
        Mono("  " + text.uppercase(), 11.sp, NC.Dim, FontWeight.Bold)
        DottedRule(Modifier.weight(1f).padding(start = 10.dp))
    }
}

private fun wave(r: Float, front: Float, step: Float, amp: Float): Float {
    val q = (r - front) / (step * 1.7f)
    return amp * exp(-(q * q))
}

/**
 * The heart of the app: the Essential key, surrounded by a field of dots.
 * Presses on the real hardware key send a ripple through the dots, a recognised gesture sends an
 * accent-coloured one, and searching mode (pairing) pulses continuously.
 */
@Composable
fun KeyHero(height: Dp, searching: Boolean, active: Boolean, caption: String = "", modifier: Modifier = Modifier) {
    val acc = LocalAccent.current
    val down = KeyBus.isDown
    val press by animateFloatAsState(if (down) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 650f), label = "heroPress")
    val liveAmt by animateFloatAsState(if (active) 1f else 0f, tween(500), label = "heroLive")
    val rip = remember { Animatable(1f) }
    val fire = remember { Animatable(1f) }

    LaunchedEffect(KeyBus.downCount) {
        if (KeyBus.downCount > 0) {
            rip.snapTo(0f)
            rip.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing))
        }
    }
    LaunchedEffect(KeyBus.fireCount) {
        if (KeyBus.fireCount > 0) {
            fire.snapTo(0f)
            fire.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing))
            delay(900)
            KeyBus.lastTag = ""
        }
    }
    LaunchedEffect(KeyBus.learnedCount) {
        if (KeyBus.learnedCount > 0) {
            fire.snapTo(0f)
            fire.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing))
        }
    }

    val inf = rememberInfiniteTransition(label = "heroInf")
    val breathe by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe"
    )
    val sweep by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "sweep"
    )

    Box(modifier.fillMaxWidth().height(height)) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 14.dp.toPx()
            val step = 13.dp.toPx()
            val maxR = minOf(size.width / 2f, size.height / 2f - 16.dp.toPx()) - 6.dp.toPx()
            val rings = (maxR / step).toInt()
            val base = 1.5.dp.toPx()
            val ripR = rip.value * maxR * 1.1f
            val fireR = fire.value * maxR * 1.15f
            val sweepR = sweep * maxR * 1.1f
            val idleA = 0.07f + 0.17f * liveAmt + 0.06f * breathe * liveAmt

            for (i in 1..rings) {
                val r = i * step
                if (r < 40.dp.toPx()) continue
                val n = max(8, (2.0 * PI * r / (step * 0.95f)).toInt())
                for (k in 0 until n) {
                    val a = k * 2.0 * PI / n + i * 0.37
                    val x = cx + r * cos(a).toFloat()
                    val y = cy + r * sin(a).toFloat()
                    var w = wave(r, ripR, step, 1f - rip.value)
                    if (searching) w += wave(r, sweepR, step, 0.9f) + wave(r, (sweepR + maxR * 0.55f) % (maxR * 1.1f), step, 0.5f)
                    w = w.coerceIn(0f, 1f)
                    val fw = wave(r, fireR, step, 1f - fire.value).coerceIn(0f, 1f)
                    val col = lerp(lerp(Color.White.copy(alpha = idleA), Color.White, w), acc, fw)
                    val rad = base * (1f + 1.5f * w + 1.3f * fw) * (1f - 0.12f * press)
                    drawCircle(col, rad, Offset(x, y))
                }
            }

            // the key itself
            val k = 62.dp.toPx() * (1f - 0.13f * press)
            val tl = Offset(cx - k / 2f, cy - k / 2f)
            val corner = CornerRadius(18.dp.toPx())
            if (press > 0.01f) {
                drawCircle(acc.copy(alpha = 0.22f * press), 52.dp.toPx(), Offset(cx, cy))
            }
            drawRoundRect(Color(0xFF0A0A0A), tl, Size(k, k), corner)
            drawRoundRect(
                lerp(Color.White.copy(alpha = 0.28f), acc, press), tl, Size(k, k), corner,
                style = Stroke(width = 1.6.dp.toPx())
            )
            val pulse = if (searching) 0.5f + 0.5f * (1f - sweep) else 0.45f + 0.2f * breathe
            val dotA = (pulse * liveAmt + 0.15f * (1f - liveAmt)).coerceIn(0f, 1f).let { max(it, press) }
            drawCircle(acc.copy(alpha = 0.25f * dotA), 14.dp.toPx(), Offset(cx, cy))
            drawCircle(lerp(Color(0xFF555555), acc, dotA), 6.dp.toPx() * (1f + 0.15f * press), Offset(cx, cy))
        }

        val shown = if (caption.isNotEmpty()) caption else KeyBus.lastTag
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).height(32.dp)) {
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    (fadeIn(tween(240, 60)) + scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.8f)) togetherWith
                        fadeOut(tween(160))
                },
                label = "heroTag"
            ) { s -> if (s.isNotEmpty()) DotText(s, 2.6.dp, acc) else Spacer(Modifier.height(1.dp)) }
        }
    }
}
