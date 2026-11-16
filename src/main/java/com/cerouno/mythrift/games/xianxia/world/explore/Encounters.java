package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.content.BranchDef;
import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.engine.Battle;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighter;
import com.cerouno.mythrift.games.xianxia.battle.engine.Fighters;
import com.cerouno.mythrift.games.xianxia.battle.engine.ReactionPlan;
import com.cerouno.mythrift.games.xianxia.battle.engine.ReplayController;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.battle.model.Stats;
import com.cerouno.mythrift.games.xianxia.battle.sim.ScoringAi;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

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
    static final int ELITE_SIZE = 3;
    /** Enemy HP lost per layer a normal group couldn't be set below a low-level player, and the least it keeps. */
    static final double LOW_LEVEL_HP_PER_LAYER = 0.22;
    static final double LOW_LEVEL_HP_FLOOR = 0.3;
    /** A boss's HP against a peer's of its level: a long fight, not a harder-hitting one. */
    public static final double BOSS_HP = Double.parseDouble(System.getProperty("xianxia.bossHp", "2.0"));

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
     * from it (lower likelier, a small chance above), and an elite pack's alpha stands one above its top (never past its realm). A player below
     * the range meets a smaller group, so a group stays about one peer's worth.
     */
    public static OpenFight open(CharacterSheet sheet, RegionCatalog.Region region, RegionCatalog.FightEntry entry,
                                 Bestiary bestiary, Content content, Rng rng, long seed, int day) {
        Bestiary.Template t = bestiary.template(entry.template());
        int min = t.group().get(0);
        int max = t.group().get(1);
        // An elite: the alpha and at most two of its pack (the full pack was five near-peers, a wall at any level)
        int size = entry.elite() ? Math.min(max, ELITE_SIZE) : min + rng.nextInt(max - min + 1);
        RegionCatalog.LevelRange range = region.levelRange();
        // A player below the range meets fewer of them, so the group stays about one peer's worth.
        int floor = range != null ? range.lo() : t.minLevel();
        while (!entry.elite() && size > 1 && playerLevel(sheet) - groupOffset(size, playerLevel(sheet)) < floor) size--;
        OpenFight fight = openGroup(sheet, region.id(), t, size, entry.name(), entry.elite(), range, content, rng, seed, day);
        Double killer = KILLERS.get(t.id());
        if (killer != null && !entry.elite() && sheet.highestRealm() >= 2 && rng.chance(killer)) fight.lethal = true;
        return fight;
    }

    /** Opens a fight with a set group: {@code size} of a template, sized to the player like any group (an event's fight). */
    public static OpenFight openGroup(CharacterSheet sheet, String regionId, Bestiary.Template t, int size, String nameOverride,
                                      boolean elite, Content content, Rng rng, long seed, int day) {
        return openGroup(sheet, regionId, t, size, nameOverride, elite, null, content, rng, seed, day);
    }

    /** As above; with a level range, the enemies' levels come from it instead of from the player's. */
    public static OpenFight openGroup(CharacterSheet sheet, String regionId, Bestiary.Template t, int size, String nameOverride,
                                      boolean elite, RegionCatalog.LevelRange range, Content content, Rng rng, long seed,
                                      int day) {
        int player = playerLevel(sheet);
        String name = nameOverride != null ? nameOverride : t.name();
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
                // One above the range, never into the next realm (a realm-2 alpha in a realm-1 region was a wall)
                level = alpha ? Math.min(Realms.realm(range.hi()) * 10, range.hi() + 1) : range.roll(rng);
            } else if (entry.elite()) {
                level = player + (alpha ? 2 : rng.nextInt(2));
                level = clamp(level, t.minLevel(), t.maxLevel() + 4);
            } else {
                // Below the template's range when the player is: the budget matters more than the bestiary's numbers.
                level = clamp(player - groupOffset(size, player) - rng.nextInt(3), 1, t.maxLevel());
            }
            String label = size == 1 ? name : name + " " + (char) ('A' + i);
            if (alpha) label = "Alpha " + label;
            fight.enemies.add(new OpenFight.Enemy(t.id(), t.kind(), level, t.drop(), enemyBuild(t, level, alpha, label, content, rng)));
        }
        fight.label = groupLabel(name, size, entry.elite());
        // A normal group set below a player too low to be below: weaker by the layers it couldn't drop
        if (!entry.elite() && range == null) {
            int missing = groupOffset(size, player) - (player - 1);
            if (missing > 0) fight.enemyHp = Math.max(LOW_LEVEL_HP_FLOOR, 1 - LOW_LEVEL_HP_PER_LAYER * missing);
        }
        // A region's normal fight, for a player still too low for that region: its levels come from the region, so a
        // lone rogue could stand above a fresh player (a Lv 4 one met a Lv 2 player in the starting town and took a
        // layer off them). A group shrinks for such a player; one that can't shrink further is weaker by the layers it
        // stands above "a group this size, set below the player", as the same rule does without a region.
        if (!entry.elite() && range != null && player < range.lo() + groupOffset(size, player)) {
            int top = fight.enemies.stream().mapToInt(OpenFight.Enemy::level).max().orElse(0);
            int above = top - (player - groupOffset(size, player));
            if (above > 0) fight.enemyHp = Math.max(LOW_LEVEL_HP_FLOOR, 1 - LOW_LEVEL_HP_PER_LAYER * above);
        }
        fight.player = playerBuild(sheet, content);
        sheet.items.forEach((key, count) -> {
            if (count != null && count > 0 && com.cerouno.mythrift.games.xianxia.battle.engine.FightItems.usable(key)) {
                fight.pack.put(key, count);
            }
        });
        fight.placed = sheet.placed == null ? null : Attribute.toOld(sheet.placed);
        fight.bonusStats = new EnumMap<>(Stat.class);
        fight.bonusStats.putAll(Attribute.toOld(sheet.bonusStats));
        fight.statFactor = sheet.injuredOn(day) ? 1 - sheet.injury.statPenalty() : 1;
        return fight;
    }

    /** A one-on-one fight against a person with a build of their own (a rival's duel), with the player set up as for any fight. */
    public static OpenFight openDuel(CharacterSheet sheet, String regionId, String label, Build enemy, int level, Content content,
                                     long seed, int day) {
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = regionId;
        fight.startedDay = day;
        fight.enemies.add(new OpenFight.Enemy("rogue_cultivator", Bestiary.Kind.PERSON, level, null, enemy));
        fight.label = label;
        fight.player = playerBuild(sheet, content);
        sheet.items.forEach((key, count) -> {
            if (count != null && count > 0 && com.cerouno.mythrift.games.xianxia.battle.engine.FightItems.usable(key)) fight.pack.put(key, count);
        });
        fight.placed = sheet.placed == null ? null : Attribute.toOld(sheet.placed);
        fight.bonusStats = new EnumMap<>(Stat.class);
        fight.bonusStats.putAll(Attribute.toOld(sheet.bonusStats));
        fight.statFactor = sheet.injuredOn(day) ? 1 - sheet.injury.statPenalty() : 1;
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

    /** An enemy's build from its template at a level: its branch, focus, element and the skills the branch reaches. */
    static Build enemyBuild(Bestiary.Template t, int level, boolean alpha, String name, Content content, Rng rng) {
        String branchId = t.branches().size() == 1 ? t.branches().getFirst() : rng.pick(t.branches());
        BranchDef branch = content.branch(branchId);
        String root = "ANY".equals(t.root()) ? branch.root() : "QI".equals(t.root()) ? Realms.QI : Realms.BODY;
        int branchLevel = alpha || "FULL".equals(t.depth()) ? level : Math.max(1, level / 2);
        branchLevel = Math.min(branchLevel, Realms.branchPoints(level));

        Map<String, Integer> levels = new LinkedHashMap<>();
        levels.put(root, level);
        levels.put(branchId, branchLevel);
        Element element = element(t, branchId, rng);
        Map<Stat, Integer> focus = t.focus() != null ? t.focus() : randomFocus(rng);

        List<String> candidates = t.skills() != null ? t.skills() : content.skills().stream()
                .filter(s -> s.branch().equals(branchId) && s.fork() == null)
                .sorted(Comparator.comparingInt(SkillDef::level)).map(SkillDef::id).toList();
        return withSkills(name, element, levels, Map.of(), focus, candidates, branchLevel, content);
    }

    private static Element element(Bestiary.Template t, String branchId, Rng rng) {
        if (!"ANY".equals(t.element())) return Element.valueOf(t.element());
        for (Element e : Element.values()) if (e.name().equalsIgnoreCase(branchId)) return e;
        return switch (branchId) {
            case "sword" -> Element.METAL;
            case "fist" -> Element.EARTH;
            default -> rng.pick(List.of(Element.values()));
        };
    }

    private static Map<Stat, Integer> randomFocus(Rng rng) {
        List<Stat> buyable = List.of(Stat.PHYSIQUE, Stat.ESSENCE, Stat.DIVINE_SENSE, Stat.AGILITY);
        Map<Stat, Integer> focus = new EnumMap<>(Stat.class);
        focus.put(rng.pick(buyable), 2);
        focus.merge(rng.pick(buyable), 2, Integer::sum);
        return focus;
    }

    /** The player's build: levels and focus from the sheet, and the highest skills its branches reach, up to its slots. */
    /** An NPC's build for a fight beside the player: its level in its root and its art, its art's split, its best skills. */
    public static Build npcBuild(String name, String art, int level, Content content) {
        BranchDef def = content.branch(art);
        Map<String, Integer> levels = new LinkedHashMap<>();
        levels.put(def.root(), level);
        levels.put(art, level);
        Map<Stat, Integer> focus = new java.util.EnumMap<>(Stat.class);
        def.gains().forEach((stat, w) -> {
            if (stat.buyable()) focus.put(stat, w);
        });
        if (!focus.containsKey(Stat.PHYSIQUE)) focus.put(Stat.PHYSIQUE, 1);
        List<String> candidates = content.skills().stream()
                .filter(s -> s.branch().equals(art) && s.fork() == null && s.level() <= level)
                .sorted(Comparator.comparingInt(SkillDef::level).reversed()).map(SkillDef::id).toList();
        return withSkills(name, def.element(), levels, Map.of(), focus, candidates, Integer.MAX_VALUE, content);
    }

    public static Build playerBuild(CharacterSheet sheet, Content content) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        sheet.levels.forEach((id, level) -> {
            if (level > 0) levels.put(id, level);
        });
        Map<String, String> forks = forksHeld(sheet, content);
        List<String> available = availableSkills(sheet, content, forks);
        // The loadout the player set (what of it is still theirs), else the highest-level skills that fit
        List<String> candidates = sheet.loadout != null
                ? sheet.loadout.stream().filter(available::contains).toList()
                : available;
        Element element = sheet.spiritRoots.isEmpty() ? null : sheet.spiritRoots.getFirst();
        // Checked with the forks taken: without them every fork skill (Lv 42, the capstones) failed the check and was dropped
        return withSkills(sheet.name, element, levels, forks, Attribute.toOld(Cultivation.focusOf(sheet)), candidates, Integer.MAX_VALUE, content);
    }

    /** The fork choices that still hold: an art that lost levels below its fork keeps the choice but not its effect. */
    public static Map<String, String> forksHeld(CharacterSheet sheet, Content content) {
        Map<String, String> out = new LinkedHashMap<>();
        sheet.forks.forEach((key, choice) -> {
            boolean second = key.endsWith(":2");
            String art = second ? key.substring(0, key.length() - 2) : key;
            BranchDef b = content.findBranch(art);
            if (b == null) return;
            int need = second ? BranchDef.FORK_2 : b.forkLevel();
            if (sheet.level(art) >= need) out.put(key, choice);
        });
        return out;
    }

    /** Every skill the character can take into a fight now, highest level first: its art's level reached, its fork chosen. */
    public static List<String> availableSkills(CharacterSheet sheet, Content content, Map<String, String> forks) {
        return content.skills().stream()
                .filter(s -> !s.branch().equals(Realms.QI) && !s.branch().equals(Realms.BODY)
                        && sheet.level(s.branch()) >= s.level()
                        && s.forkAllows(forks))
                .sorted(Comparator.comparingInt(SkillDef::level).reversed()).map(SkillDef::id).toList();
    }

    /** Adds skills one at a time while the build stays valid and slots remain. */
    private static Build withSkills(String name, Element element, Map<String, Integer> levels, Map<String, String> forks,
                                    Map<Stat, Integer> focus, List<String> candidates, int maxSkillLevel, Content content) {
        Build build = new Build(name, element, levels, forks, focus, List.of());
        int slots = Realms.skillSlots(Math.max(1, build.highestRealm()));
        List<String> skills = new ArrayList<>();
        for (String id : candidates) {
            if (skills.size() >= slots) break;
            if (content.skill(id).level() > maxSkillLevel || skills.contains(id)) continue;
            List<String> next = new ArrayList<>(skills);
            next.add(id);
            Build attempt = new Build(name, element, levels, forks, focus, next);
            if (ProfileCalculator.validate(attempt, content).isEmpty()) skills = next;
        }
        return new Build(name, element, levels, forks, focus, skills);
    }

    // ---- The battle ----

    /** The fight rebuilt from its setup, with the player's moves to replay (the player is fighter 0). */
    public static Battle battle(OpenFight fight, Content content) {
        Battle battle = new Battle(content, new Battle.Options(fight.seed, MAX_ROUNDS, null, fight.deathFight, true));
        UnaryOperator<Stats> adjust = statAdjust(fight.bonusStats, fight.statFactor);
        var profile = ProfileCalculator.compute(fight.player, content, adjust, fight.placed, fight.gearPassives).withGear(fight.gearAttack, fight.gearPhysDef, fight.gearSpellDef);
        Fighter player = Fighter.of(profile, fight.player.name(), Fighter.Side.PLAYER);
        // The player strikes with what they carry, not what their art implies: no weapon equipped, bare hands
        player.arm(fight.weaponName, fight.weaponAttack);
        player.carry(fight.pack);
        if (fight.hurt > 0) player.loseHpShare(fight.hurt);
        battle.add(player, new ReplayController(fight.moves, ReactionPlan.DEFAULT, new ScoringAi()));
        for (OpenFight.Companion c : fight.companions) {
            battle.add(Fighters.create(content, c.build(), Fighter.Side.PLAYER),
                    new ScoringAi(ScoringAi.Stance.valueOf(c.stance()), player));
        }
        boolean first = true;
        for (OpenFight.Enemy enemy : fight.enemies) {
            Fighter f = Fighters.create(content, enemy.build(), Fighter.Side.ENEMY);
            if (fight.boss && first) {
                f.scaleHp(BOSS_HP);
                f.setBoss(true);
            } else if (fight.enemyHp > 0 && fight.enemyHp < 1) {
                f.scaleHp(fight.enemyHp);
            }
            first = false;
            battle.add(f, new ScoringAi());
        }
        return battle;
    }

    /** Bonus stats added and an injury's penalty applied, as {@link Cultivation#stats} does. */
    public static UnaryOperator<Stats> statAdjust(Map<Stat, Integer> bonus, double factor) {
        return s -> {
            int[] v = new int[Stat.values().length];
            for (Stat stat : Stat.values()) {
                v[stat.ordinal()] = (int) Math.round(Math.max(0, s.get(stat) + bonus.getOrDefault(stat, 0)) * factor);
            }
            return new Stats(v[0], v[1], v[2], v[3], v[4], v[5]);
        };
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
    public record Aftermath(Battle.Outcome outcome, double cycles, Cultivation.Gain gain, Map<String, Integer> items,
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
    public static Aftermath resolve(CharacterSheet sheet, OpenFight fight, Battle.Outcome outcome, int day, Rng rng) {
        return resolve(sheet, fight, outcome, day, rng, 1, null);
    }

    /**
     * The result of a finished fight (05-combat.md, Stakes). Fleeing costs by the HP left when you get away: under 20%,
     * a Heavy injury and a layer; under 50%, a Heavy injury; under full, a Light one; at full, nothing. Knocked out in
     * a fight that isn't to the death: a Heavy injury, a layer, a fifth of your stones and some of what you carry.
     *
     * @param hpShare the player's HP when the fight ended, as a share of the most
     * @param content to lose a layer (its arts); null skips the layer loss
     */
    public static Aftermath resolve(CharacterSheet sheet, OpenFight fight, Battle.Outcome outcome, int day, Rng rng,
                                    double hpShare, com.cerouno.mythrift.games.xianxia.battle.content.Content content) {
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
        int expected = fight.elite ? 0 : groupOffset(fight.enemies.size(), playerLevel(sheet));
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
