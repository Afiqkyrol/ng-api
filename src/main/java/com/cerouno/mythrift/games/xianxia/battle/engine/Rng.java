package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;
import java.util.Random;

/** Every roll in a fight comes from its seed, so the same seed replays the same fight. */
public final class Rng {

    private final Random random;

    public Rng(long seed) {
        this.random = new Random(mix(seed));
    }

    /**
     * Scrambles the seed first: java.util.Random's first values barely change between neighbouring seeds, and the game
     * seeds each action with a running count (world seed × 1,000,003 + rolls), so without this, the first roll of each
     * action followed the one before (found by the reincarnation tests, milestone 8). The finaliser of SplitMix64.
     */
    static long mix(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** 0 to bound − 1. */
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    /** True with the given probability (0–1). */
    public boolean chance(double probability) {
        if (probability >= 1) return true;
        if (probability <= 0) return false;
        return random.nextDouble() < probability;
    }

    public <T> T pick(List<T> items) {
        return items.isEmpty() ? null : items.get(random.nextInt(items.size()));
    }
}
