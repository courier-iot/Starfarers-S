package com.courieriot.starfarers.game

import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import com.courieriot.starfarers.Fx
import kotlin.random.Random

/** Pure calculations derived from a GameState. */
object Calc {
    fun r(s: GameState, id: String): Int = s.research[id] ?: 0

    fun su(s: GameState, id: String): Int = s.shipUp[id] ?: 0

    fun ghostMult(s: GameState): Double = 1.0 + 0.10 * s.chips
    fun ocMult(s: GameState): Double = if (s.overclockLeft > 0) 2.0 else 1.0

    // ----- City -----
    fun neighbors(i: Int): List<Int> {
        val c = i % COLS
        val row = i / COLS
        val out = ArrayList<Int>(4)
        if (c > 0) out.add(i - 1)
        if (c < COLS - 1) out.add(i + 1)
        if (row > 0) out.add(i - COLS)
        if (row < ROWS - 1) out.add(i + COLS)
        return out
    }

    fun adjBonus(s: GameState): Double = 0.20 + 0.05 * r(s, "c5")

    fun sameNeighbors(s: GameState, i: Int): Int {
        val b = s.lots[i].building
        if (b < 0) return 0
        return neighbors(i).count { s.lots[it].building == b }
    }

    fun lotBaseRate(s: GameState, i: Int): Double {
        val lot = s.lots[i]
        if (lot.building < 0 || lot.level <= 0) return 0.0
        val def = BUILDINGS[lot.building]
        val milestone = 2.0.pow(lot.level / 25)
        return def.baseRate * lot.level * milestone * (1.0 + sameNeighbors(s, i) * adjBonus(s))
    }

    fun cityMult(s: GameState): Double = (1.0 + 0.25 * r(s, "c1")) * ghostMult(s) * ocMult(s)

    fun lotRate(s: GameState, i: Int): Double = lotBaseRate(s, i) * cityMult(s)

    fun cps(s: GameState): Double {
        var t = 0.0
        for (i in s.lots.indices) t += lotBaseRate(s, i)
        return t * cityMult(s)
    }

    fun typeLevels(s: GameState, b: Int): Int = s.lots.sumOf { if (it.building == b) it.level else 0 }

    fun costMult(s: GameState): Double = max(0.1, 1.0 - 0.03 * r(s, "c2"))

    fun buildCost(s: GameState, b: Int): Double =
        BUILDINGS[b].baseCost * 1.15.pow(typeLevels(s, b)) * costMult(s)

    fun buildCostN(s: GameState, b: Int, n: Int): Double {
        if (n <= 0) return 0.0
        val c0 = buildCost(s, b)
        return c0 * (1.15.pow(n) - 1.0) / 0.15
    }

    fun maxAffordable(s: GameState, b: Int): Int {
        val c0 = buildCost(s, b)
        if (s.credits < c0) return 0
        val n = floor(ln(s.credits * 0.15 / c0 + 1.0) / ln(1.15)).toInt()
        var k = max(1, min(n, 1000))
        while (k > 1 && buildCostN(s, b, k) > s.credits) k--
        return k
    }

    fun buildingAvailable(s: GameState, b: Int): Boolean =
        b == 0 || typeLevels(s, b - 1) > 0 || typeLevels(s, b) > 0

    fun lotUnlockCost(s: GameState): Double = 100.0 * 3.2.pow(s.lotsBought)

    // ----- Hacking -----
    fun tapValue(s: GameState): Double =
        (1.0 + s.tapLevel) * (1.0 + r(s, "h1")) * ghostMult(s) * ocMult(s) + cps(s) * 0.01 * r(s, "h3")

    fun tapUpgradeCost(s: GameState): Double = 25.0 * 1.6.pow(s.tapLevel)
    fun critChance(s: GameState): Double = min(0.8, 0.05 + 0.02 * r(s, "h2"))
    fun critData(s: GameState): Double = max(1.0, raidData(s, s.floor) * 0.2)
    fun ocDuration(s: GameState): Double = 30.0 + 10.0 * r(s, "h4")
    fun ocCooldown(s: GameState): Double = if (s.chips >= 50) 150.0 else 300.0

