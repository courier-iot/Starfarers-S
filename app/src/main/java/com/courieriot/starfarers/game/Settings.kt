package com.courieriot.starfarers.game

import android.content.Context

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val scientific: Boolean = false,
    val keepAwake: Boolean = false,
    val tutorialStep: Int = 0,
)

object SettingsIO {
    private const val PREFS = "starfarers_settings"

    fun load(ctx: Context): Settings {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Settings(
            sound = p.getBoolean("sound", true),
            haptics = p.getBoolean("haptics", true),
            scientific = p.getBoolean("scientific", false),
            keepAwake = p.getBoolean("keepAwake", false),
            tutorialStep = p.getInt("tutorialStep", 0),
        )
    }

    fun save(ctx: Context, s: Settings) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("sound", s.sound)
            .putBoolean("haptics", s.haptics)
            .putBoolean("scientific", s.scientific)
            .putBoolean("keepAwake", s.keepAwake)
            .putInt("tutorialStep", s.tutorialStep)
            .apply()
    }
}

data class TutorialStep(val tab: Int, val title: String, val body: String)

val TUTORIAL = listOf(
    TutorialStep(0, "WELCOME, CAPTAIN", "Starfarers S is an idle game. Your station and crew keep earning even while you're away."),
    TutorialStep(0, "SCAN", "Tap the scanner to decode signals for credits. Lucky scans crit for 10x and drop ◈ Data. Overdrive doubles everything for a while."),
    TutorialStep(1, "STATION", "Pressurize bays and install modules for steady income. Modules of the same type side by side boost each other."),
    TutorialStep(2, "CREW", "Your crew flies missions through deeper and deeper sectors on their own, earning credits, ◈ Data and gear. Level them up with Data."),
    TutorialStep(4, "LAB", "Spend ◈ Data on research. Each branch powers up scanning, the station, or the crew."),
    TutorialStep(5, "NOVA", "Once you've earned 1M credits in a run, trigger a Supernova to restart with ✧ Stardust: permanent bonuses that stack every run."),
    TutorialStep(3, "NEW: STAR SYSTEMS", "Your crew now has jobs. Fighters fly missions, Miners dig ore, Scanners auto-scan. Each system ends in a Guardian boss that unlocks the next system and its ore. Spend ore on ship upgrades in the STARMAP. They're kept through Supernova."),
)
