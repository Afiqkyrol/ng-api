package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.world.explore.Outcome;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exploring and fights out in the world (docs/games/xianxia/00-overview.md "Exploring", 05-combat.md "Encounters",
 * 06-progression.md "Fighting" and "Defeat and injuries", 22-bestiary.md). Pure rules: the caller saves the results.
 */
public final class Encounters {

    private Encounters() {
    }

    public enum Result { FIGHT, GATHER, DISCOVERY, MEETING, STORY }

    /** Chance per road day that something on the road starts a fight. */
    public static final double ROAD_FIGHT_CHANCE = 0.15;
    private static final int MAX_ROUNDS = 30;
    private static final String[] GRADES = {"LOW", "MID", "HIGH", "PEAK"};

    // ---- Rolls ----

    public static Result roll(RegionCatalog.Region region, Rng rng) {
        int total = 0;
        for (Result r : Result.values()) total += region.encounters().getOrDefault(r.name(), 0);
        if (total <= 0) return Result.MEETING;
        int pick = rng.nextInt(total);
        for (Result r : Result.values()) {
            pick -= region.encounters().getOrDefault(r.name(), 0);
            if (pick < 0) {
                if (r == Result.FIGHT && region.fights().isEmpty()) return Result.MEETING;
                if (r == Result.GATHER && region.gather().isEmpty()) return Result.MEETING;
                return r;
            }
        }
        return Result.MEETING;
    }

    /** A roll with each result's weight tilted (an expedition's focus and depth, Expeditions.weight). */
    public static Result roll(RegionCatalog.Region region, Rng rng, java.util.function.ToDoubleFunction<Result> tilt) {
        double total = 0;
        for (Result r : Result.values()) total += region.encounters().getOrDefault(r.name(), 0) * tilt.applyAsDouble(r);
        if (total <= 0) return Result.MEETING;
        double pick = rng.nextInt(1_000_000) / 1_000_000.0 * total;
        for (Result r : Result.values()) {
            pick -= region.encounters().getOrDefault(r.name(), 0) * tilt.applyAsDouble(r);
            if (pick < 0) {
                if (r == Result.FIGHT && region.fights().isEmpty()) return Result.MEETING;
                if (r == Result.GATHER && region.gather().isEmpty()) return Result.MEETING;
                return r;
            }
        }
        return Result.MEETING;
    }

    public static RegionCatalog.FightEntry pickFight(RegionCatalog.Region region, Rng rng) {
        return weighted(region.fights(), RegionCatalog.FightEntry::weight, rng);
    }

    /** A gathered material, graded: Low 70%, Mid 25%, High 5% (24-item-catalog.md). */
    public static String gather(RegionCatalog.Region region, Rng rng) {
        String item = weighted(region.gather(), RegionCatalog.GatherEntry::weight, rng).item();
        int roll = rng.nextInt(100);
        return item + "@" + (roll < 70 ? "LOW" : roll < 95 ? "MID" : "HIGH");
    }

    private static <T> T weighted(List<T> items, java.util.function.ToIntFunction<T> weight, Rng rng) {
        int total = items.stream().mapToInt(weight).sum();
        int pick = rng.nextInt(Math.max(1, total));
        for (T item : items) {
            pick -= weight.applyAsInt(item);
            if (pick < 0) return item;
        }
        return items.getLast();
    }

    // ---- Spawning to the threat budget (05-combat.md) ----

    /** How far below the player a group of this size is set, so the whole group is about one peer's worth. */
    static final int ELITE_SIZE = Integer.getInteger("xianxia.eliteSize", 1);
    /** The most enemies a normal fight brings (v0.5: one cultivator against many near-peers loses; stage 4 tuning). */
    static final int GROUP_MAX = Integer.getInteger("xianxia.groupMax", 3);
    /**
     * Realm 1's young enemies: a normal fight against a player below layer {@link #YOUNG_TO} starts with this share of
     * its HP at layer 1, rising evenly to all of it at {@link #YOUNG_TO} (layers 1–9 can't stand enemies 2+ below the
     * player, and a fresh character has few points; fix, 17 November 2026).
     */
    static final double YOUNG_BASE = Double.parseDouble(System.getProperty("xianxia.youngBase", "0.45"));
    static final int YOUNG_TO = Integer.getInteger("xianxia.youngTo", 16);

