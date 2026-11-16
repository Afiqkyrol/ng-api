package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.event.NpcTicks;

import java.util.List;
import java.util.Locale;

/**
 * Companion bonds (docs/games/xianxia/29-abodes-founding-and-lords.md, section 3): what the NPC card's affinity unlocks
 * for a companion at 25 / 50 / 75 / 100, what moves it, refusals, the personal quest, betrayal. Pure rules; the
 * service applies them on actions and on the monthly and yearly ticks. Affinity moves through the NPC's {@code mood}
 * (it adds to what its facts give, {@link NpcTicks#affinity}).
 */
public final class Bonds {

    private Bonds() {
    }

    /** The marks: Trusted, Close, Bonded, Sworn. */
    public static final int TRUSTED = 25, CLOSE = 50, BONDED = 75, SWORN = 100;
    public static final int[] MARKS = {TRUSTED, CLOSE, BONDED, SWORN};

    /** Meditating with your Dao companion / sworn sibling in the party. */
    public static final double DAO_BONUS = 0.20, SIBLING_BONUS = 0.10;
    /** Guardian instinct (Bonded): its damage while you're below half HP. */
    public static final double GUARDIAN = 0.10;

    /** What moves it (section 3, What moves it). */
    public static final int WIN = 1, SWORN_AT_TEN = 15, FELL = -10, MONTH_TOGETHER = 1, QUEST_DONE = 20, DISMISSED = -10,
            REFUSED_LEFT = -10, ARGUED = -5, LIKED = 3;

    /** Low affinity: a monthly chance to leave below 0; a yearly chance to betray below −25, with warnings first. */
    public static final double LEAVE_CHANCE = 0.10, BETRAY_CHANCE = 0.05, STEAL_SHARE = 0.20;
    public static final int COLD = -25;

    public static final int MONTH = 30;

    /** The title for an affinity: Stranger, Trusted, Close, Bonded, Sworn. */
    public static String title(int affinity) {
        if (affinity >= SWORN) return "Sworn";
        if (affinity >= BONDED) return "Bonded";
        if (affinity >= CLOSE) return "Close";
        if (affinity >= TRUSTED) return "Trusted";
        return affinity < 0 ? "Cold" : "Companion";
    }

    /** What each mark gives, for the UI. */
    public static String perk(int mark) {
        return switch (mark) {
            case TRUSTED -> "Shares its art: a volume of its manual, once";
            case CLOSE -> "Its personal quest; it warns you of ambushes and betrayers";
            case BONDED -> "+10% damage while you're below half HP; follows you into secret realms; argues instead of leaving";
            case SWORN -> "Dao companion (+20% cultivation together) or sworn sibling (+10%); finds you in your next life";
            default -> "";
        };
    }

    /** A fact for a mark reached in a life: it fires once a life. */
    public static String markFact(int mark, int life) {
        return "bond" + mark + ":" + life;
    }

    public static String daoFact(int life) {
        return "dao_companion:" + life;
    }

    public static String siblingFact(int life) {
        return "sworn_sibling:" + life;
    }

    /** Raises or lowers what an NPC feels for you. */
    public static void move(Npc n, int by) {
        n.mood += by;
    }

    /** Sets the NPC's affinity to exactly {@code target} (a past-life connection meets you at 50). */
    public static void setAffinity(Npc n, int target) {
        n.mood = 0;
        int base = NpcTicks.affinity(n);
        n.mood = target - base;
    }

    /** A gift's worth to it: +2 to +10 by the gift's price against a day of its level's income. */
    public static int giftGain(long price, double dayOfIncome) {
        double r = price / Math.max(1, dayOfIncome);
        if (r >= 30) return 10;
        if (r >= 10) return 8;
        if (r >= 3) return 6;
        if (r >= 1) return 4;
        return 2;
    }

    /**
     * Willing to be your Dao companion: of the opposite sex (the existing romance rule, kept by the user) and not Proud
     * and Ambitious together.
     */
    public static boolean willingDao(Npc n, String playerGender) {
        if (n.gender == null || playerGender == null || n.gender.equals(playerGender)) return false;
        return !(n.traits.contains("proud") && n.traits.contains("ambitious"));
    }

