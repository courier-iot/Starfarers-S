package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.CREW
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.OfflineReport
import com.courieriot.starfarers.game.ORES
import com.courieriot.starfarers.game.RESEARCH
import com.courieriot.starfarers.game.SHIP_UPGRADES
import com.courieriot.starfarers.game.TUTORIAL
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.fmtTime

private data class TabDef(val glyph: String, val label: String)

private val TABS = listOf(
    TabDef("◎", "SCAN"),
    TabDef("▦", "STATION"),
    TabDef("✈", "CREW"),
    TabDef("✵", "MAP"),
    TabDef("⌬", "LAB"),
    TabDef("✺", "NOVA"),
)

private fun crewAlert(s: GameState): Boolean =
    s.newLoot || s.crew.indices.any { s.crew[it].unlocked && s.data >= Calc.levelCost(s, it) } ||
        CREW.indices.any { !s.crew[it].unlocked && s.credits >= CREW[it].unlockCost }

private fun mapAlert(s: GameState): Boolean = SHIP_UPGRADES.any {
    Calc.su(s, it.id) < it.max && s.ore.getOrElse(it.ore) { 0.0 } >= Calc.shipUpCost(s, it)
}

private fun labAlert(s: GameState): Boolean = RESEARCH.any {
    Calc.r(s, it.id) < it.max && Calc.researchUnlocked(s, it) && s.data >= Calc.researchCost(s, it)
}

@Composable
fun App(vm: GameViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    val s = vm.state

    val view = LocalView.current
    val keepAwake = vm.settings.keepAwake
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        containerColor = Neon.Bg,
        topBar = { ResourceBar(s) { showSettings = true } },
        bottomBar = {
            NavigationBar(containerColor = Neon.Panel) {
                TABS.forEachIndexed { i, t ->
                    val alert = when (i) {
                        2 -> crewAlert(s)
                        3 -> mapAlert(s)
                        4 -> labAlert(s)
                        5 -> Calc.chipsOnReset(s) >= 1
                        else -> false
                    }
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = {
                            Box {
                                Text(t.glyph, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                if (alert && tab != i) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 7.dp, y = (-2).dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Neon.Magenta),
                                    )
                                }
                            }
                        },
                        label = { Text(t.label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Neon.Cyan,
                            selectedTextColor = Neon.Cyan,
                            unselectedIconColor = Neon.Dim,
                            unselectedTextColor = Neon.Dim,
                            indicatorColor = Neon.Cyan.copy(alpha = 0.15f),
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            Starfield(Modifier.fillMaxSize())
            when (tab) {
                0 -> HackScreen(vm)
                1 -> CityScreen(vm)
                2 -> CrewScreen(vm)
                3 -> MapScreen(vm)
                4 -> ResearchScreen(vm)
                else -> GhostScreen(vm)
            }
        }
    }

    val off = vm.offline
    if (off != null) {
        OfflineDialog(off) { vm.dismissOffline() }
    } else if (vm.tutorialActive) {
        val step = TUTORIAL[vm.settings.tutorialStep]
        LaunchedEffect(vm.settings.tutorialStep) { tab = step.tab }
        TutorialDialog(
            title = step.title,
            body = step.body,
            index = vm.settings.tutorialStep,
            count = TUTORIAL.size,
            onNext = { vm.nextTutorial() },
            onSkip = { vm.skipTutorial() },
        )
    }

    if (showSettings) {
        SettingsDialog(vm) { showSettings = false }
    }
}

@Composable
private fun ResourceBar(s: GameState, onSettings: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Neon.Panel)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("¢ ${fmt(s.credits)}", color = Neon.Yellow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("+${fmt(Calc.cps(s))}/s", color = Neon.Dim, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("◈ ${fmt(s.data)}", color = Neon.Green, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (s.chips > 0) Text("✧ ${fmt(s.chips.toDouble())}", color = Neon.Magenta, fontSize = 12.sp)
            }
            Text(
                "⚙",
                color = Neon.Dim,
                fontSize = 22.sp,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettings)
                    .padding(8.dp),
            )
        }
        if (s.overclockLeft > 0) {
            Text(
                "⚡ OVERDRIVE x2 — ${fmtTime(s.overclockLeft)}",
                color = Neon.Magenta,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, bottom = 4.dp),
            )
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(Neon.Cyan.copy(alpha = 0.4f)))
    }
}

@Composable
private fun OfflineDialog(r: OfflineReport, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.Panel,
        confirmButton = { TextButton(onClick = onDismiss) { Text("RESUME COMMAND", color = Neon.Cyan) } },
        title = { Text("WHILE YOU WERE AWAY", color = Neon.Magenta, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Away: ${fmtTime(r.seconds)}" + if (r.capped) " (capped)" else "", color = Neon.Text)
                Spacer(Modifier.height(8.dp))
                Text("+ ¢ ${fmt(r.credits)}", color = Neon.Yellow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("+ ◈ ${fmt(r.data)}", color = Neon.Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                r.ore.forEachIndexed { o, amt ->
                    if (amt >= 1) Text("+ ${ORES[o].symbol} ${fmt(amt)} ${ORES[o].name}", color = Color(ORES[o].color), fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                Dim("Your station and crew ran at ${(r.efficiency * 100).toInt()}% efficiency on autopilot.")
            }
        },
    )
}

@Composable
private fun TutorialDialog(
    title: String,
    body: String,
    index: Int,
    count: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = Neon.Panel,
        title = { Text(title, color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column {
                Text(body, color = Neon.Text, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Dim("${index + 1} / $count")
            }
        },
        confirmButton = {
            TextButton(onClick = onNext) {
                Text(if (index + 1 >= count) "LET'S FLY" else "NEXT", color = Neon.Cyan)
            }
        },
        dismissButton = {
            if (index + 1 < count) TextButton(onClick = onSkip) { Text("SKIP", color = Neon.Dim) }
        },
    )
}
