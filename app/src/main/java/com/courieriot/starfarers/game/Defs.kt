package com.courieriot.starfarers.game

// ---------- Station ----------

data class BuildingDef(
    val name: String,
    val code: String,
    val baseCost: Double,
    val baseRate: Double,
    val color: Long,
    val flavor: String,
)

val BUILDINGS = listOf(
    BuildingDef("Solar Panel", "SOL", 15.0, 0.5, 0xFFFFD25A, "Soaks up starlight around the clock."),
    BuildingDef("Ore Drill", "ORE", 120.0, 4.0, 0xFFFF8A3D, "Chews through asteroid rock."),
    BuildingDef("Hydro Bay", "HYD", 1_100.0, 30.0, 0xFF4DFFA6, "Grows food for half the sector."),
    BuildingDef("Refinery", "REF", 12_000.0, 220.0, 0xFF3DE0FF, "Turns raw ore into hull alloy."),
    BuildingDef("Reactor Core", "RCT", 130_000.0, 1_600.0, 0xFFFF5BE1, "A tiny captive sun."),
    BuildingDef("Shipyard", "SHP", 1.4e6, 12_000.0, 0xFF9B7BFF, "Builds trade haulers for profit."),
    BuildingDef("Warp Gate", "WRP", 2.0e7, 95_000.0, 0xFFFF4D6D, "Tolls on every jump through it."),
    BuildingDef("Dyson Array", "DYS", 3.3e8, 800_000.0, 0xFFFFFFFF, "Wraps a star and sells its light."),
)

const val COLS = 5
const val ROWS = 6
val START_LOTS = setOf(11, 12, 13, 16, 17, 18)
val PERK_LOTS = setOf(7, 22)

// ---------- Crew ----------

data class CrewDef(
    val name: String,
    val role: String,
    val dps: Double,
    val hp: Double,
    val unlockCost: Double,
    val color: Long,
    val perk: String,
)

val CREW = listOf(
    CrewDef("Nova", "Pilot", 1.4, 0.7, 0.0, 0xFF3DE0FF, "Ace gunner. Hits hardest."),
    CrewDef("Rook", "Vanguard", 1.0, 1.6, 5_000.0, 0xFFFF4D6D, "Heavy shields. Soaks the damage."),
    CrewDef("Lyra", "Xeno-Engineer", 0.9, 1.0, 250_000.0, 0xFF4DFFA6, "+10% gear drop chance."),
    CrewDef("Orin", "Trader", 0.8, 1.1, 2.0e7, 0xFFFFD25A, "+50% mission credits."),
)

const val INV_MAX = 40
val SLOT_NAMES = listOf("Weapon", "Suit", "Module")
val RARITIES = listOf("Common", "Rare", "Epic", "Legendary", "Mythic")
val RARITY_MULT = listOf(1.0, 1.6, 2.5, 4.0, 6.5)
val RARITY_COLOR = listOf(0xFFB0B0C0, 0xFF00F0FF, 0xFFB061FF, 0xFFF7E600, 0xFFFF2BD6)
val GEAR_PREFIX = listOf("Salvaged", "Tuned", "Fleet", "Quasar", "Void-Forged")
val GEAR_NAMES = listOf(
    listOf("Ion Blaster", "Plasma Rifle", "Photon Lance", "Rail Carbine", "Gravity Hammer", "Pulse SMG"),
    listOf("EVA Suit", "Shield Harness", "Exo-Frame", "Mag Boots", "Thermal Weave", "Nano Plating"),
    listOf("Targeting Chip", "Warp Coil", "Drone Bay", "Star Compass", "Flux Core", "Nav Matrix"),
)

val ENEMY_NAMES = listOf(
    "Space Pirate", "Rogue Drone", "Void Crawler", "Asteroid Wyrm",
    "Hive Drone", "Pirate Gunship", "Ion Wraith", "Rogue AI Core", "Xeno Stalker",
)
val BOSS_NAMES = listOf(
    "Pirate Admiral", "Hive Queen", "The Leviathan", "Null Sentinel", "Star Eater", "The Black Nebula",
)

// ---------- Star systems (v2) ----------

data class SystemDef(
    val name: String,
    val first: Int,
    val last: Int,
    val color: Long,
    val enemies: List<String>,
    val guardian: String,
    val ore: Int,
    val blurb: String,
)

val SYSTEMS = listOf(
    SystemDef(
        "Asteroid Belt", 1, 25, 0xFFFF8A3D,
        listOf("Space Pirate", "Rogue Drone", "Rock Mite", "Asteroid Wyrm", "Pirate Gunship"),
        "Pirate Admiral Kresh", 0,
        "Tumbling rocks, pirate dens, and rich iron veins.",
    ),
    SystemDef(
        "Ice Moon", 26, 50, 0xFF8FE3FF,
        listOf("Frost Crawler", "Cryo Drone", "Ice Wraith", "Glacier Hulk", "Snow Raider"),
        "The Frozen Leviathan", 1,
        "A frozen moon hiding cryo crystals under the ice.",
    ),
    SystemDef(
        "Gas Giant", 51, 75, 0xFFC77DFF,
        listOf("Storm Ray", "Hive Drone", "Ion Wraith", "Cloud Stalker", "Gas Siphoner"),
        "Hive Queen Zyx", 2,
        "Endless storms and floating hives. Helium-3 everywhere.",
    ),
    SystemDef(
        "Uncharted Void", 76, Int.MAX_VALUE, 0xFFFF4D6D,
        listOf("Void Crawler", "Rogue AI Core", "Xeno Stalker", "Null Drone", "Star Eater Spawn"),
        "The Black Nebula", -1,
        "Endless dark between the stars. New systems arrive in future updates.",
    ),
)

