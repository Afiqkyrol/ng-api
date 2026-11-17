package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The rules of a cultivating life: layer costs, meditation in cultivation cycles, the calendar, major breakthroughs,
 * injuries, branch points and lifespan (docs/games/xianxia/06-progression.md, 26-pacing.md). Pure rules: the caller
 * owns the world day and saves the sheet.
 */
public final class Cultivation {

    /** Calendar days one cultivation cycle takes, by the realm of the root being cultivated (26-pacing.md). */
    static final int[] DAYS_PER_CYCLE = {20, 20, 90, 250, 700, 1400, 2700};
    /** Lifespan in years by the higher realm; index 0 is a mortal (26-pacing.md). */
    static final int[] LIFESPAN = {80, 100, 150, 300, 600, 1500, 4000};
    public static final int DAYS_PER_YEAR = 360;
    public static final int START_AGE = 16;
    /** Breakthroughs into realm 4 and up need a tribulation, which comes with death fights (milestone 8). */
    public static final int HIGHEST_BREAKTHROUGH_WITHOUT_TRIBULATION = 3;

    private static final String[] QI_ITEMS = {"foundation_pill", "golden_core_pill", "soul_infant_fruit", "soul_transformation_pill", "heaven_crossing_pill"};
    private static final String[] BODY_ITEMS = {"bone_forging_elixir", "marrow_washing_bath", "dharma_body_essence", "saint_blood_pearl", "immortal_bone_lotus"};
    private static final String[] GRADES = {"PEAK", "HIGH", "MID", "LOW"};

    private Cultivation() {
    }

    // ---- A new life ----

    /** The character a starting option makes, born on the given world day at age 16. */
    public static CharacterSheet newLife(StartingOption option, OriginCatalog catalog, int bornDay, String name) {
        OriginCatalog.Origin origin = catalog.origin(option.origin());
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = name;
        sheet.origin = origin.id();
        sheet.spiritRoots = new ArrayList<>(option.spiritRoots());
        sheet.constitution = option.constitution();
        sheet.perk = option.perk();
        // An origin that starts Qi needs a spirit root; without one it starts Body instead (08-origins-and-roots.md).
        String start = origin.startRoot().equals(Realms.QI) && option.spiritRoots().isEmpty() ? Realms.BODY : origin.startRoot();
        sheet.levels.put(Realms.QI, start.equals(Realms.QI) ? 1 : 0);
        sheet.levels.put(Realms.BODY, start.equals(Realms.BODY) ? 1 : 0);
        sheet.bonusStats.putAll(origin.stats());
        sheet.items.putAll(origin.items());
        sheet.manuals.putAll(origin.manuals());
        sheet.stones = origin.stones();
        sheet.region = origin.region();
        sheet.sect = origin.sect();
        sheet.bornDay = bornDay;
        sheet.placed = new EnumMap<>(Attribute.class);
        sheet.placeLog = new ArrayList<>();
        return sheet;
    }

    // ---- Costs and speed ----

    /** Cultivation to complete layer L: 100 × 1.2^(L − 1), ×3 on a breakthrough layer (11, 21 … 51). */
    public static double layerCost(int layer) {
        double cost = 100 * Math.pow(1.2, layer - 1);
        return Realms.breakthroughLayer(layer) ? cost * 3 : cost;
    }

    /** Cultivation one cycle of meditation gives at a root level: 25 × 1.15^(L − 1); a level-0 root uses layer 1. */
    public static double perCycle(int rootLevel) {
        return 25 * Math.pow(1.15, Math.max(1, rootLevel) - 1);
    }

    /** Calendar days per cycle while cultivating a root at this level. */
    public static int daysPerCycle(int rootLevel) {
        return DAYS_PER_CYCLE[Math.max(1, Realms.realm(Math.max(1, rootLevel)))];
    }

    /** Qi Refining follows the spirit roots, Body Refining the constitution. 0 means it can't be cultivated. */
    /** A root's speed: the spirit root grade or the constitution, less 1% per impurity point (at most −90%). */
    public static double speed(CharacterSheet sheet, String root) {
        double base = root.equals(Realms.QI) ? sheet.rootGrade().speed() : sheet.constitution.speed();
        return base * Math.max(0.1, 1 - sheet.impurities / 100.0);
    }

    /** Whether a root sits at the peak of its realm (10, 20 …) with the breakthrough layer's cultivation gathered. */
    public static boolean breakthroughReady(CharacterSheet sheet, String root) {
        int level = sheet.level(root);
        return level > 0 && level < Realms.MAX_LEVEL && level % 10 == 0 && sheet.progressOf(root) >= layerCost(level + 1);
    }

    // ---- Meditation ----

    /**
     * STONES: until a set number of spirit stones is absorbed (the {@code maxCycles} argument carries the number); DAYS:
     * for a set number of calendar days (it carries the days).
     */
    public enum Until { CYCLES, LAYER, BREAKTHROUGH, STONES, DAYS }

