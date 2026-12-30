package com.example

import com.example.ember.audio.AudioEngine3D
import com.example.ember.game.GameSimulation
import com.example.ember.model.ArenaMutator
import com.example.ember.model.Artifact
import com.example.ember.model.EnemyKind
import com.example.ember.model.GameMode
import com.example.ember.model.GameSettings
import com.example.ember.model.PlayerClass
import com.example.ember.model.WeaponDef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun weaponsAndBestiaryCatalogAreComplete() {
        assertEquals(7, WeaponDef.entries.size)
        assertEquals(7, PlayerClass.entries.size)
        assertTrue(WeaponDef.entries.all { it.altFireName.isNotBlank() && it.altFireCooldown > 1f })

        assertEquals(18, EnemyKind.entries.size)
        assertEquals(3, EnemyKind.entries.count { it.isMiniBoss })
        assertEquals(2, EnemyKind.entries.count { it.isBoss })
        assertEquals(13, EnemyKind.entries.count { !it.isMiniBoss && !it.isBoss })
        assertEquals(12, Artifact.entries.size)
        assertTrue(ArenaMutator.entries.size >= 5)

        val defaultSettings = GameSettings(selectedClass = PlayerClass.REAPER, selectedWeaponId = -1)
        assertEquals(WeaponDef.SAWED_REAPER, defaultSettings.effectiveWeapon())
        val overrideSettings = GameSettings(selectedClass = PlayerClass.REAPER, selectedWeaponId = WeaponDef.BLOOD_MORTAR.id)
        assertEquals(WeaponDef.BLOOD_MORTAR, overrideSettings.effectiveWeapon())
    }

    @Test
    fun simulationAltFireAndSnapshotWorkOffline() {
        val narrated = mutableListOf<String>()
        val sim = GameSimulation(
            audio = AudioEngine3D(),
            onRunFinished = {},
            onNarrate = { line, _ -> narrated.add(line) }
        )
        sim.startRun(instant = false)
        assertEquals(GameMode.FLY_IN, sim.mode)
        assertTrue("Expected narrator intro line", narrated.isNotEmpty())

        sim.startRun(instant = true)
        assertEquals(GameMode.PLAYING, sim.mode)

        // Fire alt-fire for each of the 7 weapons and ensure charge consumes cleanly
        WeaponDef.entries.forEach { w ->
            sim.settings = sim.settings.copy(selectedWeaponId = w.id)
            sim.altFireCharge = 1f
            sim.input.altFirePressed = true
            sim.step(1f / 30f)
            assertTrue("Alt-fire should consume charge for ${w.title}", sim.altFireCharge < 0.5f)
            assertFalse(sim.input.altFirePressed)

            val snap = sim.buildSnapshot(60, hdrActive = true)
            assertEquals(w.title, snap.activeWeaponName)
            assertEquals(w.altFireName, snap.altFireName)
            assertTrue(snap.rerollsRemaining >= 2)
        }
    }

    @Test
    fun criticalHealthPostProcessingIntensityRespondsToShield() {
        val sim = GameSimulation(audio = AudioEngine3D(), onRunFinished = {})
        sim.startRun(instant = true)
        sim.maxShield = 3f
        sim.shield = 3f
        repeat(10) { sim.step(1f / 30f) }
        assertTrue(sim.criticalHealthIntensity < 0.05f)

        sim.shield = 1f
        repeat(20) { sim.step(1f / 30f) }
        assertTrue("Expected critical health intensity to rise at low shield", sim.criticalHealthIntensity > 0.7f)

        sim.shield = 3f
        repeat(40) { sim.step(1f / 30f) }
        assertTrue("Expected critical health intensity to decay after healing", sim.criticalHealthIntensity < 0.25f)
    }

    @Test
    fun difficultySpawnsContractsAndBannerResetWorkCleanly() {
        assertEquals(3, com.example.ember.model.DifficultyTier.entries.size)
        assertEquals(9, com.example.ember.model.MetaUpgrade.entries.size)

        val sim = GameSimulation(audio = AudioEngine3D(), onRunFinished = {})
        sim.settings = sim.settings.copy(difficulty = com.example.ember.model.DifficultyTier.ACOLYTE)
        sim.startRun(instant = true)

        assertTrue("Expected spawn grace invulnerability", sim.invulnTimer >= 1.5f)
        val snap = sim.buildSnapshot(60, hdrActive = true)
        assertEquals("", snap.narratorLine)
        assertEquals("", snap.subtitleText)
        assertEquals("Łagodny", snap.difficultyLabel)
        assertTrue("Expected active wave contract label", snap.contractText.startsWith("KONTRAKT:"))
        assertEquals(1, snap.runWeaponLevel)

        // All opening enemies must spawn safely far from player
        for (i in 0 until GameSimulation.MAX_ENEMIES) {
            if (!sim.eActive[i]) continue
            val d = kotlin.math.hypot(sim.eX[i] - sim.px, sim.eZ[i] - sim.pz)
            assertTrue("Expected opening enemy distance >= 14f, got $d", d >= 14f)
        }
    }
    @Test
    fun introAutomaticallyTransitionsIntoPlayableRun() {
        val sim = GameSimulation(audio = AudioEngine3D(), onRunFinished = {})
        sim.startIntroCutscene(launchRunAfter = true)
        assertEquals(GameMode.CUTSCENE_INTRO, sim.mode)

        // Advance the full nine-second intro using the same fixed frame cadence as the renderer.
        repeat(560) { sim.step(1f / 60f) }
        assertEquals("Intro must hand control to the game fly-in", GameMode.FLY_IN, sim.mode)

        // The fly-in is only a camera transition; it must not leave the simulation stuck.
        repeat(90) { sim.step(1f / 60f) }
        assertEquals("Gameplay must become active after the camera entry", GameMode.PLAYING, sim.mode)
    }

    @Test
    fun skippingIntroStartsThePendingRun() {
        val sim = GameSimulation(audio = AudioEngine3D(), onRunFinished = {})
        sim.startIntroCutscene(launchRunAfter = true)
        sim.skipCutscene()
        assertEquals(GameMode.FLY_IN, sim.mode)
        repeat(90) { sim.step(1f / 60f) }
        assertEquals(GameMode.PLAYING, sim.mode)
    }


    @Test
    fun weaponImpactAndChromaticAberrationTriggerAndDecay() {
        val sim = GameSimulation(audio = AudioEngine3D(), onRunFinished = {})
        sim.startRun(instant = true)
        assertEquals(0f, sim.weaponImpactIntensity, 0.001f)

        // Void Lance alt-fire emits a visible violet impact response.
        sim.settings = sim.settings.copy(selectedWeaponId = WeaponDef.VOID_LANCE.id)
        sim.altFireCharge = 1f
        sim.input.altFirePressed = true
        sim.step(1f / 60f)

        assertTrue("Expected impact intensity after Void Lance alt-fire", sim.weaponImpactIntensity > 0.5f)
        assertTrue("Expected chromatic aberration with the impact", sim.chromaticAberration > 0.25f)
        assertTrue("Expected populated HDR impact tint", sim.weaponImpactColorB > 0.5f)

        repeat(45) { sim.step(1f / 30f) }
        assertTrue("Expected impact intensity to decay", sim.weaponImpactIntensity < 0.05f)
        assertTrue("Expected chromatic aberration to decay", sim.chromaticAberration < 0.05f)

        sim.ultCharge = 1f
        sim.input.ultPressed = true
        sim.step(1f / 60f)
        assertTrue(
            "Expected Ultimate to trigger impact and chromatic shock",
            sim.weaponImpactIntensity > 0.5f && sim.chromaticAberration > 0.4f
        )
    }

}
