package com.example.ember.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatExpansionTest {
    @Test
    fun enemyRosterHasStableUniqueIdsAndTwoGuardians() {
        val ids = EnemyKind.entries.map { it.id }
        assertEquals(EnemyKind.entries.size, ids.toSet().size)
        assertEquals(EnemyKind.entries.indices.toList(), ids)
        assertEquals(
            setOf(EnemyKind.ARCHON, EnemyKind.GATEKEEPER),
            EnemyKind.entries.filter { it.isBoss }.toSet()
        )
    }

    @Test
    fun everyClassHasAReadableAlternateFire() {
        PlayerClass.entries.forEach { playerClass ->
            assertTrue(playerClass.altFireName().isNotBlank())
            assertTrue(playerClass.altFireDescription().isNotBlank())
        }
        assertEquals(PlayerClass.entries.size, PlayerClass.entries.map { it.altFireName() }.toSet().size)
    }

    @Test
    fun eliteAffixesIncludeDistinctCombatModifiers() {
        assertTrue(EliteAffix.entries.contains(EliteAffix.PHASED))
        assertTrue(EliteAffix.entries.contains(EliteAffix.BROOD))
        assertTrue(EliteAffix.entries.contains(EliteAffix.VOIDBOUND))
        assertNotEquals(EliteAffix.PHASED.colorHex, EliteAffix.BROOD.colorHex)
        assertNotEquals(EliteAffix.BROOD.colorHex, EliteAffix.VOIDBOUND.colorHex)
    }

    @Test
    fun newEnemyKindsHavePositiveStatsAndBestiaryProgression() {
        listOf(
            EnemyKind.BRUTE,
            EnemyKind.WRAITH,
            EnemyKind.MORTAR,
            EnemyKind.RIFTWEAVER,
            EnemyKind.GATEKEEPER
        ).forEach { kind ->
            assertTrue(kind.baseHp > 0f)
            assertTrue(kind.radius > 0f)
            assertTrue(kind.speed > 0f)
            assertTrue(kind.bestiaryTierFor(0) == 0)
            assertTrue(kind.bestiaryTierFor(kind.bestiaryThresholds[0]) >= 1)
            assertTrue(kind.bestiaryTierFor(kind.bestiaryThresholds[2]) == 3)
            assertTrue(kind.bestiaryNextTargetFor(0) > 0)
        }
    }

    @Test
    fun ordinaryEnemiesAreNotAccidentallyBosses() {
        assertFalse(EnemyKind.BRUTE.isBoss)
        assertFalse(EnemyKind.WRAITH.isBoss)
        assertFalse(EnemyKind.MORTAR.isBoss)
        assertFalse(EnemyKind.RIFTWEAVER.isBoss)
    }
}