    /** A normal fight's enemies stand at least this many layers below the player (v0.5: equals are a coin toss). */
    static final int NORMAL_BELOW = Integer.getInteger("xianxia.normalBelow", 2);
    /** Layers a group member stands below the rolled level for each other member (v0.5 tuning, stage 4). */
    static final int GROUP_STEP = Integer.getInteger("xianxia.groupStep", 2);
    /** Layers an elite's pack stands below its alpha. */
    static final int ELITE_PACK_BELOW = Integer.getInteger("xianxia.elitePackBelow", 4);
    /** Layers an elite's alpha stands above the player (never above the region's top + 1, nor into the next realm). */
    static final int ALPHA_ABOVE = Integer.getInteger("xianxia.alphaAbove", 0);
    /** A beast or undead alpha stands further above: layer for layer a beast is weaker than a cultivator (stage 4 sweep). */
    static final int BEAST_ALPHA_ABOVE = Integer.getInteger("xianxia.beastAlphaAbove", 1);
    /** The player level from which a beast alpha stands above (below it one layer is too large a share; stage 4 part 2). */
    static final int BEAST_ALPHA_FROM = Integer.getInteger("xianxia.beastAlphaFrom", 6);
    /** Boss rule (b) (05-combat.md): a boss stands this far above the party, its followers this far below. */
    public static final int BOSS_ABOVE = Integer.getInteger("xianxia.bossAbove", 3);
    public static final int FOLLOWERS_BELOW = Integer.getInteger("xianxia.followersBelow", 2);
    /** A tribulation: its bolts stand this far below the level the breakthrough reaches, and step down per bolt. */
    static final int BOLT_BELOW = Integer.getInteger("xianxia.boltBelow", 3);
    static final int BOLT_STEP = Integer.getInteger("xianxia.boltStep", 3);
    /** Enemy HP lost per layer a normal group couldn't be set below a low-level player, and the least it keeps. */
    static final double LOW_LEVEL_HP_PER_LAYER = 0.22;
    static final double LOW_LEVEL_HP_FLOOR = 0.3;

    /**
     * How far below a player of this level a group of this size is set. The layers in {@link #baseOffset} are what
     * makes each member about 1/size of a peer at Lv 10; stats grow ×1.15 a layer, so higher up the same layers
     * leave each member nearer half a peer (three bandits at Lv 60 were 1.5 peers). Past Lv 10 the group is set
     * as far down as keeps that Lv 10 share of a peer's stat points, and never less far than the table.
     */
    static int groupOffset(int size, int playerLevel) {
        int base = baseOffset(size);
        if (playerLevel <= 10) return base;
        double share = Realms.totalStatPoints(10 - base) / Realms.totalStatPoints(10);
        double peer = Realms.totalStatPoints(playerLevel);
        int offset = base;
        while (playerLevel - offset > 1 && Realms.totalStatPoints(playerLevel - offset) / peer > share) offset++;
        return offset;
    }

    /** The offsets at Lv 10, by group size. */
    static int baseOffset(int size) {
        return switch (size) {
            case 1 -> 2;
            case 2 -> 3;
            case 3 -> 5;
            case 4 -> 6;
            default -> 7;
        };
    }

    /**
     * Enemies that may fight to kill, from the player's realm 2 on, and how often (05-combat.md, Stakes): losing to one
     * ends the life, though they can be fled.
     */
    static final Map<String, Double> KILLERS = Map.of(
            "demonic_guard", 0.3, "bandit_swordsman", 0.25, "bandit_mage", 0.25, "rogue_cultivator", 0.1,
            "demonic_cultivator", 0.35, "tomb_raider", 0.2, "sect_elite", 0.15, "treasure_hunter", 0.2);

