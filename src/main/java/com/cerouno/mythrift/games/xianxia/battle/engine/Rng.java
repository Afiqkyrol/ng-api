package com.cerouno.mythrift.games.xianxia.battle.engine;

import java.util.List;
import java.util.Random;

/** Every roll in a fight comes from its seed, so the same seed replays the same fight. */
public final class Rng {

    private final Random random;

    public Rng(long seed) {
        this.random = new Random(seed);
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
