package com.courieriot.starfarers.game

data class Lot(
    val unlocked: Boolean = false,
    val building: Int = -1,
    val level: Int = 0,
)

data class Gear(
    val id: Long,
    val slot: Int,
    val rarity: Int,
    val bonus: Double,
    val name: String,
)

data class Member(
    val unlocked: Boolean = false,
    val level: Int = 1,
    val gear: List<Gear?> = listOf(null, null, null),
    val job: Int = JOB_FIGHT,
    val ore: Int = 0,
)

data class GameState(
    val credits: Double = 0.0,
    val data: Double = 0.0,
    val runCredits: Double = 0.0,
    val totalCredits: Double = 0.0,
    val chips: Long = 0,
    val prestiges: Int = 0,
    val tapLevel: Int = 0,
    val taps: Long = 0,
    val lots: List<Lot> = List(COLS * ROWS) { Lot() },
    val lotsBought: Int = 0,
    val crew: List<Member> = List(CREW.size) { Member() },
    val inventory: List<Gear> = emptyList(),
    val nextGearId: Long = 1,
    val research: Map<String, Int> = emptyMap(),
    val floor: Int = 1,
    val bestFloor: Int = 1,
    val enemyHp: Double = 0.0,
    val crewHp: Double = 0.0,
    val push: Boolean = true,
    val farmWins: Int = 0,
    val respawn: Double = 0.0,
    val enemyName: String = "",
    val overclockLeft: Double = 0.0,
    val overclockCd: Double = 0.0,
    val lastActive: Long = System.currentTimeMillis(),
    val log: List<String> = emptyList(),
    val newLoot: Boolean = false,
    val ore: List<Double> = List(ORES.size) { 0.0 },
    val shipUp: Map<String, Int> = emptyMap(),
)

data class TapResult(val value: Double, val crit: Boolean, val data: Double)

data class OfflineReport(
    val seconds: Double,
    val capped: Boolean,
    val credits: Double,
    val data: Double,
    val efficiency: Double,
    val ore: List<Double> = emptyList(),
)
