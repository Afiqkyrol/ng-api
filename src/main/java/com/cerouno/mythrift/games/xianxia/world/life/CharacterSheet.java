package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.common.Realms;


import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The current life's character, stored whole as one JSON column (docs/games/xianxia/16-save-and-data.md). Stats aren't
 * stored: they follow from the levels, the stat focus and the bonus stats (02-stats.md), through the battle engine's
 * {@code ProfileCalculator}.
 */
public class CharacterSheet {

    public String name;
    public String origin;
    public List<Element> spiritRoots = new ArrayList<>();
    public Constitution constitution = Constitution.ORDINARY;
    /** A Rare constitution's perk, or null. */
    public String perk;

    /** Root levels ({@code qi_refining}, {@code body_refining}) and branch levels by id. */
    public Map<String, Integer> levels = new LinkedHashMap<>();
    /** Cultivation gathered toward each root's next layer. */
    public Map<String, Double> progress = new LinkedHashMap<>();
    /** How free stat points are spent, as weights (25-player-choices.md). */
    public Map<Attribute, Integer> focus = new EnumMap<>(Attribute.class);
    /**
     * Free stat points placed by hand (stat → every point ever bought this life). Points are only placed by hand; null
     * only on a save from before that, which the first read fills from the old focus.
     */
    public Map<Attribute, Integer> placed;
    /**
     * The placements in the order they were made. Only the first floor(free points) of them count: a lost layer takes
     * the newest placements off, and winning the layer back puts the same ones back (they can't be placed anew).
     */
    public List<Placement> placeLog;
    /**
     * Art levels a lost layer took, by root, oldest first: climbing back gives them back newest first, before any branch
     * point can be spent anew on that root.
     */
    public Map<String, List<String>> artsLost = new LinkedHashMap<>();
    /** Stats from the origin and from events, on top of what levels give. */
    public Map<Attribute, Integer> bonusStats = new EnumMap<>(Attribute.class);
    /** Manual volumes owned per branch: a branch can't go past 10 × volumes (11-sects-and-factions.md). */
    public Map<String, Integer> manuals = new LinkedHashMap<>();
    /** Job XP by job (Alchemy, Craft; 10-crafting.md): grows only by crafting and by reading job books. */
    public Map<String, Integer> jobs = new LinkedHashMap<>();

    public int impurities;
    /** LIGHT, HEAVY or CRIPPLING; null when healthy. */
    public Injury injury;
    /** The world day the injury started and ends. */
    public int injurySince;
    public int injuryUntil;
    /** Formation flags set up: no fights while exploring until this day; meditation ×1.2 outside a sect until that one. */
    public int concealUntil;
    public int gatherUntil;

    public long stones;
    /** "male" or "female": chosen at the start of a life (or rolled); the Dao companion rule reads it. */
    public String gender;
    /** The life's number in its world (set when the life starts; read by the companion bond facts). */
    public int life;
    /** The last world year the companions' yearly roll ran (betrayal, warnings). */
    public int bondYear;
    /** This life's cave abode on a spirit vein (29-abodes-founding-and-lords.md), or null. */
    public com.cerouno.mythrift.games.xianxia.world.abode.Abode abode;
    /** Whether meditation absorbs spirit stones (full speed) or goes without (a quarter); null means on. */
    public Boolean useStones;
    /** The sect stipend (11-sects-and-factions.md): the day the next week's stones are due; 0 before any. */
    public int stipendDay;
    /** Items by id; graded items are {@code id@GRADE} (24-item-catalog.md). */
    public Map<String, Integer> items = new LinkedHashMap<>();
    /** Gear in use by slot ({@code weapon}, {@code armour}): out of {@link #items} while it's worn. */
    public Map<String, String> equipped = new LinkedHashMap<>();
    /** Fork choices: art → "A" or "B" (Lv 20), and "art:2" → "A" or "B" (Lv 40). Kept for the life. */
    public Map<String, String> forks = new LinkedHashMap<>();
    /** Items the character made (key → how many), for "own creation" and a self-made pill's lower impurity (10-crafting.md). */
    public Map<String, Integer> made = new LinkedHashMap<>();
    /** Soul-bound items, by key (09-items-and-equipment.md): never lost on defeat; must be unbound to sell. */
    public java.util.Set<String> bound = new java.util.LinkedHashSet<>();
    /** Artifact spirits in this life's treasures (29-abodes-founding-and-lords.md, section 4). */
    public java.util.List<com.cerouno.mythrift.games.xianxia.world.item.Spirits.Spirit> spirits = new java.util.ArrayList<>();
    /** Items left with an auction house for the next season's bidding. */
    public java.util.List<com.cerouno.mythrift.games.xianxia.world.item.Auctions.Consigned> consigned = new java.util.ArrayList<>();
    /** Up to 2 companions (11-sects-and-factions.md). */
    public java.util.List<CompanionState> companions = new java.util.ArrayList<>();
    /** The day a rival last came for a duel. */
    public int rivalDay;
    /** Sect duty (11-sects-and-factions.md): the year last checked, the contribution earned then, missed years in a row. */
    public int dutyYear;
    public int dutyMark;
    public int dutyStrikes;
    /** Seclusion leave: no duty until this day. */
    public int seclusionUntil;
    /** The skills taken into fights, in order; null: picked for you (the highest-level ones that fit). */
    public java.util.List<String> loadout;
    /** How often each pill was taken on each layer ({@code pill:root:level}), for tolerance (06-progression.md). */
    public Map<String, Integer> pillUses = new LinkedHashMap<>();
    public String region;
    public String sect;
    /** The sect this life founded (an id in WorldState.ownSects), or null. Its founder isn't a member: it's the Sect Master. */
    public String foundedSect;
    /** The rank in the sect (11-sects-and-factions.md, Ranks); null with a sect means an outer disciple. */
    public String sectRank;
    /** Contribution to spend, and all ever earned in this sect (ranks need what was earned). */
    public int contribution;
    public int contributionEarned;
    /** Missions taken from the board (27-sect-missions.md), and the day each mission was last finished. */
    public List<com.cerouno.mythrift.games.xianxia.world.sect.Sects.Active> missions = new ArrayList<>();
    public Map<String, Integer> missionDone = new LinkedHashMap<>();
    public int karma;
    /** The world day this life was born on. It starts at age 16 (07-death-and-reincarnation.md). */
    public int bornDay;

