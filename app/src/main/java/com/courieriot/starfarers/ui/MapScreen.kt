package com.courieriot.starfarers.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.ORES
import com.courieriot.starfarers.game.SHIP_UPGRADES
import com.courieriot.starfarers.game.SYSTEMS
import com.courieriot.starfarers.game.SystemDef
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.systemIndexFor

@Composable
fun MapScreen(vm: GameViewModel) {
    val s = vm.state
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        Text("STARMAP", color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 3.sp)
        Dim("Beat each system's Guardian to chart a jump route to the next one and unlock its ore.")
        Spacer(Modifier.height(10.dp))

        SYSTEMS.forEachIndexed { i, sys ->
            SystemCard(s, i, sys)
            Spacer(Modifier.height(8.dp))
        }

        SectionTitle("ORE HOLD", Neon.Yellow)
        Dim("Assign crew to MINE on the Crew tab. Sell spare ore for credits.")
        Spacer(Modifier.height(6.dp))
        ORES.forEachIndexed { o, def ->
            val c = Color(def.color)
            val unlocked = Calc.oreUnlocked(s, o)
            NeonPanel(border = if (unlocked) c.copy(alpha = 0.6f) else Neon.Panel2) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (unlocked) "${def.symbol}  ${def.name}" else "??  Uncharted ore",
                            color = if (unlocked) c else Neon.Dim,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                        if (unlocked) {
                            Text(fmt(s.ore.getOrElse(o) { 0.0 }), color = Neon.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Dim("+${fmt(Calc.oreRate(s, o))}/s • sells for ¢${fmt(Calc.oreSellValue(s, o))} each")
                        } else {
                            Dim("Reach ${SYSTEMS.first { it.ore == o }.name} to mine this.")
                        }
                    }
                    if (unlocked) {
                        Spacer(Modifier.width(8.dp))
                        NeonButton(
                            "SELL ALL",
                            sub = "¢ ${fmt(kotlin.math.floor(s.ore.getOrElse(o) { 0.0 }) * Calc.oreSellValue(s, o))}",
                            color = c,
                            enabled = s.ore.getOrElse(o) { 0.0 } >= 1,
                        ) { vm.sellOre(o) }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        SectionTitle("SHIP UPGRADES", Neon.Magenta)
        Dim("Paid in ore. Kept through Supernova.")
        Spacer(Modifier.height(6.dp))
        SHIP_UPGRADES.forEach { d ->
            val lvl = Calc.su(s, d.id)
            val maxed = lvl >= d.max
            val cost = Calc.shipUpCost(s, d)
            val oreDef = ORES[d.ore]
            val unlocked = Calc.oreUnlocked(s, d.ore)
            NeonPanel(border = if (maxed) Neon.Green else if (unlocked) Neon.Magenta.copy(alpha = 0.6f) else Neon.Panel2) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        d.name.uppercase(),
                        color = if (unlocked) Neon.Magenta else Neon.Dim,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text("$lvl/${d.max}", color = if (maxed) Neon.Green else Neon.Text, fontSize = 12.sp)
                }
                Dim(d.desc)
                Spacer(Modifier.height(6.dp))
                when {
                    maxed -> Text("MAXED", color = Neon.Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    !unlocked -> Dim("Needs ${oreDef.name}, found in ${SYSTEMS.first { it.ore == d.ore }.name}.")
                    else -> NeonButton(
                        "UPGRADE",
                        sub = "${oreDef.symbol} ${fmt(cost)}",
                        color = Color(oreDef.color),
                        enabled = s.ore.getOrElse(d.ore) { 0.0 } >= cost,
                        modifier = Modifier.fillMaxWidth(),
                    ) { vm.buyShipUp(d.id) }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SystemCard(s: GameState, i: Int, sys: SystemDef) {
    val c = Color(sys.color)
    val current = systemIndexFor(s.floor) == i
    val reached = s.bestFloor >= sys.first
    val endless = sys.last == Int.MAX_VALUE
    val cleared = !endless && s.bestFloor > sys.last
    NeonPanel(border = if (current) c else if (reached) c.copy(alpha = 0.4f) else Neon.Panel2) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (reached) sys.name.uppercase() else "UNCHARTED",
                color = if (reached) c else Neon.Dim,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                when {
                    cleared -> "CLEARED"
                    current -> "YOU ARE HERE"
                    reached -> "CHARTED"
                    else -> "LOCKED"
                },
                color = when {
                    cleared -> Neon.Green
                    current -> Neon.Cyan
                    else -> Neon.Dim
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (reached) {
            Dim(sys.blurb)
            Spacer(Modifier.height(6.dp))
            if (endless) {
                Dim("Sectors ${sys.first}+ • deepest: ${s.bestFloor}")
            } else {
                val span = (sys.last - sys.first + 1).toDouble()
                val progress = ((s.bestFloor - sys.first + 1).coerceIn(0, sys.last - sys.first + 1)) / span
                NeonBar(progress, c, height = 6.dp)
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Dim("Sectors ${sys.first}–${sys.last}")
                    Dim("Guardian: ${sys.guardian}")
                }
                if (sys.ore >= 0) Dim("Ore: ${ORES[sys.ore].name}")
            }
        } else {
            Dim("Defeat the previous Guardian to chart this system.")
        }
    }
}