    public enum Stop {
        /** The asked cycles are done. */
        DONE,
        /** A layer was gained and the player asked to stop there. */
        LAYER,
        /** The realm's peak is reached and the breakthrough's cultivation gathered; a major breakthrough waits. */
        BREAKTHROUGH_READY,
        /** The root is at Lv 60. */
        MAX_LEVEL,
        /** The character's lifespan ran out. */
        OLD_AGE,
        /** The spirit stones set out for this meditation are absorbed. */
        STONES_SPENT
    }

    /** What a meditation did: cycles and calendar days spent, layers gained (minor breakthroughs), why it stopped. */
    public record Meditation(String root, double cycles, int days, int fromLevel, int toLevel, Stop stop, long stonesUsed, int slowDays) {
    }

    /** Meditation without spirit stones, or once they run out: a quarter of the speed (06-progression.md, Spirit stones). */
    public static final double NO_STONES = 0.25;
    /**
     * Stones absorbed per day of meditation, as a share of a day's stone income at the layer, by the root's realm
     * (17-economy.md; economy sim, 17 November 2026: a flat 0.1 left late realms with 3–4× the stones meditation needs,
     * so the share rises by realm toward the original "a day's income a day"). {@code xianxia.absorb} overrides it.
     */
    public static final double[] STONES_PER_DAY = doubles("xianxia.absorb", "0.11,0.13,0.21,0.58,0.62,1.05");
    /** The realm-1 value, kept for callers that show one number. */
    public static final double STONES_PER_DAY_BASE = STONES_PER_DAY[0];

    /** Spirit stones a day of meditation absorbs at a root level. */
    public static double stonesPerDay(int level) {
        int realm = Math.min(STONES_PER_DAY.length, Math.max(1, com.cerouno.mythrift.games.xianxia.common.Realms.realm(Math.max(1, level))));
        return STONES_PER_DAY[realm - 1] * com.cerouno.mythrift.games.xianxia.world.explore.Encounters.stonesPerDay(Math.max(1, level));
    }

    public static double[] doublesOf(String property, String fallback) {
        return doubles(property, fallback);
    }

