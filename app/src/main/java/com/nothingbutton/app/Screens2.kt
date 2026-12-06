package com.nothingbutton.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private const val ADB_CMD = "adb shell pm disable-user --user 0 com.nothing.ntessentialrecorder"

private val ENTER = fadeIn(tween(300)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = 380f))
private val EXIT = fadeOut(tween(180)) + shrinkVertically(tween(260))

/* =============================== KEY TAB =============================== */

@Composable
private fun StepRow(no: String, title: String, sub: String, done: Boolean, content: @Composable () -> Unit = {}) {
    val acc = LocalAccent.current
    val c by animateColorAsState(if (done) acc else NC.Line, tween(420), label = "stepDot")
    val sc by animateDpAsState(if (done) 14.dp else 10.dp, spring(dampingRatio = 0.5f, stiffness = 420f), label = "stepSz")
    NCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.width(34.dp).height(24.dp), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.size(sc).clip(CircleShape).background(c))
            }
            Column(Modifier.weight(1f)) {
                Mono("$no  $title", 12.sp, NC.Text, FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Mono(sub, 11.sp, NC.Dim)
                content()
            }
        }
    }
}

@Composable
fun KeyScreen() {
    val cfg by Store.config.collectAsState()
    val ctx = LocalContext.current
    val a11y = remember(Ui.tick.intValue) { Perm.a11y(ctx) }
    var secs by remember { mutableStateOf(0) }
    var paired by remember { mutableStateOf(false) }

    LaunchedEffect(KeyBus.learning) {
        if (KeyBus.learning) {
            secs = 15
            while (secs > 0 && KeyBus.learning) {
                delay(1000)
                secs--
            }
            KeyBus.learning = false
        }
    }
    LaunchedEffect(KeyBus.learnedCount) {
        if (KeyBus.learnedCount > 0) {
            paired = true
            delay(2200)
            paired = false
        }
    }
    DisposableEffect(Unit) {
        onDispose { KeyBus.learning = false; KeyBus.monitoring = false }
    }

    val caption = when {
        KeyBus.learning -> "$secs"
        paired -> "PAIRED"
        else -> ""
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KeyHero(290.dp, searching = KeyBus.learning, active = a11y, caption = caption)

        StepRow("01", "SERVICE", if (a11y) "Accessibility service is on." else "Needed to hear the physical key.", a11y) {
            if (!a11y) {
                Spacer(Modifier.height(10.dp))
                NButton("Enable", true) {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }

        StepRow(
            "02", "PAIR THE KEY",
            if (KeyBus.learning) "Press the Essential key now." else "Tap Learn, then press the key once.",
            cfg.keys.isNotEmpty()
        ) {
            Spacer(Modifier.height(10.dp))
            if (KeyBus.learning) NButton("Cancel") { KeyBus.learning = false }
            else NButton(if (cfg.keys.isEmpty()) "Learn" else "Learn another", true) {
                if (!Perm.a11y(ctx)) toast(ctx, "Turn the accessibility service on first")
                else KeyBus.learning = true
            }
        }

        StepRow("03", "TEST", "Press the key. The dots above should ripple.", KeyBus.downCount > 0) {
            Spacer(Modifier.height(6.dp))
            Mono("Last: ${KeyBus.last}", 11.sp, NC.Dim)
            Mono("Service: " + if (ButtonService.instance != null) "connected" else "not running", 11.sp, NC.Dim)
        }

        AnimatedVisibility(visible = cfg.keys.isNotEmpty(), enter = ENTER, exit = EXIT) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Paired keys")
                cfg.keys.forEach { k ->
                    NCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Mono("code ${k.code}  /  scan ${k.scan}", 14.sp, NC.Text, FontWeight.Bold)
                                Mono(k.name.ifBlank { "unknown device" }, 11.sp, NC.Dim)
                            }
                            IconBtn(Ico.CLOSE) { Store.update { c -> c.copy(keys = c.keys.filter { it != k }) } }
                        }
                    }
                }
            }
        }

        SectionLabel("Tools")
        NCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Mono("LIVE KEY MONITOR", 12.sp, NC.Text, FontWeight.Bold)
                    Mono("Raw key events. Memory only.", 11.sp, NC.Dim)
                }
                NSwitch(KeyBus.monitoring) { v -> KeyBus.monitoring = v; if (!v) KeyBus.log.clear() }
            }
            AnimatedVisibility(visible = KeyBus.monitoring, enter = ENTER, exit = EXIT) {
                Column(Modifier.padding(top = 10.dp)) {
                    if (KeyBus.log.isEmpty()) Mono("Press any key...", 12.sp, NC.Dim)
                    KeyBus.log.forEach { Mono(it, 11.sp, NC.Text, maxLines = 1) }
                }
            }
        }

        NCard {
            Mono("IF ESSENTIAL SPACE STILL OPENS", 12.sp, NC.Text, FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Mono(
                "Some Nothing OS builds hand the key to Essential Space before apps see it. " +
                    "If so, disable its recorder once from a PC:",
                12.sp, NC.Dim
            )
            Spacer(Modifier.height(8.dp))
            Mono(ADB_CMD, 11.sp, NC.Text)
            Spacer(Modifier.height(12.dp))
            NButton("Copy command") {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("adb", ADB_CMD))
                toast(ctx, "Copied")
            }
            Spacer(Modifier.height(6.dp))
            Mono("Undo any time with 'pm enable' instead.", 11.sp, NC.Dim)
        }
        Spacer(Modifier.height(10.dp))
    }
}

/* =============================== TUNE TAB =============================== */