    /** The player's level for the threat budget: the further-along root. */
    public static int playerLevel(CharacterSheet sheet) {
        return Math.max(1, Math.max(sheet.qi(), sheet.body()));
    }

    /**
     * Opens a fight: the enemies of an encounter table entry. In a region with a level range, each enemy's level is rolled
     * from it (lower likelier, a small chance above), and an elite pack's alpha stands one above its top (never past its
     * realm). The player's own level plays no part (user's rule, 17 November 2026: a region is as dangerous as it is, and
     * cultivating is how it gets easier).
     */
    public static OpenFight open(CharacterSheet sheet, RegionCatalog.Region region, RegionCatalog.FightEntry entry,
                                 Bestiary bestiary, Rng rng, long seed, int day) {
        return open(sheet, region, entry, bestiary, rng, seed, day, region.levelRange());
    }

    /** As above, with the levels rolled from a given range (an expedition's, deeper than the region's own). */
    public static OpenFight open(CharacterSheet sheet, RegionCatalog.Region region, RegionCatalog.FightEntry entry,
                                 Bestiary bestiary, Rng rng, long seed, int day, RegionCatalog.LevelRange range) {
        Bestiary.Template t = bestiary.template(entry.template());
        int min = t.group().get(0);
        int max = t.group().get(1);
        // An elite: the alpha and at most two of its pack (the full pack was five near-peers, a wall at any level)
        int size = entry.elite() ? Math.min(max, ELITE_SIZE) : Math.min(GROUP_MAX, min + rng.nextInt(max - min + 1));
        OpenFight fight = openGroup(sheet, region.id(), t, size, entry.name(), entry.elite(), range, rng, seed, day);
        Double killer = KILLERS.get(t.id());
        if (killer != null && !entry.elite() && sheet.highestRealm() >= 2 && rng.chance(killer)) fight.lethal = true;
        return fight;
    }

    /** The most of a normal group a player of this level meets: Lv 1–3 one, 4–5 two, 6+ three (never more than asked). */
    public static int cappedSize(int player, int size) {
        while (size > 1 && player - NORMAL_BELOW - GROUP_STEP * (size - 2) < 2) size--;
        return size;
    }

    /** Opens a fight with a set group: {@code size} of a template, sized to the player like any group (an event's fight). */
    public static OpenFight openGroup(CharacterSheet sheet, String regionId, Bestiary.Template t, int size, String nameOverride,
                                      boolean elite, Rng rng, long seed, int day) {
        return openGroup(sheet, regionId, t, size, nameOverride, elite, null, rng, seed, day);
    }