    /** Its yearly chance to betray you when it's below −25: 5%, ×2 if Greedy, Ruthless or Ambitious. */
    public static double betrayalChance(Npc n) {
        boolean bad = n.traits.contains("greedy") || n.traits.contains("ruthless") || n.traits.contains("ambitious");
        return BETRAY_CHANCE * (bad ? 2 : 1);
    }

    /** How a betrayal goes: a Ruthless one turns on you (a rival from then on), a Greedy one steals and flees, the rest flee. */
    public enum Betrayal { TURN, STEAL, FLEE }

    public static Betrayal betrayal(Npc n) {
        if (n.traits.contains("ruthless")) return Betrayal.TURN;
        if (n.traits.contains("greedy")) return Betrayal.STEAL;
        return Betrayal.FLEE;
    }

    /** Orders a companion may refuse by its traits. */
    public enum Order { EVIL, AGAINST_ITS_SECT, HOPELESS_DEATH_FIGHT }

    /** Whether it refuses: a Kind one an evil act, a Loyal one an act against its sect, a Cautious one a death fight it can't win. */
    public static boolean refuses(Npc n, Order order, String sect) {
        return switch (order) {
            case EVIL -> n.traits.contains("kind");
            case AGAINST_ITS_SECT -> n.traits.contains("loyal") && sect != null && n.facts.contains("sect:" + sect);
            case HOPELESS_DEATH_FIGHT -> n.traits.contains("cautious");
        };
    }

    /** What a choice's outcome does to it besides a refusal: a Kind one likes good deeds, a Ruthless one cruel ones, a Greedy one loot. */
    public static int likes(Npc n, int karma, long stonesGained) {
        int by = 0;
        if (karma > 0 && n.traits.contains("kind")) by += LIKED;
        if (karma < 0 && n.traits.contains("ruthless")) by += LIKED;
        if (stonesGained > 0 && n.traits.contains("greedy")) by += LIKED;
        return by;
    }

    /** The meditation bonus from the companions travelling with you: your Dao companion's, else a sworn sibling's. */
    public static double meditationBonus(List<Npc> party, int life) {
        double best = 0;
        for (Npc n : party) {
            if (n == null || !n.alive) continue;
            if (n.facts.contains(daoFact(life))) best = Math.max(best, DAO_BONUS);
            else if (n.facts.contains(siblingFact(life))) best = Math.max(best, SIBLING_BONUS);
        }
        return best;
    }

    // ---- The personal quest (Close) ----

    /** What the quest asks: bring materials, go somewhere together, or defeat someone. */
    public enum QuestKind { GATHER, JOURNEY, HUNT }

    /** A companion's personal quest, kept on its card. */
    public static class Quest {
        public QuestKind kind;
        /** Where it leads (JOURNEY, HUNT). */
        public String region;
        /** What to bring and how many (GATHER). */
        public String item;
        public int count;
        /** Who to defeat, and at what level (HUNT). */
        public String foe;
        public int foeLevel;
        public int life;
        public boolean done;

        public Quest() {
        }
    }

    /** The kind of quest its goal makes: revenge and rivalries hunt, herbs and manuals gather, the rest journey. */
    public static QuestKind kindFor(String goal) {
        String g = goal == null ? "" : goal.toLowerCase(Locale.ROOT);
        if (g.matches(".*(avenge|beat|feed on|steal|rival).*")) return QuestKind.HUNT;
        if (g.matches(".*(herb|manual|relic|realm|enlighten|market|debt).*")) return QuestKind.GATHER;
        return QuestKind.JOURNEY;
    }

    /**
     * Its quest from its goal: {@code regions} are where it can lead (not where you stand), {@code materials} what a
     * gathering quest can ask for at its tier, {@code foe} a name for the one it hunts, {@code level} the foe's level.
     */
    public static Quest quest(Npc n, int life, List<String> regions, List<String> materials, String foe, int level, Rng rng) {
        Quest q = new Quest();
        q.kind = kindFor(n.goal);
        q.life = life;
        if (q.kind == QuestKind.GATHER && materials.isEmpty()) q.kind = QuestKind.JOURNEY;
        switch (q.kind) {
            case GATHER -> {
                q.item = rng.pick(materials);
                q.count = 3;
            }
            case HUNT -> {
                q.region = regions.isEmpty() ? n.region : rng.pick(regions);
                q.foe = foe;
                q.foeLevel = level;
            }
            case JOURNEY -> q.region = regions.isEmpty() ? n.region : rng.pick(regions);
        }
        return q;
    }
}
