package com.nothingbutton.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Every gesture the Essential key can produce. */
enum class Trig(val label: String, val tag: String, val taps: Int) {
    TAP1("Single press", "1X", 1),
    TAP2("Double press", "2X", 2),
    TAP3("Triple press", "3X", 3),
    TAP4("Quadruple press", "4X", 4),
    LONG("Long press", "HOLD", 0)
}

/** Everything an action step can do. hints = text fields shown in the editor. */
enum class ActionType(
    val label: String,
    val group: String,
    val hints: List<String> = emptyList(),
    val pickApp: Boolean = false
) {
    LAUNCH_APP("Open app", "APPS", pickApp = true),
    OPEN_URL("Open link / URI", "APPS", listOf("URI  (https:// tel: geo: mailto: ...)")),
    CAMERA("Open camera", "APPS"),
    VIDEO("Open video recorder", "APPS"),
    ASSISTANT("Voice assistant", "APPS"),
    CUSTOM_INTENT("Custom intent (activity)", "APPS", listOf("Action", "Data URI (optional)", "Package (optional)")),
    BROADCAST("Send broadcast", "APPS", listOf("Action", "Package (optional)")),

    FLASHLIGHT("Toggle flashlight", "SYSTEM"),
    SCREENSHOT("Screenshot", "SYSTEM"),
    LOCK_SCREEN("Lock screen", "SYSTEM"),
    POWER_MENU("Power menu", "SYSTEM"),
    NOTIFICATIONS("Notification shade", "SYSTEM"),
    QUICK_SETTINGS("Quick settings", "SYSTEM"),
    SPLIT_SCREEN("Toggle split screen", "SYSTEM"),
    HOME("Home", "SYSTEM"),
    BACK("Back", "SYSTEM"),
    RECENTS("Recent apps", "SYSTEM"),

    PLAY_PAUSE("Media play / pause", "MEDIA"),
    NEXT("Media next", "MEDIA"),
    PREVIOUS("Media previous", "MEDIA"),
    STOP("Media stop", "MEDIA"),
    VOL_UP("Volume up", "MEDIA"),
    VOL_DOWN("Volume down", "MEDIA"),
    MUTE("Toggle mute", "MEDIA"),
    RINGER("Ring / vibrate toggle", "MEDIA"),

    SETTINGS("Open Settings", "PANELS"),
    WIFI_PANEL("Internet panel", "PANELS"),
    BT_SETTINGS("Bluetooth settings", "PANELS"),
    VOLUME_PANEL("Volume panel", "PANELS"),

    AUTOROTATE("Toggle auto-rotate", "DISPLAY"),
    BRIGHTNESS("Cycle brightness", "DISPLAY", listOf("Levels in %, e.g. 15,50,100")),

    CLIPBOARD("Copy text to clipboard", "UTILITY", listOf("Text")),
    TOAST("Show message", "UTILITY", listOf("Message"))
}

val HAPTICS = listOf("NONE", "TICK", "CLICK", "DOUBLE", "HEAVY")

@Serializable
data class KeySig(val scan: Int, val code: Int, val name: String = "")

@Serializable
data class ActionStep(
    val type: String,
    val a1: String = "",
    val a2: String = "",
    val a3: String = "",
    val delayMs: Int = 0,
    val id: String = java.util.UUID.randomUUID().toString().take(8)
)

@Serializable
data class TriggerCfg(
    val enabled: Boolean = false,
    val steps: List<ActionStep> = emptyList(),
    val haptic: String = "CLICK"
)

@Serializable
data class Profile(
    val id: String,
    val name: String,
    val packages: List<String> = emptyList(),
    val enabled: Boolean = true,
    val lock: String = "ANY",
    val triggers: Map<String, TriggerCfg> = emptyMap()
)

