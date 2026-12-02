package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.BRANCH_NAMES
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.RESEARCH
import com.courieriot.starfarers.game.ResearchDef
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.researchDef
import com.courieriot.starfarers.game.researchDepth

private val BRANCH_COLORS = listOf(Neon.Yellow, Neon.Cyan, Neon.Red)

@Composable
fun ResearchScreen(vm: GameViewModel) {
    val s = vm.state
    var branch by rememberSaveable { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        Text("RESEARCH BAY // TECH TREE", color = Neon.Magenta, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.sp)
        Dim("Spend ◈ Data from missions and lucky scans. Deeper nodes unlock as you level their parents.")
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BRANCH_NAMES.forEachIndexed { i, name ->
                NeonButton(
                    if (branch == i) "■ $name" else name,
                    color = if (branch == i) BRANCH_COLORS[i] else Neon.Dim,
                    modifier = Modifier.weight(1f),
                ) { branch = i }
            }
        }
        Spacer(Modifier.height(12.dp))

        val nodes = RESEARCH.filter { it.branch == branch }
        val color = BRANCH_COLORS[branch]
        nodes.forEachIndexed { idx, d ->
            val depth = researchDepth(d)
            if (idx > 0) {
                Box(
                    Modifier
                        .padding(start = (depth * 18 + 22).dp)
                        .width(2.dp)
                        .height(14.dp)
                        .background(if (Calc.researchUnlocked(s, d)) color else Neon.Panel2),
                )
            }
            ResearchNode(vm, s, d, color, Modifier.padding(start = (depth * 18).dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ResearchNode(vm: GameViewModel, s: GameState, d: ResearchDef, color: Color, modifier: Modifier) {
    val lvl = Calc.r(s, d.id)
    val unlocked = Calc.researchUnlocked(s, d)
    val maxed = lvl >= d.max
    val border = when {
        maxed -> Neon.Green
        unlocked -> color
        else -> Neon.Panel2
    }
    NeonPanel(modifier = modifier, border = border) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (d.req != null) "└ " else "") + d.name.uppercase(),
                color = if (unlocked) color else Neon.Dim,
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
            !unlocked -> {
                val req = d.req?.let { researchDef(it) }
                Dim("Requires ${req?.name ?: "?"} level ${d.reqLevel}")
            }
            else -> {
                val cost = Calc.researchCost(s, d)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeonButton(
                        "RESEARCH",
                        sub = "◈ ${fmt(cost)}",
                        color = color,
                        enabled = s.data >= cost,
                        modifier = Modifier.weight(2f),
                    ) { vm.buyResearch(d.id) }
                    NeonButton(
                        "MAX",
                        sub = "all ◈",
                        color = color,
                        enabled = s.data >= cost,
                        modifier = Modifier.weight(1f),
                    ) { vm.buyResearchMax(d.id) }
                }
            }
        }
    }
}