    static double[] doubles(String property, String fallback) {
        String[] parts = System.getProperty(property, fallback).split(",");
        double[] out = new double[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Double.parseDouble(parts[i].trim());
        return out;
    }

    /** Whether this character absorbs stones while meditating (on unless turned off). */
    public static boolean usesStones(CharacterSheet sheet) {
        return sheet.useStones == null || sheet.useStones;
    }

    /**
     * Meditates one root. {@code until} picks the stop: after {@code maxCycles} cycles, after one layer, or when a major
     * breakthrough is ready. Every case also stops at a realm's peak and at the end of the lifespan.
     *
     * @param day   the world day it starts on
     * @param place the place's speed: wild 1, a sect cave 1.5, a spirit vein 2–3 (06-progression.md)
     */
    public static Meditation meditate(CharacterSheet sheet, String root, Until until, double maxCycles, int day, double place) {
        if (!root.equals(Realms.QI) && !root.equals(Realms.BODY)) throw new IllegalArgumentException("Unknown root " + root);
        double speed = speed(sheet, root);
        if (speed <= 0) throw new IllegalStateException("No spirit root: Qi Refining can't be cultivated.");
        if (sheet.injury == Injury.CRIPPLING && day < sheet.injurySince + 10) {
            throw new IllegalStateException("A Crippling injury stops meditation for its first 10 days.");
        }
        int from = sheet.level(root);
        int deathDay = deathDay(sheet);
        if (until == Until.STONES && (maxCycles < 1 || sheet.stones < 1)) throw new IllegalStateException("Set out at least 1 spirit stone you carry.");
        double cyclesLeft = until == Until.CYCLES ? maxCycles : Double.MAX_VALUE;
        double daysLeft = until == Until.DAYS ? Math.floor(maxCycles) : Double.MAX_VALUE;
        double cycles = 0;
        double days = 0;
        double slowDays = 0;
        // Meditating on a set number of stones uses them whatever the stones setting, and stops when they're gone
        double stonesLeft = until == Until.STONES ? Math.min(sheet.stones, Math.floor(maxCycles)) : usesStones(sheet) ? sheet.stones : 0;
        double stonesUsed = 0;
        Stop stop = Stop.DONE;
        while (true) {
            int level = sheet.level(root);
            if (level >= Realms.MAX_LEVEL) {
                stop = Stop.MAX_LEVEL;
                break;
            }
            double cost = layerCost(level + 1);
            if (level > 0 && level % 10 == 0 && sheet.progressOf(root) >= cost) {
                stop = Stop.BREAKTHROUGH_READY;
                break;
            }
            if (until == Until.STONES && stonesLeft < 1e-6) {
                stop = Stop.STONES_SPENT;
                break;
            }
            if (cyclesLeft <= 1e-9 || daysLeft <= 1e-9) {
                stop = Stop.DONE;
                break;
            }
            int perCycleDays = daysPerCycle(level);
            // Stones feed the meditation while they last; without them it crawls at a quarter.
            double stonesPerCycle = stonesPerDay(level) * perCycleDays;
            boolean fed = stonesLeft >= 1e-6;
            double gainPerCycle = perCycle(level) * speed * place * (fed ? 1 : NO_STONES);
            double needed = (cost - sheet.progressOf(root)) / gainPerCycle;
            double step = Math.min(needed, Math.min(cyclesLeft, daysLeft / perCycleDays));
            if (fed && step * stonesPerCycle > stonesLeft) step = stonesLeft / stonesPerCycle;
            double stepDays = step * perCycleDays;
            if (day + days + stepDays >= deathDay) {
                double allowed = Math.max(0, (deathDay - day - days) / perCycleDays);
                sheet.progress.put(root, sheet.progressOf(root) + allowed * gainPerCycle);
                cycles += allowed;
                if (fed) stonesUsed += allowed * stonesPerCycle;
                else slowDays += allowed * perCycleDays;
                days = deathDay - day;
                stop = Stop.OLD_AGE;
                break;
            }
            cycles += step;
            days += stepDays;
            cyclesLeft -= step;
            daysLeft -= stepDays;
            if (fed) {
                stonesUsed += step * stonesPerCycle;
                stonesLeft -= step * stonesPerCycle;
            } else {
                slowDays += stepDays;
            }
            sheet.progress.put(root, sheet.progressOf(root) + step * gainPerCycle);
            if (step >= needed - 1e-9) {
                if (level > 0 && level % 10 == 0) {
                    // The breakthrough layer's cultivation is gathered; the breakthrough itself is the player's choice.
                    sheet.progress.put(root, cost);
                    stop = Stop.BREAKTHROUGH_READY;
                    break;
                }
                rootUp(sheet, root, level + 1);
                sheet.progress.put(root, 0.0);
                if (until == Until.LAYER) {
                    stop = Stop.LAYER;
                    break;
                }
            }
        }
        int spent = (int) Math.ceil(days - 1e-9);
        // Meditating purges 1 impurity point per day (06-progression.md, Pills and impurities).
        sheet.impurities = Math.max(0, sheet.impurities - spent);
        long paid = Math.min(sheet.stones, (long) Math.ceil(stonesUsed - 1e-6));
        sheet.stones -= paid;
        return new Meditation(root, cycles, spent, from, sheet.level(root), stop, paid, (int) Math.round(slowDays));
    }

    /** Cultivation gained without calendar time (a fight, later a pill), in cycles of meditation at the current layer. */
    public record Gain(String root, double cycles, int fromLevel, int toLevel) {
    }

    /**
     * Adds {@code cycles} of meditation's worth to a root at once, taking layers as they fill (06-progression.md, "Every
     * other source is measured in days of meditation"). Stops at a realm's peak: a major breakthrough is never skipped.
     */
    public static Gain gain(CharacterSheet sheet, String root, double cycles) {
        int from = sheet.level(root);
        double speed = speed(sheet, root);
        double left = cycles;
        while (left > 1e-9 && speed > 0) {
            int level = sheet.level(root);
            if (level <= 0 || level >= Realms.MAX_LEVEL) break;
            double cost = layerCost(level + 1);
            double have = sheet.progressOf(root);
            if (level % 10 == 0 && have >= cost) break;
            double gainPerCycle = perCycle(level) * speed;
            double needed = (cost - have) / gainPerCycle;
            if (left < needed) {
                sheet.progress.put(root, have + left * gainPerCycle);
                break;
            }
            left -= needed;
            if (level % 10 == 0) {
                sheet.progress.put(root, cost);
                break;
            }
            rootUp(sheet, root, level + 1);
            sheet.progress.put(root, 0.0);
        }
        return new Gain(root, cycles, from, sheet.level(root));
    }

    // ---- Major breakthroughs ----

    /** The item a root's next major breakthrough uses (24-item-catalog.md), from realm 1 → 2 up to 5 → 6. */
    public static String breakthroughItem(String root, int realm) {
        String[] items = root.equals(Realms.QI) ? QI_ITEMS : BODY_ITEMS;
        return realm >= 1 && realm <= items.length ? items[realm - 1] : null;
    }

    /** The best-graded breakthrough item the character carries for this root's next realm, as {@code id@GRADE}, or null. */
    public static String bestBreakthroughItem(CharacterSheet sheet, String root) {
        String id = breakthroughItem(root, Realms.realm(sheet.level(root)));
        if (id == null) return null;
        for (String grade : GRADES) {
            if (sheet.itemCount(id + "@" + grade) > 0) return id + "@" + grade;
        }
        return null;
    }

    /** The parts of a breakthrough's success chance, in percent (06-progression.md, Breakthroughs). */
    public record Chance(int base, int realm, int stat, int item, int place, int protector, int impurities, int heartDemonTarget) {
        public int total() {
            return clamp(base + realm + stat + item + place + protector - impurities);
        }
    }

    /**
     * The success chance. Body Refining adds +2% per realm reached and up to +15% from the Physique share; Qi Refining
     * up to +15% from the Comprehension share. Without an item the attempt is still allowed at −25% (a bare breakthrough).
     */
    public static Chance chance(CharacterSheet sheet, String root, String item, Stats stats, int place, int protector) {
        int realm = Realms.realm(sheet.level(root));
        // 02-stats.md v0.5: a Qi breakthrough leans on Divine Sense + Essence, a Body one on Physique + Strength
        double total = Math.max(1, sevenTotal(stats));
        double share = root.equals(Realms.QI) ? (stats.divineSense() + stats.essence()) / total : (stats.physique() + stats.strength()) / total;
        int statBonus = (int) Math.round(Math.min(15, BREAKTHROUGH_SHARE * share));
        int itemBonus = item == null ? -25 : switch (item.substring(item.indexOf('@') + 1)) {
            case "PEAK" -> 20;
            case "HIGH" -> 10;
            case "MID" -> 5;
            default -> 0;
        };
        return new Chance(60, 2 * realm, statBonus, itemBonus, place, protector, sheet.impurities, 10 + 3 * (realm - 1));
    }

    /** TRIBULATION: the roll succeeded, but the heavens answer first; the new realm waits on the tribulation fight. */
    public enum Outcome { SUCCESS, FAILURE, BAD_FAILURE, TRIBULATION }

    /** What a breakthrough did. {@code heartDemonPassed} is the Dao Heart check; {@code roll} is 1–100 against the chance. */
    public record Breakthrough(String root, int fromLevel, int toLevel, String itemUsed, int heartDemonChance,
                               boolean heartDemonPassed, int chance, int roll, Outcome outcome, Injury injury) {
    }

    /**
     * Attempts a root's major breakthrough. First the heart demon: a Dao Heart check (50% + 100% × (Dao Heart share −
     * target)); failing it costs −20% on the success roll and 1 Dao Heart. Then the roll: success raises the root into
     * the new realm; failure uses the item, loses 30% of the gathered cultivation and leaves a Heavy injury; missing by
     * 30 or more also drops one layer (never out of the realm).
     */
    public static Breakthrough breakthrough(CharacterSheet sheet, String root, int day, Rng rng) {
        return breakthrough(sheet, root, day, rng, 0, 0);
    }

    /** As above, with a place's bonus (a sect cave +5%) and a protector's (+5%, 06-progression.md). */
    public static Breakthrough breakthrough(CharacterSheet sheet, String root, int day, Rng rng, int place, int protector) {
        if (!breakthroughReady(sheet, root)) throw new IllegalStateException("No breakthrough is ready on this root.");
        if (sheet.injuredOn(day) && sheet.injury.blocksBreakthrough()) {
            throw new IllegalStateException("A " + sheet.injury.label() + " injury stops breakthrough attempts until it heals.");
        }
        int level = sheet.level(root);
        Stats stats = stats(sheet, day);
        String item = bestBreakthroughItem(sheet, root);
        Chance parts = chance(sheet, root, item, stats, place, protector);

        double total = stats.checkTotal();
        int heartDemon = clamp((int) Math.round(50 + 100 * (stats.daoHeart() / total - parts.heartDemonTarget() / 100.0)));
        boolean passed = rng.nextInt(100) < heartDemon;
        int chance = parts.total();
        if (!passed) chance = clamp(chance - 20);
        if (item != null) sheet.addItem(item, -1);

        int roll = rng.nextInt(100) + 1;
        if (roll <= chance && Realms.realm(level) >= HIGHEST_BREAKTHROUGH_WITHOUT_TRIBULATION) {
            return new Breakthrough(root, level, level + 1, item, heartDemon, passed, chance, roll, Outcome.TRIBULATION, null);
        }
        if (roll <= chance) {
            rootUp(sheet, root, level + 1);
            sheet.progress.put(root, 0.0);
            return new Breakthrough(root, level, level + 1, item, heartDemon, passed, chance, roll, Outcome.SUCCESS, null);
        }
        Outcome outcome = roll > chance + 30 ? Outcome.BAD_FAILURE : Outcome.FAILURE;
        Injury injury = injure(sheet, Injury.HEAVY, day);
        // Doubts that win leave a scar: the heart demon costs 1 Dao Heart only when the breakthrough fails too
        // (tuned by the progression simulation, 26-pacing.md).
        if (!passed) sheet.bonusStats.merge(Attribute.DAO_HEART, -1, Integer::sum);
        if (outcome == Outcome.BAD_FAILURE) {
            dropRoot(sheet, root, level - 1);
            sheet.progress.put(root, 0.0);
        } else {
            sheet.progress.put(root, sheet.progressOf(root) * 0.7);
        }
        return new Breakthrough(root, level, sheet.level(root), item, heartDemon, passed, chance, roll, outcome, injury);
    }

    // ---- Tribulations (03-realms-and-levels.md, Breakthroughs) ----

    /** The bolts of the tribulation into a realm: 2 into realm 4, 3 into 5, 4 into 6. */
    public static int tribulationBolts(int newRealm) {
        return Math.max(1, newRealm - 2);
    }

    /** Dao Heart for surviving a tribulation: a breakthrough layer's free points ÷ 3, ×1.5 (02-stats.md). */
    public static int tribulationDaoHeart(int newLevel) {
        // v0.5: a breakthrough layer gives (1 + 4) × its layer points; Dao Heart is a tenth of that, at least 2
        return Math.max(2, (int) Math.round(layerPoints(newLevel) * 5 / 10.0));
    }

    /** The tribulation survived: the root steps into the new realm, and the Dao Heart that came through it grows. */
    public static int passTribulation(CharacterSheet sheet, String root, int newLevel) {
        rootUp(sheet, root, newLevel);
        sheet.progress.put(root, 0.0);
        int heart = tribulationDaoHeart(newLevel);
        sheet.bonusStats.merge(Attribute.DAO_HEART, heart, Integer::sum);
        return heart;
    }

    /** Ascension's last test (12-world-map.md, Heaven's Rift): 5 bolts at the top level. */
    public static final int ASCENSION_BOLTS = 5;
    public static final String ASCENSION_REGION = "heavens_rift";

    /** Why the character can't attempt Ascension now, or null when they can. */
    public static String whyNotAscend(CharacterSheet sheet, int day) {
        return whyNotAscend(sheet, day, ASCENSION_REGION.equals(sheet.region));
    }

    /** As above, where {@code atGate} says the region is a gate to the heavens (Heaven's Rift, or a continent's own gate). */
    public static String whyNotAscend(CharacterSheet sheet, int day, boolean atGate) {
        if (!atGate) return "Ascension is only attempted at Heaven's Rift, or another gate to the heavens";
        if (Math.max(sheet.qi(), sheet.body()) < Realms.MAX_LEVEL) return "a root must reach Lv " + Realms.MAX_LEVEL + " first";
        if (sheet.injuredOn(day)) return "heal your injury first";
        return null;
    }

    // ---- Injuries ----

    /** Gives an injury; a new one while injured goes up one tier and starts over. Returns the injury now carried. */
    public static Injury injure(CharacterSheet sheet, Injury tier, int day) {
        Injury next = tier;
        if (sheet.injuredOn(day) && sheet.injury.worse().compareTo(next) > 0) next = sheet.injury.worse();
        sheet.injury = next;
        sheet.injurySince = day;
        sheet.injuryUntil = day + next.days();
        return next;
    }

    /** Clears an injury whose time has passed. */
    public static void heal(CharacterSheet sheet, int day) {
        if (sheet.injury != null && day >= sheet.injuryUntil) sheet.injury = null;
    }

    // ---- Branch points ----

    /** Branch points a root has given (1 per layer, +5 per major breakthrough) minus those spent on its branches. */
    public static int branchPoints(CharacterSheet sheet, String root) {
        int spent = 0;
        for (var e : sheet.levels.entrySet()) {
            ArtCatalog.ArtDef def = ArtCatalog.shared().find(e.getKey());
            if (def != null && root.equals(def.root())) {
                spent += e.getValue();
                // A past life's insight gave some of this branch's levels for free.
                if (e.getKey().equals(sheet.insightBranch)) spent -= sheet.insightBonus;
            }
        }
        return Realms.branchPoints(sheet.level(root)) - spent;
    }

    /**
     * The highest level a branch can reach now: its root's level, 10 per manual volume owned, and Lv 30 for an element
     * branch without the matching spirit root (08-origins-and-roots.md).
     */
    public static int branchCap(CharacterSheet sheet, ArtCatalog.ArtDef branch) {
        int cap = Math.min(sheet.level(branch.root()), 10 * sheet.manuals.getOrDefault(branch.id(), 0));
        if (branch.element() != null && !sheet.spiritRoots.contains(branch.element())) cap = Math.min(cap, 30);
        return cap;
    }

    /** Spends branch points on a branch; returns its new level. */
    public static int spendBranchPoints(CharacterSheet sheet, String branchId, int points) {
        ArtCatalog.ArtDef branch = ArtCatalog.shared().find(branchId);
        if (branch == null) throw new IllegalArgumentException("Unknown art " + branchId);
        if (points <= 0) throw new IllegalArgumentException("Spend at least 1 point.");
        if (sheet.manuals.getOrDefault(branchId, 0) == 0) throw new IllegalStateException("You need a manual to start " + branch.name() + ".");
        int available = Math.max(0, branchPoints(sheet, branch.root()) - heldBackArts(sheet, branch.root()));
        if (points > available) throw new IllegalStateException(available == 0 && heldBackArts(sheet, branch.root()) > 0
                ? "Those points are held for the art levels your lost layer took; they come back as you climb back."
                : "Only " + available + " branch points are free on that root.");
        int target = sheet.level(branchId) + points;
        int cap = branchCap(sheet, branch);
        if (target > cap) throw new IllegalStateException(branch.name() + " can't pass Lv " + cap + " yet (its root's level, its manual volumes or its element).");
        int bonus = Math.min(Reincarnation.insightBonus(sheet, branchId, points, sheet.level(branchId)), cap - target);
        sheet.insightBonus += Math.max(0, bonus);
        sheet.levels.put(branchId, target + Math.max(0, bonus));
        return target + Math.max(0, bonus);
    }

    // ---- Losing a layer ----

    /** How many levels "losing a layer" takes from a root. */
    public static final int LAYER_LOSS_LEVELS = 1;

    /** What losing a layer took: the root, and its level before and after. */
    public record LayerLoss(String root, int fromLevel, int toLevel) {
    }

    /**
     * Loses a layer of cultivation (a bad flight or a knockout): the further-along root falls {@link #LAYER_LOSS_LEVELS}
     * level, not below 1, and its progress on the layer is gone. Its arts can't stay above it, and art points spent
     * beyond what the lower root gives are taken back from the highest arts. Null when there was nothing to lose.
     */
    public static LayerLoss loseLayer(CharacterSheet sheet) {
        String root = sheet.body() > sheet.qi() ? Realms.BODY : Realms.QI;
        int from = sheet.level(root);
        if (from <= 1) return null;
        int to = Math.max(1, from - LAYER_LOSS_LEVELS);
        dropRoot(sheet, root, to);
        sheet.progress.put(root, 0.0);
        return new LayerLoss(root, from, to);
    }

    /**
     * Sets a root lower (a lost layer, a breakthrough that collapses). Its arts can't stay above it, and art points spent
     * beyond what the lower root gives come off the highest arts; every art level taken is remembered, to come back by
     * itself when the root climbs back ({@link #rootUp}). Placed stat points past the lower free points stop counting
     * the same way ({@link #placedNow}).
     */
    public static void dropRoot(CharacterSheet sheet, String root, int to) {
        sheet.levels.put(root, to);
        List<String> arts = sheet.levels.keySet().stream().filter(id -> {
            ArtCatalog.ArtDef def = ArtCatalog.shared().find(id);
            return def != null && root.equals(def.root());
        }).toList();
        List<String> lost = sheet.artsLost.computeIfAbsent(root, k -> new ArrayList<>());
        for (String id : arts) {
            while (sheet.level(id) > to) {
                sheet.levels.put(id, sheet.level(id) - 1);
                lost.add(id);
            }
        }
        while (branchPoints(sheet, root) < 0) {
            String highest = arts.stream().filter(id -> sheet.level(id) > 0)
                    .max(java.util.Comparator.comparingInt(sheet::level)).orElse(null);
            if (highest == null) break;
            sheet.levels.put(highest, sheet.level(highest) - 1);
            lost.add(highest);
        }
    }

    /** A root climbs to a new level: art levels a lost layer took come back first, newest lost first, as points allow. */
    public static void rootUp(CharacterSheet sheet, String root, int level) {
        sheet.levels.put(root, level);
        List<String> lost = sheet.artsLost.get(root);
        while (lost != null && !lost.isEmpty()) {
            String id = lost.getLast();
            ArtCatalog.ArtDef def = ArtCatalog.shared().find(id);
            if (def == null) {
                lost.removeLast();
                continue;
            }
            if (branchPoints(sheet, root) < 1 || sheet.level(id) + 1 > branchCap(sheet, def)) break;
            sheet.levels.put(id, sheet.level(id) + 1);
            lost.removeLast();
        }
    }

    /** Branch points a root holds back for art levels a lost layer took (they can't be spent elsewhere). */
    public static int heldBackArts(CharacterSheet sheet, String root) {
        List<String> lost = sheet.artsLost.get(root);
        return lost == null ? 0 : lost.size();
    }

    // ---- Attributes (02-stats.md v0.5, Gaining attributes) ----

    /** A Qi breakthrough's bonus from the Divine Sense + Essence share (a Body one's from Physique + Strength), at most 15%. */
    static final double BREAKTHROUGH_SHARE = 25;
    /** Free points everyone starts with. */
    public static final double START_POINTS = 10;

    /** Free points a layer gives: 1.15^(L−1). */
    public static double layerPoints(int layer) {
        return layer <= 0 ? 0 : Math.pow(1.15, layer - 1);
    }

    /** The root bonus a root has given up to its level: every layer's points, and 4× more at each major breakthrough (Lv 11, 21 …). */
    public static double rootBonus(int level) {
        double b = 0;
        for (int l = 1; l <= level; l++) b += layerPoints(l);
        for (int l = 11; l <= level; l += 10) b += 4 * layerPoints(l);
        return b;
    }

    /** Free points from both roots' layers, plus the starting 10. */
    public static double freePoints(CharacterSheet sheet) {
        double free = START_POINTS;
        for (String root : List.of(Realms.QI, Realms.BODY)) for (int l = 1; l <= sheet.level(root); l++) free += layerPoints(l);
        return free;
    }

    /**
     * The focus a character spends free points by: its own, or (empty) the simulation's split for its stronger root:
     * Qi Essence 40, Vitality 25, Divine Sense 15, Physique 10, Agility 5, Comprehension 5; Body Strength 40, Vitality 25,
     * Physique 15, Divine Sense 10, Agility 5, Comprehension 5.
     */
    public static Map<Attribute, Integer> focusOf(CharacterSheet sheet) {
        Map<Attribute, Integer> focus = new EnumMap<>(Attribute.class);
        sheet.focus.forEach((a, w) -> {
            if (a.buyable() && w != null && w > 0) focus.put(a, w);
        });
        if (!focus.isEmpty()) return focus;
        boolean qi = sheet.qi() >= sheet.body();
        focus.put(qi ? Attribute.ESSENCE : Attribute.STRENGTH, 40);
        focus.put(Attribute.VITALITY, 25);
        focus.put(qi ? Attribute.DIVINE_SENSE : Attribute.PHYSIQUE, 15);
        focus.put(qi ? Attribute.PHYSIQUE : Attribute.DIVINE_SENSE, 10);
        focus.put(Attribute.AGILITY, 5);
        focus.put(Attribute.COMPREHENSION, 5);
        return focus;
    }

    /** Free points split by weights. */
    static Map<Attribute, Double> split(double points, Map<Attribute, Integer> weights) {
        double total = weights.values().stream().mapToInt(Integer::intValue).sum();
        Map<Attribute, Double> out = new EnumMap<>(Attribute.class);
        if (total <= 0) return out;
        weights.forEach((a, w) -> out.put(a, points * w / total));
        return out;
    }

    /**
     * Free stat points not placed yet: the layers' free points less every point ever placed. After a lost layer this is
     * 0 until the lost points are won back (they return to the stats they were placed in).
     */
    public static int unplaced(CharacterSheet sheet) {
        startPlacing(sheet);
        int spent = sheet.placed.values().stream().mapToInt(Integer::intValue).sum();
        return Math.max(0, (int) Math.floor(freePoints(sheet) + 1e-9) - spent);
    }

    /** Placed points a lost layer holds back: they come back to their stats when the layer is won back. */
    public static int heldBack(CharacterSheet sheet) {
        startPlacing(sheet);
        int spent = sheet.placed.values().stream().mapToInt(Integer::intValue).sum();
        return Math.max(0, spent - (int) Math.floor(freePoints(sheet) + 1e-9));
    }

    /**
     * Makes sure the sheet places points by hand. A save from before (its points followed a focus) keeps what the focus
     * had given so far, rounded down; its placement order is the stats' order.
     */
    public static void startPlacing(CharacterSheet sheet) {
        if (sheet.placed == null) {
            Map<Attribute, Integer> placed = new EnumMap<>(Attribute.class);
            split(freePoints(sheet), focusOf(sheet)).forEach((a, points) -> {
                int whole = (int) Math.floor(points + 1e-9);
                if (whole > 0) placed.put(a, whole);
            });
            sheet.placed = placed;
        }
        if (sheet.placeLog == null) {
            sheet.placeLog = new ArrayList<>();
            sheet.placed.forEach((a, n) -> {
                if (n != null && n > 0) sheet.placeLog.add(new CharacterSheet.Placement(a, n));
            });
        }
    }

    /** The placed points that count now: the oldest placements, up to the free points the layers give. */
    public static Map<Attribute, Integer> placedNow(CharacterSheet sheet) {
        startPlacing(sheet);
        int left = (int) Math.floor(freePoints(sheet) + 1e-9);
        Map<Attribute, Integer> out = new EnumMap<>(Attribute.class);
        for (CharacterSheet.Placement p : sheet.placeLog) {
            if (left <= 0) break;
            int n = Math.min(left, p.points());
            out.merge(p.stat(), n, Integer::sum);
            left -= n;
        }
        return out;
    }

    /** Places free points: attribute → points to add, one free point each. Dao Heart and Fortune can't be bought. */
    public static void place(CharacterSheet sheet, Map<Attribute, Integer> add) {
        startPlacing(sheet);
        int cost = 0;
        for (var e : add.entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) continue;
            if (!e.getKey().buyable()) throw new IllegalStateException(com.cerouno.mythrift.games.xianxia.world.narrate.PlainText.label(e.getKey().name()) + " can't be bought with free points.");
            cost += e.getValue();
        }
        if (cost == 0) throw new IllegalStateException("Place at least one point.");
        int free = unplaced(sheet);
        if (cost > free) throw new IllegalStateException("That needs " + cost + " free points; you have " + free + ".");
        add.forEach((a, n) -> {
            if (n != null && n > 0) {
                sheet.placed.merge(a, n, Integer::sum);
                sheet.placeLog.add(new CharacterSheet.Placement(a, n));
            }
        });
    }