    // ----- Crew -----
    fun gearDpsPct(m: Member): Double = m.gear.filterNotNull().sumOf {
        when (it.slot) { 0 -> it.bonus; 2 -> it.bonus * 0.5; else -> 0.0 }
    }

    fun gearHpPct(m: Member): Double = m.gear.filterNotNull().sumOf {
        when (it.slot) { 1 -> it.bonus; 2 -> it.bonus * 0.5; else -> 0.0 }
    }

    fun crewDpsMult(s: GameState): Double =
        (1.0 + 0.2 * r(s, "r1")) * (1.0 + 0.05 * s.chips) * (1.0 + 0.1 * su(s, "s2")) * ocMult(s)

    fun crewHpMult(s: GameState): Double =
        (1.0 + 0.2 * r(s, "r2")) * (1.0 + 0.05 * s.chips) * (1.0 + 0.1 * su(s, "s1"))

    fun memberDps(s: GameState, i: Int): Double {
        val m = s.crew[i]
        if (!m.unlocked) return 0.0
        return 5.0 * m.level * CREW[i].dps * (1.0 + gearDpsPct(m) / 100.0) * crewDpsMult(s)
    }

    fun memberHp(s: GameState, i: Int): Double {
        val m = s.crew[i]
        if (!m.unlocked) return 0.0
        return 50.0 * m.level * CREW[i].hp * (1.0 + gearHpPct(m) / 100.0) * crewHpMult(s)
    }

    fun isFighter(s: GameState, i: Int): Boolean = s.crew[i].unlocked && s.crew[i].job == JOB_FIGHT
    fun fighterCount(s: GameState): Int = s.crew.indices.count { isFighter(s, it) }
    fun crewDps(s: GameState): Double = s.crew.indices.sumOf { if (isFighter(s, it)) memberDps(s, it) else 0.0 }
    fun crewMaxHp(s: GameState): Double = s.crew.indices.sumOf { if (isFighter(s, it)) memberHp(s, it) else 0.0 }

    // ----- Jobs: mining & auto-scanning -----
    fun oreUnlocked(s: GameState, o: Int): Boolean =
        o == 0 || SYSTEMS.any { it.ore == o && s.bestFloor >= it.first }

    fun mineRate(s: GameState, i: Int): Double {
        val m = s.crew[i]
        if (!m.unlocked || m.job != JOB_MINE || !oreUnlocked(s, m.ore)) return 0.0
        return 0.4 * m.level * ORES[m.ore].mineMult * (1.0 + 0.1 * su(s, "s4")) * (1.0 + 0.05 * s.chips)
    }

    fun oreRate(s: GameState, o: Int): Double =
        s.crew.indices.sumOf { if (s.crew[it].ore == o) mineRate(s, it) else 0.0 }

    fun scansPerSec(s: GameState, i: Int): Double {
        val m = s.crew[i]
        if (!m.unlocked || m.job != JOB_SCAN) return 0.0
        return 0.5 + 0.05 * m.level
    }

    fun autoScanCredits(s: GameState): Double {
        val rate = s.crew.indices.sumOf { scansPerSec(s, it) }
        if (rate <= 0) return 0.0
        return rate * tapValue(s) * (1.0 + critChance(s) * 9.0)
    }

    fun autoScanData(s: GameState): Double {
        val rate = s.crew.indices.sumOf { scansPerSec(s, it) }
        return rate * critChance(s) * critData(s)
    }

    fun shipUpCost(s: GameState, d: ShipUpDef): Double = d.baseCost * d.growth.pow(su(s, d.id))
    fun oreSellValue(s: GameState, o: Int): Double = ORES[o].sellValue * ghostMult(s)

    fun levelCost(s: GameState, i: Int): Double = 10.0 * 1.18.pow(s.crew[i].level - 1)