    /** As above; with a level range, the enemies' levels come from it instead of from the player's. */
    public static OpenFight openGroup(CharacterSheet sheet, String regionId, Bestiary.Template t, int size, String nameOverride,
                                      boolean elite, RegionCatalog.LevelRange range, Rng rng, long seed,
                                      int day) {
        int player = playerLevel(sheet);
        String name = nameOverride != null ? nameOverride : t.name();
        // A group only comes where its members can stand below the player as the v0.5 rule sets them (NORMAL_BELOW, and
        // GROUP_STEP more per other member), all at layer 1 or above: a Lv 1-3 player meets one, Lv 4-5 at most two. Events
        // set their own sizes, so this caps them too (fix, 17 November 2026: two Lv 1 wolves in the first-life fight beat a
        // Lv 1 player nearly every time)
        if (!elite && range == null) size = cappedSize(player, size);
        // In a region, a normal group's threat is rolled once from the range, and the group is only as large as can
        // stand below it (a threat of 1-3 comes alone)
        int threat = range != null && !elite ? range.roll(rng) : 0;
        if (range != null && !elite) while (size > 1 && threat - groupOffset(size, threat) < 1) size--;
        RegionCatalog.FightEntry entry = new RegionCatalog.FightEntry(t.id(), 1, elite, name);

        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.elite = entry.elite();
        fight.region = regionId;
        fight.startedDay = day;
        for (int i = 0; i < size; i++) {
            int level;
            boolean alpha = entry.elite() && i == 0;
            if (range != null) {
                // The region alone sets the levels, never the player. A normal fight's threat is rolled from the range
                // (lower likelier): a lone enemy stands at it, a group is worth about one fighter of it (its members
                // stand below it by its size, the same table that once set them below the player). An elite's alpha
                // stands one above the range's top (never into the next realm), its pack below it.
                int alphaLevel = Math.max(1, Math.min(Realms.realm(range.hi()) * 10, range.hi() + 1));
                level = alpha ? alphaLevel
                        : entry.elite() ? Math.max(1, alphaLevel - ELITE_PACK_BELOW)
                        : size == 1 ? threat : Math.max(1, threat - groupOffset(size, threat) - rng.nextInt(2));
            } else if (entry.elite()) {
                // v0.5 (stage 4 part 2): placed as a region's elite is, around the player: the alpha level with them
                // (a beast one above from Lv 6), its pack well below
                boolean beast = "monster".equals(t.branches().getFirst());
                int alphaLevel = Math.max(1, player + (beast && player >= BEAST_ALPHA_FROM ? BEAST_ALPHA_ABOVE : ALPHA_ABOVE));
                level = alpha ? alphaLevel : Math.max(1, alphaLevel - ELITE_PACK_BELOW);
            } else {
                // v0.5: a normal group's members stand below the player by NORMAL_BELOW, and GROUP_STEP more per other member
                level = Math.max(1, player - NORMAL_BELOW - GROUP_STEP * (size - 1) - rng.nextInt(2));
            }
            // An elite's pack comes only where it can stand well below its alpha (a Lv 1 alpha comes alone)
            if (entry.elite() && !alpha && level <= 1 && ELITE_PACK_BELOW > 0) continue;
            String label = size == 1 ? name : name + " " + (char) ('A' + i);
            if (alpha) label = "Alpha " + label;
            fight.enemies.add(new OpenFight.Enemy(t.id(), t.kind(), level, t.drop(), LiveFights.enemy(t, level, alpha, label, rng)));
        }
        fight.label = groupLabel(name, size, entry.elite());
        // A normal group set below a player too low to be below: weaker by the layers it couldn't drop
        if (!entry.elite() && range == null) {
            int missing = 1 - (player - NORMAL_BELOW - GROUP_STEP * (size - 1));
            if (missing > 0) fight.enemyHp = Math.max(LOW_LEVEL_HP_FLOOR, 1 - LOW_LEVEL_HP_PER_LAYER * missing);
        }
        // Realm 1: young enemies (see YOUNG_BASE). Read from the enemies' own level, not the player's: a low-realm
        // beast is young whoever meets it.
        int youngest = fight.enemies.stream().mapToInt(OpenFight.Enemy::level).max().orElse(player);
        int by = range != null ? youngest : player;
        if (!entry.elite() && by < YOUNG_TO) {
            double young = YOUNG_BASE + (1 - YOUNG_BASE) * (Math.max(1, by) - 1) / (double) (YOUNG_TO - 1);
            fight.enemyHp = Math.min(fight.enemyHp > 0 ? fight.enemyHp : 1, young);
        }
        // The player, their pack and companions are set when the fight starts (the service's startFight)
        return fight;
    }

