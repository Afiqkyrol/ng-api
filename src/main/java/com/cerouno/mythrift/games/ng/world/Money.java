package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.List;

/** Money as the world counts it, all in copper: 100 copper = 1 silver, 100 silver = 1 gold, 10 gold = 1 low-grade stone. */
public final class Money {

    private Money() {
    }

    public static final long SILVER = 100;
    public static final long GOLD = 100 * SILVER;
    public static final long LOW_STONE = 10 * GOLD;

    /** "2 silver, 50 copper"; "1 low-grade stone, 3 gold". */
    public static String say(long copper) {
        if (copper == 0) return "nothing";
        long c = Math.abs(copper);
        List<String> parts = new ArrayList<>();
        long stones = c / LOW_STONE;
        c %= LOW_STONE;
        long gold = c / GOLD;
        c %= GOLD;
        long silver = c / SILVER;
        c %= SILVER;
        if (stones > 0) parts.add(stones + " low-grade stone" + (stones == 1 ? "" : "s"));
        if (gold > 0) parts.add(gold + " gold");
        if (silver > 0) parts.add(silver + " silver");
        if (c > 0) parts.add(c + " copper");
        return (copper < 0 ? "−" : "") + String.join(", ", parts);
    }

    /** Copper from coins as the story says them. */
    public static long of(Long copper, Long silver, Long gold, Long low) {
        return nz(copper) + nz(silver) * SILVER + nz(gold) * GOLD + nz(low) * LOW_STONE;
    }

    private static long nz(Long v) {
        return v == null ? 0 : v;
    }
}
