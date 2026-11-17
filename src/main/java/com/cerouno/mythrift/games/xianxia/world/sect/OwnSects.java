package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.item.Jobs;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Founding and running a sect, **Sect v2** (docs/games/xianxia/29-abodes-founding-and-lords.md, section 2): ranks with
 * jobs of their own, buildings of levels 1–3 (the Training Hall 1–6) that need staff, the game placing disciples at the
 * posts the founder asks for, the production chain ({@link SectWorks}), the vein split, the stipend dial, missions, the
 * monthly treasury and the yearly report, war strength and losses, and relocation. Pure rules over {@link OwnSect}; the
 * service checks where the founder is, takes the stones, makes the NPCs and plays the War system and its champion duels.
 */
public final class OwnSects {

    private OwnSects() {
    }

    public static final int MONTH = Abodes.MONTH;
    /** What founding needs: Nascent Soul (Lv 31+), an art at Lv 30+ to teach, and 200 × D(tier) of the seat. */
    public static final int MIN_LEVEL = 31;
    public static final int ART_LEVEL = 30;
    public static final double FOUND_D = 200;
    /** A recruiting rite (× D(tier)), once each 30 days; declaring a war (× D(tier)). */
    public static final double RECRUIT_D = 5;
    public static final double WAR_D = 50;
    /** A worker's month of production: 1.5 × D(the seat's top layer, 10 × tier). */
    public static final double WORK_D = 1.5;
    /** Weeks in a month, for the weekly stipend table. */
    public static final double WEEKS = 30.0 / Sects.STIPEND_DAYS;
    /** Relocation: days in transit, plus this many for each tier between the old seat and the new. */
    public static final int TRANSIT_DAYS = 90, TRANSIT_PER_TIER = 60;
    /** War strength per disciple by rank (Outer, Inner, Core, Elder), and a duel's sway on the odds. */
    public static final double[] RANK_STRENGTH = {1, 1, 3, 8, 20};
    public static final double DUEL_SWAY = 0.15;
    /**
     * Earning buildings beyond the vein (maxed-sect rework, 17 November 2026: only a building that would plausibly earn
     * does): Spirit Fields and Mine produce x1 / x1.25 / x1.5 a worker by level; the Arena's yearly contest takes fees
     * and spectators, {@link #ARENA_D} x D(top layer) a Core entrant x the grade's weight; the Martial Hall takes
     * {@link #TUITION_D} x D(top layer) a level a month from outside cultivators, by how well it's staffed.
     */
    public static final double[] WORK_LEVEL = {1, 1.25, 1.5};
    public static final double ARENA_D = Double.parseDouble(System.getProperty("xianxia.arenaD", "5"));
    public static final double TUITION_D = Double.parseDouble(System.getProperty("xianxia.tuitionD", "0.25"));

    public enum Grade {
        MINOR("Minor sect", 6, 3, 2, 1.0), MIDDLING("Middling sect", 15, 5, 4, 1.5), GREAT("Great sect", 40, 8, 6, 2.0);

        public final String label;
        public final int disciples;
        /** Building slots (the Vein Array needs none: it's the seat's heart). */
        public final int slots;
        public final int missions;
        /** The vein's yield multiplier for a sect of this grade. */
        public final double vein;

        Grade(String label, int disciples, int slots, int missions, double vein) {
            this.label = label;
            this.disciples = disciples;
            this.slots = slots;
            this.missions = missions;
            this.vein = vein;
        }

        public Grade next() {
            return this == GREAT ? null : values()[ordinal() + 1];
        }
    }

    /** A posted mission's danger: its success chance, stones (× D(tier)), contribution (× tier) and days. */
    public enum Danger {
        NORMAL("Normal", 0, 2, 10, 30), ELITE("Elite", -0.15, 4, 25, 45), BOSS("Boss", -0.30, 8, 50, 60);

        public final String label;
        public final double chance;
        public final double stonesD;
        public final int contribution;
        public final int days;

        Danger(String label, double chance, double stonesD, int contribution, int days) {
            this.label = label;
            this.chance = chance;
            this.stonesD = stonesD;
            this.contribution = contribution;
            this.days = days;
        }
    }

    /**
     * A sect building: its base cost (× D(seat tier); level 2 costs ×2 and level 3 ×4, the Training Hall doubling to
     * level 6), its staff slots by level and the rank that fills them, and what it does.
     */
    public enum Building {
        VEIN_ARRAY("Vein Array", "Works the seat's vein: half its yield untended, full when staffed; +25% a level above 1", 60, Sects.Rank.OUTER, 2, 4, 6),
        SPIRIT_FIELDS("Spirit Fields", "Grows the seat region's herbs: 1.5 × D(top layer) a worker a month", 30, Sects.Rank.OUTER, 3, 5, 8),
        MINE("Mine", "Digs the seat region's ore (only where there is ore): 1.5 × D(top layer) a worker a month", 30, Sects.Rank.OUTER, 3, 5, 8),
        PILL_HALL("Pill Hall", "Inner alchemists craft real pills from the store's herbs, by their Alchemy level", 60, Sects.Rank.INNER, 1, 2, 3),
        FORGE("Forge", "Inner smiths craft real gear from the store's ore, by their Craft level", 60, Sects.Rank.INNER, 1, 2, 3),
        MEDITATION_CHAMBERS("Meditation Chambers", "Turns the disciples' share of the vein into growth, up to ×2 at level 3", 50, null),
        SCRIPTURE_PAVILION("Scripture Pavilion", "Disciples grow +25%; a second art at level 2, a third at level 3; an Elder heads it", 80, null),
        TRAINING_HALL("Training Hall", "Level n lets disciples grow to realm n (layer 10n), still capped at your level −3", 20, null),
        MISSION_HALL("Mission Hall", "+1 mission at once and +5% success a level", 40, null),
        ARENA("Arena", "A Middling sect's yearly contest: prestige for each Core disciple in it, and a talented recruit", 100, Sects.Rank.CORE, 1, 2, 3),
        PROTECTIVE_ARRAY("Protective Array", "Inner array masters: war defence ×1.25 / ×1.4 / ×1.5 when staffed", 150, Sects.Rank.INNER, 1, 2, 2),
        MARTIAL_HALL("Martial Hall", "Inner and Core disciples drill: war strength +10% a level; champions fight a level up", 80, Sects.Rank.INNER, 2, 3, 4),
        SECT_VAULT("Sect Vault", "A lost war takes 15% / 10% / 5% of the treasury, not 25%", 30, null);