    /**
     * A boss with followers (05-combat.md, Enemies, rule (b)): a higher cultivator, never a stat multiplier.
     * <ul>
     *   <li>{@code setPiece} (a Region Lord, 29-abodes-founding-and-lords.md): always the boss {@link #BOSS_ABOVE} above
     *   {@code partyLevel} with 2 followers {@link #FOLLOWERS_BELOW} below it, the set piece measured for a party of 4
     *   (the player and 3 companions, 56-64%);</li>
     *   <li>otherwise (a secret realm's boss): scaled to the party that comes, {@code companions} 0-3: the boss 0/1/2/3
     *   above and 0/0/1/2 followers, so a lone cultivator meets a peer and a full party the set piece.</li>
     * </ul>
     */
    public static OpenFight openBoss(CharacterSheet sheet, String regionId, Bestiary.Template boss, String bossName,
                                     Bestiary.Template follower, int partyLevel, int companions, boolean setPiece, Rng rng,
                                     long seed, int day) {
        int n = Math.max(0, Math.min(3, companions));
        int above = setPiece ? BOSS_ABOVE : Math.min(BOSS_ABOVE, n);
        int followers = setPiece ? 2 : Math.max(0, n - 1);
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = regionId;
        fight.startedDay = day;
        fight.elite = true;
        fight.boss = true;
        String name = bossName != null ? bossName : boss.name();
        // Rule (b) holds inside the party's realm: across the realm line a breakthrough's points make the boss a wall
        // (stage 4 part 2 sweep: a party at Lv 11 with companions at 9 won 9% against a Lv 14 lord), so the boss stays
        // in the realm of the party's lowest member
        int realmTop = Realms.realm(Math.max(1, partyLevel - (setPiece || n > 0 ? FOLLOWERS_BELOW : 0))) * 10;
        int level = Math.max(1, Math.min(Math.min(60, realmTop), partyLevel + above));
        fight.enemies.add(new OpenFight.Enemy(boss.id(), boss.kind(), level, boss.drop(), LiveFights.enemy(boss, level, true, name, rng)));
        Bestiary.Template ft = follower != null ? follower : boss;
        int fl = Math.max(1, partyLevel - FOLLOWERS_BELOW);
        for (int i = 0; i < followers; i++) {
            String label = name + "'s follower " + (char) ('A' + i);
            fight.enemies.add(new OpenFight.Enemy(ft.id(), ft.kind(), fl, ft.drop(), LiveFights.enemy(ft, fl, true, label, rng)));
        }
        fight.label = followers == 0 ? name : name + " and " + (followers == 1 ? "a follower" : followers + " followers");
        return fight;
    }

    /**
     * A Region Lord (29-abodes-founding-and-lords.md, section 5): the set piece of rule (b) for a party at the region's
     * natural level, its top - 3: the lord stands at the region's top, its 2 followers 5 below. The hook the Region Lords
     * step builds on.
     */
    public static OpenFight openLord(CharacterSheet sheet, RegionCatalog.Region region, Bestiary.Template lord, String lordName,
                                     Bestiary.Template follower, Rng rng, long seed, int day) {
        RegionCatalog.LevelRange range = region.levelRange();
        int top = range != null ? range.hi() : playerLevel(sheet);
        // The party's natural level: the region's top − 3, but never with its companions (2 below) under the top's realm
        int party = lordPartyLevel(top);
        return openBoss(sheet, region.id(), lord, lordName, follower, party, 3, true, rng, seed, day);
    }

    /** A lord's party's natural level for a region topping at {@code top}: top − 3, its companions kept in the top's realm. */
    public static int lordPartyLevel(int top) {
        int realmStart = (Realms.realm(top) - 1) * 10 + 1;
        return Math.max(1, Math.max(top - BOSS_ABOVE, realmStart + FOLLOWERS_BELOW));
    }

    /**
     * A tribulation's lightning: {@code bolts} bolts of Heavenly Lightning (a Thunder person each) set below the level the
     * breakthrough reaches: the first {@link #BOLT_BELOW} below it, each other {@link #BOLT_STEP} further. The world code
     * marks it a death fight.
     */
    public static OpenFight openTribulation(Bestiary.Template lightning, int bolts, int level, String regionId, Rng rng, long seed, int day) {
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = regionId;
        fight.startedDay = day;
        int n = Math.max(1, bolts);
        for (int i = 0; i < n; i++) {
            // Like a group: every bolt as far below as the number of bolts asks (stepping them one by one left near-peers)
            // and never below the realm of the cultivator who calls it (across the realm line a bolt is nothing)
            int floor = (Realms.realm(Math.max(1, level - 1)) - 1) * 10 + 1;
            int lv = Math.max(floor, level - BOLT_BELOW - BOLT_STEP * (n - 1));
            String label = n == 1 ? lightning.name() : lightning.name() + " " + (i + 1);
            fight.enemies.add(new OpenFight.Enemy(lightning.id(), lightning.kind(), lv, null, LiveFights.enemy(lightning, lv, true, label, rng)));
        }
        fight.label = lightning.name();
        return fight;
    }

