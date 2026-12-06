package com.nothingbutton.app

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT)
        )
        setContent { Root() }
    }

    override fun onResume() {
        super.onResume()
        Ui.tick.intValue = Ui.tick.intValue + 1
    }
}

@Composable
private fun NavPill(tab: Int, onTab: (Int) -> Unit) {
    val acc = LocalAccent.current
    val haptic = LocalHapticFeedback.current
    val labels = listOf("MAP", "KEY", "TUNE", "LOOK")
    val shape = RoundedCornerShape(30.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp).height(58.dp)
            .clip(shape).background(NC.Card).border(1.dp, NC.Line, shape)
    ) {
        val w = maxWidth / labels.size
        val x by animateDpAsState(w * tab, spring(dampingRatio = 0.72f, stiffness = 380f), label = "navX")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().padding(5.dp)
                .clip(CircleShape).background(acc.copy(alpha = 0.16f)).border(1.dp, acc.copy(alpha = 0.85f), CircleShape)
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { i, l ->
                val c by animateColorAsState(if (tab == i) Color.White else NC.Dim, tween(260), label = "navC")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null
                    ) {
                        if (tab != i) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTab(i)
                    },
                    contentAlignment = Alignment.Center
                ) { DotText(l, 1.5.dp, c) }
            }
        }
    }
}

@Composable
fun Root() {
    val cfg by Store.config.collectAsState()
    val accent by animateColorAsState(Color(cfg.accent), tween(500), label = "accent")
    var tab by rememberSaveable { mutableStateOf(0) }
    var profileId by rememberSaveable { mutableStateOf("default") }
    var selName by rememberSaveable { mutableStateOf(Trig.TAP1.name) }
    val sel = runCatching { Trig.valueOf(selName) }.getOrDefault(Trig.TAP1)
    val ov = Ui.overlay.value
    val last = remember { arrayOfNulls<Overlay>(1) }
    if (ov != null) last[0] = ov

    BackHandler(enabled = ov != null) { Ui.overlay.value = null }

    val grid: Modifier =
        if (cfg.dotGrid) Modifier.dotGrid(cfg.gridSpacing.dp, cfg.gridAlpha / 100f, Color.White) else Modifier

    CompositionLocalProvider(LocalAccent provides accent, LocalRadius provides cfg.radius.dp) {
        MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = NC.Bg, surface = NC.Card)) {
            Box(Modifier.fillMaxSize().background(NC.Bg).then(grid)) {
                Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) { DotText("NOTHING BUTTON", 1.5.dp, Color.White) }

                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(300, 90)) +
                                slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { dir * it / 9 }) togetherWith
                                (fadeOut(tween(160)) +
                                    slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -dir * it / 9 })
                        },
                        label = "tabs"
                    ) { t ->
                        when (t) {
                            0 -> MapScreen(profileId, { profileId = it }, sel, { selName = it.name })
                            1 -> KeyScreen()
                            2 -> TuneScreen()
                            else -> LookScreen()
                        }
                    }
                    NavPill(tab) { tab = it }
                }

                AnimatedVisibility(
                    visible = ov != null,
                    enter = slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(300)),
                    exit = slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(240))
                ) {
                    Box(Modifier.fillMaxSize().background(NC.Bg).then(grid)) {
                        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                            when (val o = last[0]) {
                                is Overlay.Editor -> EditorScreen(o.pid, o.t) { Ui.overlay.value = null }
                                is Overlay.ProfileApps -> {
                                    val prof = cfg.profiles.firstOrNull { it.id == o.pid }
                                    AppPickerScreen(
                                        initial = prof?.packages?.toSet() ?: emptySet(), multi = true,
                                        onDone = { s ->
                                            Store.update { c ->
                                                c.copy(profiles = c.profiles.map { if (it.id == o.pid) it.copy(packages = s.toList()) else it })
                                            }
                                            Ui.overlay.value = null
                                        },
                                        onBack = { Ui.overlay.value = null }
                                    )
                                }
                                null -> {}
                            }
                        }
                    }
                }
            }
        }
    }
}
