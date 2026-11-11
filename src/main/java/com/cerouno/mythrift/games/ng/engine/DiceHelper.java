package com.cerouno.mythrift.games.ng.engine;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Hidden d100 rolls. Lower is better. Results are recorded in the turn's calculation text.
 */
@Component
public class DiceHelper {

    public enum Outcome {
        CRITICAL_SUCCESS, SUCCESS, MINOR_FAILURE, NORMAL_FAILURE, MAJOR_FAILURE;

        public boolean isSuccess() {
            return this == CRITICAL_SUCCESS || this == SUCCESS;
        }

        public String label() {
            return name().toLowerCase().replace('_', ' ');
        }
    }

    private final RandomGenerator random;

    public DiceHelper() {
        this(new Random());
    }

    public DiceHelper(RandomGenerator random) {
        this.random = random;
    }

    public int d100() {
        return random.nextInt(100) + 1;
    }

    public boolean chance(double percent) {
        return d100() <= percent;
    }

    /** A value in the inclusive range. */
    public int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    public <T> T pick(List<T> options) {
        return options.get(random.nextInt(options.size()));
    }

    /** Roll 1: critical success at or under a tenth of the chance, success at or under the chance. */
    public static Outcome firstRollOutcome(int roll, double chance) {
        if (roll <= chance / 10.0) return Outcome.CRITICAL_SUCCESS;
        if (roll <= chance) return Outcome.SUCCESS;
        return null;
    }

    /** Roll 2: how bad the failure is, given the odds from {@link RulesHelper#failureOdds(int)}. */
    public static Outcome failureTier(int roll, double[] odds) {
        if (roll <= odds[0]) return Outcome.MINOR_FAILURE;
        if (roll <= odds[0] + odds[1]) return Outcome.NORMAL_FAILURE;
        return Outcome.MAJOR_FAILURE;
    }
}