    fun isBoss(f: Int): Boolean = f % 10 == 0 || isGuardian(f)
    fun enemyMaxHp(f: Int): Double =
        40.0 * 1.15.pow(f - 1) * (if (isGuardian(f)) 10.0 else if (isBoss(f)) 5.0 else 1.0)

    fun enemyDps(f: Int): Double =
        2.0 * 1.14.pow(f - 1) * (if (isGuardian(f)) 2.5 else if (isBoss(f)) 2.0 else 1.0)

    fun raidCredits(s: GameState, f: Int): Double =
        15.0 * 1.16.pow(f - 1) * (if (isBoss(f)) 5.0 else 1.0) *
            (if (s.crew[3].unlocked) 1.5 else 1.0) * ghostMult(s) * (1.0 + 0.1 * su(s, "s3"))

    fun raidData(s: GameState, f: Int): Double =
        2.0 * 1.1.pow(f - 1) * (if (isBoss(f)) 5.0 else 1.0) * (1.0 + 0.15 * r(s, "r4")) * (1.0 + 0.1 * su(s, "s3"))

    fun dropChance(s: GameState): Double =
        min(0.9, 0.20 + 0.03 * r(s, "r3") + (if (s.crew[2].unlocked) 0.10 else 0.0))

    fun salvageValue(g: Gear): Double = max(1.0, g.bonus * 0.5)

    // ----- Research -----
    fun researchCost(s: GameState, d: ResearchDef): Double = d.baseCost * d.growth.pow(r(s, d.id))
    fun researchUnlocked(s: GameState, d: ResearchDef): Boolean =
        d.req == null || r(s, d.req) >= d.reqLevel

    // ----- Offline & Ghost -----
    fun offlineEff(s: GameState): Double = min(1.0, 0.5 + 0.1 * r(s, "c3"))
    fun offlineCapSec(s: GameState): Double = (8.0 + 2.0 * r(s, "c4")) * 3600.0

    fun chipsOnReset(s: GameState): Long = floor(sqrt(max(0.0, s.runCredits) / 1e6)).toLong()
    fun creditsForChips(n: Long): Double = n.toDouble() * n.toDouble() * 1e6
}

/** State transitions. Each action returns a new state, or null if it can't be done. */
object Logic {

    fun newGame(
        chips: Long = 0,
        prestiges: Int = 0,
        totalCredits: Double = 0.0,
        bestFloor: Int = 1,
        taps: Long = 0,
        keep: GameState? = null,
    ): GameState {
        val keepGear = keep != null && chips >= 100
        val lots = List(COLS * ROWS) { i ->
            Lot(unlocked = i in START_LOTS || (chips >= 5 && i in PERK_LOTS))
        }
        val crew = List(CREW.size) { i ->
            Member(
                unlocked = i == 0 || (i == 1 && chips >= 25),
                gear = if (keepGear) keep!!.crew[i].gear else listOf(null, null, null),
                job = keep?.crew?.get(i)?.job ?: JOB_FIGHT,
                ore = keep?.crew?.get(i)?.ore ?: 0,
            )
        }
        val base = GameState(
            credits = if (chips >= 10) 5000.0 else 0.0,
            chips = chips,
            prestiges = prestiges,
            totalCredits = totalCredits,
            bestFloor = bestFloor,
            taps = taps,
            lots = lots,
            crew = crew,
            inventory = if (keepGear) keep!!.inventory else emptyList(),
            nextGearId = keep?.nextGearId ?: 1,
            shipUp = keep?.shipUp ?: emptyMap(),
            lastActive = System.currentTimeMillis(),
        )
        return resetFight(base)
    }

    fun enemyNameFor(f: Int): String {
        val sys = SYSTEMS[systemIndexFor(f)]
        return when {
            isGuardian(f) -> sys.guardian
            Calc.isBoss(f) -> BOSS_NAMES[((f / 10) - 1).mod(BOSS_NAMES.size)]
            else -> sys.enemies[(f * 7).mod(sys.enemies.size)]
        }
    }