        public final String label;
        public final String about;
        public final double costD;
        /** The lowest rank that can work here (null: no staff). */
        public final Sects.Rank staff;
        public final int[] slots;

        Building(String label, String about, double costD, Sects.Rank staff, int... slots) {
            this.label = label;
            this.about = about;
            this.costD = costD;
            this.staff = staff;
            this.slots = slots;
        }

        public int maxLevel() {
            return this == TRAINING_HALL ? 6 : 3;
        }

        /** Staff slots at a level (0 when unbuilt or not staffed). */
        public int slots(int level) {
            if (staff == null || level <= 0 || slots.length == 0) return 0;
            return slots[Math.min(level, slots.length) - 1];
        }
    }

    // ---- Founding ----

    public static long foundCost(int tier) {
        return Math.round(FOUND_D * Items.tierD(tier));
    }

    public static String whyNotFound(Abode seat, int level, int artLevel, boolean inSect, boolean hasSect, long stones) {
        if (hasSect) return "You've founded a sect in this life already";
        if (level < MIN_LEVEL) return "Founding a sect needs Nascent Soul (Lv " + MIN_LEVEL + ")";
        if (inSect) return "You belong to another sect: leave it first";
        if (seat == null) return "A sect needs a seat: an abode on a Middle or Major vein";
        if (seat.grade == Abodes.Grade.MINOR) return "A Minor vein can't feed a sect: the seat needs a Middle or Major vein";
        if (artLevel < ART_LEVEL) return "You need an art at Lv " + ART_LEVEL + " to teach";
        long cost = foundCost(seat.tier);
        if (stones < cost) return "Founding costs " + cost + " spirit stones";
        return null;
    }

    public static String alignment(int karma) {
        return karma >= 20 ? "righteous" : karma <= -20 ? "demonic" : "neutral";
    }

    public static OwnSect found(String id, String name, Abode seat, String art, int karma, int life, int day) {
        OwnSect s = new OwnSect();
        s.id = id;
        s.name = name;
        s.region = seat.region;
        s.vein = seat.vein;
        s.tier = seat.tier;
        s.founderLife = life;
        s.foundedDay = day;
        s.alignment = alignment(karma);
        s.arts.add(art);
        s.monthDay = day;
        s.year = day / Cultivation.DAYS_PER_YEAR;
        s.recruitDay = day;
        s.version = 2;
        return s;
    }

    /** The seat abode's buildings and the sect building each becomes (user, 17 November 2026: one set, no double bonuses). */
    public static final Map<String, Building> MERGE = Map.of(
            "GATHERING_ARRAY", Building.VEIN_ARRAY, "DEFENSIVE_FORMATION", Building.PROTECTIVE_ARRAY, "STONE_VAULT", Building.SECT_VAULT,
            "HERB_GARDEN", Building.SPIRIT_FIELDS, "ALCHEMY_ROOM", Building.PILL_HALL, "REFINING_ROOM", Building.FORGE);

    /**
     * Founding (and a v1 sect's first tick): the seat abode's buildings merge into their sect counterparts at level 1
     * (a sect building already standing keeps its level), and the abode keeps none: from now on the seat's works are the
     * sect's. Merged buildings may go past the grade's slots; new ones can't be added until there's room. Returns how
     * many merged.
     */
    public static int mergeSeat(OwnSect s, Abode seat) {
        if (seat == null || seat.buildings.isEmpty()) return 0;
        int n = 0;
        for (var e : seat.buildings.entrySet()) {
            Building b = MERGE.get(e.getKey());
            if (b == null || e.getValue() == null || e.getValue() <= 0) continue;
            if (level(s, b) == 0) {
                s.buildings.put(b.name(), 1);
                s.readyDay.put(b.name(), 0);
            }
            n++;
        }
        seat.buildings.clear();
        seat.readyDay.clear();
        return n;
    }

    /** v1 sects (one-level buildings, a Gathering Hall and Training Grounds) become v2 ones. */
    public static void migrate(OwnSect s) {
        if (s.version >= 2) return;
        Map<String, Integer> renamed = new LinkedHashMap<>();
        Map<String, Integer> ready = new LinkedHashMap<>();
        s.buildings.forEach((k, v) -> {
            String to = switch (k) {
                case "GATHERING_HALL" -> "VEIN_ARRAY";
                case "TRAINING_GROUNDS" -> "TRAINING_HALL";
                case "GRAND_PROTECTIVE_ARRAY" -> "PROTECTIVE_ARRAY";
                default -> k;
            };
            if (has(to)) {
                renamed.put(to, k.equals("TRAINING_GROUNDS") ? 4 : Math.max(1, v));
                ready.put(to, s.readyDay.getOrDefault(k, 0));
            }
        });
        s.buildings = renamed;
        s.readyDay = ready;
        s.version = 2;
    }

    private static boolean has(String name) {
        for (Building b : Building.values()) if (b.name().equals(name)) return true;
        return false;
    }

    public static Sects.Sect asSect(OwnSect s) {
        return Sects.generate(s.id, s.name, s.region, s.tier, null, List.copyOf(s.arts), null, null, List.of());
    }

    // ---- Buildings ----

    public static int level(OwnSect s, Building b) {
        return s.buildings.getOrDefault(b.name(), 0);
    }

    /** The level a building works at today (0 while it's first being raised or repaired). */
    public static int active(OwnSect s, Building b, int day) {
        int lv = level(s, b);
        if (lv <= 0) return 0;
        // Being raised to a higher level, it keeps working at the old one
        return day >= s.readyDay.getOrDefault(b.name(), 0) ? lv : lv - 1;
    }

    public static boolean isActive(OwnSect s, Building b, int day) {
        return active(s, b, day) > 0;
    }

    /** What raising a building to {@code level} costs at a tier: base, ×2, ×4 … */
    public static long costAt(Building b, int level, int tier) {
        return Math.round(b.costD * Math.pow(2, level - 1) * Items.tierD(tier));
    }

