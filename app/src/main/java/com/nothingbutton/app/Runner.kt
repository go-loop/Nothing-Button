package com.nothingbutton.app

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast

data class AppInfo(val label: String, val pkg: String)

object Apps {
    fun list(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    fun label(ctx: Context, pkg: String): String =
        runCatching {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
}

object Perm {
    fun a11y(ctx: Context): Boolean {
        val s = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = android.content.ComponentName(ctx, ButtonService::class.java)
        return s.split(':').any {
            it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true)
        }
    }
    fun overlay(ctx: Context) = Settings.canDrawOverlays(ctx)
    fun writeSettings(ctx: Context) = Settings.System.canWrite(ctx)
    fun battery(ctx: Context) =
        (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)
}

object Haptics {
    fun play(ctx: Context, name: String) {
        val id = when (name) {
            "TICK" -> VibrationEffect.EFFECT_TICK
            "CLICK" -> VibrationEffect.EFFECT_CLICK
            "DOUBLE" -> VibrationEffect.EFFECT_DOUBLE_CLICK
            "HEAVY" -> VibrationEffect.EFFECT_HEAVY_CLICK
            else -> return
        }
        runCatching {
            val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createPredefined(id))
        }
    }
}

object Torch {
    private var on = false
    private var id: String? = null
    private var registered = false

    private fun init(ctx: Context) {
        if (registered) return
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        id = cm.cameraIdList.firstOrNull {
            val c = cm.getCameraCharacteristics(it)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
        cm.registerTorchCallback(object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == id) on = enabled
            }
        }, Handler(Looper.getMainLooper()))
        registered = true
    }

    fun warm(ctx: Context) { runCatching { init(ctx) } }

    fun toggle(ctx: Context) {
        init(ctx)
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        id?.let { cm.setTorchMode(it, !on) }
    }
}

fun toast(ctx: Context, msg: String) =
    Toast.makeText(ctx.applicationContext, msg, Toast.LENGTH_SHORT).show()

fun ActionStep.describe(ctx: Context): String {
    val t = runCatching { ActionType.valueOf(type) }.getOrNull() ?: return type
    val arg = when {
        t.pickApp -> if (a1.isBlank()) "?" else Apps.label(ctx, a1)
        t.hints.isNotEmpty() -> a1.take(22)
        else -> ""
    }
    return if (arg.isBlank()) t.label else "${t.label}: $arg"
}

object ActionRunner {
    private val h = Handler(Looper.getMainLooper())

    /** Runs steps in order. Each step's delay is added on top of the previous one. */
    fun run(ctx: Context, steps: List<ActionStep>) {
        var t = 0L
        for (s in steps) {
            t += s.delayMs.toLong()
            if (t == 0L) safe(ctx, s) else h.postDelayed({ safe(ctx, s) }, t)
        }
    }

    private fun safe(ctx: Context, s: ActionStep) {
        try {
            exec(ctx, s)
        } catch (e: Throwable) {
            toast(ctx, "Nothing Button: ${s.type} failed")
        }
    }

    private fun start(ctx: Context, i: Intent) {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun media(ctx: Context, code: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun volume(ctx: Context, dir: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
    }

    private fun exec(ctx: Context, s: ActionStep) {
        val svc = ctx as? AccessibilityService
        val type = runCatching { ActionType.valueOf(s.type) }.getOrNull() ?: return
        when (type) {
            ActionType.LAUNCH_APP -> ctx.packageManager.getLaunchIntentForPackage(s.a1)?.let { start(ctx, it) }
            ActionType.OPEN_URL -> start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(s.a1)))
            ActionType.CAMERA -> start(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            ActionType.VIDEO -> start(ctx, Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA))
            ActionType.ASSISTANT -> try {
                start(ctx, Intent(Intent.ACTION_VOICE_COMMAND))
            } catch (e: Throwable) {
                start(ctx, Intent(Intent.ACTION_ASSIST))
            }
            ActionType.CUSTOM_INTENT -> start(ctx, Intent(s.a1).apply {
                if (s.a2.isNotBlank()) data = Uri.parse(s.a2)
                if (s.a3.isNotBlank()) setPackage(s.a3)
            })
            ActionType.BROADCAST -> ctx.sendBroadcast(Intent(s.a1).apply {
                if (s.a2.isNotBlank()) setPackage(s.a2)
            })

            ActionType.FLASHLIGHT -> Torch.toggle(ctx)
            ActionType.SCREENSHOT -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            ActionType.LOCK_SCREEN -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            ActionType.POWER_MENU -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            ActionType.NOTIFICATIONS -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            ActionType.QUICK_SETTINGS -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            ActionType.SPLIT_SCREEN -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            ActionType.HOME -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            ActionType.BACK -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            ActionType.RECENTS -> svc?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)

            ActionType.PLAY_PAUSE -> media(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            ActionType.NEXT -> media(ctx, KeyEvent.KEYCODE_MEDIA_NEXT)
            ActionType.PREVIOUS -> media(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            ActionType.STOP -> media(ctx, KeyEvent.KEYCODE_MEDIA_STOP)
            ActionType.VOL_UP -> volume(ctx, AudioManager.ADJUST_RAISE)
            ActionType.VOL_DOWN -> volume(ctx, AudioManager.ADJUST_LOWER)
            ActionType.MUTE -> volume(ctx, AudioManager.ADJUST_TOGGLE_MUTE)
            ActionType.RINGER -> {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.ringerMode = if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL)
                    AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_NORMAL
            }

            ActionType.SETTINGS -> start(ctx, Intent(Settings.ACTION_SETTINGS))
            ActionType.WIFI_PANEL -> start(ctx, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            ActionType.BT_SETTINGS -> start(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            ActionType.VOLUME_PANEL -> start(ctx, Intent(Settings.Panel.ACTION_VOLUME))

            ActionType.AUTOROTATE -> {
                if (!Settings.System.canWrite(ctx)) {
                    toast(ctx, "Grant 'Modify system settings' in Nothing Button > TUNE")
                } else {
                    val cr = ctx.contentResolver
                    val cur = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
                    Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, if (cur == 0) 1 else 0)
                }
            }
            ActionType.BRIGHTNESS -> {
                if (!Settings.System.canWrite(ctx)) {
                    toast(ctx, "Grant 'Modify system settings' in Nothing Button > TUNE")
                } else {
                    val levels = s.a1.split(',').mapNotNull { it.trim().toIntOrNull() }
                        .filter { it in 1..100 }.ifEmpty { listOf(15, 50, 100) }
                    val cr = ctx.contentResolver
                    val cur = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255
                    val next = levels.firstOrNull { it > cur + 2 } ?: levels.first()
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, next * 255 / 100)
                    toast(ctx, "Brightness $next%")
                }
            }

            ActionType.CLIPBOARD -> {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Nothing Button", s.a1))
            }
            ActionType.TOAST -> toast(ctx, s.a1)
        }
    }
}
