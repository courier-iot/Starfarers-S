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
import com.courieriot.starfarers.game.OfflineReport
import com.courieriot.starfarers.game.SaveIO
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

    private val rnd = Random(System.nanoTime())
    private var loop: Job? = null
    private var sinceSave = 0.0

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
                state = Logic.tick(state, dt, rnd)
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

    private fun persist() {
        state = state.copy(lastActive = System.currentTimeMillis())
        SaveIO.save(getApplication(), state)
    }

    private inline fun act(f: (GameState) -> GameState?): Boolean {
        val ns = f(state) ?: return false
        state = ns
        return true
    }

    fun dismissOffline() { offline = null }

    fun tap(): TapResult {
        val (ns, r) = Logic.tap(state, rnd)
        state = ns
        return r
    }

    fun buyTapUpgrade() = act { Logic.buyTapUpgrade(it) }
    fun overclock() = act { Logic.overclock(it) }
    fun unlockLot(i: Int) = act { Logic.unlockLot(it, i) }
    fun build(i: Int, b: Int) = act { Logic.build(it, i, b) }
    fun upgradeLot(i: Int, n: Int) = act { Logic.upgradeLot(it, i, n) }
    fun demolish(i: Int) = act { Logic.demolish(it, i) }
    fun recruit(i: Int) = act { Logic.recruit(it, i) }
    fun levelUp(i: Int) = act { Logic.levelUp(it, i) }
    fun equip(gearId: Long, member: Int) = act { Logic.equip(it, gearId, member) }
    fun unequip(member: Int, slot: Int) = act { Logic.unequip(it, member, slot) }
    fun salvage(gearId: Long) = act { Logic.salvage(it, gearId) }
    fun salvageCommons() = act { Logic.salvageCommons(it) }
    fun togglePush() = act { Logic.togglePush(it) }
    fun buyResearch(id: String) = act { Logic.buyResearch(it, id) }

    fun prestige() {
        if (act { Logic.prestige(it) }) persist()
    }

    fun hardReset() {
        SaveIO.clear(getApplication())
        state = Logic.newGame()
        persist()
    }
}
