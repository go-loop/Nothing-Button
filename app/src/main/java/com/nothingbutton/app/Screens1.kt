package com.nothingbutton.app

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/* =============================== MAP TAB =============================== */

@Composable
private fun GestureDial(selected: Trig, assigned: Set<Trig>, onSelect: (Trig) -> Unit) {
    val acc = LocalAccent.current
    val haptic = LocalHapticFeedback.current
    val items = Trig.values()
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(68.dp).clip(shape).background(NC.Card).border(1.dp, NC.Line, shape)
    ) {
        val w = maxWidth / items.size
        val x by animateDpAsState(w * selected.ordinal, spring(dampingRatio = 0.72f, stiffness = 380f), label = "dialX")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().padding(5.dp)
                .clip(RoundedCornerShape(20.dp)).background(acc.copy(alpha = 0.16f))
                .border(1.dp, acc.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
        )
        Row(Modifier.fillMaxSize()) {
            items.forEach { t ->
                val sel = t == selected
                val c by animateColorAsState(if (sel) Color.White else NC.Dim, tween(260), label = "dialC")
                val dotC by animateColorAsState(if (t in assigned) acc else Color.Transparent, tween(300), label = "dialD")
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null
                    ) {
                        if (!sel) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(t)
                    },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DotText(t.tag, 1.5.dp, c)
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(dotC))
                }
            }
        }
    }
}

@Composable
private fun FlowNode(i: Int, n: Int, text: String, delayMs: Int) {
    val acc = LocalAccent.current
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).stagger(i)) {
        Canvas(Modifier.width(22.dp).fillMaxHeight()) {
            val cx = size.width / 2f
            val nodeY = 14.dp.toPx()
            val pts = ArrayList<Offset>()
            var y = if (i == 0) nodeY else 0f
            val end = if (i == n - 1) nodeY else size.height
            while (y < end) {
                pts.add(Offset(cx, y))
                y += 6.dp.toPx()
            }
            drawPoints(pts, PointMode.Points, Color.White.copy(alpha = 0.28f), 1.8.dp.toPx(), StrokeCap.Round)
            drawCircle(acc, 5.5.dp.toPx(), Offset(cx, nodeY))
            drawCircle(Color.Black, 2.2.dp.toPx(), Offset(cx, nodeY))
        }
        Column(Modifier.padding(start = 10.dp, bottom = 12.dp)) {
            Mono(text, 13.sp, NC.Text)
            if (delayMs > 0) Mono("after +$delayMs ms", 10.sp, NC.Dim)
        }
    }
}

@Composable
private fun FlowCard(prof: Profile, t: Trig, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    val isDefault = prof.id == "default"
    val tc = prof.triggers[t.name]
    val on = tc?.enabled == true
    val steps = tc?.steps ?: emptyList()
    NCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Mono(t.label.uppercase(), 11.sp, NC.Dim, FontWeight.Bold)
                Mono(
                    when {
                        !on -> if (isDefault) "Not assigned" else "Inherits DEFAULT"
                        steps.isEmpty() -> "Swallows the key"
                        steps.size == 1 -> "1 action"
                        else -> "${steps.size} actions in order"
                    },
                    16.sp, NC.Text, FontWeight.Bold
                )
            }
            NSwitch(on) { v -> Store.update { c -> c.withTrigger(prof.id, t) { it.copy(enabled = v) } } }
        }
        AnimatedVisibility(
            visible = on && steps.isNotEmpty(),
            enter = fadeIn(tween(300)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(260))
        ) {
            Column(Modifier.padding(top = 16.dp)) {
                steps.forEachIndexed { i, s -> FlowNode(i, steps.size, s.describe(ctx), s.delayMs) }
            }
        }
        Spacer(Modifier.height(14.dp))
        NButton(if (steps.isEmpty()) "Assign actions" else "Edit actions", true) { onEdit() }
    }
}

