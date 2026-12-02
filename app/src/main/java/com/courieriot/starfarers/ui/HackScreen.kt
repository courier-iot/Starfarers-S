package com.courieriot.starfarers.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courieriot.starfarers.GameViewModel
import com.courieriot.starfarers.game.Calc
import com.courieriot.starfarers.game.fmt
import com.courieriot.starfarers.game.fmtTime
import kotlin.math.roundToInt
import kotlin.random.Random

private data class Floater(val id: Long, val x: Float, val y: Float, val text: String, val crit: Boolean)

private val HACK_VERBS = listOf(
    "ping", "decode", "triangulate", "amplify", "lock", "trace", "filter", "map", "sample", "relay",
)
private val HACK_TARGETS = listOf(
    "pulsar beacon", "derelict hull", "comet trail", "trade lane", "nebula echo", "probe wreck",
    "ion storm", "alien relic", "dark-matter ping", "wormhole flicker",
)

private fun hackLine(): String {
    val hex = Random.nextInt(0x1000, 0xFFFF).toString(16).uppercase()
    return "> ${HACK_VERBS.random()} SIG-$hex :: ${HACK_TARGETS.random()} … OK"
}

@Composable
fun HackScreen(vm: GameViewModel) {
    val s = vm.state
    val floaters = remember { mutableStateListOf<Floater>() }
    val lines = remember { mutableStateListOf<String>() }
    var nextId by remember { mutableLongStateOf(0L) }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow",
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        val termShape = RoundedCornerShape(10.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(termShape)
                .background(Brush.verticalGradient(listOf(Color(0xCC0A1630), Color(0xCC05060F), Color(0xCC1B0E33))))
                .border(2.dp, Neon.Cyan.copy(alpha = glow), termShape)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val r = vm.tap()
                        val label = (if (r.crit) "CRIT +" else "+") + fmt(r.value) +
                            (if (r.data > 0) "  ◈" + fmt(r.data) else "")
                        floaters.add(Floater(nextId, pos.x, pos.y, label, r.crit))
                        nextId += 1
                        if (floaters.size > 30) floaters.removeAt(0)
                        lines.add(hackLine())
                        if (lines.size > 10) lines.removeAt(0)
                    }
                },
        ) {
            Column(Modifier.padding(10.dp)) {
                lines.forEach {
                    Text(it, color = Neon.Green.copy(alpha = 0.65f), fontSize = 10.sp, maxLines = 1)
                }
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "[ TAP TO SCAN ]",
                    color = Neon.Cyan.copy(alpha = glow),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("+${fmt(Calc.tapValue(s))} ¢ per signal", color = Neon.Dim, fontSize = 12.sp)
            }
            floaters.forEach { f ->
                key(f.id) {
                    FloaterView(f) { floaters.remove(f) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        NeonPanel {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Dim("PER SCAN")
                    Text("¢ ${fmt(Calc.tapValue(s))}", color = Neon.Yellow, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Dim("CRIT (x10 + ◈)")
                    Text("${(Calc.critChance(s) * 100).roundToInt()}%", color = Neon.Magenta, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Dim("TOTAL SCANS")
                    Text(fmt(s.taps.toDouble()), color = Neon.Cyan, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val upCost = Calc.tapUpgradeCost(s)
        NeonButton(
            text = "SCANNER ARRAY MK ${s.tapLevel + 1} → MK ${s.tapLevel + 2}",
            sub = "+1 base credits per scan • ¢ ${fmt(upCost)}",
            color = Neon.Yellow,
            enabled = s.credits >= upCost,
            modifier = Modifier.fillMaxWidth(),
        ) { vm.buyTapUpgrade() }

        Spacer(Modifier.height(10.dp))

        val ocText: String
        val ocSub: String
        val ocEnabled: Boolean
        when {
            s.overclockLeft > 0 -> {
                ocText = "OVERDRIVE ACTIVE"
                ocSub = "x2 income, scans & crew damage • ${fmtTime(s.overclockLeft)} left"
                ocEnabled = false
            }
            s.overclockCd > 0 -> {
                ocText = "OVERDRIVE RECHARGING"
                ocSub = "Ready in ${fmtTime(s.overclockCd)}"
                ocEnabled = false
            }
            else -> {
                ocText = "⚡ OVERDRIVE"
                ocSub = "x2 everything for ${fmtTime(Calc.ocDuration(s))}"
                ocEnabled = true
            }
        }
        NeonButton(
            text = ocText,
            sub = ocSub,
            color = Neon.Magenta,
            enabled = ocEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) { vm.overclock() }

        Spacer(Modifier.height(14.dp))
        Dim("Scan deep space for quick credits, build your STATION for steady income, and send your CREW on missions for ◈ Data. Spend Data in the LAB, and go NOVA when you're ready to restart stronger.")
        Spacer(Modifier.width(1.dp))
    }
}

@Composable
private fun FloaterView(f: Floater, onDone: () -> Unit) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(f.id) {
        anim.animateTo(1f, tween(900))
        onDone()
    }
    Text(
        f.text,
        color = if (f.crit) Neon.Magenta else Neon.Yellow,
        fontSize = if (f.crit) 18.sp else 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .offset { IntOffset((f.x - 40f).roundToInt(), (f.y - 30f - anim.value * 150f).roundToInt()) }
            .alpha(1f - anim.value),
    )
}
