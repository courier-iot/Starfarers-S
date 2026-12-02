package com.courieriot.starfarers.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.PERKS
import com.courieriot.starfarers.game.fmt

@Composable
fun GhostScreen(vm: GameViewModel) {
    val s = vm.state
    var confirm by remember { mutableStateOf(false) }
    var resetStep by remember { mutableIntStateOf(0) }
    val gain = Calc.chipsOnReset(s)
    val nextAt = Calc.creditsForChips(gain + 1)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        Text("SUPERNOVA", color = Neon.Magenta, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 3.sp)
        Dim("Collapse your home star and rebuild from its ashes. Every ✧ Stardust permanently boosts income by +10% and crew power by +5%.")
        Spacer(Modifier.height(10.dp))

        NeonPanel(border = Neon.Magenta) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Dim("STARDUST")
                    Text("✧ ${fmt(s.chips.toDouble())}", color = Neon.Magenta, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Dim("BONUS")
                    Text("income x${fmt(Calc.ghostMult(s))}", color = Neon.Yellow, fontSize = 12.sp)
                    Text("crew x${fmt(1.0 + 0.05 * s.chips)}", color = Neon.Cyan, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Dim("Earned this run: ¢ ${fmt(s.runCredits)}")
            Dim("Next stardust at: ¢ ${fmt(nextAt)} earned this run")
            Spacer(Modifier.height(10.dp))
            NeonButton(
                "TRIGGER SUPERNOVA",
                sub = if (gain >= 1) "gain +${fmt(gain.toDouble())} ✧" else "need ¢ 1M earned this run",
                color = Neon.Magenta,
                enabled = gain >= 1,
                modifier = Modifier.fillMaxWidth(),
            ) { confirm = true }
            Spacer(Modifier.height(6.dp))
            Dim("Resets credits, data, modules, bays, crew levels, research and sector. Keeps stardust, perks, ship upgrades, crew jobs and stats.")
        }

        SectionTitle("STARDUST PERKS")
        PERKS.forEach { p ->
            val have = s.chips >= p.chips
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(
                    if (have) "◆" else "◇",
                    color = if (have) Neon.Magenta else Neon.Dim,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Column {
                    Text(p.text, color = if (have) Neon.Text else Neon.Dim, fontSize = 13.sp)
                    Dim("${p.chips} stardust")
                }
            }
        }

        SectionTitle("STATS", Neon.Cyan)
        Dim("Supernovas: ${s.prestiges}")
        Dim("Deepest sector: ${s.bestFloor}")
        Dim("Lifetime credits: ¢ ${fmt(s.totalCredits)}")
        Dim("Total scans: ${fmt(s.taps.toDouble())}")

        Spacer(Modifier.height(30.dp))
        NeonButton(
            when (resetStep) {
                0 -> "HARD RESET SAVE"
                1 -> "ARE YOU SURE? TAP AGAIN"
                else -> "LAST CHANCE — WIPE EVERYTHING"
            },
            color = Neon.Red,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (resetStep >= 2) {
                vm.hardReset()
                resetStep = 0
            } else {
                resetStep++
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = Neon.Panel,
            title = { Text("GO SUPERNOVA?", color = Neon.Magenta, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You'll gain ✧ ${fmt(gain.toDouble())} and rebuild your station from scratch. This can't be undone.",
                    color = Neon.Text,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.prestige()
                    confirm = false
                }) { Text("IGNITE", color = Neon.Magenta) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("ABORT", color = Neon.Dim) }
            },
        )
    }
}