@Composable
fun MapScreen(profileId: String, onProfile: (String) -> Unit, sel: Trig, onSel: (Trig) -> Unit) {
    val cfg by Store.config.collectAsState()
    val ctx = LocalContext.current
    val a11y = remember(Ui.tick.intValue) { Perm.a11y(ctx) }
    val prof = cfg.profiles.firstOrNull { it.id == profileId } ?: cfg.profiles.first()
    val isDefault = prof.id == "default"
    val live = cfg.enabled && a11y && cfg.keys.isNotEmpty()
    val acc = LocalAccent.current

    // the dial follows the real key: do a gesture on the hardware and it jumps there
    LaunchedEffect(KeyBus.fireCount) {
        if (KeyBus.fireCount > 0) runCatching { Trig.valueOf(KeyBus.lastTrig) }.getOrNull()?.let(onSel)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            KeyHero(250.dp, searching = false, active = live)
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = if (live) "ON" else "OFF",
                        transitionSpec = { fadeIn(tween(300, 80)) togetherWith fadeOut(tween(150)) },
                        label = "liveTxt"
                    ) { s -> DotText(s, 3.2.dp, if (s == "ON") acc else NC.Dim) }
                    Spacer(Modifier.height(4.dp))
                    Mono(
                        when {
                            !a11y -> "service off"
                            cfg.keys.isEmpty() -> "no key paired"
                            !cfg.enabled -> "paused"
                            else -> "listening"
                        },
                        11.sp, NC.Dim
                    )
                }
                NSwitch(cfg.enabled) { v -> Store.update { it.copy(enabled = v) } }
            }
        }

        AnimatedVisibility(
            visible = !a11y || cfg.keys.isEmpty(),
            enter = fadeIn(tween(300)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(260))
        ) {
            NCard {
                Mono(
                    if (!a11y) "Turn on the accessibility service so the button can be heard."
                    else "Pair your Essential key in the KEY tab.",
                    13.sp, NC.Text
                )
                if (!a11y) {
                    Spacer(Modifier.height(12.dp))
                    NButton("Enable service", true) {
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isDefault && Trig.values().none { prof.triggers[it.name]?.enabled == true },
            enter = fadeIn(tween(300)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(260))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Quick start")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRESETS.forEach { pr ->
                        NChip(pr.name, false) {
                            Store.update { c -> c.copy(profiles = c.profiles.map { if (it.id == "default") it.copy(triggers = pr.build()) else it }) }
                        }
                    }
                }
            }
        }

        SectionLabel("Profile")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cfg.profiles.forEach { p -> NChip(p.name, p.id == prof.id) { onProfile(p.id) } }
            NChip("+ new", false) {
                val id = java.util.UUID.randomUUID().toString().take(8)
                Store.update { it.copy(profiles = it.profiles + Profile(id, "PROFILE ${it.profiles.size}")) }
                onProfile(id)
            }
        }

        AnimatedVisibility(
            visible = !isDefault,
            enter = fadeIn(tween(300)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(260))
        ) {
            NCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Mono("ACTIVE", 11.sp, NC.Dim, FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    NSwitch(prof.enabled) { v ->
                        Store.update { c -> c.copy(profiles = c.profiles.map { if (it.id == prof.id) it.copy(enabled = v) else it }) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                NField(prof.name, "Profile name") { n ->
                    Store.update { c -> c.copy(profiles = c.profiles.map { if (it.id == prof.id) it.copy(name = n) else it }) }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ANY", "LOCKED", "UNLOCKED").forEach { m ->
                        NChip(m, prof.lock == m) {
                            Store.update { c -> c.copy(profiles = c.profiles.map { if (it.id == prof.id) it.copy(lock = m) else it }) }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Mono(
                    if (prof.packages.isEmpty()) "Applies in every app."
                    else "Applies in: " + prof.packages.joinToString(", ") { Apps.label(ctx, it) },
                    12.sp, NC.Dim
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NButton("Pick apps", true) { Ui.overlay.value = Overlay.ProfileApps(prof.id) }
                    NButton("Delete") {
                        onProfile("default")
                        Store.update { c -> c.copy(profiles = c.profiles.filter { it.id != prof.id }) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Mono("Gestures left off here fall back to DEFAULT.", 11.sp, NC.Dim)
            }
        }

        SectionLabel("Gesture")
        GestureDial(sel, Trig.values().filter { prof.triggers[it.name]?.enabled == true }.toSet(), onSel)

        AnimatedContent(
            targetState = sel to prof.id,
            transitionSpec = {
                (fadeIn(tween(280, 90)) + slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 14 }) togetherWith
                    fadeOut(tween(140))
            },
            label = "flow"
        ) { (t, pid) ->
            val p = cfg.profiles.firstOrNull { it.id == pid } ?: prof
            FlowCard(p, t) { Ui.overlay.value = Overlay.Editor(p.id, t) }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/* =============================== EDITOR =============================== */

sealed interface EdMode {
    object Main : EdMode
    object PickAction : EdMode
    data class PickApp(val index: Int) : EdMode
}

private fun ActionStep.arg(k: Int) = when (k) { 0 -> a1; 1 -> a2; else -> a3 }
private fun ActionStep.withArg(k: Int, v: String) = when (k) { 0 -> copy(a1 = v); 1 -> copy(a2 = v); else -> copy(a3 = v) }

@Composable
fun EditorScreen(pid: String, t: Trig, onClose: () -> Unit) {
    val cfg by Store.config.collectAsState()
    val ctx = LocalContext.current
    val prof = cfg.profiles.firstOrNull { it.id == pid }
    if (prof == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val tc = prof.triggers[t.name] ?: TriggerCfg()
    var mode by remember { mutableStateOf<EdMode>(EdMode.Main) }
    var fresh by remember { mutableStateOf("") }

    fun save(f: (TriggerCfg) -> TriggerCfg) = Store.update { it.withTrigger(pid, t, f) }
    fun upd(id: String, f: (ActionStep) -> ActionStep) =
        save { c -> c.copy(steps = c.steps.map { s -> if (s.id == id) f(s) else s }) }

    BackHandler(enabled = mode != EdMode.Main) { mode = EdMode.Main }

    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            if (targetState != EdMode.Main)
                (slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(260))) togetherWith
                    fadeOut(tween(180))
            else
                fadeIn(tween(280)) togetherWith
                    (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(220)))
        },
        label = "editorMode"
    ) { m ->
        when (m) {
            EdMode.Main -> EditorMain(
                prof = prof, t = t, tc = tc, fresh = fresh,
                save = { f -> save(f) },
                upd = { id, f -> upd(id, f) },
                onClose = onClose,
                onAdd = { mode = EdMode.PickAction },
                onPickApp = { i -> mode = EdMode.PickApp(i) }
            )
            EdMode.PickAction -> ActionPickerScreen(
                onPick = { type ->
                    val st = ActionStep(type.name)
                    fresh = st.id
                    save { it.copy(enabled = true, steps = it.steps + st) }
                    mode = EdMode.Main
                },
                onBack = { mode = EdMode.Main }
            )
            is EdMode.PickApp -> AppPickerScreen(
                initial = emptySet(), multi = false,
                onDone = { s ->
                    val target = tc.steps.getOrNull(m.index)
                    if (target != null) upd(target.id) { it.copy(a1 = s.firstOrNull() ?: "") }
                    mode = EdMode.Main
                },
                onBack = { mode = EdMode.Main }
            )
        }
    }
}

@Composable
private fun StepCard(
    modifier: Modifier, index: Int, st: ActionStep, animateIn: Boolean,
    onUp: () -> Unit, onDown: () -> Unit, onDelete: () -> Unit,
    onPickApp: () -> Unit, onChange: ((ActionStep) -> ActionStep) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(!animateIn) }
    LaunchedEffect(Unit) { visible = true }
    val type = runCatching { ActionType.valueOf(st.type) }.getOrNull()

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(320)) + expandVertically(spring(dampingRatio = 0.8f, stiffness = 380f)),
        exit = fadeOut(tween(200)) + shrinkVertically(tween(280, easing = FastOutSlowInEasing))
    ) {
        Column(Modifier.padding(bottom = 12.dp)) {
            NCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DotText("${index + 1}", 2.dp, LocalAccent.current)
                    Spacer(Modifier.width(12.dp))
                    Mono(type?.label ?: st.type, 14.sp, NC.Text, FontWeight.Bold, Modifier.weight(1f))
                    IconBtn(Ico.UP) { onUp() }
                    Spacer(Modifier.width(6.dp))
                    IconBtn(Ico.DOWN) { onDown() }
                    Spacer(Modifier.width(6.dp))
                    IconBtn(Ico.CLOSE) {
                        visible = false
                        scope.launch {
                            delay(300)
                            onDelete()
                        }
                    }
                }
                if (type != null) {
                    if (type.pickApp) {
                        Spacer(Modifier.height(10.dp))
                        NButton(if (st.a1.isBlank()) "Choose app" else Apps.label(ctx, st.a1), true) { onPickApp() }
                    }
                    type.hints.forEachIndexed { k, hint ->
                        Spacer(Modifier.height(10.dp))
                        NField(st.arg(k), hint) { v -> onChange { it.withArg(k, v) } }
                    }
                }
                Spacer(Modifier.height(6.dp))
                NSlider("Wait before this step", st.delayMs.toFloat(), 0f..5000f, 49, " ms") { v ->
                    onChange { it.copy(delayMs = (v / 100f).roundToInt() * 100) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorMain(
    prof: Profile, t: Trig, tc: TriggerCfg, fresh: String,
    save: ((TriggerCfg) -> TriggerCfg) -> Unit,
    upd: (String, (ActionStep) -> ActionStep) -> Unit,
    onClose: () -> Unit, onAdd: () -> Unit, onPickApp: (Int) -> Unit
) {
    val ctx = LocalContext.current
    val pid = prof.id

    fun move(i: Int, d: Int) = save { c ->
        val l = c.steps.toMutableList()
        val j = i + d
        if (j in l.indices) {
            val x = l.removeAt(i)
            l.add(j, x)
        }
        c.copy(steps = l)
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Row(
                Modifier.padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconBtn(Ico.BACK, onClick = onClose)
                Column {
                    DotText(t.tag, 2.6.dp, LocalAccent.current)
                    Spacer(Modifier.height(6.dp))
                    Mono("${t.label.uppercase()}  /  ${prof.name}", 11.sp, NC.Dim)
                }
            }
        }
        item {
            Column(Modifier.padding(bottom = 12.dp)) {
                NCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Mono(if (pid == "default") "ENABLED" else "OVERRIDE DEFAULT", 12.sp, NC.Text, FontWeight.Bold)
                            Mono("On with no actions = swallow the key.", 11.sp, NC.Dim)
                        }
                        NSwitch(tc.enabled) { v -> save { it.copy(enabled = v) } }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(bottom = 12.dp)) {
                NCard {
                    Mono("HAPTIC FEEDBACK", 11.sp, NC.Dim, FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HAPTICS.forEach { h ->
                            NChip(h, tc.haptic == h) {
                                save { it.copy(haptic = h) }
                                Haptics.play(ctx, h)
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(bottom = 12.dp)) { SectionLabel("Actions - run in order") }
        }
        itemsIndexed(tc.steps, key = { _, s -> s.id }) { i, st ->
            StepCard(
                modifier = Modifier.animateItemPlacement(),
                index = i, st = st, animateIn = st.id == fresh,
                onUp = { move(i, -1) }, onDown = { move(i, 1) },
                onDelete = { save { c -> c.copy(steps = c.steps.filter { it.id != st.id }) } },
                onPickApp = { onPickApp(i) },
                onChange = { f -> upd(st.id, f) }
            )
        }
        item {
            Row(Modifier.padding(top = 4.dp, bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NButton("+ Add action", true) { onAdd() }
                NButton("Test run") {
                    val svc = ButtonService.instance
                    if (svc == null) toast(ctx, "Enable the accessibility service first")
                    ActionRunner.run(svc ?: ctx, tc.steps)
                }
            }
        }
    }
}

@Composable
fun ActionPickerScreen(onPick: (ActionType) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IconBtn(Ico.BACK, onClick = onBack)
            DotText("ADD ACTION", 1.9.dp, Color.White)
        }
        var n = 0
        ActionType.values().groupBy { it.group }.forEach { (g, list) ->
            SectionLabel(g)
            list.forEach { a ->
                val idx = n++
                NCard(modifier = Modifier.stagger(idx), onClick = { onPick(a) }) { Mono(a.label, 14.sp, NC.Text) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* =============================== APP PICKER =============================== */

@Composable
fun AppIcon(pkg: String, size: Dp = 36.dp) {
    val ctx = LocalContext.current
    val bmp = remember(pkg) {
        runCatching { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    if (bmp != null) Image(bmp, null, Modifier.size(size)) else Spacer(Modifier.size(size))
}

@Composable
fun AppPickerScreen(initial: Set<String>, multi: Boolean, onDone: (Set<String>) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val apps = remember { Apps.list(ctx) }
    var q by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf(initial) }
    val acc = LocalAccent.current
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBtn(Ico.BACK, onClick = onBack)
            DotText(if (multi) "PICK APPS" else "PICK APP", 1.9.dp, Color.White)
            Spacer(Modifier.weight(1f))
            if (multi) NButton("Done", true) { onDone(sel) }
        }
        NField(q, "Search apps") { q = it }
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(apps.filter { it.label.contains(q, true) || it.pkg.contains(q, true) }, key = { it.pkg }) { a ->
                val on = a.pkg in sel
                val bg by animateColorAsState(if (on) acc.copy(alpha = 0.14f) else Color.Transparent, tween(240), label = "appBg")
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg)
                        .clickable {
                            if (multi) sel = if (on) sel - a.pkg else sel + a.pkg
                            else onDone(setOf(a.pkg))
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(a.pkg)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Mono(a.label, 14.sp, NC.Text, maxLines = 1)
                        Mono(a.pkg, 10.sp, NC.Dim, maxLines = 1)
                    }
                    val dotA by animateColorAsState(if (on) acc else Color.Transparent, tween(240), label = "appDot")
                    Box(Modifier.size(10.dp).clip(CircleShape).background(dotA))
                }
            }
        }
    }
}
