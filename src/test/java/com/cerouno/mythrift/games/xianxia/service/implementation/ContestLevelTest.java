package com.cerouno.mythrift.games.xianxia.service.implementation;

import com.cerouno.mythrift.games.xianxia.world.sect.Sects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The sect contest's opponents stand by your rank, never by your own level. */
class ContestLevelTest {

    private static List<Integer> rounds(Sects.Rank rank) {
        return List.of(1, 2, 3).stream().map(r -> XianxiaWorldServiceImpl.contestLevel(rank, r)).toList();
    }

    @Test
    void eachRankDuelsItsOwnRealm() {
        assertEquals(List.of(2, 3, 4), rounds(Sects.Rank.SERVANT));
        assertEquals(List.of(4, 6, 8), rounds(Sects.Rank.OUTER));
        assertEquals(List.of(14, 16, 18), rounds(Sects.Rank.INNER));
        assertEquals(List.of(24, 26, 28), rounds(Sects.Rank.CORE));
        assertEquals(List.of(34, 36, 38), rounds(Sects.Rank.ELDER));
    }
}