    /** A one-on-one fight against a person who fights as {@code enemy} (a rival's duel, a contest round, a past-life foe). */
    public static OpenFight openDuel(CharacterSheet sheet, String regionId, String label, LiveFights.Spec enemy, int level,
                                     long seed, int day) {
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = regionId;
        fight.startedDay = day;
        fight.enemies.add(new OpenFight.Enemy("rogue_cultivator", Bestiary.Kind.PERSON, level, null, enemy));
        fight.label = label;
        return fight;
    }

    private static String groupLabel(String name, int size, boolean elite) {
        String count = switch (size) {
            case 1 -> "A";
            case 2 -> "Two";
            case 3 -> "Three";
            case 4 -> "Four";
            default -> "Five";
        };
        String plural = size == 1 ? name : name.endsWith("f") ? name.substring(0, name.length() - 1) + "ves"
                : name.endsWith("s") ? name : name + "s";
        return elite ? "An alpha and its pack: " + count.toLowerCase() + " " + plural : count + " " + plural;
    }

    /** An NPC fighting as itself (a companion, a rival, a contest opponent): its art (the nearest new one) at its level. */
    public static LiveFights.Spec npcSpec(String name, String art, int level) {
        return LiveFights.person(name, art == null ? "fist" : art, level, level);
    }

    // ---- After the fight (06-progression.md) ----

    /**
     * What a finished fight gave or cost.
     *
     * @param cycles cultivation gained, in cycles of meditation, and the root it went to
     * @param items  loot by item id
     * @param stones stones gained (negative: lost)
     * @param injury the injury taken, or null
     */
    /**
     * @param layerLost what losing a layer took (a bad flight or a knockout), or null
     * @param itemsLost what the player lost when knocked out
     */
    public record Aftermath(Outcome outcome, double cycles, Cultivation.Gain gain, Map<String, Integer> items,
                            long stones, Injury injury, Cultivation.LayerLoss layerLost, Map<String, Integer> itemsLost) {
    }

    /** The chance each carried stack is lost when knocked out (graded goods only; tokens and keys stay). */
    static final double KNOCKOUT_ITEM_LOSS = 1.0 / 3;

    /**
     * Applies a fight's result to the character. A win gives cultivation (0.5 cycles for a normal fight, 2 for an elite,
     * less when the enemies were far below) and loot: beasts leave their family material and sometimes a core,
     * cultivators 0.5 × D(level) stones each, elites three times as much. A defeat leaves a Light injury (Heavy against an
     * elite) and costs 20% of the stones carried. Fleeing or a draw gives nothing.
     */
    public static Aftermath resolve(CharacterSheet sheet, OpenFight fight, Outcome outcome, int day, Rng rng) {
        return resolve(sheet, fight, outcome, day, rng, 1);
    }

