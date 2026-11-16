package com.cerouno.mythrift.games.xianxia.battle.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The old engine's fight items (kept for the grid prototype, 30-engine-switch.md). The live game's fight items are
 * battle5's ({@code LiveFightsTest}).
 */
class FightItemsTest {

    @Test
    void namesAndDescriptions() {
        assertEquals("Blood Recovery Pill (Mid)", FightItems.name("blood_recovery_pill@MID"));
        assertTrue(FightItems.describe("fireball_talisman@PEAK").contains("450"));
        assertNull(FightItems.describe("wolf_pelt@LOW"));
    }
}