    /** The next level's cost, or null at the top. */
    public static Long buildCost(OwnSect s, Building b) {
        int lv = level(s, b);
        return lv >= b.maxLevel() ? null : costAt(b, lv + 1, s.tier);
    }

    /** Building slots used: every building but the Vein Array. */
    public static int used(OwnSect s) {
        int n = 0;
        for (var e : s.buildings.entrySet()) if (e.getValue() > 0 && !e.getKey().equals(Building.VEIN_ARRAY.name())) n++;
        return n;
    }

    /** Why a building can't be raised a level now, or null. {@code hasOre}: the seat's region has ore (the Mine). */
    public static String whyNotBuild(OwnSect s, Building b, double treasury, boolean hasOre, int day) {
        int lv = level(s, b);
        if (lv >= b.maxLevel()) return "The " + b.label + " is as high as it goes";
        if (lv > 0 && day < s.readyDay.getOrDefault(b.name(), 0)) return "The " + b.label + " is still being worked on";
        if (inTransit(s, day)) return "The sect is moving";
        if (b == Building.MINE && !hasOre) return "There's no ore under " + s.region.replace('_', ' ');
        if (b == Building.ARENA && s.grade == Grade.MINOR) return "An Arena needs a Middling sect";
        if (lv == 0 && b != Building.VEIN_ARRAY && used(s) >= s.grade.slots) return "A " + s.grade.label + " has room for " + s.grade.slots + " buildings";
        long cost = buildCost(s, b);
        if (treasury < cost) return "It costs " + cost + " spirit stones from the treasury";
        return null;
    }

    /** Raises a building a level, paid from the treasury: ready a month later. */
    public static long build(OwnSect s, Building b, int day) {
        long cost = buildCost(s, b);
        s.treasury -= cost;
        s.buildings.merge(b.name(), 1, Integer::sum);
        s.readyDay.put(b.name(), day + MONTH);
        return cost;
    }

    // ---- Disciples ----

    /** Who may join: the founder's level −3 (the Training Hall caps growth, not who comes). */
    public static int joinCap(int founderLevel) {
        return Math.max(1, founderLevel - 3);
    }

    /** The Training Hall's level as the founder holds it. */
    public static int trainingLevel(OwnSect s, int day) {
        int lv = active(s, Building.TRAINING_HALL, day);
        return s.trainingHold > 0 ? Math.min(lv, s.trainingHold) : lv;
    }

    /** The level disciples can grow to: realm n of the Training Hall (layer 10n), and never past the founder's −3; 0: no growth. */
    public static int levelCap(OwnSect s, int founderLevel, int day) {
        int hall = trainingLevel(s, day);
        if (hall <= 0) return 0;
        return Math.min(10 * hall, joinCap(founderLevel));
    }

    public static String whyNotRecruit(OwnSect s, double treasury, long stones, int day) {
        if (inTransit(s, day)) return "The sect is moving";
        if (day < s.recruitDay) return "The next recruiting rite can be held on day " + s.recruitDay;
        long cost = recruitCost(s);
        if (stones + Math.max(0, treasury) < cost) return "A recruiting rite costs " + cost + " spirit stones";
        return null;
    }

    public static long recruitCost(OwnSect s) {
        return Math.round(RECRUIT_D * Items.tierD(s.tier));
    }

    /** How many candidates a rite brings: 2–4, +1 at reputation 200+, +1 paying generously, +1 after an Arena contest. */
    public static int candidates(OwnSect s, Rng rng) {
        return 2 + rng.nextInt(3) + (s.reputation >= 200 ? 1 : 0) + (s.stipendShare > 1 ? 1 : 0) + (s.arenaTalent ? 1 : 0);
    }

    /** A candidate's level: from the region's tier, under the cap; +2 paying generously, +3 for the Arena's talent. */
    public static int candidateLevel(OwnSect s, int cap, Rng rng) {
        int hi = Math.max(1, Math.min(cap, 10 * s.tier - 5));
        int lo = Math.max(1, hi - 12);
        int lv = lo + rng.nextInt(hi - lo + 1) + (s.stipendShare > 1 ? 2 : 0);
        return Math.min(cap, lv);
    }

    public static OwnSect.Disciple take(OwnSect s, int npc, int day) {
        OwnSect.Disciple d = new OwnSect.Disciple();
        d.npc = npc;
        d.joinedDay = day;
        s.disciples.add(d);
        s.candidates.remove(Integer.valueOf(npc));
        return d;
    }

    public static OwnSect.Disciple disciple(OwnSect s, int npc) {
        for (OwnSect.Disciple d : s.disciples) if (d.npc == npc) return d;
        return null;
    }

    public static String whyNotPromote(OwnSect.Disciple d, Npc npc) {
        Sects.Rank next = d.rank.next();
        if (next == null) return npc.name + " is an Elder already";
        if (Realms.realm(Math.max(1, npc.level)) < next.realm()) return next.label() + " needs realm " + next.realm();
        return null;
    }

    // ---- Posts: the game places disciples where the founder asks ----

    /** The staff the founder asks for at a building (default: every slot), within its slots. */
    public static int wanted(OwnSect s, Building b, int day) {
        int slots = b.slots(active(s, b, day));
        return Math.max(0, Math.min(slots, s.posts.getOrDefault(b.name(), slots)));
    }

    /** The order the game fills posts in: the vein and the halls first, then the rest. */
    static final List<Building> FILL_ORDER = List.of(Building.VEIN_ARRAY, Building.PILL_HALL, Building.FORGE, Building.PROTECTIVE_ARRAY,
            Building.SPIRIT_FIELDS, Building.MINE, Building.ARENA, Building.MARTIAL_HALL);

