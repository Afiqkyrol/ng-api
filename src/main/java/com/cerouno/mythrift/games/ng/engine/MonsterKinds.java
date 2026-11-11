package com.cerouno.mythrift.games.ng.engine;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The kinds of creature the world knows, each with the levels it can have. An orc is never as strong as a dragon, and a dragon is
 * never as weak as a goblin. A kind the AI makes up gets its own range, but no wider than {@link #MAX_INVENTED_WIDTH}.
 */
public final class MonsterKinds {

    public record Kind(String name, int levelMin, int levelMax) {

        public int width() {
            return levelMax - levelMin;
        }
    }

    public static final int MAX_INVENTED_WIDTH = 10;
    /** Once a fight, one enemy may be past its kind's cap: a hulking orc, never a High Orc. */
    public static final int ANOMALY_PERCENT = 3;

    private static final List<Kind> KINDS = List.of(
            new Kind("Giant Rat", 1, 4), new Kind("Slime", 1, 5), new Kind("Goblin", 1, 6), new Kind("Kobold", 2, 7),
            new Kind("Wolf", 2, 8), new Kind("Zombie", 3, 9), new Kind("Bandit", 3, 12), new Kind("Skeleton", 4, 10),
            new Kind("Orc", 6, 10), new Kind("Hobgoblin", 7, 12), new Kind("High Orc", 10, 16), new Kind("Dire Wolf", 10, 16),
            new Kind("Harpy", 12, 20), new Kind("Ogre", 15, 24), new Kind("Troll", 20, 30), new Kind("Wyvern", 35, 45),
            new Kind("Vampire", 50, 65), new Kind("Demon", 50, 90), new Kind("Dragon", 60, 90), new Kind("Lich", 80, 95));

    private MonsterKinds() {
    }

    /** "Scarred High Orc Chief" is a High Orc, not an Orc: the longest kind named wins. */
    public static Optional<Kind> match(String name) {
        if (name == null) return Optional.empty();
        return KINDS.stream().filter(k -> Pattern.compile("\\b" + Pattern.quote(k.name()) + "s?\\b", Pattern.CASE_INSENSITIVE).matcher(name).find())
                .max(Comparator.comparingInt(k -> k.name().length()));
    }

    /** The weapon a monster of this level carries: a common one. The AI names it, and the engine sets its power. */
    public static int weaponCap(int level) {
        return RulesHelper.commonWeapon(level);
    }

    /** And its armor, which with its VIT and AGI blocks about a third of a same-level blow. */
    public static int armorCap(int level) {
        return Math.max(1, level);
    }

    /** How far past its cap an anomaly can go: a quarter of its kind's range, and at least one level. */
    public static int anomalyOvershoot(int levelMin, int levelMax) {
        return Math.max(1, (levelMax - levelMin) / 4);
    }
}
