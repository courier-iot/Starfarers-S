package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.OfflineReport
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.fmtTime

private data class TabDef(val glyph: String, val label: String)

private val TABS = listOf(
    TabDef("◎", "SCAN"),
    TabDef("▦", "STATION"),
    TabDef("✈", "CREW"),
    TabDef("⌬", "LAB"),
    TabDef("✺", "NOVA"),
)

@Composable
fun App(vm: GameViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val s = vm.state

    Scaffold(
        containerColor = Neon.Bg,
        topBar = { ResourceBar(s) },
        bottomBar = {
            NavigationBar(containerColor = Neon.Panel) {
                TABS.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(t.glyph, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                        label = { Text(t.label, fontSize = 10.sp) },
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
                3 -> ResearchScreen(vm)
                else -> GhostScreen(vm)
            }
        }
    }

    vm.offline?.let { OfflineDialog(it) { vm.dismissOffline() } }
}

@Composable
private fun ResourceBar(s: GameState) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Neon.Panel)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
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
                Spacer(Modifier.height(8.dp))
                Dim("Your station and crew ran at ${(r.efficiency * 100).toInt()}% efficiency on autopilot.")
            }
        },
    )
}
