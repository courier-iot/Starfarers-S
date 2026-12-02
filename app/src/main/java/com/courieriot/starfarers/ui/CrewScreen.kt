package com.courieriot.starfarers.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.CREW
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.Gear
import com.courieriot.starfarers.game.INV_MAX
import com.courieriot.starfarers.game.JOB_DESC
import com.courieriot.starfarers.game.JOB_FIGHT
import com.courieriot.starfarers.game.JOB_MINE
import com.courieriot.starfarers.game.JOB_NAMES
import com.courieriot.starfarers.game.ORES
import com.courieriot.starfarers.game.SYSTEMS
import com.courieriot.starfarers.game.isGuardian
import com.courieriot.starfarers.game.systemIndexFor
import com.courieriot.starfarers.game.RARITIES
import com.courieriot.starfarers.game.RARITY_COLOR
import com.courieriot.starfarers.game.SLOT_NAMES
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.fmtPct

private fun gearEffect(g: Gear): String = when (g.slot) {
    0 -> "+${fmtPct(g.bonus)} damage"
    1 -> "+${fmtPct(g.bonus)} health"
    else -> "+${fmtPct(g.bonus * 0.5)} dmg & hp"
}

@Composable
fun CrewScreen(vm: GameViewModel) {
    val s = vm.state
    var selectedGear by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(s.newLoot) { if (s.newLoot) vm.markLootSeen() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
    ) {
        BattlePanel(vm, s)

        SectionTitle("CREW")
        s.crew.indices.forEach { i ->
            MemberCard(vm, s, i)
            Spacer(Modifier.height(8.dp))
        }

        SectionTitle("CARGO HOLD  ${s.inventory.size}/$INV_MAX")
        if (s.inventory.isEmpty()) {
            Dim("Loot from missions lands here. New gear auto-equips into empty slots.")
        } else {
            NeonButton(
                "SALVAGE ALL COMMONS",
                color = Neon.Green,
                enabled = s.inventory.any { it.rarity == 0 },
                modifier = Modifier.fillMaxWidth(),
            ) { vm.salvageCommons() }
            Spacer(Modifier.height(6.dp))
            s.inventory.sortedWith(compareByDescending<Gear> { it.rarity }.thenByDescending { it.bonus }).forEach { g ->
                GearRow(g) { selectedGear = g.id }
            }
        }

        if (s.log.isNotEmpty()) {
            SectionTitle("CAPTAIN'S LOG", Neon.Cyan)
            s.log.forEach { Dim("» $it", Modifier.padding(vertical = 1.dp)) }
        }
        Spacer(Modifier.height(20.dp))
    }

    val gid = selectedGear
    val g = if (gid != null) s.inventory.firstOrNull { it.id == gid } else null
    if (g != null) {
        GearDialog(vm, s, g) { selectedGear = null }
    }
}