fun systemIndexFor(sector: Int): Int {
    for (i in SYSTEMS.indices) if (sector <= SYSTEMS[i].last) return i
    return SYSTEMS.lastIndex
}

/** The last sector of every charted system is its Guardian, the gate to the next system. */
fun isGuardian(sector: Int): Boolean =
    SYSTEMS.dropLast(1).any { it.last == sector }

data class OreDef(val name: String, val symbol: String, val color: Long, val mineMult: Double, val sellValue: Double)

val ORES = listOf(
    OreDef("Iron Ore", "Fe", 0xFFFF8A3D, 1.0, 4.0),
    OreDef("Cryo Crystal", "Cr", 0xFF8FE3FF, 0.4, 40.0),
    OreDef("Helium-3", "He", 0xFFC77DFF, 0.15, 400.0),
)

data class ShipUpDef(
    val id: String,
    val name: String,
    val desc: String,
    val ore: Int,
    val baseCost: Double,
    val growth: Double,
    val max: Int,
)

/** Ship upgrades cost ore and are kept through Supernova. */
val SHIP_UPGRADES = listOf(
    ShipUpDef("s1", "Iron Hull", "+10% crew health per level", 0, 50.0, 1.45, 50),
    ShipUpDef("s4", "Ore Scoops", "+10% mining speed per level", 0, 120.0, 1.55, 30),
    ShipUpDef("s2", "Cryo Coolant", "+10% crew damage per level", 1, 30.0, 1.45, 50),
    ShipUpDef("s3", "Helium Thrusters", "+10% mission credits & data per level", 2, 20.0, 1.45, 50),
)

const val JOB_FIGHT = 0
const val JOB_MINE = 1
const val JOB_SCAN = 2
val JOB_NAMES = listOf("FIGHT", "MINE", "SCAN")
val JOB_DESC = listOf(
    "Flies missions with the rest of the fighters.",
    "Mines ore from any system you've reached.",
    "Runs the scanner on autopilot for credits and ◈.",
)

// ---------- Research ----------

data class ResearchDef(
    val id: String,
    val branch: Int,
    val name: String,
    val desc: String,
    val max: Int,
    val baseCost: Double,
    val growth: Double,
    val req: String?,
    val reqLevel: Int,
)

val BRANCH_NAMES = listOf("SCAN", "STATION", "CREW")

val RESEARCH = listOf(
    ResearchDef("h1", 0, "Signal Boost", "+100% scan credits per level", 10, 15.0, 1.9, null, 0),
    ResearchDef("h2", 0, "Lucky Frequencies", "+2% crit chance per level", 10, 40.0, 1.8, "h1", 1),
    ResearchDef("h4", 0, "Overdrive Cache", "+10s Overdrive duration per level", 5, 300.0, 2.2, "h2", 2),
    ResearchDef("h3", 0, "Echo Siphon", "Scans also earn 1% of income/sec per level", 10, 120.0, 2.0, "h1", 3),
    ResearchDef("c1", 1, "Solar Grid", "+25% module income per level", 20, 25.0, 1.7, null, 0),
    ResearchDef("c2", 1, "Modular Design", "-3% module costs per level", 10, 80.0, 1.9, "c1", 1),
    ResearchDef("c5", 1, "Docking Synergy", "+5% neighbor bonus per level", 10, 200.0, 2.0, "c2", 2),
    ResearchDef("c3", 1, "Autopilot", "+10% offline efficiency per level", 5, 150.0, 2.2, "c1", 2),
    ResearchDef("c4", 1, "Cargo Hold", "+2h offline time cap per level", 8, 250.0, 2.0, "c3", 1),
    ResearchDef("r1", 2, "Plasma Rounds", "+20% crew damage per level", 20, 20.0, 1.65, null, 0),
    ResearchDef("r2", 2, "Shield Plating", "+20% crew health per level", 20, 30.0, 1.65, "r1", 1),
    ResearchDef("r3", 2, "Xeno Scanner", "+3% gear drop chance per level", 10, 100.0, 1.9, "r2", 1),
    ResearchDef("r4", 2, "Sample Harvesters", "+15% mission data per level", 10, 90.0, 1.9, "r1", 2),
)

fun researchDef(id: String): ResearchDef? = RESEARCH.firstOrNull { it.id == id }

fun researchDepth(d: ResearchDef): Int {
    var depth = 0
    var cur: ResearchDef? = d
    while (depth < 10) {
        val reqId = cur?.req ?: break
        cur = researchDef(reqId)
        depth++
    }
    return depth
}

// ---------- Supernova ----------

data class PerkDef(val chips: Long, val text: String)

val PERKS = listOf(
    PerkDef(5, "+2 extra starting bays"),
    PerkDef(10, "Start each run with 5K credits"),
    PerkDef(25, "Rook joins your crew from the start"),
    PerkDef(50, "Overdrive cooldown halved"),
    PerkDef(100, "Keep gear & cargo through Supernova"),
)