    fun resetFight(s: GameState): GameState = s.copy(
        enemyHp = Calc.enemyMaxHp(s.floor),
        crewHp = Calc.crewMaxHp(s),
        enemyName = enemyNameFor(s.floor),
        respawn = 0.0,
    )

    private fun log(s: GameState, msg: String): GameState =
        s.copy(log = (listOf(msg) + s.log).take(12))

    private fun earn(s: GameState, credits: Double): GameState = s.copy(
        credits = s.credits + credits,
        runCredits = s.runCredits + credits,
        totalCredits = s.totalCredits + credits,
    )

    // ----- Tick -----
    fun tick(s: GameState, dt: Double, rnd: Random, ev: MutableList<Fx>? = null): GameState {
        var st = earn(s, (Calc.cps(s) + Calc.autoScanCredits(s)) * dt)
        st = st.copy(
            data = st.data + Calc.autoScanData(s) * dt,
            ore = List(ORES.size) { o -> st.ore.getOrElse(o) { 0.0 } + Calc.oreRate(s, o) * dt },
        )
        st = st.copy(
            overclockLeft = max(0.0, st.overclockLeft - dt),
            overclockCd = max(0.0, st.overclockCd - dt),
        )
        return battle(st, dt, rnd, ev)
    }

    private fun battle(s: GameState, dt: Double, rnd: Random, ev: MutableList<Fx>?): GameState {
        if (s.respawn > 0) {
            val left = s.respawn - dt
            return if (left <= 0) resetFight(s) else s.copy(respawn = left)
        }
        val dps = Calc.crewDps(s)
        if (dps <= 0) return s
        // Fresh fighters (e.g. just reassigned from mining) start at full health.
        if (s.crewHp <= 0) return s.copy(crewHp = Calc.crewMaxHp(s))
        val ehp = s.enemyHp - dps * dt
        if (ehp <= 0) return win(s, rnd, ev)
        val chp = min(s.crewHp, Calc.crewMaxHp(s)) - Calc.enemyDps(s.floor) * dt
        if (chp <= 0) {
            ev?.add(Fx.FAIL)
            return lose(s)
        }
        return s.copy(enemyHp = ehp, crewHp = chp)
    }

    private fun win(s: GameState, rnd: Random, ev: MutableList<Fx>?): GameState {
        val f = s.floor
        val boss = Calc.isBoss(f)
        val cr = Calc.raidCredits(s, f)
        val da = Calc.raidData(s, f)
        var st = earn(s, cr).copy(data = s.data + da)
        if (boss || rnd.nextDouble() < Calc.dropChance(s)) {
            val g = rollGear(st, f, rnd)
            st = addGear(st, g).copy(newLoot = true)
            if (g.rarity >= 2 || boss) st = log(st, "Sector $f loot: ${RARITIES[g.rarity]} ${g.name}")
            ev?.add(if (g.rarity >= 2) Fx.RARE else Fx.LOOT)
        }
        if (isGuardian(f)) {
            val next = SYSTEMS[systemIndexFor(f + 1)]
            st = log(st, "${s.enemyName} defeated! Jump route to ${next.name} unlocked.")
            ev?.add(Fx.BOSS)
        } else if (boss) {
            st = log(st, "Boss down! ${s.enemyName} in sector $f")
            ev?.add(Fx.BOSS)
        }
        var push = st.push
        var farmWins = st.farmWins
        val nf: Int
        if (push) {
            nf = f + 1
        } else {
            farmWins++
            if (farmWins >= 15) {
                push = true
                farmWins = 0
                nf = f + 1
                st = log(st, "Crew resupplied. Pushing deeper again.")
            } else {
                nf = f
            }
        }
        if (nf > st.bestFloor) st = st.copy(bestFloor = nf)
        return st.copy(floor = nf, push = push, farmWins = farmWins, enemyHp = 0.0, respawn = 0.6)
    }

