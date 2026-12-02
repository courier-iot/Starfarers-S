package com.courieriot.starfarers

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.courieriot.starfarers.game.GameState
import com.courieriot.starfarers.game.Logic
import com.courieriot.starfarers.game.NumStyle
import com.courieriot.starfarers.game.OfflineReport
import com.courieriot.starfarers.game.SaveIO
import com.courieriot.starfarers.game.Settings
import com.courieriot.starfarers.game.SettingsIO
import com.courieriot.starfarers.game.TUTORIAL
import com.courieriot.starfarers.game.TapResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(app: Application) : AndroidViewModel(app) {

    var state by mutableStateOf(SaveIO.load(app) ?: Logic.newGame())
        private set

    var offline by mutableStateOf<OfflineReport?>(null)
        private set

    var settings by mutableStateOf(SettingsIO.load(app))
        private set

    private val rnd = Random(System.nanoTime())
    private val sound = SoundFx(app)
    private val haptics = Haptics(app)
    private var loop: Job? = null
    private var sinceSave = 0.0
    private val events = ArrayList<Fx>()

    init {
        NumStyle.scientific = settings.scientific
    }

    fun onStart() {
        val (ns, report) = Logic.applyOffline(state, System.currentTimeMillis())
        state = ns
        if (report != null) offline = report
        loop?.cancel()
        loop = viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val dt = ((now - last) / 1000.0).coerceIn(0.0, 1.0)
                last = now
                events.clear()
                state = Logic.tick(state, dt, rnd, events)
                // Play at most one event per tick, most important first.
                events.maxByOrNull { it.ordinal }?.let { emit(it) }
                sinceSave += dt
                if (sinceSave >= 10.0) {
                    sinceSave = 0.0
                    persist()
                }
            }
        }
    }

    fun onStop() {
        loop?.cancel()
        loop = null
        persist()
    }

    override fun onCleared() {
        sound.release()
        super.onCleared()
    }

    private fun persist() {
        state = state.copy(lastActive = System.currentTimeMillis())
        SaveIO.save(getApplication(), state)
    }

    fun emit(fx: Fx) {
        if (settings.sound) sound.play(fx)
        if (settings.haptics) haptics.play(fx)
    }

    private inline fun act(fx: Fx = Fx.BUY, f: (GameState) -> GameState?): Boolean {
        val ns = f(state) ?: return false
        state = ns
        emit(fx)
        return true
    }

    // ----- Settings -----
    fun updateSettings(transform: (Settings) -> Settings) {
        settings = transform(settings)
        NumStyle.scientific = settings.scientific
        SettingsIO.save(getApplication(), settings)
    }

    val tutorialActive: Boolean get() = settings.tutorialStep < TUTORIAL.size

    fun nextTutorial() = updateSettings { it.copy(tutorialStep = it.tutorialStep + 1) }
    fun skipTutorial() = updateSettings { it.copy(tutorialStep = TUTORIAL.size) }
    fun replayTutorial() = updateSettings { it.copy(tutorialStep = 0) }

    fun exportCode(): String = SaveIO.exportCode(state)

    fun importCode(code: String): Boolean {
        val loaded = SaveIO.importCode(code) ?: return false
        state = Logic.resetFight(loaded.copy(lastActive = System.currentTimeMillis()))
        persist()
        emit(Fx.LEVEL)
        return true
    }

    // ----- Game actions -----
    fun dismissOffline() { offline = null }

    fun tap(): TapResult {
        val (ns, r) = Logic.tap(state, rnd)
        state = ns
        emit(if (r.crit) Fx.CRIT else Fx.SCAN)
        return r
    }

    fun markLootSeen() {
        if (state.newLoot) state = state.copy(newLoot = false)
    }

    fun buyTapUpgrade() = act { Logic.buyTapUpgrade(it) }
    fun overclock() = act(Fx.LEVEL) { Logic.overclock(it) }
    fun unlockLot(i: Int) = act { Logic.unlockLot(it, i) }
    fun build(i: Int, b: Int) = act { Logic.build(it, i, b) }
    fun upgradeLot(i: Int, n: Int) = act { Logic.upgradeLot(it, i, n) }
    fun demolish(i: Int) = act(Fx.FAIL) { Logic.demolish(it, i) }
    fun recruit(i: Int) = act(Fx.LEVEL) { Logic.recruit(it, i) }
    fun levelUp(i: Int) = act(Fx.LEVEL) { Logic.levelUp(it, i) }
    fun levelUpMax(i: Int) = act(Fx.LEVEL) { Logic.levelUpMax(it, i) }
    fun equip(gearId: Long, member: Int) = act { Logic.equip(it, gearId, member) }
    fun unequip(member: Int, slot: Int) = act { Logic.unequip(it, member, slot) }
    fun salvage(gearId: Long) = act { Logic.salvage(it, gearId) }
    fun salvageCommons() = act { Logic.salvageCommons(it) }
    fun togglePush() = act { Logic.togglePush(it) }
    fun setJob(i: Int, job: Int) = act { Logic.setJob(it, i, job) }
    fun setOre(i: Int, ore: Int) = act { Logic.setOre(it, i, ore) }
    fun buyShipUp(id: String) = act(Fx.LEVEL) { Logic.buyShipUp(it, id) }
    fun sellOre(o: Int) = act { Logic.sellOre(it, o) }
    fun buyResearch(id: String) = act(Fx.LEVEL) { Logic.buyResearch(it, id) }
    fun buyResearchMax(id: String) = act(Fx.LEVEL) { Logic.buyResearchMax(it, id) }

    fun prestige() {
        if (act(Fx.NOVA) { Logic.prestige(it) }) persist()
    }

    fun hardReset() {
        SaveIO.clear(getApplication())
        state = Logic.newGame()
        persist()
    }
}