@Composable
private fun BattlePanel(vm: GameViewModel, s: GameState) {
    val boss = Calc.isBoss(s.floor)
    val sys = SYSTEMS[systemIndexFor(s.floor)]
    NeonPanel(border = if (boss) Neon.Magenta else Neon.Red) {
        Text(sys.name.uppercase(), color = Color(sys.color), fontSize = 11.sp, letterSpacing = 2.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "SECTOR ${s.floor}" + if (isGuardian(s.floor)) "  ☠ GUARDIAN" else if (boss) "  ☠ BOSS" else "",
                color = if (boss) Neon.Magenta else Neon.Red,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Dim("BEST ${s.bestFloor}")
        }
        Spacer(Modifier.height(6.dp))
        val eMax = Calc.enemyMaxHp(s.floor)
        Text(s.enemyName, color = Neon.Text, fontSize = 13.sp)
        NeonBar(s.enemyHp / eMax, Neon.Red)
        Dim("${fmt(s.enemyHp.coerceAtLeast(0.0))} / ${fmt(eMax)} HP • hits ${fmt(Calc.enemyDps(s.floor))}/s")

        Spacer(Modifier.height(8.dp))
        val cMax = Calc.crewMaxHp(s)
        Text("YOUR SHIP", color = Neon.Cyan, fontSize = 13.sp)
        NeonBar(s.crewHp / cMax, Neon.Cyan)
        Dim("${fmt(s.crewHp.coerceAtLeast(0.0))} / ${fmt(cMax)} HP • deals ${fmt(Calc.crewDps(s))}/s")

        if (Calc.fighterCount(s) == 0) {
            Text(
                "No fighters assigned. Set a crew member's job to FIGHT to fly missions.",
                color = Neon.Yellow,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else if (s.respawn > 0) {
            Text(
                if (s.crewHp <= 0) "Repairing at the station…" else "Jumping to next target…",
                color = Neon.Yellow,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            NeonButton(
                if (s.push) "MODE: PUSH ▲" else "MODE: FARM ●",
                sub = if (s.push) "go deeper after each win" else "auto-push in ${15 - s.farmWins} wins",
                color = if (s.push) Neon.Magenta else Neon.Green,
            ) { vm.togglePush() }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Dim("MISSION REWARD")
                Text("+¢${fmt(Calc.raidCredits(s, s.floor))}  +◈${fmt(Calc.raidData(s, s.floor))}", color = Neon.Text, fontSize = 12.sp)
                Dim("Gear drop: ${if (boss) "100" else (Calc.dropChance(s) * 100).toInt().toString()}%")
            }
        }
    }
}

@Composable
private fun MemberCard(vm: GameViewModel, s: GameState, i: Int) {
    val def = CREW[i]
    val m = s.crew[i]
    val c = Color(def.color)
    NeonPanel(border = if (m.unlocked) c.copy(alpha = 0.7f) else Neon.Panel2) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                def.name.uppercase(),
                color = if (m.unlocked) c else Neon.Dim,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            Text("  ${def.role}", color = Neon.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (m.unlocked) Text("LV ${m.level}", color = Neon.Text, fontWeight = FontWeight.Bold)
        }
        Dim(def.perk)

        if (!m.unlocked) {
            Spacer(Modifier.height(8.dp))
            NeonButton(
                "RECRUIT",
                sub = "¢ ${fmt(def.unlockCost)}",
                color = c,
                enabled = s.credits >= def.unlockCost,
                modifier = Modifier.fillMaxWidth(),
            ) { vm.recruit(i) }
        } else {
            MemberDetails(vm, s, i)
        }
    }
}

@Composable
private fun MemberDetails(vm: GameViewModel, s: GameState, i: Int) {
    val m = s.crew[i]
    Column {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            JOB_NAMES.forEachIndexed { j, name ->
                NeonButton(
                    if (m.job == j) "■ $name" else name,
                    color = if (m.job == j) Neon.Cyan else Neon.Dim,
                    modifier = Modifier.weight(1f),
                ) { vm.setJob(i, j) }
            }
        }
        Dim(JOB_DESC[m.job], Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(4.dp))
        when (m.job) {
            JOB_FIGHT -> Text(
                "DMG ${fmt(Calc.memberDps(s, i))}/s   HP ${fmt(Calc.memberHp(s, i))}",
                color = Neon.Text,
                fontSize = 12.sp,
            )
            JOB_MINE -> {
                Text(
                    "Mining ${ORES[m.ore].name}: ${fmt(Calc.mineRate(s, i))}/s",
                    color = Color(ORES[m.ore].color),
                    fontSize = 12.sp,
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ORES.forEachIndexed { o, def ->
                        val ok = Calc.oreUnlocked(s, o)
                        NeonButton(
                            if (ok) def.symbol else "??",
                            color = if (m.ore == o) Color(def.color) else Neon.Dim,
                            enabled = ok,
                            modifier = Modifier.weight(1f),
                        ) { vm.setOre(i, o) }
                    }
                }
            }
            else -> Text(
                "Auto-scanning ${fmt(Calc.scansPerSec(s, i))}/s",
                color = Neon.Text,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (slot in 0 until 3) {
                val g = m.gear[slot]
                val gc = if (g != null) Color(RARITY_COLOR[g.rarity]) else Neon.Panel2
                val shape = RoundedCornerShape(4.dp)
                Column(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(Neon.Bg)
                        .border(1.dp, gc, shape)
                        .clickable(enabled = g != null) { vm.unequip(i, slot) }
                        .padding(5.dp),
                ) {
                    Text(SLOT_NAMES[slot].uppercase(), color = Neon.Dim, fontSize = 8.sp)
                    Text(
                        g?.name ?: "— empty —",
                        color = if (g != null) gc else Neon.Dim,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (g != null) Text(gearEffect(g), color = Neon.Dim, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
        Dim("Tap equipped gear to move it to the cargo hold.", Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(6.dp))
        val lc = Calc.levelCost(s, i)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NeonButton(
                "LEVEL UP",
                sub = "◈ ${fmt(lc)}",
                color = Neon.Green,
                enabled = s.data >= lc,
                modifier = Modifier.weight(2f),
            ) { vm.levelUp(i) }
            NeonButton(
                "MAX",
                sub = "all ◈",
                color = Neon.Green,
                enabled = s.data >= lc,
                modifier = Modifier.weight(1f),
            ) { vm.levelUpMax(i) }
        }
    }
}

@Composable
private fun GearRow(g: Gear, onClick: () -> Unit) {
    val c = Color(RARITY_COLOR[g.rarity])
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Neon.Panel)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(g.name, color = c, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Dim("${RARITIES[g.rarity]} ${SLOT_NAMES[g.slot]} • ${gearEffect(g)}")
        }
        Text("›", color = Neon.Dim, fontSize = 18.sp)
    }
}

@Composable
private fun GearDialog(vm: GameViewModel, s: GameState, g: Gear, onClose: () -> Unit) {
    val c = Color(RARITY_COLOR[g.rarity])
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Neon.Panel,
        title = { Text(g.name, color = c, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column {
                Text("${RARITIES[g.rarity]} ${SLOT_NAMES[g.slot]}", color = c, fontSize = 12.sp)
                Text(gearEffect(g), color = Neon.Text, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Dim("EQUIP ON:")
                Spacer(Modifier.height(4.dp))
                s.crew.forEachIndexed { i, m ->
                    if (m.unlocked) {
                        val cur = m.gear[g.slot]
                        NeonButton(
                            CREW[i].name.uppercase(),
                            sub = if (cur != null) "replaces ${cur.name} (${gearEffect(cur)})" else "empty slot",
                            color = Color(CREW[i].color),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        ) {
                            vm.equip(g.id, i)
                            onClose()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.salvage(g.id)
                onClose()
            }) { Text("SALVAGE +◈${fmt(Calc.salvageValue(g))}", color = Neon.Green) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("CLOSE", color = Neon.Dim) }
        },
    )
}