    private fun lose(s: GameState): GameState = log(
        s.copy(floor = max(1, s.floor - 1), push = false, farmWins = 0, crewHp = 0.0, respawn = 2.0),
        "Crew retreated from sector ${s.floor}. Falling back to farm.",
    )

    fun rollGear(s: GameState, f: Int, rnd: Random): Gear {
        val slot = rnd.nextInt(3)
        val weights = when {
            isGuardian(f) -> doubleArrayOf(0.0, 0.0, 60.0, 30.0, 10.0)
            Calc.isBoss(f) -> doubleArrayOf(0.0, 50.0, 30.0, 15.0, 5.0)
            else -> doubleArrayOf(62.0, 25.0, 9.0, 3.3, 0.7)
        }
        val roll = rnd.nextDouble() * weights.sum()
        var acc = 0.0
        var rar = weights.size - 1
        for (i in weights.indices) {
            acc += weights[i]
            if (roll < acc) { rar = i; break }
        }
        val bonus = RARITY_MULT[rar] * (10.0 + f * 2.0) * (0.85 + rnd.nextDouble() * 0.3)
        val names = GEAR_NAMES[slot]
        val name = GEAR_PREFIX[rar] + " " + names[rnd.nextInt(names.size)]
        return Gear(s.nextGearId, slot, rar, bonus, name)
    }

    private fun addGear(s: GameState, g: Gear): GameState {
        val st = s.copy(nextGearId = s.nextGearId + 1)
        // Auto-equip into the first empty matching slot.
        val idx = st.crew.indices.firstOrNull { st.crew[it].unlocked && st.crew[it].gear[g.slot] == null }
        if (idx != null) {
            val m = st.crew[idx]
            val newGear = m.gear.toMutableList().also { it[g.slot] = g }
            return st.copy(crew = st.crew.toMutableList().also { it[idx] = m.copy(gear = newGear) })
        }
        return if (st.inventory.size >= INV_MAX) st.copy(data = st.data + Calc.salvageValue(g))
        else st.copy(inventory = st.inventory + g)
    }

    // ----- Hacking -----
    fun tap(s: GameState, rnd: Random): Pair<GameState, TapResult> {
        val crit = rnd.nextDouble() < Calc.critChance(s)
        val v = Calc.tapValue(s) * (if (crit) 10.0 else 1.0)
        val d = if (crit) Calc.critData(s) else 0.0
        val st = earn(s, v).copy(data = s.data + d, taps = s.taps + 1)
        return Pair(st, TapResult(v, crit, d))
    }

    fun buyTapUpgrade(s: GameState): GameState? {
        val c = Calc.tapUpgradeCost(s)
        if (s.credits < c) return null
        return s.copy(credits = s.credits - c, tapLevel = s.tapLevel + 1)
    }

    fun overclock(s: GameState): GameState? {
        if (s.overclockCd > 0 || s.overclockLeft > 0) return null
        return s.copy(overclockLeft = Calc.ocDuration(s), overclockCd = Calc.ocCooldown(s))
    }

    // ----- City -----
    fun unlockLot(s: GameState, i: Int): GameState? {
        if (s.lots[i].unlocked) return null
        val c = Calc.lotUnlockCost(s)
        if (s.credits < c) return null
        return s.copy(
            credits = s.credits - c,
            lotsBought = s.lotsBought + 1,
            lots = s.lots.toMutableList().also { it[i] = Lot(unlocked = true) },
        )
    }

    fun build(s: GameState, i: Int, b: Int): GameState? {
        val lot = s.lots[i]
        if (!lot.unlocked || lot.building >= 0 || !Calc.buildingAvailable(s, b)) return null
        val c = Calc.buildCost(s, b)
        if (s.credits < c) return null
        return s.copy(
            credits = s.credits - c,
            lots = s.lots.toMutableList().also { it[i] = Lot(true, b, 1) },
        )
    }