    /**
     * The attributes before rounding and injury: free points (by focus or as placed), each root's bonus split 2:1:1
     * (Qi: Vitality, Divine Sense, Essence; Body: Vitality, Physique, Strength), the bonus attributes from the origin and
     * events, and Dao Heart from major breakthroughs (a seventh of each breakthrough layer's points).
     */
    public static Map<Attribute, Double> attributes(CharacterSheet sheet) {
        Map<Attribute, Double> a = new EnumMap<>(Attribute.class);
        placedNow(sheet).forEach((k, n) -> a.merge(k, (double) n, Double::sum));
        double qi = rootBonus(sheet.qi());
        a.merge(Attribute.VITALITY, qi / 2, Double::sum);
        a.merge(Attribute.DIVINE_SENSE, qi / 4, Double::sum);
        a.merge(Attribute.ESSENCE, qi / 4, Double::sum);
        double body = rootBonus(sheet.body());
        a.merge(Attribute.VITALITY, body / 2, Double::sum);
        a.merge(Attribute.PHYSIQUE, body / 4, Double::sum);
        a.merge(Attribute.STRENGTH, body / 4, Double::sum);
        for (String root : List.of(Realms.QI, Realms.BODY)) {
            for (int l = 11; l <= sheet.level(root); l += 10) a.merge(Attribute.DAO_HEART, layerPoints(l) / 7, Double::sum);
        }
        sheet.bonusStats.forEach((k, n) -> a.merge(k, (double) n, Double::sum));
        return a;
    }

