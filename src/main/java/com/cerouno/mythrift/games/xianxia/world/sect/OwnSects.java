package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Founding and running a sect (docs/games/xianxia/29-abodes-founding-and-lords.md, section 2): the grades, buildings,
 * disciples, posted missions and their simulated outcomes, the monthly treasury, the yearly report and loyalty, and
 * the sect's strength in wars. Pure rules over {@link OwnSect}; the service checks where the founder is, takes the
 * stones, makes the NPCs and plays the War system.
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
    /** Disciples' work a month, × D(the disciple's layer); defenders, one per 5 disciples, × D(tier) each. */
    public static final double WORK_D = 0.5;
    public static final double DEFENDER_D = 1;
    /** Weeks in a month, for the weekly stipend table. */
    public static final double WEEKS = 30.0 / Sects.STIPEND_DAYS;

    public enum Grade {
        MINOR("Minor sect", 6, 3, 2), MIDDLING("Middling sect", 15, 5, 4), GREAT("Great sect", 40, 8, 6);

        public final String label;
        public final int disciples;
        public final int slots;
        public final int missions;

        Grade(String label, int disciples, int slots, int missions) {
            this.label = label;
            this.disciples = disciples;
            this.slots = slots;
            this.missions = missions;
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

    public enum Building {
        SCRIPTURE_PAVILION("Scripture Pavilion", "Disciples grow +25%; the library can teach a second art", 80),
        GATHERING_HALL("Gathering Hall", "The seat's vein yield +50% (with the abode's Gathering Array, +100%)", 100),
        PILL_HALL("Pill Hall", "+1 × D(tier) a month for each Inner disciple or higher", 60),
        TRAINING_GROUNDS("Training Grounds", "Disciples can reach your level −2, not −3", 50),
        MISSION_HALL("Mission Hall", "+1 mission at once; missions succeed +5%", 40),
        GRAND_PROTECTIVE_ARRAY("Grand Protective Array", "Raid chance −10%; the sect's strength in wars +25%", 150);

        public final String label;
        public final String about;
        public final double costD;

        Building(String label, String about, double costD) {
            this.label = label;
            this.about = about;
            this.costD = costD;
        }
    }

    // ---- Founding ----

    /** The founding price for a seat of this tier. */
    public static long foundCost(int tier) {
        return Math.round(FOUND_D * Items.tierD(tier));
    }

    /**
     * Why this character can't found a sect on this abode, or null. {@code level}: its highest root level;
     * {@code artLevel}: its best branch level; {@code inSect}: a member of another sect; {@code hasSect}: this life
     * founded one already.
     */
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

    /** Alignment from karma: 20 or more righteous, −20 or less demonic. */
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
        return s;
    }

    /** The sect as the rest of the game knows it: a sect of its region that teaches its arts and posts a guard duty. */
    public static Sects.Sect asSect(OwnSect s) {
        return Sects.generate(s.id, s.name, s.region, s.tier, null, List.copyOf(s.arts), null, null, List.of());
    }

    // ---- Buildings ----

    public static boolean active(OwnSect s, Building b, int day) {
        return s.buildings.getOrDefault(b.name(), 0) > 0 && day >= s.readyDay.getOrDefault(b.name(), 0);
    }

    public static long buildCost(OwnSect s, Building b) {
        return Math.round(b.costD * Items.tierD(s.tier));
    }

    public static String whyNotBuild(OwnSect s, Building b, double treasury) {
        if (s.buildings.getOrDefault(b.name(), 0) > 0) return "The " + b.label + " stands already";
        long used = s.buildings.values().stream().filter(v -> v > 0).count();
        if (used >= s.grade.slots) return "A " + s.grade.label + " has room for " + s.grade.slots + " buildings";
        long cost = buildCost(s, b);
        if (treasury < cost) return "It costs " + cost + " spirit stones from the treasury";
        return null;
    }

    /** Raises a building, paid from the treasury: ready a month later. */
    public static long build(OwnSect s, Building b, int day) {
        long cost = buildCost(s, b);
        s.treasury -= cost;
        s.buildings.put(b.name(), 1);
        s.readyDay.put(b.name(), day + MONTH);
        return cost;
    }

    // ---- Disciples ----

    /** The highest level a disciple can reach: the founder's −3, −2 with Training Grounds. */
    public static int levelCap(OwnSect s, int founderLevel, int day) {
        return Math.max(1, founderLevel - (active(s, Building.TRAINING_GROUNDS, day) ? 2 : 3));
    }

    public static String whyNotRecruit(OwnSect s, double treasury, long stones, int day) {
        if (day < s.recruitDay) return "The next recruiting rite can be held on day " + s.recruitDay;
        long cost = recruitCost(s);
        if (stones + Math.max(0, treasury) < cost) return "A recruiting rite costs " + cost + " spirit stones";
        return null;
    }

    public static long recruitCost(OwnSect s) {
        return Math.round(RECRUIT_D * Items.tierD(s.tier));
    }

    /** How many candidates a rite brings: 2–4, one more at reputation 200+. */
    public static int candidates(OwnSect s, Rng rng) {
        return 2 + rng.nextInt(3) + (s.reputation >= 200 ? 1 : 0);
    }

    /** A candidate's level: from the region's tier, under the cap. */
    public static int candidateLevel(OwnSect s, int cap, Rng rng) {
        int hi = Math.max(1, Math.min(cap, 10 * s.tier - 5));
        int lo = Math.max(1, hi - 12);
        return lo + rng.nextInt(hi - lo + 1);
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

    /** Why a disciple can't rise to the next rank, or null: the rank's realm. */
    public static String whyNotPromote(OwnSect.Disciple d, Npc npc) {
        Sects.Rank next = d.rank.next();
        if (next == null) return npc.name + " is an Elder already";
        if (Realms.realm(Math.max(1, npc.level)) < next.realm()) return next.label() + " needs realm " + next.realm();
        return null;
    }

    // ---- Missions ----

    public static int missionsAtOnce(OwnSect s, int day) {
        return s.grade.missions + (active(s, Building.MISSION_HALL, day) ? 1 : 0);
    }

    /** The level a mission of this tier asks for: the tier's middle layer. */
    public static int missionLevel(int tier) {
        return 10 * tier - 5;
    }

    /** 60% + 8% a layer the disciple is above the mission (−8% below), the danger's penalty, +5% Mission Hall; 10–95%. */
    public static double successChance(int discipleLevel, int missionLevel, Danger danger, boolean missionHall) {
        double c = 0.60 + 0.08 * (discipleLevel - missionLevel) + danger.chance + (missionHall ? 0.05 : 0);
        return Math.max(0.10, Math.min(0.95, c));
    }

    public static String whyNotPost(OwnSect s, OwnSect.Disciple d, int tier, int day) {
        if (s.missions.size() >= missionsAtOnce(s, day)) return "A " + s.grade.label + " can run " + missionsAtOnce(s, day) + " missions at once";
        if (tier < 1 || tier > 6) return "No such tier";
        if (d == null) return "That's not one of your disciples";
        if (d.mission != null) return "That disciple is on a mission already";
        if (day < d.injuredUntil) return "That disciple is still injured";
        return null;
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
        s.missions.add(m);
        return m;
    }

    /**
     * Settles a mission at its deadline: success pays the treasury, raises the reputation and gives the disciple a
     * month's growth; failure injures it (30–90 days), and at boss danger kills it one time in five. Returns the line.
     */
    public static String settle(OwnSect s, OwnSect.Posted m, Npc npc, int founderLevel, int day, Rng rng) {
        s.missions.remove(m);
        OwnSect.Disciple d = disciple(s, m.disciple);
        if (d == null || npc == null || !npc.alive) return null;
        d.mission = null;
        double chance = successChance(npc.level, m.level, m.danger, active(s, Building.MISSION_HALL, day));
        String what = m.danger.label.toLowerCase() + " " + m.type.name().toLowerCase() + " mission (tier " + m.tier + ")";
        if (rng.chance(chance)) {
            s.treasury += m.stones;
            s.reputation += 5;
            if (rng.chance(growChance(s, npc, day))) npc.level = Math.min(levelCap(s, founderLevel, day), npc.level + 1);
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

    // ---- The month ----

    /** A disciple's chance to gain a layer this month: the NPC rate / 12, ×1.5 on a Middle vein, ×2 on a Major one, ×1.25 with a Scripture Pavilion. */
    public static double growChance(OwnSect s, Npc npc, int day) {
        double base = Math.pow(0.5, Realms.realm(Math.max(1, npc.level)) - 1) * 0.8 / 12;
        double vein = s.tier >= 4 ? 2 : 1.5;
        return Math.min(1, base * vein * (active(s, Building.SCRIPTURE_PAVILION, day) ? 1.25 : 1)
                * (npc.traits.contains("ambitious") ? 1.3 : npc.traits.contains("lazy") ? 0.6 : 1));
    }

    /** The seat's vein yield a month: the grade's, +50% with the abode's Gathering Array and +50% with a Gathering Hall (they add). */
    public static double veinYield(OwnSect s, Abode seat, int day) {
        if (seat == null) return 0;
        double bonus = 1 + (Abodes.active(seat, Abodes.Building.GATHERING_ARRAY, day) ? 0.5 : 0)
                + (active(s, Building.GATHERING_HALL, day) ? 0.5 : 0);
        return seat.grade.yieldD * Items.tierD(seat.tier) * bonus;
    }

    /** A disciple's monthly stipend at the sect's share of the table. */
    public static double stipend(OwnSect s, OwnSect.Disciple d, Npc npc) {
        return d.rank.stipendDays() * Encounters.stonesPerDay(Math.max(1, npc.level)) * WEEKS * s.stipendShare;
    }

    /** What a month brings in and pays out: the parts, for the view and the report. */
    public record Ledger(double vein, double work, double pills, double stipends, double defenders) {
        public double net() {
            return vein + work + pills - stipends - defenders;
        }
    }

    public static Ledger ledger(OwnSect s, Abode seat, IntFunction<Npc> npcs, int day) {
        double work = 0, pills = 0, stipends = 0;
        boolean pillHall = active(s, Building.PILL_HALL, day);
        int living = 0;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            living++;
            if (day >= d.injuredUntil && d.mission == null) work += WORK_D * Encounters.stonesPerDay(Math.max(1, n.level));
            if (pillHall && d.rank.ordinal() >= Sects.Rank.INNER.ordinal()) pills += Items.tierD(s.tier);
            stipends += stipend(s, d, n);
        }
        double defenders = Math.ceil(living / 5.0) * DEFENDER_D * Items.tierD(s.tier);
        return new Ledger(veinYield(s, seat, day), work, pills, stipends, defenders);
    }

    /**
     * Brings the sect up to {@code day}, a month at a time: missions settled at their deadlines, the treasury's in and
     * out, disciples' growth (capped at the founder's level −3), an unpaid month souring every disciple, and the grade
     * rising when the sect meets the next one. Returns the news.
     */
    public static List<String> months(OwnSect s, Abode seat, IntFunction<Npc> npcs, int founderLevel, int day, Rng rng) {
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
            Ledger l = ledger(s, seat, npcs, m);
            s.treasury += l.net();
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
                if (n != null && n.level < cap && rng.chance(growChance(s, n, m))) n.level++;
            }
            Grade before = s.grade;
            rise(s, npcs, founderLevel);
            if (s.grade != before) news.add(log(s, s.name + " is now a " + s.grade.label + "."));
        }
        return news;
    }

    /** What the next grade still needs, or null when there's none. */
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
     * The yearly tick: disciples below 0 affinity may leave (10%); below −25 and Ambitious or Greedy they defect
     * instead (reputation −30); last year's happenings become the report. {@code affinity}: each NPC's affinity.
     */
    public static List<String> years(OwnSect s, IntFunction<Npc> npcs, java.util.function.ToIntFunction<Npc> affinity, int day, Rng rng) {
        List<String> news = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        while (s.year < year) {
            s.year++;
            for (OwnSect.Disciple d : List.copyOf(s.disciples)) {
                Npc n = npcs.apply(d.npc);
                if (n == null || !n.alive) continue;
                // The stipend table's share sets the mood a little each year
                if (s.stipendShare < 1) n.mood -= 5;
                else if (s.stipendShare > 1) n.mood += 5;
                int a = affinity.applyAsInt(n);
                if (a < -25 && (n.traits.contains("ambitious") || n.traits.contains("greedy")) && rng.chance(0.10)) {
                    s.disciples.remove(d);
                    s.reputation = Math.max(0, s.reputation - 30);
                    n.facts.add("grudge");
                    news.add(log(s, n.name + " defected to a rival sect, taking a copy of the sect's manual."));
                } else if (a < 0 && rng.chance(0.10)) {
                    s.disciples.remove(d);
                    news.add(log(s, n.name + " left the sect."));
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

    /** The sect's strength: its disciples' levels, ×1.25 with a Grand Protective Array, plus a living founder's. */
    public static double strength(OwnSect s, IntFunction<Npc> npcs, int founderLevel, int day) {
        double sum = s.founderAlive ? founderLevel : 0;
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n != null && n.alive) sum += n.level;
        }
        return sum * (active(s, Building.GRAND_PROTECTIVE_ARRAY, day) ? 1.25 : 1);
    }

    /** An NPC sect's strength: about 12 disciples at its region's middle layer. */
    public static double npcStrength(int tier) {
        return 12.0 * missionLevel(Math.max(1, tier));
    }

    /** A lost war: 25% of the treasury, a building down for a month, reputation −100. The sect is never taken. */
    public static String lose(OwnSect s, String enemy, int day, Rng rng) {
        double took = Math.max(0, s.treasury) * 0.25;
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
        return log(s, s.name + " lost the war with the " + enemy + ": " + Math.round(took) + " spirit stones paid"
                + (damaged == null ? "" : ", and the " + Building.valueOf(damaged).label + " needs a month of repair") + ". The sect stands.");
    }

    /** A won war: the enemy pays 25 × D(its tier), reputation +50. */
    public static String win(OwnSect s, String enemy, int enemyTier) {
        long paid = Math.round(25 * Items.tierD(Math.max(1, enemyTier)));
        s.treasury += paid;
        s.reputation += 50;
        s.warsWon++;
        return log(s, s.name + " won the war with the " + enemy + ", which pays " + paid + " spirit stones.");
    }

    /** The founder is gone: the highest-ranked (then highest-level) disciple leads, and the sect runs itself. */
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
        for (OwnSect.Disciple d : s.disciples) d.mission = null;
    }

    public static String log(OwnSect s, String line) {
        s.yearLog.add(line);
        while (s.yearLog.size() > 40) s.yearLog.remove(0);
        return line;
    }
}