    fun upgradeLot(s: GameState, i: Int, n: Int): GameState? {
        val lot = s.lots[i]
        if (lot.building < 0 || n <= 0) return null
        val c = Calc.buildCostN(s, lot.building, n)
        if (s.credits < c) return null
        return s.copy(
            credits = s.credits - c,
            lots = s.lots.toMutableList().also { it[i] = lot.copy(level = lot.level + n) },
        )
    }

    fun demolish(s: GameState, i: Int): GameState? {
        val lot = s.lots[i]
        if (lot.building < 0) return null
        return s.copy(lots = s.lots.toMutableList().also { it[i] = Lot(unlocked = true) })
    }

    // ----- Crew -----
    fun recruit(s: GameState, i: Int): GameState? {
        val m = s.crew[i]
        if (m.unlocked) return null
        val c = CREW[i].unlockCost
        if (s.credits < c) return null
        val st = s.copy(credits = s.credits - c, crew = s.crew.toMutableList().also { it[i] = m.copy(unlocked = true) })
        return log(st, "${CREW[i].name} the ${CREW[i].role} joined the crew.")
    }

    fun levelUp(s: GameState, i: Int): GameState? {
        val m = s.crew[i]
        if (!m.unlocked) return null
        val c = Calc.levelCost(s, i)
        if (s.data < c) return null
        return s.copy(data = s.data - c, crew = s.crew.toMutableList().also { it[i] = m.copy(level = m.level + 1) })
    }

    fun levelUpMax(s: GameState, i: Int): GameState? {
        var st = levelUp(s, i) ?: return null
        var n = 1
        while (n < 1000) {
            st = levelUp(st, i) ?: break
            n++
        }
        return st
    }

    fun equip(s: GameState, gearId: Long, memberIdx: Int): GameState? {
        val g = s.inventory.firstOrNull { it.id == gearId } ?: return null
        val m = s.crew[memberIdx]
        if (!m.unlocked) return null
        val old = m.gear[g.slot]
        var inv = s.inventory.filter { it.id != gearId }
        if (old != null) inv = inv + old
        val newGear = m.gear.toMutableList().also { it[g.slot] = g }
        return s.copy(inventory = inv, crew = s.crew.toMutableList().also { it[memberIdx] = m.copy(gear = newGear) })
    }

    fun unequip(s: GameState, memberIdx: Int, slot: Int): GameState? {
        val m = s.crew[memberIdx]
        val g = m.gear[slot] ?: return null
        if (s.inventory.size >= INV_MAX) return null
        val newGear = m.gear.toMutableList().also { it[slot] = null }
        return s.copy(inventory = s.inventory + g, crew = s.crew.toMutableList().also { it[memberIdx] = m.copy(gear = newGear) })
    }

    fun salvage(s: GameState, gearId: Long): GameState? {
        val g = s.inventory.firstOrNull { it.id == gearId } ?: return null
        return s.copy(inventory = s.inventory.filter { it.id != gearId }, data = s.data + Calc.salvageValue(g))
    }

    fun salvageCommons(s: GameState): GameState? {
        val commons = s.inventory.filter { it.rarity == 0 }
        if (commons.isEmpty()) return null
        return s.copy(inventory = s.inventory.filter { it.rarity != 0 }, data = s.data + commons.sumOf { Calc.salvageValue(it) })
    }

    fun togglePush(s: GameState): GameState = s.copy(push = !s.push, farmWins = 0)

    fun setJob(s: GameState, i: Int, job: Int): GameState? {
        val m = s.crew[i]
        if (!m.unlocked || m.job == job || job !in JOB_NAMES.indices) return null
        val st = s.copy(crew = s.crew.toMutableList().also { it[i] = m.copy(job = job) })
        return st.copy(crewHp = min(st.crewHp, Calc.crewMaxHp(st)))
    }

    fun setOre(s: GameState, i: Int, ore: Int): GameState? {
        val m = s.crew[i]
        if (ore !in ORES.indices || m.ore == ore || !Calc.oreUnlocked(s, ore)) return null
        return s.copy(crew = s.crew.toMutableList().also { it[i] = m.copy(ore = ore) })
    }