@Serializable
data class Config(
    val enabled: Boolean = true,
    val consume: Boolean = true,
    val tapWindowMs: Int = 280,
    val longPressMs: Int = 500,
    val keys: List<KeySig> = emptyList(),
    val profiles: List<Profile> = listOf(Profile("default", "DEFAULT")),
    val accent: Long = 0xFFD71921,
    val dotGrid: Boolean = true,
    val gridSpacing: Int = 18,
    val gridAlpha: Int = 22,
    val radius: Int = 22
)

fun Config.withTrigger(pid: String, t: Trig, f: (TriggerCfg) -> TriggerCfg): Config =
    copy(profiles = profiles.map {
        if (it.id == pid) it.copy(triggers = it.triggers + (t.name to f(it.triggers[t.name] ?: TriggerCfg()))) else it
    })

object Store {
    private lateinit var prefs: SharedPreferences
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val config = MutableStateFlow(Config())

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences("nothingbutton", Context.MODE_PRIVATE)
        prefs.getString("cfg", null)?.let { s ->
            runCatching { config.value = normalize(json.decodeFromString<Config>(s)) }
        }
    }

    private fun normalize(c: Config): Config =
        if (c.profiles.any { it.id == "default" }) c
        else c.copy(profiles = listOf(Profile("default", "DEFAULT")) + c.profiles)

    fun update(f: (Config) -> Config) {
        config.value = normalize(f(config.value))
        if (::prefs.isInitialized) prefs.edit().putString("cfg", json.encodeToString(config.value)).apply()
    }

    fun replace(c: Config) = update { c }
}

object Resolver {
    /** Set by the service on every key press: is the lock screen showing? */
    @Volatile
    var locked = false

    /**
     * Profiles are checked in order. A profile applies when the foreground app matches
     * (no apps selected = any app) and the lock-state condition matches, and its trigger is on.
     * Otherwise DEFAULT is used.
     */
    fun resolve(cfg: Config, fg: String, t: Trig): TriggerCfg? {
        for (p in cfg.profiles) {
            if (p.id == "default" || !p.enabled) continue
            if (p.packages.isNotEmpty() && fg !in p.packages) continue
            if (p.lock == "LOCKED" && !locked) continue
            if (p.lock == "UNLOCKED" && locked) continue
            val tc = p.triggers[t.name]
            if (tc != null && tc.enabled) return tc
        }
        val d = cfg.profiles.firstOrNull { it.id == "default" }?.triggers?.get(t.name)
        return if (d != null && d.enabled) d else null
    }
}

class Preset(val name: String, private val map: Map<Trig, List<ActionType>>) {
    fun build(): Map<String, TriggerCfg> =
        map.entries.associate { (t, l) -> t.name to TriggerCfg(true, l.map { ActionStep(it.name) }, "CLICK") }
}

val PRESETS = listOf(
    Preset("Torch + Camera", mapOf(
        Trig.TAP1 to listOf(ActionType.FLASHLIGHT),
        Trig.TAP2 to listOf(ActionType.CAMERA),
        Trig.LONG to listOf(ActionType.SCREENSHOT)
    )),
    Preset("Media", mapOf(
        Trig.TAP1 to listOf(ActionType.PLAY_PAUSE),
        Trig.TAP2 to listOf(ActionType.NEXT),
        Trig.TAP3 to listOf(ActionType.PREVIOUS),
        Trig.LONG to listOf(ActionType.MUTE)
    )),
    Preset("Utility", mapOf(
        Trig.TAP1 to listOf(ActionType.SCREENSHOT),
        Trig.TAP2 to listOf(ActionType.FLASHLIGHT),
        Trig.LONG to listOf(ActionType.ASSISTANT)
    ))
)

sealed interface Overlay {
    data class Editor(val pid: String, val t: Trig) : Overlay
    data class ProfileApps(val pid: String) : Overlay
}

object Ui {
    val tick = mutableIntStateOf(0)
    val overlay = mutableStateOf<Overlay?>(null)
}