    /**
     * The result of a finished fight (05-combat.md, Stakes). Fleeing costs by the HP left when you get away: under 20%,
     * a Heavy injury and a layer; under 50%, a Heavy injury; under full, a Light one; at full, nothing. Knocked out in
     * a fight that isn't to the death: a Heavy injury, a layer, a fifth of your stones and some of what you carry.
     *
     * @param hpShare the player's HP when the fight ended, as a share of the most
     */
    public static Aftermath resolve(CharacterSheet sheet, OpenFight fight, Outcome outcome, int day, Rng rng,
                                    double hpShare) {
        Map<String, Integer> items = new LinkedHashMap<>();
        Map<String, Integer> itemsLost = new LinkedHashMap<>();
        Cultivation.LayerLoss layerLost = null;
        long stones = 0;
        double cycles = 0;
        Cultivation.Gain gain = null;
        Injury injury = null;
        switch (outcome) {
            case PLAYER_WIN, ENEMY_FLED -> {
                cycles = (fight.elite ? 2 : 0.5) * threat(sheet, fight);
                String root = sheet.body() > sheet.qi() || Cultivation.speed(sheet, Realms.QI) <= 0 ? Realms.BODY : Realms.QI;
                gain = Cultivation.gain(sheet, root, cycles);
                int tier = 1;
                for (OpenFight.Enemy e : fight.enemies) {
                    tier = Math.max(tier, Realms.realm(e.level()));
                    String grade = grade(e.level());
                    switch (e.kind()) {
                        case BEAST, UNDEAD -> {
                            if (e.drop() != null) items.merge(e.drop() + "@" + grade, fight.elite ? 2 : 1, Integer::sum);
                            if (e.kind() == Bestiary.Kind.BEAST && (fight.elite || rng.chance(0.5))) {
                                items.merge(ordinal(Realms.realm(e.level())) + "_order_beast_core@" + grade, 1, Integer::sum);
                            }
                        }
                        case PERSON -> stones += Math.round(0.5 * stonesPerDay(e.level()) * (fight.elite ? 3 : 1));
                    }
                }
                items.forEach(sheet::addItem);
                sheet.stones += stones;
            }
            case ENEMY_WIN -> {
                // A rival's duel is to first blood (15-npcs.md): a Light injury, and they don't rob or cripple you
                if (fight.rivalId != null) {
                    injury = Cultivation.injure(sheet, Injury.LIGHT, day);
                    break;
                }
                injury = Cultivation.injure(sheet, Injury.HEAVY, day);
                long lost = Math.round(sheet.stones * 0.2);
                sheet.stones -= lost;
                stones = -lost;
                layerLost = Cultivation.loseLayer(sheet);
                for (var e : List.copyOf(sheet.items.entrySet())) {
                    if (!e.getKey().contains("@") || e.getValue() <= 0) continue;
                    if (sheet.bound.contains(e.getKey())) continue;
                    if (rng.chance(KNOCKOUT_ITEM_LOSS)) {
                        itemsLost.put(e.getKey(), e.getValue());
                        sheet.addItem(e.getKey(), -e.getValue());
                    }
                }
            }
            case PLAYER_FLED -> {
                if (hpShare < 0.2) {
                    injury = Cultivation.injure(sheet, Injury.HEAVY, day);
                    layerLost = Cultivation.loseLayer(sheet);
                } else if (hpShare < 0.5) {
                    injury = Cultivation.injure(sheet, Injury.HEAVY, day);
                } else if (hpShare < 0.999) {
                    injury = Cultivation.injure(sheet, Injury.LIGHT, day);
                }
            }
            case DRAW -> {
            }
        }
        return new Aftermath(outcome, cycles, gain, items, stones, injury, layerLost, itemsLost);
    }

    /** 1 when the enemies were about one peer's worth; less the further below the player they were. */
    static double threat(CharacterSheet sheet, OpenFight fight) {
        double average = fight.enemies.stream().mapToInt(OpenFight.Enemy::level).average().orElse(0);
        int size = fight.enemies.size();
        int expected = fight.elite ? 0 : Math.max(groupOffset(size, playerLevel(sheet)), NORMAL_BELOW + GROUP_STEP * (size - 1));
        double gap = playerLevel(sheet) - average - expected;
        return gap <= 2 ? 1 : Math.max(0.05, 1 - (gap - 2) * 0.1);
    }

    /** D(L) = 2 × 1.2^(L − 1) Low stones (17-economy.md). */
    public static double stonesPerDay(int level) {
        return 2 * Math.pow(1.2, Math.max(0, level - 1));
    }

    /** A drop's grade by the enemy's layer inside its realm: Low 1–3, Mid 4–6, High 7–9, Peak 10. */
    static String grade(int level) {
        int layer = (level - 1) % 10 + 1;
        return GRADES[layer <= 3 ? 0 : layer <= 6 ? 1 : layer <= 9 ? 2 : 3];
    }

    private static String ordinal(int order) {
        return switch (order) {
            case 1 -> "1st";
            case 2 -> "2nd";
            case 3 -> "3rd";
            default -> order + "th";
        };
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
