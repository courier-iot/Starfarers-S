package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.BUILDINGS
import com.courieriot.starfarers.game.COLS
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.ROWS
import com.courieriot.starfarers.game.fmt

@Composable
fun CityScreen(vm: GameViewModel) {
    val s = vm.state
    var sel by remember { mutableIntStateOf(-1) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        Text(
            "STATION ORBIT // CYCLE ${s.prestiges + 1}",
            color = Neon.Cyan,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            letterSpacing = 2.sp,
        )
        Dim("Same-type neighbors: +${(Calc.adjBonus(s) * 100).toInt()}% each • every 25 levels on a bay: x2")
        Spacer(Modifier.height(8.dp))

        for (row in 0 until ROWS) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until COLS) {
                    val i = row * COLS + c
                    LotTile(
                        s = s,
                        i = i,
                        selected = sel == i,
                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp),
                    ) { sel = if (sel == i) -1 else i }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (sel >= 0) {
            LotPanel(vm, s, sel)
        } else {
            NeonPanel {
                Dim("Tap a bay to unlock it, install a module, or upgrade what's there. Dock the same module type side by side for neighbor bonuses.")
            }
        }
    }
}

@Composable
private fun LotTile(s: GameState, i: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val lot = s.lots[i]
    val shape = RoundedCornerShape(5.dp)
    val bColor: Color = if (lot.building >= 0) Color(BUILDINGS[lot.building].color) else Neon.Dim
    val border = when {
        selected -> Color.White
        !lot.unlocked -> Neon.Panel2
        lot.building < 0 -> Neon.Dim.copy(alpha = 0.5f)
        else -> bColor
    }
    val bg = when {
        !lot.unlocked -> Brush.verticalGradient(listOf(Color(0xFF0C0B14), Color(0xFF0C0B14)))
        lot.building < 0 -> Brush.verticalGradient(listOf(Color(0xFF0D1024), Color(0xFF0D1024)))
        else -> Brush.verticalGradient(listOf(bColor.copy(alpha = 0.35f), Neon.Bg))
    }
    Box(
        modifier
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !lot.unlocked -> Text("▒▒", color = Neon.Panel2, fontSize = 16.sp)
            lot.building < 0 -> Text("+", color = Neon.Dim, fontSize = 22.sp)
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(BUILDINGS[lot.building].code, color = bColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("L${lot.level}", color = bColor.copy(alpha = 0.8f), fontSize = 10.sp)
                val n = Calc.sameNeighbors(s, i)
                if (n > 0) Text("◆".repeat(n), color = Neon.Magenta, fontSize = 7.sp)
            }
        }
    }
}

@Composable
private fun LotPanel(vm: GameViewModel, s: GameState, i: Int) {
    val lot = s.lots[i]
    when {
        !lot.unlocked -> {
            val cost = Calc.lotUnlockCost(s)
            NeonPanel(border = Neon.Dim) {
                Text("SEALED BAY #${i + 1}", color = Neon.Text, fontWeight = FontWeight.Bold)
                Dim("Pressurize this bay so you can install a module.")
                Spacer(Modifier.height(8.dp))
                NeonButton(
                    "PRESSURIZE BAY",
                    sub = "¢ ${fmt(cost)}",
                    color = Neon.Yellow,
                    enabled = s.credits >= cost,
                    modifier = Modifier.fillMaxWidth(),
                ) { vm.unlockLot(i) }
            }
        }
        lot.building < 0 -> {
            NeonPanel(border = Neon.Cyan) {
                Text("EMPTY BAY #${i + 1} — CHOOSE A MODULE", color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                BUILDINGS.forEachIndexed { b, def ->
                    val avail = Calc.buildingAvailable(s, b)
                    val cost = Calc.buildCost(s, b)
                    val c = Color(def.color)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (avail) "${def.code}  ${def.name}" else "???  ${def.name}",
                                color = if (avail) c else Neon.Dim,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            if (avail) {
                                Dim("+${fmt(def.baseRate * Calc.cityMult(s))}/s per level • ${def.flavor}")
                            } else {
                                Dim("Install a ${BUILDINGS[b - 1].name} first.")
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        NeonButton(
                            "INSTALL",
                            sub = "¢ ${fmt(cost)}",
                            color = c,
                            enabled = avail && s.credits >= cost,
                        ) { vm.build(i, b) }
                    }
                }
            }
        }
        else -> BuiltLotPanel(vm, s, i)
    }
}

@Composable
private fun BuiltLotPanel(vm: GameViewModel, s: GameState, i: Int) {
    val lot = s.lots[i]
    val def = BUILDINGS[lot.building]
    val c = Color(def.color)
    var confirmDemolish by remember(i) { mutableStateOf(false) }

    NeonPanel(border = c) {
        Text("${def.code} // ${def.name.uppercase()}", color = c, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Dim(def.flavor)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Dim("LEVEL")
                Text("${lot.level}", color = Neon.Text, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Dim("OUTPUT")
                Text("${fmt(Calc.lotRate(s, i))}/s", color = Neon.Yellow, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Dim("NEIGHBORS")
                Text("${Calc.sameNeighbors(s, i)} (+${(Calc.sameNeighbors(s, i) * Calc.adjBonus(s) * 100).toInt()}%)", color = Neon.Magenta, fontWeight = FontWeight.Bold)
            }
        }
        val nextMilestone = (lot.level / 25 + 1) * 25
        Dim("Next x2 boost at level $nextMilestone")
        Spacer(Modifier.height(8.dp))

        val c1 = Calc.buildCostN(s, lot.building, 1)
        val c10 = Calc.buildCostN(s, lot.building, 10)
        val nMax = Calc.maxAffordable(s, lot.building)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NeonButton("+1", sub = "¢ ${fmt(c1)}", color = c, enabled = s.credits >= c1, modifier = Modifier.weight(1f)) {
                vm.upgradeLot(i, 1)
            }
            NeonButton("+10", sub = "¢ ${fmt(c10)}", color = c, enabled = s.credits >= c10, modifier = Modifier.weight(1f)) {
                vm.upgradeLot(i, 10)
            }
            NeonButton(
                "MAX",
                sub = if (nMax > 0) "+$nMax" else "—",
                color = c,
                enabled = nMax > 0,
                modifier = Modifier.weight(1f),
            ) { vm.upgradeLot(i, nMax) }
        }
        Spacer(Modifier.height(8.dp))
        if (!confirmDemolish) {
            NeonButton("SCRAP MODULE", color = Neon.Red, modifier = Modifier.fillMaxWidth()) { confirmDemolish = true }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeonButton("CONFIRM — LOSE ALL LEVELS", color = Neon.Red, modifier = Modifier.weight(2f)) {
                    vm.demolish(i)
                    confirmDemolish = false
                }
                NeonButton("CANCEL", color = Neon.Dim, modifier = Modifier.weight(1f)) { confirmDemolish = false }
            }
        }
    }
}
