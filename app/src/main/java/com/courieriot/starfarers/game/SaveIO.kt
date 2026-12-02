package com.courieriot.starfarers.game

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

object SaveIO {
    private const val PREFS = "starfarers_s"
    private const val KEY = "save_v1"

    private fun fin(d: Double): Double = if (d.isNaN()) 0.0 else if (d.isInfinite()) Double.MAX_VALUE else d

    fun save(ctx: Context, s: GameState) {
        try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, toJson(s).toString()).apply()
        } catch (e: Exception) {
        }
    }

    fun load(ctx: Context): GameState? {
        val str = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return null
        return try {
            fromJson(JSONObject(str))
        } catch (e: Exception) {
            null
        }
    }

    private const val CODE_PREFIX = "SFS1:"

    fun exportCode(s: GameState): String =
        CODE_PREFIX + Base64.encodeToString(toJson(s).toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun importCode(code: String): GameState? {
        val trimmed = code.trim()
        if (!trimmed.startsWith(CODE_PREFIX)) return null
        return try {
            val json = String(Base64.decode(trimmed.removePrefix(CODE_PREFIX), Base64.DEFAULT), Charsets.UTF_8)
            fromJson(JSONObject(json))
        } catch (e: Exception) {
            null
        }
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    private fun gearToJson(g: Gear): JSONObject = JSONObject()
        .put("id", g.id).put("slot", g.slot).put("r", g.rarity).put("b", fin(g.bonus)).put("n", g.name)

    private fun gearFromJson(o: JSONObject): Gear = Gear(
        id = o.optLong("id", 0),
        slot = o.optInt("slot", 0).coerceIn(0, 2),
        rarity = o.optInt("r", 0).coerceIn(0, RARITIES.size - 1),
        bonus = o.optDouble("b", 10.0),
        name = o.optString("n", "Gear"),
    )

    fun toJson(s: GameState): JSONObject {
        val o = JSONObject()
        o.put("v", 2)
        o.put("credits", fin(s.credits))
        o.put("data", fin(s.data))
        o.put("runCredits", fin(s.runCredits))
        o.put("totalCredits", fin(s.totalCredits))
        o.put("chips", s.chips)
        o.put("prestiges", s.prestiges)
        o.put("tapLevel", s.tapLevel)
        o.put("taps", s.taps)
        o.put("lotsBought", s.lotsBought)
        o.put("nextGearId", s.nextGearId)
        o.put("floor", s.floor)
        o.put("bestFloor", s.bestFloor)
        o.put("push", s.push)
        o.put("overclockCd", fin(s.overclockCd))
        o.put("lastActive", s.lastActive)

        val lots = JSONArray()
        s.lots.forEach { lots.put(JSONObject().put("u", it.unlocked).put("b", it.building).put("l", it.level)) }
        o.put("lots", lots)

        val crew = JSONArray()
        s.crew.forEach { m ->
            val g = JSONArray()
            m.gear.forEach { item -> if (item == null) g.put(JSONObject.NULL) else g.put(gearToJson(item)) }
            crew.put(JSONObject().put("u", m.unlocked).put("l", m.level).put("g", g).put("job", m.job).put("ore", m.ore))
        }
        o.put("crew", crew)

        val inv = JSONArray()
        s.inventory.forEach { inv.put(gearToJson(it)) }
        o.put("inv", inv)

        val res = JSONObject()
        s.research.forEach { (k, v) -> res.put(k, v) }
        o.put("research", res)

        val ship = JSONObject()
        s.shipUp.forEach { (k, v) -> ship.put(k, v) }
        o.put("shipUp", ship)

        val ore = JSONArray()
        s.ore.forEach { ore.put(fin(it)) }
        o.put("ore", ore)
        return o
    }

    fun fromJson(o: JSONObject): GameState {
        val lotsArr = o.optJSONArray("lots")
        val lots = List(COLS * ROWS) { i ->
            val lo = lotsArr?.optJSONObject(i)
            if (lo == null) Lot(unlocked = i in START_LOTS)
            else {
                val b = lo.optInt("b", -1)
                Lot(
                    unlocked = lo.optBoolean("u", false),
                    building = if (b in BUILDINGS.indices) b else -1,
                    level = if (b in BUILDINGS.indices) lo.optInt("l", 1).coerceAtLeast(1) else 0,
                )
            }
        }

        val crewArr = o.optJSONArray("crew")
        val crew = List(CREW.size) { i ->
            val mo = crewArr?.optJSONObject(i)
            if (mo == null) Member(unlocked = i == 0)
            else {
                val ga = mo.optJSONArray("g")
                val gear = List(3) { slot -> ga?.optJSONObject(slot)?.let { gearFromJson(it) } }
                Member(
                    unlocked = mo.optBoolean("u", i == 0),
                    level = mo.optInt("l", 1).coerceAtLeast(1),
                    gear = gear,
                    job = mo.optInt("job", JOB_FIGHT).coerceIn(0, JOB_NAMES.size - 1),
                    ore = mo.optInt("ore", 0).coerceIn(0, ORES.size - 1),
                )
            }
        }

        val invArr = o.optJSONArray("inv")
        val inv = ArrayList<Gear>()
        if (invArr != null) {
            for (i in 0 until invArr.length()) invArr.optJSONObject(i)?.let { inv.add(gearFromJson(it)) }
        }

        val resObj = o.optJSONObject("research")
        val research = HashMap<String, Int>()
        if (resObj != null) {
            val keys = resObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                research[k] = resObj.optInt(k, 0)
            }
        }

        val shipObj = o.optJSONObject("shipUp")
        val shipUp = HashMap<String, Int>()
        if (shipObj != null) {
            val keys = shipObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                shipUp[k] = shipObj.optInt(k, 0)
            }
        }

        val oreArr = o.optJSONArray("ore")
        val ore = List(ORES.size) { i -> oreArr?.optDouble(i, 0.0) ?: 0.0 }

        val st = GameState(
            credits = o.optDouble("credits", 0.0),
            data = o.optDouble("data", 0.0),
            runCredits = o.optDouble("runCredits", 0.0),
            totalCredits = o.optDouble("totalCredits", 0.0),
            chips = o.optLong("chips", 0),
            prestiges = o.optInt("prestiges", 0),
            tapLevel = o.optInt("tapLevel", 0),
            taps = o.optLong("taps", 0),
            lots = lots,
            lotsBought = o.optInt("lotsBought", 0),
            crew = crew,
            inventory = inv.take(INV_MAX),
            nextGearId = o.optLong("nextGearId", 1),
            research = research,
            floor = o.optInt("floor", 1).coerceAtLeast(1),
            bestFloor = o.optInt("bestFloor", 1).coerceAtLeast(1),
            push = o.optBoolean("push", true),
            overclockCd = o.optDouble("overclockCd", 0.0),
            lastActive = o.optLong("lastActive", System.currentTimeMillis()),
            ore = ore.map { if (it.isNaN()) 0.0 else it },
            shipUp = shipUp,
        )
        return Logic.resetFight(st)
    }
}