    // ---- Events (13-events-and-narrator.md) ----

    /** This life's flags; world flags live in the world's state. */
    public Set<String> flags = new LinkedHashSet<>();
    /** Out on an expedition (31-expeditions.md): where, how deep, what's been gathered; null at home. */
    public com.cerouno.mythrift.games.xianxia.world.explore.Expeditions.Expedition expedition;
    /** Counters events raise ("bandits beaten"). */
    public Map<String, Integer> counters = new LinkedHashMap<>();
    /** Standing per faction, −100 to +100 (11-sects-and-factions.md). */
    public Map<String, Integer> standing = new LinkedHashMap<>();
    /** Region Lords this life has beaten (29-abodes-founding-and-lords.md, section 5): per life, so a new sheet starts empty. */
    public Set<String> lordsDown = new LinkedHashSet<>();
    /** Pay the lord's men's toll when they stop you (else fight the patrol). */
    public boolean payTolls = true;
    /** The day each event was last seen in this life. */
    public Map<String, Integer> eventSeen = new LinkedHashMap<>();
    /** Events coming back later: the event id and the first day it can come. */
    public List<FollowUp> followUps = new ArrayList<>();

    // ---- Death and the next life (07-death-and-reincarnation.md) ----

    /** A past life's insight: the branch, the level it speeds up to (half the old level), and what it has given so far. */
    public String insightBranch;
    public int insightCap;
    public int insightCarry;
    public int insightBonus;
    /** Root escapes used, by root and realm ({@code qi_refining:4}): once per realm. */
    public Set<String> escapesUsed = new LinkedHashSet<>();
    /** The realm whose old-age warning has been shown. */
    public int oldAgeWarned;

    /** One hand placement of free stat points. */
    public record Placement(Attribute stat, int points) {
    }

    /** @param roles the NPCs of the event it follows, by role, carried over */
    public record FollowUp(String event, int day, Map<String, Integer> roles) {
        public FollowUp {
            roles = roles == null ? Map.of() : Map.copyOf(roles);
        }
    }

    public CharacterSheet() {
    }

    public int level(String id) {
        return levels.getOrDefault(id, 0);
    }

    public int qi() {
        return level(Realms.QI);
    }

    public int body() {
        return level(Realms.BODY);
    }

    public int highestRealm() {
        return Math.max(Realms.realm(qi()), Realms.realm(body()));
    }

    public double progressOf(String root) {
        return progress.getOrDefault(root, 0.0);
    }

    public RootGrade rootGrade() {
        return RootGrade.of(spiritRoots.size());
    }

    public boolean injuredOn(int day) {
        return injury != null && day < injuryUntil;
    }

    public int itemCount(String id) {
        return items.getOrDefault(id, 0);
    }

    public void addItem(String id, int count) {
        // A new stack of graded goods needs room in the pack (09-items-and-equipment.md, Carry limit)
        if (count > 0 && id.contains("@") && itemCount(id) <= 0 && stacksCarried() >= carryLimit()) {
            leftBehind.merge(id, count, Integer::sum);
            return;
        }
        int next = itemCount(id) + count;
        if (next <= 0) items.remove(id);
        else items.put(id, next);
    }

    /** Storage rings by id and the stacks each holds; the best one carried counts. */
    public static final Map<String, Integer> STORAGE_RINGS = Map.of("plain_storage_ring", 30, "mist_jade_storage_ring", 60,
            "red_gold_storage_ring", 100, "abyss_iron_storage_ring", 140, "ancient_jade_storage_ring", 180, "heaven_fall_storage_ring", 220);
    /** Stacks carried without a storage ring. */
    public static final int POUCH = 20;

    /** What was left behind for want of room, to tell the player (cleared once told). */
    public Map<String, Integer> leftBehind = new LinkedHashMap<>();

    /** Stacks of graded goods carried (key items, scrolls and tokens take no room). */
    public int stacksCarried() {
        int n = 0;
        for (var e : items.entrySet()) if (e.getValue() > 0 && e.getKey().contains("@")) n++;
        return n;
    }

    public int carryLimit() {
        int best = POUCH;
        for (var e : STORAGE_RINGS.entrySet()) if (itemCount(e.getKey()) > 0) best = Math.max(best, e.getValue());
        return best;
    }
}
