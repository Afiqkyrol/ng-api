package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NpcCardTest {

    private static Npc npc(int id, String kind) {
        Npc n = new Npc();
        n.id = id;
        n.kind = kind;
        n.name = "N" + id;
        n.metDay = id;
        return n;
    }

    @Test
    void everyoneGetsTwoTraitsAndAGoal() {
        Npc n = npc(1, "disciple");
        NpcTicks.personality(n, new Rng(3));
        assertEquals(2, n.traits.size());
        assertNotEquals(n.traits.get(0), n.traits.get(1));
        assertNotNull(n.goal);
    }

    @Test
    void affinityReadsWhatTheyHoldAboutYou() {
        Npc n = npc(1, "cultivator");
        assertEquals(0, NpcTicks.affinity(n));
        n.facts.add("friend");
        assertTrue(NpcTicks.affinity(n) > 0);
        n.facts.clear();
        n.facts.add("killed_you");
        assertTrue(NpcTicks.affinity(n) <= -90);
    }

    @Test
    void pastTheCapTheLeastImportantAreForgotten() {
        List<Npc> npcs = new ArrayList<>();
        for (int i = 0; i < NpcTicks.CAP + 10; i++) npcs.add(npc(i, "mortal"));
        npcs.get(0).facts.add("friend");
        npcs.get(1).alive = false;
        int gone = NpcTicks.forget(npcs, Set.of(2));
        assertEquals(10, gone);
        assertEquals(NpcTicks.CAP, npcs.size());
        assertTrue(npcs.stream().anyMatch(n -> n.id == 0), "a friend is kept");
        assertTrue(npcs.stream().anyMatch(n -> n.id == 2), "a companion is kept");
        assertTrue(npcs.stream().noneMatch(n -> n.id == 1), "the dead go first");
    }
}