    fun buyShipUp(s: GameState, id: String): GameState? {
        val d = SHIP_UPGRADES.firstOrNull { it.id == id } ?: return null
        val lvl = Calc.su(s, id)
        if (lvl >= d.max) return null
        val c = Calc.shipUpCost(s, d)
        val have = s.ore.getOrElse(d.ore) { 0.0 }
        if (have < c) return null
        val ore = s.ore.toMutableList().also { it[d.ore] = have - c }
        return s.copy(ore = ore, shipUp = s.shipUp + (id to lvl + 1))
    }

    fun sellOre(s: GameState, o: Int): GameState? {
        val amt = floor(s.ore.getOrElse(o) { 0.0 })
        if (amt < 1) return null
        val ore = s.ore.toMutableList().also { it[o] = it[o] - amt }
        return earn(s, amt * Calc.oreSellValue(s, o)).copy(ore = ore)
    }

    // ----- Research -----
    fun buyResearch(s: GameState, id: String): GameState? {
        val d = researchDef(id) ?: return null
        val lvl = Calc.r(s, id)
        if (lvl >= d.max || !Calc.researchUnlocked(s, d)) return null
        val c = Calc.researchCost(s, d)
        if (s.data < c) return null
        return s.copy(data = s.data - c, research = s.research + (id to lvl + 1))
    }

    fun buyResearchMax(s: GameState, id: String): GameState? {
        var st = buyResearch(s, id) ?: return null
        var n = 1
        while (n < 100) {
            st = buyResearch(st, id) ?: break
            n++
        }
        return st
    }

    // ----- Supernova -----
    fun prestige(s: GameState): GameState? {
        val gain = Calc.chipsOnReset(s)
        if (gain < 1) return null
        val ns = newGame(
            chips = s.chips + gain,
            prestiges = s.prestiges + 1,
            totalCredits = s.totalCredits,
            bestFloor = s.bestFloor,
            taps = s.taps,
            keep = s,
        )
        return log(ns, "Supernova! +$gain stardust.")
    }

    // ----- Offline -----
    fun applyOffline(s: GameState, now: Long): Pair<GameState, OfflineReport?> {
        val elapsed = (now - s.lastActive) / 1000.0
        if (elapsed < 60.0) return Pair(s.copy(lastActive = now), null)
        val base = s.copy(overclockLeft = 0.0)
        val cap = Calc.offlineCapSec(base)
        val secs = min(elapsed, cap)
        val eff = Calc.offlineEff(base)

        val credits = (Calc.cps(base) + Calc.autoScanCredits(base)) * secs * eff
        val scanData = Calc.autoScanData(base) * secs * eff
        val oreGain = List(ORES.size) { o -> Calc.oreRate(base, o) * secs * eff }

        // Crew estimate: farm the current floor if the crew can beat it.
        var raidCredits = 0.0
        var raidData = 0.0
        val dps = Calc.crewDps(base)
        if (dps > 0) {
            val f = base.floor
            val tKill = Calc.enemyMaxHp(f) / dps
            val dmg = Calc.enemyDps(f) * tKill
            if (dmg < Calc.crewMaxHp(base)) {
                val wins = secs / (tKill + 0.6) * eff
                raidCredits = wins * Calc.raidCredits(base, f)
                raidData = wins * Calc.raidData(base, f)
            }
        }
        val totalCredits = credits + raidCredits
        val totalData = raidData + scanData
        val st = earn(base, totalCredits).copy(
            data = base.data + totalData,
            ore = List(ORES.size) { o -> base.ore.getOrElse(o) { 0.0 } + oreGain[o] },
            overclockCd = max(0.0, base.overclockCd - elapsed),
            lastActive = now,
        )
        return Pair(resetFight(st), OfflineReport(elapsed, elapsed > cap, totalCredits, totalData, eff, oreGain))
    }
}
