package com.nothingbutton.app

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Shared, in-memory only. Nothing here is ever written to disk or sent anywhere. */
object KeyBus {
    var learning by mutableStateOf(false)
    var monitoring by mutableStateOf(false)
    var last by mutableStateOf("-")

    /** Live hardware feedback used by the animated key on screen. */
    var isDown by mutableStateOf(false)
    var downCount by mutableIntStateOf(0)
    var fireCount by mutableIntStateOf(0)
    var learnedCount by mutableIntStateOf(0)
    var lastTrig by mutableStateOf("")
    var lastTag by mutableStateOf("")
    val log = mutableStateListOf<String>()

    fun push(s: String) {
        log.add(0, s)
        while (log.size > 14) log.removeAt(log.lastIndex)
    }
}

class ButtonService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ButtonService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var foreground = ""
    private var tapCount = 0
    private var downActive = false
    private var longFired = false
    private var longRunnable: Runnable? = null
    private var tapRunnable: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Store.init(applicationContext)
        Torch.warm(applicationContext)
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null || e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val p = e.packageName?.toString() ?: return
        val ime = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        if (p == "com.android.systemui" || p == ime) return
        foreground = p
    }

    private fun describe(e: KeyEvent): String {
        val a = if (e.action == KeyEvent.ACTION_DOWN) "DOWN" else if (e.action == KeyEvent.ACTION_UP) "UP  " else "${e.action}"
        return "$a code=${e.keyCode} scan=${e.scanCode} ${e.device?.name ?: ""}"
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        // 1) learning mode: grab the next non-system key
        if (KeyBus.learning) {
            val kc = event.keyCode
            val ignore = kc == KeyEvent.KEYCODE_VOLUME_UP || kc == KeyEvent.KEYCODE_VOLUME_DOWN ||
                kc == KeyEvent.KEYCODE_VOLUME_MUTE || kc == KeyEvent.KEYCODE_POWER
            if (ignore) return false
            if (event.repeatCount == 0) {
                val sig = KeySig(event.scanCode, event.keyCode, event.device?.name ?: "")
                Store.update { c -> c.copy(keys = (c.keys + sig).distinctBy { it.scan to it.code }) }
                KeyBus.learning = false
                KeyBus.learnedCount++
                KeyBus.last = "LEARNED code=${sig.code} scan=${sig.scan}"
            }
            return true
        }

        if (KeyBus.monitoring) KeyBus.push(describe(event))

        val cfg = Store.config.value
        if (!cfg.enabled) return false
        if (cfg.keys.none { it.scan == event.scanCode && it.code == event.keyCode }) return false

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            Resolver.locked = runCatching {
                (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
            }.getOrDefault(false)
        }
        when (event.action) {
            KeyEvent.ACTION_DOWN -> onDown(event, cfg)
            KeyEvent.ACTION_UP -> onUp(cfg)
        }
        return cfg.consume
    }

    private fun onDown(event: KeyEvent, cfg: Config) {
        if (event.repeatCount > 0) return
        KeyBus.isDown = true
        KeyBus.downCount++
        tapRunnable?.let { handler.removeCallbacks(it) }
        downActive = true
        longFired = false
        val r = Runnable {
            if (downActive && Resolver.resolve(Store.config.value, foreground, Trig.LONG) != null) {
                longFired = true
                tapCount = 0
                fire(Trig.LONG)
            }
        }
        longRunnable = r
        handler.postDelayed(r, cfg.longPressMs.toLong())
    }

    private fun onUp(cfg: Config) {
        KeyBus.isDown = false
        if (!downActive) return
        downActive = false
        longRunnable?.let { handler.removeCallbacks(it) }
        if (longFired) {
            longFired = false
            return
        }
        tapCount++
        // highest tap-count that actually has something assigned
        val top = Trig.values().filter { it.taps > 0 }
            .lastOrNull { Resolver.resolve(cfg, foreground, it) != null }?.taps ?: 0
        if (top == 0) {
            tapCount = 0
            return
        }
        if (tapCount >= top) {
            val n = tapCount
            tapCount = 0
            fireTap(n)
        } else {
            // zero-delay trick: we only wait when a higher tap-count could still follow
            val r = Runnable {
                val n = tapCount
                tapCount = 0
                fireTap(n)
            }
            tapRunnable = r
            handler.postDelayed(r, cfg.tapWindowMs.toLong())
        }
    }

    private fun fireTap(n: Int) {
        Trig.values().firstOrNull { it.taps == n }?.let { fire(it) }
    }

    private fun fire(t: Trig) {
        val tc = Resolver.resolve(Store.config.value, foreground, t) ?: return
        Haptics.play(this, tc.haptic)
        KeyBus.last = "${t.label.uppercase()} -> ${tc.steps.size} action(s)"
        KeyBus.lastTrig = t.name
        KeyBus.lastTag = t.tag
        KeyBus.fireCount++
        ActionRunner.run(this, tc.steps)
    }
}