@Composable
private fun PermRow(label: String, ok: Boolean, note: String, onGrant: () -> Unit) {
    val acc = LocalAccent.current
    val c by animateColorAsState(if (ok) acc else NC.Line, tween(400), label = "permDot")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Mono(label, 13.sp, NC.Text, FontWeight.Bold)
            Mono(note, 11.sp, NC.Dim)
        }
        if (!ok) NButton("Grant", onClick = onGrant) else Mono("OK", 12.sp, NC.Dim, FontWeight.Bold)
    }
}

@Composable
fun TuneScreen() {
    val cfg by Store.config.collectAsState()
    val ctx = LocalContext.current
    val tick = Ui.tick.intValue
    var confirmReset by remember { mutableStateOf(false) }
    val pkg = Uri.parse("package:" + ctx.packageName)
    fun go(i: Intent) = ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionLabel("Timing")
        NCard {
            NSlider("Multi-tap window", cfg.tapWindowMs.toFloat(), 120f..600f, 47, " ms") { v ->
                Store.update { it.copy(tapWindowMs = v.toInt()) }
            }
            Mono("Time allowed between taps for double / triple press.", 11.sp, NC.Dim)
            Spacer(Modifier.height(14.dp))
            NSlider("Long-press time", cfg.longPressMs.toFloat(), 250f..1500f, 24, " ms") { v ->
                Store.update { it.copy(longPressMs = v.toInt()) }
            }
        }

        SectionLabel("Behaviour")
        NCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Mono("BLOCK SYSTEM ACTION", 12.sp, NC.Text, FontWeight.Bold)
                    Mono("Swallow the key so the system does not also react.", 11.sp, NC.Dim)
                }
                NSwitch(cfg.consume) { v -> Store.update { it.copy(consume = v) } }
            }
        }

        SectionLabel("Permissions")
        NCard {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                PermRow("Accessibility service", remember(tick) { Perm.a11y(ctx) }, "Required. Hears only your paired key.") {
                    go(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                PermRow("Display over other apps", remember(tick) { Perm.overlay(ctx) }, "Makes launching apps from the key reliable.") {
                    go(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg))
                }
                PermRow("Modify system settings", remember(tick) { Perm.writeSettings(ctx) }, "Only for auto-rotate and brightness.") {
                    go(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkg))
                }
                PermRow("Unrestricted battery", remember(tick) { Perm.battery(ctx) }, "Stops the system killing the service.") {
                    go(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
        }

        SectionLabel("Privacy")
        NCard {
            Mono(
                "Nothing Button has no internet permission, no analytics and no cloud backup. " +
                    "Your setup lives only in this app's private storage on this phone.",
                12.sp, NC.Dim
            )
        }

        if (confirmReset) NButton("Tap again to reset everything", true) {
            Store.replace(Config()); confirmReset = false
        } else NButton("Reset all settings") { confirmReset = true }
        Spacer(Modifier.height(10.dp))
    }
}

/* =============================== LOOK TAB =============================== */

@Composable
private fun Swatch(color: Long, selected: Boolean, onClick: () -> Unit) {
    val size by animateDpAsState(if (selected) 40.dp else 30.dp, spring(dampingRatio = 0.5f, stiffness = 420f), label = "swSize")
    val ring by animateColorAsState(if (selected) Color.White else Color.Transparent, tween(250), label = "swRing")
    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size).clip(CircleShape).background(Color(color))
                .border(2.dp, ring, CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
        )
    }
}

@Composable
fun LookScreen() {
    val cfg by Store.config.collectAsState()
    val ctx = LocalContext.current

    val exp = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openOutputStream(uri)!!.use {
                    it.write(Store.json.encodeToString(Store.config.value).toByteArray())
                }
            }.onSuccess { toast(ctx, "Exported") }.onFailure { toast(ctx, "Export failed") }
        }
    }
    val imp = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val s = ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                Store.replace(Store.json.decodeFromString<Config>(s))
            }.onSuccess { toast(ctx, "Imported") }.onFailure { toast(ctx, "Not a Nothing Button file") }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionLabel("Accent")
        NCard {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ACCENTS.forEach { a -> Swatch(a, cfg.accent == a) { Store.update { it.copy(accent = a) } } }
            }
        }

        SectionLabel("Surface")
        NCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mono("DOT-GRID BACKGROUND", 12.sp, NC.Text, FontWeight.Bold, Modifier.weight(1f))
                NSwitch(cfg.dotGrid) { v -> Store.update { it.copy(dotGrid = v) } }
            }
            AnimatedVisibility(visible = cfg.dotGrid, enter = ENTER, exit = EXIT) {
                Column(Modifier.padding(top = 10.dp)) {
                    NSlider("Dot spacing", cfg.gridSpacing.toFloat(), 10f..34f, 23, " dp") { v ->
                        Store.update { it.copy(gridSpacing = v.toInt()) }
                    }
                    Spacer(Modifier.height(8.dp))
                    NSlider("Dot brightness", cfg.gridAlpha.toFloat(), 4f..60f, 55, " %") { v ->
                        Store.update { it.copy(gridAlpha = v.toInt()) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            NSlider("Corner radius", cfg.radius.toFloat(), 4f..38f, 33, " dp") { v ->
                Store.update { it.copy(radius = v.toInt()) }
            }
        }

        SectionLabel("Backup (files stay on your phone)")
        NCard {
            Mono("Export your whole setup to a JSON file, or load one back.", 12.sp, NC.Dim)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NButton("Export", true) { exp.launch("nothing-button-config.json") }
                NButton("Import") { imp.launch(arrayOf("*/*")) }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