    /** The attributes now: rounded, lowered by an injury. */
    public static Stats stats(CharacterSheet sheet, int day) {
        return stats(sheet, sheet.injuredOn(day));
    }

    /** The attributes, with or without the injury's penalty (the Character tab shows both while injured). */
    public static Stats stats(CharacterSheet sheet, boolean injured) {
        double factor = injured && sheet.injury != null ? 1 - sheet.injury.statPenalty() : 1;
        Map<Attribute, Integer> out = new EnumMap<>(Attribute.class);
        attributes(sheet).forEach((k, v) -> out.put(k, (int) Math.round(Math.max(0, v) * factor)));
        return new Stats(out);
    }

    /** The fight numbers (HP, both armours, attacks, crit, initiative) from the attributes and the gear worn. */
    public static com.cerouno.mythrift.games.xianxia.battle5.Profile profile(CharacterSheet sheet, boolean injured,
                                                                             com.cerouno.mythrift.games.xianxia.battle5.Gear.Weapon weapon,
                                                                             com.cerouno.mythrift.games.xianxia.battle5.Gear.Armour armour) {
        return com.cerouno.mythrift.games.xianxia.battle5.Gear.profile(stats(sheet, injured).fight(),
                Math.max(sheet.qi(), sheet.body()), weapon, armour);
    }

    // ---- Age and lifespan ----

    public static int ageDays(CharacterSheet sheet, int day) {
        return START_AGE * DAYS_PER_YEAR + (day - sheet.bornDay);
    }

    public static int age(CharacterSheet sheet, int day) {
        return ageDays(sheet, day) / DAYS_PER_YEAR;
    }

    public static int lifespanYears(CharacterSheet sheet) {
        return LIFESPAN[sheet.highestRealm()];
    }

    /** The world day the character dies of old age at its current realm. */
    public static int deathDay(CharacterSheet sheet) {
        return sheet.bornDay + (lifespanYears(sheet) - START_AGE) * DAYS_PER_YEAR;
    }

    private static int sevenTotal(Stats s) {
        int t = 0;
        for (Attribute a : Attribute.values()) if (a.buyable()) t += s.get(a);
        return t;
    }

    private static int clamp(int percent) {
        return Math.max(5, Math.min(95, percent));
    }
}