    /**
     * Places every disciple for the month: Elders at the halls they head, then each building's staff by rank and
     * fitness (the best alchemists to the Pill Hall, smiths to the Forge, the lowest ranks to the fields); the rest idle.
     * Disciples on missions or injured stay off posts.
     */
    public static void assign(OwnSect s, IntFunction<Npc> npcs, int day) {
        List<OwnSect.Disciple> free = new ArrayList<>();
        for (OwnSect.Disciple d : s.disciples) {
            d.post = null;
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive || d.mission != null || day < d.injuredUntil) continue;
            free.add(d);
        }
        for (var h : List.copyOf(s.heads.entrySet())) {
            OwnSect.Disciple d = disciple(s, h.getValue());
            Building b = building(h.getKey());
            if (d == null || b == null || d.rank != Sects.Rank.ELDER || !free.contains(d) || !isActive(s, b, day)) continue;
            d.post = "HEAD:" + b.name();
            free.remove(d);
        }
        for (Building b : FILL_ORDER) {
            int want = wanted(s, b, day);
            if (want <= 0) continue;
            List<OwnSect.Disciple> fit = new ArrayList<>();
            for (OwnSect.Disciple d : free) {
                if (d.rank.ordinal() < b.staff.ordinal() || d.rank == Sects.Rank.ELDER) continue;
                if (b == Building.MARTIAL_HALL && d.rank.ordinal() > Sects.Rank.CORE.ordinal()) continue;
                fit.add(d);
            }
            fit.sort(fitness(b, npcs));
            for (OwnSect.Disciple d : fit.subList(0, Math.min(want, fit.size()))) {
                d.post = b.name();
                free.remove(d);
            }
        }
    }

    /** Who suits a building best: the lowest fitting rank first for labour, the best job level for the halls. */
    static Comparator<OwnSect.Disciple> fitness(Building b, IntFunction<Npc> npcs) {
        return switch (b) {
            case PILL_HALL -> Comparator.comparingInt((OwnSect.Disciple d) -> -Jobs.npcLevel(npcs.apply(d.npc), Jobs.ALCHEMY)).thenComparingInt(d -> d.npc);
            case FORGE -> Comparator.comparingInt((OwnSect.Disciple d) -> -Jobs.npcLevel(npcs.apply(d.npc), Jobs.CRAFT)).thenComparingInt(d -> d.npc);
            case ARENA, MARTIAL_HALL, PROTECTIVE_ARRAY -> Comparator.comparingInt((OwnSect.Disciple d) -> -npcs.apply(d.npc).level).thenComparingInt(d -> d.npc);
            default -> Comparator.comparingInt((OwnSect.Disciple d) -> d.rank.ordinal()).thenComparingInt(d -> d.npc);
        };
    }

    public static Building building(String name) {
        for (Building b : Building.values()) if (b.name().equals(name)) return b;
        return null;
    }

    /** How many disciples work a building this month, and whether an Elder heads it. */
    public static int staffed(OwnSect s, Building b) {
        int n = 0;
        for (OwnSect.Disciple d : s.disciples) if (b.name().equals(d.post)) n++;
        return n;
    }

    public static boolean headed(OwnSect s, Building b) {
        for (OwnSect.Disciple d : s.disciples) if (("HEAD:" + b.name()).equals(d.post)) return true;
        return false;
    }

    /** The mark on a disciple travelling with the founder as a companion (it takes no post and no mission meanwhile). */
    public static final String TRAVELLING = "COMPANION";

    /** Disciples on no post, no mission and not injured: they still draw their stipend. */
    public static int idle(OwnSect s, int day) {
        int n = 0;
        for (OwnSect.Disciple d : s.disciples) if (d.post == null && d.mission == null && day >= d.injuredUntil) n++;
        return n;
    }

    // ---- Missions ----

    public static int missionsAtOnce(OwnSect s, int day) {
        return s.grade.missions + active(s, Building.MISSION_HALL, day);
    }

    public static int missionLevel(int tier) {
        return 10 * tier - 5;
    }

    /** 60% + 8% a layer the disciple is above the mission (−8% below), the danger's penalty, +5% a Mission Hall level; 10–95%. */
    public static double successChance(int discipleLevel, int missionLevel, Danger danger, int missionHall) {
        double c = 0.60 + 0.08 * (discipleLevel - missionLevel) + danger.chance + 0.05 * missionHall;
        return Math.max(0.10, Math.min(0.95, c));
    }

    public static String whyNotPost(OwnSect s, OwnSect.Disciple d, int tier, int day) {
        if (inTransit(s, day)) return "The sect is moving: no missions until it arrives";
        if (s.missions.size() >= missionsAtOnce(s, day)) return "A " + s.grade.label + " can run " + missionsAtOnce(s, day) + " missions at once";
        if (tier < 1 || tier > 6) return "No such tier";
        if (d == null) return "No disciple free for it";
        if (d.mission != null) return "That disciple is on a mission already";
        if (day < d.injuredUntil) return "That disciple is still injured";
        return null;
    }

    /** The disciple the game sends when the founder names none: Inner and up for normal and elite missions, Core and up for a boss; the strongest free one. */
    public static OwnSect.Disciple pick(OwnSect s, Danger danger, IntFunction<Npc> npcs, int day) {
        Sects.Rank min = danger == Danger.BOSS ? Sects.Rank.CORE : Sects.Rank.INNER;
        OwnSect.Disciple best = null;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive || d.mission != null || day < d.injuredUntil || d.rank.ordinal() < min.ordinal()) continue;
            if (best == null || n.level > npcs.apply(best.npc).level) best = d;
        }
        return best;
    }

    public static OwnSect.Posted post(OwnSect s, OwnSect.Disciple d, Sects.MissionType type, Danger danger, int tier, int day) {
        OwnSect.Posted m = new OwnSect.Posted();
        m.id = s.id + ".m" + s.nextMission++;
        m.type = type;
        m.danger = danger;
        m.tier = tier;
        m.level = missionLevel(tier);
        m.contribution = danger.contribution * tier;
        m.stones = Math.round(danger.stonesD * Items.tierD(tier));
        m.postedDay = day;
        m.deadline = day + danger.days;
        m.disciple = d.npc;
        d.mission = m.id;
        d.post = null;
        s.missions.add(m);
        return m;
    }

    public static String settle(OwnSect s, OwnSect.Posted m, Npc npc, int founderLevel, int day, Rng rng) {
        s.missions.remove(m);
        OwnSect.Disciple d = disciple(s, m.disciple);
        if (d == null || npc == null || !npc.alive) return null;
        d.mission = null;
        double chance = successChance(npc.level, m.level, m.danger, active(s, Building.MISSION_HALL, day));
        String what = m.danger.label.toLowerCase() + " " + m.type.name().toLowerCase() + " mission (tier " + m.tier + ")";
        if (rng.chance(chance)) {
            s.treasury += m.stones;
            s.missionStones += m.stones;
            s.reputation += 5;
            int cap = levelCap(s, founderLevel, day);
            if (npc.level < cap && rng.chance(0.5)) npc.level++;
            return log(s, npc.name + " came back from a " + what + " with " + m.stones + " spirit stones for the treasury.");
        }
        s.reputation = Math.max(0, s.reputation - 10);
        if (m.danger == Danger.BOSS && rng.chance(0.2)) {
            npc.alive = false;
            npc.diedDay = day;
            s.disciples.remove(d);
            return log(s, npc.name + " died on a " + what + ".");
        }
        d.injuredUntil = day + 30 + rng.nextInt(61);
        return log(s, npc.name + " failed a " + what + " and came back hurt.");
    }

    // ---- Relocation ----

    public static boolean inTransit(OwnSect s, int day) {
        return s.transitTo != null && day < s.transitUntil;
    }

    /** Days a move takes: 90, +60 for each tier between the seats. */
    public static int transitDays(int fromTier, int toTier) {
        return TRANSIT_DAYS + TRANSIT_PER_TIER * Math.abs(toTier - fromTier);
    }

    /** Rebuilding every building at its level at the new seat, for half its cost at the new seat's tier. */
    public static long rebuildCost(OwnSect s, int newTier) {
        long sum = 0;
        for (var e : s.buildings.entrySet()) {
            Building b = building(e.getKey());
            if (b == null) continue;
            for (int lv = 1; lv <= e.getValue(); lv++) sum += costAt(b, lv, newTier);
        }
        return sum / 2;
    }

    public static String whyNotRelocate(OwnSect s, String veinId, Abodes.Grade grade, int day) {
        if (s.transitTo != null) return "The sect is already moving";
        if (veinId.equals(s.vein)) return "That's the seat already";
        if (grade == Abodes.Grade.MINOR) return "A Minor vein can't feed a sect";
        return null;
    }

    /** Sets the sect moving: missions called off, the move's end day set. */
    public static void startTransit(OwnSect s, String veinId, int newTier, int day) {
        s.transitTo = veinId;
        s.transitUntil = day + transitDays(s.tier, newTier);
        for (OwnSect.Posted m : List.copyOf(s.missions)) {
            OwnSect.Disciple d = disciple(s, m.disciple);
            if (d != null) d.mission = null;
        }
        s.missions.clear();
        log(s, s.name + " packs up for its new seat; it arrives on day " + s.transitUntil + ".");
    }

    /** The move is over: the seat is the new vein; the buildings stand at their levels, ready. */
    public static void arrive(OwnSect s, String vein, String region, int tier) {
        s.vein = vein;
        s.region = region;
        s.tier = tier;
        s.transitTo = null;
        s.transitUntil = 0;
        s.readyDay.clear();
        log(s, s.name + " has settled at its new seat in " + region.replace('_', ' ') + ".");
    }

    // ---- The month ----

    /** The seat vein's yield a month before the split: the abode's (with its Gathering Array), worked by the Vein Array, × the sect's grade. */
    public static double veinYield(OwnSect s, Abode seat, int day) {
        if (seat == null || inTransit(s, day)) return 0;
        // The abode's Gathering Array merged into the Vein Array at founding: no double bonus
        double base = seat.grade.yieldD * Items.tierD(seat.tier);
        int lv = active(s, Building.VEIN_ARRAY, day);
        double worked;
        if (lv <= 0) worked = 0.5;
        else {
            int slots = Building.VEIN_ARRAY.slots(lv);
            double fill = slots == 0 ? 0 : Math.min(1, staffed(s, Building.VEIN_ARRAY) / (double) slots);
            worked = (1 + 0.25 * (lv - 1)) * (0.5 + 0.5 * fill) * (headed(s, Building.VEIN_ARRAY) ? 1.5 : 1);
        }
        return base * worked * s.grade.vein;
    }

    /**
     * A founded sect's stipend table: days of income at the disciple's own layer **a month** (Outer 1, Inner 2, Core 4,
     * Elder 8). A joined sect's weekly table (8 days a week for an Elder) is what an NPC sect pays its members; a sect a
     * player runs on its seat's production can't (Sect v2, sim of the example layouts, 17 November 2026).
     */
    public static final double[] STIPEND_DAYS = {0.5, 1, 2, 4, 8};

    /** A disciple's monthly stipend at the dial's share of the table, by its own layer (so the Training Hall's hold matters). */
    public static double stipend(OwnSect s, OwnSect.Disciple d, Npc npc) {
        return STIPEND_DAYS[d.rank.ordinal()] * Encounters.stonesPerDay(Math.max(1, npc.level)) * s.stipendShare;
    }

    /**
     * A month's accounts: the vein and its split, what the fields, mine and halls brought (sold), what the halls
     * bought, missions, and stipends; {@code net}: the treasury's change; {@code tithe}: paid to the founder.
     */
    public record Ledger(double vein, double tithe, double toDisciples, double fields, double mine, double halls, double bought,
                         double missions, double stipends, Map<String, Long> byBuilding, double fees) {
        public double net() {
            return vein - tithe - toDisciples + fields + mine + halls - bought + missions - stipends + fees;
        }
    }

    /** A worker's output multiplier at a Spirit Fields or Mine of this level. */
    public static double workLevel(int level) {
        return level <= 0 ? 0 : WORK_LEVEL[Math.min(level, WORK_LEVEL.length) - 1];
    }

    /** The Martial Hall's month of tuition from outside cultivators, by its level and how well it's staffed. */
    public static double tuition(OwnSect s, int day) {
        int lv = active(s, Building.MARTIAL_HALL, day);
        if (lv <= 0 || inTransit(s, day)) return 0;
        int slots = Building.MARTIAL_HALL.slots(lv);
        double fill = slots == 0 ? 0 : Math.min(1, staffed(s, Building.MARTIAL_HALL) / (double) slots);
        return TUITION_D * lv * SectWorks.topD(s.tier) * fill;
    }

    /** The Arena's yearly contest fees and spectators (a Middling or Great sect, with Core disciples entered). */
    public static double arenaFees(OwnSect s, int day) {
        if (s.grade == Grade.MINOR || !isActive(s, Building.ARENA, day) || inTransit(s, day)) return 0;
        return ARENA_D * SectWorks.topD(s.tier) * staffed(s, Building.ARENA) * s.grade.vein;
    }

    /** The month's growth boost from the disciples' vein share: ×1.25 at most without Meditation Chambers, up to ×2 at level 3. */
    public static double shareGrowth(OwnSect s, int day) {
        double share = Math.min(1, s.disciplesPct / 20.0);
        int ch = active(s, Building.MEDITATION_CHAMBERS, day);
        return 1 + Math.max(0.25, ch / 3.0) * share;
    }

    /**
     * Runs one month's works on {@code m}: places the disciples, splits the vein, grows and digs, crafts in the halls,
     * sells, pays stipends. Returns the ledger (the treasury and the founder's tithe already moved).
     */
    public static Ledger works(OwnSect s, Abode seat, SectWorks works, RegionCatalog.Region region, IntFunction<Npc> npcs,
                               int founderLevel, int m, Rng rng) {
        assign(s, npcs, m);
        Map<String, Long> by = new LinkedHashMap<>();
        double vein = veinYield(s, seat, m);
        double tithe = vein * s.tithePct / 100.0;
        double toDisciples = vein * s.disciplesPct / 100.0;
        by.put(Building.VEIN_ARRAY.name(), Math.round(vein));
        double fields = 0, mine = 0, halls = 0, bought = 0;
        s.lastMade.clear();
        if (!inTransit(s, m) && works != null) {
            double perWorker = WORK_D * SectWorks.topD(s.tier);
            if (isActive(s, Building.SPIRIT_FIELDS, m)) {
                double v = perWorker * staffed(s, Building.SPIRIT_FIELDS) * workLevel(active(s, Building.SPIRIT_FIELDS, m))
                        * (headed(s, Building.SPIRIT_FIELDS) ? 1.5 : 1);
                works.grow(s, works.fieldsOf(region), v, rng);
            }
            if (isActive(s, Building.MINE, m)) {
                double v = perWorker * staffed(s, Building.MINE) * workLevel(active(s, Building.MINE, m)) * (headed(s, Building.MINE) ? 1.5 : 1);
                works.grow(s, works.mineOf(region), v, rng);
            }
            Map<String, Integer> pills = new LinkedHashMap<>(), gear = new LinkedHashMap<>();
            for (OwnSect.Disciple d : s.disciples) {
                if (Building.PILL_HALL.name().equals(d.post)) {
                    int attempts = (int) Math.round(SectWorks.PILL_ATTEMPTS * (headed(s, Building.PILL_HALL) ? 1.5 : 1));
                    SectWorks.Made made = works.craft(s, npcs.apply(d.npc), Jobs.ALCHEMY, attempts, headed(s, Building.PILL_HALL), rng);
                    made.items().forEach((k, v) -> pills.merge(k, v, Integer::sum));
                    bought += made.bought();
                } else if (Building.FORGE.name().equals(d.post)) {
                    int attempts = (int) Math.round(SectWorks.GEAR_ATTEMPTS * (headed(s, Building.FORGE) ? 1.5 : 1));
                    SectWorks.Made made = works.craft(s, npcs.apply(d.npc), Jobs.CRAFT, attempts, headed(s, Building.FORGE), rng);
                    made.items().forEach((k, v) -> gear.merge(k, v, Integer::sum));
                    bought += made.bought();
                }
            }
            // The store's raw materials, valued apart for the fields and the mine
            for (var e : s.stock.entrySet()) {
                long v = Math.round(e.getValue() * works.unitPrice(e.getKey()) * SectWorks.SELL_RAW);
                String base = e.getKey().contains("@") ? e.getKey().substring(0, e.getKey().indexOf('@')) : e.getKey();
                if (works.isOre(base)) mine += v;
                else fields += v;
            }
            long pillValue = works.goodsValue(pills), gearValue = works.goodsValue(gear);
            pills.forEach((k, v) -> s.lastMade.add(v + " × " + k));
            gear.forEach((k, v) -> s.lastMade.add(v + " × " + k));
            Map<String, Integer> sold = new LinkedHashMap<>();
            if ("FEED".equals(s.pillUse)) s.fedValue = pillValue;
            else {
                s.fedValue = 0;
                sold.putAll(pills);
                halls += pillValue;
            }
            if ("ARM".equals(s.forgeUse)) gear.values().forEach(v -> s.armoury += v);
            else {
                gear.forEach((k, v) -> sold.merge(k, v, Integer::sum));
                halls += gearValue;
            }
            works.sellAll(s, sold);
            by.put(Building.SPIRIT_FIELDS.name(), Math.round(fields));
            by.put(Building.MINE.name(), Math.round(mine));
            by.put(Building.PILL_HALL.name(), "FEED".equals(s.pillUse) ? 0 : pillValue);
            by.put(Building.FORGE.name(), "ARM".equals(s.forgeUse) ? 0 : gearValue);
        }
        double stipends = 0;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            double st = stipend(s, d, n);
            stipends += st;
            String post = d.post == null ? "IDLE" : d.post.startsWith("HEAD:") ? d.post.substring(5) : d.post;
            by.merge(post + ":STIPENDS", Math.round(st), Long::sum);
        }
        double missions = s.missionStones;
        s.missionStones = 0;
        double fees = tuition(s, m);
        if (fees > 0) by.put(Building.MARTIAL_HALL.name(), Math.round(fees));
        // The Arena pays once a year, on the contest; shown here as a month's share of it
        double arena = arenaFees(s, m);
        if (arena > 0) by.put(Building.ARENA.name(), Math.round(arena / 12));
        Ledger l = new Ledger(vein, tithe, toDisciples, fields, mine, halls, bought, missions, stipends, by, fees);
        // The missions' stones are already in the treasury (settle); the bought materials already out (craft)
        s.treasury += l.net() - missions + bought;
        s.titheDue += tithe;
        s.lastWorks = new LinkedHashMap<>(by);
        s.lastLedger = new double[]{vein, tithe, toDisciples, fields, mine, halls, bought, missions, stipends, l.net(), fees};
        return l;
    }

    /** A disciple's chance to gain a layer this month. */
    public static double growChance(OwnSect s, OwnSect.Disciple d, Npc npc, int day) {
        double base = Math.pow(0.5, Realms.realm(Math.max(1, npc.level)) - 1) * 0.8 / 12;
        double vein = s.tier >= 4 ? 2 : 1.5;
        int pav = active(s, Building.SCRIPTURE_PAVILION, day);
        double g = base * vein * (pav > 0 ? 1.25 : 1) * shareGrowth(s, day)
                * (s.stipendShare > 1 ? 1.2 : 1)
                * (npc.traits.contains("ambitious") ? 1.3 : npc.traits.contains("lazy") ? 0.6 : 1);
        // An Elder heading the hall a disciple works in teaches it
        if (d.post != null && !d.post.startsWith("HEAD:")) {
            Building b = building(d.post);
            if (b != null && headed(s, b)) g *= 1.5;
        }
        if (s.fedValue > 0) g *= 1 + Math.min(1, s.fedValue / Math.max(1, s.disciples.size() * Items.tierD(s.tier)));
        return Math.min(1, g);
    }

    /**
     * Brings the sect up to {@code day}, a month at a time: missions settled, the works run, disciples' growth under
     * the Training Hall's cap, an unpaid month souring every disciple, the grade rising. Returns the news.
     */
    public static List<String> months(OwnSect s, Abode seat, SectWorks works, RegionCatalog.Region region, IntFunction<Npc> npcs,
                                      int founderLevel, int day, Rng rng) {
        migrate(s);
        List<String> news = new ArrayList<>();
        s.disciples.removeIf(d -> {
            Npc n = npcs.apply(d.npc);
            return n == null || !n.alive;
        });
        while (day - s.monthDay >= MONTH) {
            s.monthDay += MONTH;
            int m = s.monthDay;
            for (OwnSect.Posted p : List.copyOf(s.missions)) {
                if (p.deadline > m) continue;
                String line = settle(s, p, npcs.apply(p.disciple), founderLevel, m, rng);
                if (line != null) news.add(line);
            }
            works(s, seat, works, region, npcs, founderLevel, m, rng);
            if (s.treasury < 0) {
                for (OwnSect.Disciple d : s.disciples) {
                    Npc n = npcs.apply(d.npc);
                    if (n != null) n.mood -= 10;
                }
                news.add(log(s, "The treasury couldn't pay this month's stipends. The disciples grumble."));
            }
            int cap = levelCap(s, founderLevel, m);
            for (OwnSect.Disciple d : s.disciples) {
                Npc n = npcs.apply(d.npc);
                if (n != null && n.level < cap && rng.chance(growChance(s, d, n, m))) n.level++;
            }
            Grade before = s.grade;
            rise(s, npcs, founderLevel);
            if (s.grade != before) news.add(log(s, s.name + " is now a " + s.grade.label + "."));
        }
        return news;
    }

    public static String nextGradeNeeds(OwnSect s, IntFunction<Npc> npcs, int founderLevel) {
        Grade next = s.grade.next();
        if (next == null) return null;
        List<String> needs = new ArrayList<>();
        int rep = next == Grade.MIDDLING ? 500 : 2000;
        int count = next == Grade.MIDDLING ? 10 : 30;
        Sects.Rank rank = next == Grade.MIDDLING ? Sects.Rank.CORE : Sects.Rank.ELDER;
        int founder = next == Grade.MIDDLING ? 41 : 51;
        if (s.reputation < rep) needs.add("reputation " + rep);
        if (s.disciples.size() < count) needs.add(count + " disciples");
        if (s.disciples.stream().noneMatch(d -> d.rank.ordinal() >= rank.ordinal())) needs.add("a " + rank.label());
        if (next == Grade.GREAT && s.warsWon == 0) needs.add("a war won");
        if (s.founderAlive && founderLevel < founder) needs.add("the founder at Lv " + founder);
        return needs.isEmpty() ? "" : String.join(", ", needs);
    }

    static void rise(OwnSect s, IntFunction<Npc> npcs, int founderLevel) {
        String needs = nextGradeNeeds(s, npcs, founderLevel);
        if (needs != null && needs.isEmpty()) s.grade = s.grade.next();
    }

    // ---- The year ----

    /**
     * The yearly tick: the stipend dial sets moods; disciples below 0 affinity may leave, below −25 and Ambitious or
     * Greedy they may defect; the Arena's contest (Middling and up); last year's happenings become the report.
     */
    public static List<String> years(OwnSect s, IntFunction<Npc> npcs, java.util.function.ToIntFunction<Npc> affinity, int day, Rng rng) {
        List<String> news = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        while (s.year < year) {
            s.year++;
            for (OwnSect.Disciple d : List.copyOf(s.disciples)) {
                Npc n = npcs.apply(d.npc);
                if (n == null || !n.alive) continue;
                if (s.stipendShare < 1) n.mood -= 5;
                else if (s.stipendShare > 1) n.mood += 5;
                int a = affinity.applyAsInt(n);
                // A low stipend makes leaving likelier
                double leave = 0.10 * (s.stipendShare < 1 ? 1.5 : 1);
                if (a < -25 && (n.traits.contains("ambitious") || n.traits.contains("greedy")) && rng.chance(leave)) {
                    s.disciples.remove(d);
                    s.heads.values().removeIf(v -> v == d.npc);
                    s.reputation = Math.max(0, s.reputation - 30);
                    n.facts.add("grudge");
                    news.add(log(s, n.name + " defected to a rival sect, taking a copy of the sect's manual."));
                } else if (a < 0 && rng.chance(leave)) {
                    s.disciples.remove(d);
                    s.heads.values().removeIf(v -> v == d.npc);
                    news.add(log(s, n.name + " left the sect."));
                }
            }
            s.arenaTalent = false;
            if (s.grade != Grade.MINOR && isActive(s, Building.ARENA, day)) {
                int core = staffed(s, Building.ARENA);
                if (core > 0) {
                    s.reputation += 20 * core;
                    s.arenaTalent = true;
                    long fees = Math.round(arenaFees(s, day));
                    s.treasury += fees;
                    news.add(log(s, s.name + " held its contest: " + core + " Core disciples fought before the sects (reputation +" + 20 * core
                            + "; " + fees + " spirit stones in entry fees and from the crowd), and a talented hopeful asked to join."));
                }
            }
            s.report = new ArrayList<>(s.yearLog);
            s.report.add(0, "Year " + s.year + " of " + s.name + ": " + s.disciples.size() + " disciples, reputation " + s.reputation
                    + ", treasury " + Math.round(s.treasury) + " spirit stones.");
            s.yearLog.clear();
        }
        return news;
    }

    // ---- Wars ----

    /** A fighter's weight in war strength by level: 1 at layer 30, between 0.5 and 2. */
    static double levelWeight(int level) {
        return Math.max(0.5, Math.min(2, level / 30.0));
    }

    /**
     * The sect's war strength: Outer 1, Inner 3, Core 8, Elder 20 each (by level), a living founder as an Elder and a
     * half; × the Protective Array (×1.25 / 1.4 / 1.5 with its masters), × the Martial Hall (+10% a level, staffed);
     * + half a point for each piece of gear in the armoury (up to one a disciple).
     */
    public static double strength(OwnSect s, IntFunction<Npc> npcs, int founderLevel, int day) {
        double sum = s.founderAlive && founderLevel > 0 ? 30 * levelWeight(founderLevel) : 0;
        int living = 0;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            living++;
            sum += RANK_STRENGTH[d.rank.ordinal()] * levelWeight(n.level);
        }
        int pa = active(s, Building.PROTECTIVE_ARRAY, day);
        if (pa > 0) {
            double mult = new double[]{1, 1.25, 1.4, 1.5}[pa];
            int slots = Building.PROTECTIVE_ARRAY.slots(pa);
            double fill = slots == 0 ? 0 : Math.min(1, staffed(s, Building.PROTECTIVE_ARRAY) / (double) slots);
            sum *= 1 + (mult - 1) * fill;
        }
        int mh = active(s, Building.MARTIAL_HALL, day);
        if (mh > 0) {
            int slots = Building.MARTIAL_HALL.slots(mh);
            double fill = slots == 0 ? 0 : Math.min(1, staffed(s, Building.MARTIAL_HALL) / (double) slots);
            sum *= 1 + 0.10 * mh * fill;
        }
        return sum + 0.5 * Math.min(s.armoury, living);
    }

    /** An NPC sect's strength: about 8 Outer, 3 Inner, a Core disciple and an Elder (45) at its region's middle layer. */
    public static double npcStrength(int tier) {
        return 45 * levelWeight(missionLevel(Math.max(1, tier)));
    }

    /** How many champion duels a war has: the founder's choice (1–3, default 3). */
    public static int duels(OwnSect s) {
        return Math.max(1, Math.min(3, s.posts.getOrDefault("DUELS", 3)));
    }

    /** The disciples who'd fight the duels: Elders and Core disciples, strongest first (the founder fights first if alive). */
    public static List<OwnSect.Disciple> champions(OwnSect s, IntFunction<Npc> npcs, int day) {
        List<OwnSect.Disciple> out = new ArrayList<>();
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive || day < d.injuredUntil || d.rank.ordinal() < Sects.Rank.CORE.ordinal()) continue;
            out.add(d);
        }
        out.sort(Comparator.comparingInt((OwnSect.Disciple d) -> -npcs.apply(d.npc).level).thenComparingInt(d -> d.npc));
        return out;
    }

    /** What a lost war takes of the treasury: 25%, or 15% / 10% / 5% with a Sect Vault. */
    public static double warLoss(OwnSect s, int day) {
        return new double[]{0.25, 0.15, 0.10, 0.05}[active(s, Building.SECT_VAULT, day)];
    }

    /**
     * A lost war: a share of the treasury, a building down for a month, reputation −100, and each disciple who fought
     * (Inner and up) may be wounded (25%, 60 days) or killed (3%). The sect is never taken.
     */
    public static String lose(OwnSect s, String enemy, IntFunction<Npc> npcs, int day, Rng rng) {
        double took = Math.max(0, s.treasury) * warLoss(s, day);
        s.treasury -= took;
        s.reputation = Math.max(0, s.reputation - 100);
        List<String> built = new ArrayList<>();
        s.buildings.forEach((k, v) -> {
            if (v > 0) built.add(k);
        });
        String damaged = null;
        if (!built.isEmpty()) {
            damaged = built.get(rng.nextInt(built.size()));
            s.readyDay.put(damaged, Math.max(s.readyDay.getOrDefault(damaged, 0), day + MONTH));
        }
        int hurt = 0, dead = 0;
        for (OwnSect.Disciple d : List.copyOf(s.disciples)) {
            if (d.rank.ordinal() < Sects.Rank.INNER.ordinal()) continue;
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            if (rng.chance(0.03)) {
                n.alive = false;
                n.diedDay = day;
                s.disciples.remove(d);
                s.heads.values().removeIf(v -> v == d.npc);
                dead++;
            } else if (rng.chance(0.25)) {
                d.injuredUntil = Math.max(d.injuredUntil, day + 60);
                hurt++;
            }
        }
        Building b = damaged == null ? null : building(damaged);
        return log(s, s.name + " lost the war with the " + enemy + ": " + Math.round(took) + " spirit stones paid"
                + (b == null ? "" : ", the " + b.label + " needs a month of repair")
                + (hurt + dead > 0 ? ", " + hurt + " disciples wounded" + (dead > 0 ? " and " + dead + " killed" : "") : "") + ". The sect stands.");
    }

    public static String win(OwnSect s, String enemy, int enemyTier) {
        long paid = Math.round(25 * Items.tierD(Math.max(1, enemyTier)));
        s.treasury += paid;
        s.reputation += 50;
        s.warsWon++;
        return log(s, s.name + " won the war with the " + enemy + ", which pays " + paid + " spirit stones.");
    }

    public static void founderDied(OwnSect s, IntFunction<Npc> npcs) {
        s.founderAlive = false;
        OwnSect.Disciple best = null;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            if (best == null || d.rank.ordinal() > best.rank.ordinal()
                    || (d.rank == best.rank && n.level > npcs.apply(best.npc).level)) best = d;
        }
        s.leader = best == null ? 0 : best.npc;
        s.missions.clear();
        s.candidates.clear();
        s.titheDue = 0;
        for (OwnSect.Disciple d : s.disciples) d.mission = null;
    }

    public static String log(OwnSect s, String line) {
        s.yearLog.add(line);
        while (s.yearLog.size() > 40) s.yearLog.remove(0);
        return line;
    }
}
