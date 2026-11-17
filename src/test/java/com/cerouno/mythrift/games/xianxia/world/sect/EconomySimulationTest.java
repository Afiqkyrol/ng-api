package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.event.EventCatalog;
import com.cerouno.mythrift.games.xianxia.world.event.EventDef;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.LiveFights;
import com.cerouno.mythrift.games.xianxia.world.explore.OpenFight;
import com.cerouno.mythrift.games.xianxia.world.explore.Outcome;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.item.Jobs;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.IntFunction;

/**
 * The economy simulation (29-abodes-founding-and-lords.md, The economy's target curve; 17-economy.md): stone
 * **coverage** by realm, i.e. the stones a month gained against the 3 × D(L) a month meditation absorbs. It runs the
 * game's own rules, not a model of them: encounter rolls, real fights on battle5 (the player auto-played), loot and
 * shop sell prices, the joined sect's stipend, the abode's vein yield, and a founded sect's month (Sect v2's works with
 * real crafting in the halls). Opt-in, a minute or two:
 *
 * <pre>./mvnw test -Dtest=EconomySimulationTest -Dxianxia.econ=true [-Dxianxia.econ.days=240]</pre>
 *
 * The report goes to {@code target/xianxia-sim/economy.md}.
 */
@EnabledIfSystemProperty(named = "xianxia.econ", matches = "true")
class EconomySimulationTest {

    static final Bestiary BESTIARY = Bestiary.load();
    static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    static final Items ITEMS = new Items(ItemCatalog.load());
    static final SectWorks WORKS = new SectWorks(ITEMS, com.cerouno.mythrift.games.xianxia.world.item.Crafting.load(ITEMS));
    /** Explore days rolled per region and art. */
    static final int DAYS = Integer.getInteger("xianxia.econ.days", 240);
    /** The good player of 26-pacing.md: out exploring 30% of its days, meditating the rest. */
    static final double EXPLORE_SHARE = 0.30;
    static final List<String> ARTS = List.of("thunder", "spear");

    /** What one explore day brings, as stones (loot valued at the shop's sell price), split by source, and the loss rate. */
    static final class Day {
        double fights, gather, events;
        int fightsPlayed, fightsLost;

        double total() {
            return fights + gather + events;
        }
    }

    // ---- Explore income ----

    static CharacterSheet player(String art, int level) {
        ArtCatalog.ArtDef def = ArtCatalog.shared().get(art);
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Econ";
        sheet.levels.put(def.root(), level);
        sheet.levels.put(art, level);
        sheet.manuals.put(art, 6);
        if (def.element() != null) sheet.spiritRoots = new ArrayList<>(List.of(def.element()));
        return sheet;
    }

    /** The expected stones (in D(L)) of the events that can fire: the best outcome's stones, averaged over all events. */
    static double eventD() {
        EventCatalog catalog = EventCatalog.load(BESTIARY);
        double sum = 0;
        int n = 0;
        for (EventDef e : catalog.events()) {
            double best = 0;
            if (e.choices() != null) {
                for (EventDef.Choice c : e.choices()) {
                    if (c.success() != null && c.success().stones() != null) best = Math.max(best, c.success().stones());
                }
            }
            sum += best;
            n++;
        }
        // A player takes the stone-paying choice about half the time (others pay in cultivation, items or karma)
        return n == 0 ? 0 : 0.5 * sum / n;
    }

    static Day exploreDay(RegionCatalog.Region region, int level, double eventD, long seed0) {
        Day d = new Day();
        int tier = Math.max(1, Realms.realm(level));
        long seed = seed0;
        int rolls = 0;
        for (String art : ARTS) {
            CharacterSheet sheet = player(art, level);
            Gear.WeaponType wt = art.equals("spear") ? Gear.WeaponType.SPEAR : Gear.WeaponType.FOCUS;
            Gear.ArmourType at = art.equals("spear") ? Gear.ArmourType.HEAVY : Gear.ArmourType.LIGHT;
            LiveFights.Spec me = LiveFights.player(sheet, 0, List.of(), new Gear.Weapon(wt, tier, Gear.Grade.MID),
                    new Gear.Armour(at, tier, Gear.Grade.MID));
            Rng rng = new Rng(seed0 * 7919 + art.hashCode());
            for (int i = 0; i < DAYS; i++) {
                rolls++;
                Encounters.Result r = Encounters.roll(region, rng);
                switch (r) {
                    case FIGHT -> {
                        OpenFight fight = Encounters.open(sheet, region, Encounters.pickFight(region, rng), BESTIARY, rng, seed++, 0);
                        LiveFight.State end = LiveFights.autoPlay(fight, me);
                        d.fightsPlayed++;
                        if (end.phase() == LiveFight.Phase.WON) {
                            sheet.stones = 0;
                            sheet.items.clear();
                            Encounters.Aftermath a = Encounters.resolve(sheet, fight, Outcome.PLAYER_WIN, 0, rng);
                            d.fights += a.stones();
                            for (var e : a.items().entrySet()) d.fights += (double) ITEMS.sellPrice(e.getKey()) * e.getValue();
                        } else {
                            d.fightsLost++;
                        }
                    }
                    case GATHER -> {
                        String item = Encounters.gather(region, rng);
                        d.gather += (double) ITEMS.sellPrice(item) * (1 + rng.nextInt(2));
                    }
                    default -> d.events += eventD * Encounters.stonesPerDay(level);
                }
            }
        }
        d.fights /= rolls;
        d.gather /= rolls;
        d.events /= rolls;
        return d;
    }

    // ---- The rest of the income ----

    /** The joined-sect rank a disciple of this realm can hold (11-sects-and-factions.md, Ranks). */
    static Sects.Rank rankAt(int realm) {
        return realm <= 1 ? Sects.Rank.OUTER : realm == 2 ? Sects.Rank.INNER : realm == 3 ? Sects.Rank.CORE : Sects.Rank.ELDER;
    }

    /** The joined sect's stipend a month, paid in full while meditating in the sect's cave. */
    static double stipendMonth(int realm, int level) {
        return rankAt(realm).stipendDays() * Encounters.stonesPerDay(level) * 30.0 / Sects.STIPEND_DAYS;
    }

    /** The best abode a life of this realm can hold: Minor at tier 1, Middle at 2–3, Major from 4; Gathering Array built. */
    static double abodeMonth(int tier) {
        Abodes.Grade g = tier <= 1 ? Abodes.Grade.MINOR : tier <= 3 ? Abodes.Grade.MIDDLE : Abodes.Grade.MAJOR;
        Abode a = Abodes.open(new Abodes.Vein("region:econ", "econ", "Vein", g, tier), 0);
        a.buildings.put(Abodes.Building.GATHERING_ARRAY.name(), 1);
        a.readyDay.put(Abodes.Building.GATHERING_ARRAY.name(), 0);
        return Abodes.monthlyYield(a, 0);
    }

    static final Map<Integer, Npc> PEOPLE = new HashMap<>();

    /** A founded sect's month at a layout, at a seat region of a tier (tithe plus the treasury's change, a year averaged). */
    static double[] sectMonth(RegionCatalog.Region region, int tier, OwnSects.Grade grade, int outer, int inner, int core, int elders,
                              int founderLevel) {
        PEOPLE.clear();
        IntFunction<Npc> lookup = PEOPLE::get;
        Abodes.Grade vg = tier <= 3 ? Abodes.Grade.MIDDLE : Abodes.Grade.MAJOR;
        Abode a = Abodes.open(new Abodes.Vein("region:" + region.id(), region.id(), "Seat", vg, tier), 0);
        OwnSect s = OwnSects.found("e", "Econ", a, "water", 0, 1, 0);
        s.region = region.id();
        s.tier = tier;
        s.grade = grade;
        int lv = Math.max(1, founderLevel - 3);
        int id = 1;
        for (int i = 0; i < outer; i++) add(s, id++, lv, Sects.Rank.OUTER);
        for (int i = 0; i < inner; i++) {
            Npc n = npc(id, lv);
            int job = Math.min(10, Math.max(1, 2 * Realms.realm(lv) - 1));
            n.jobs.put(Jobs.ALCHEMY, Jobs.xpAt(job));
            n.jobs.put(Jobs.CRAFT, Jobs.xpAt(job));
            OwnSects.take(s, id++, 0).rank = Sects.Rank.INNER;
        }
        for (int i = 0; i < core; i++) add(s, id++, lv, Sects.Rank.CORE);
        int elderId = id;
        for (int i = 0; i < elders; i++) add(s, id++, lv, Sects.Rank.ELDER);
        if (outer + inner > 0) {
            int bl = grade == OwnSects.Grade.MINOR ? 1 : grade == OwnSects.Grade.MIDDLING ? 2 : 3;
            built(s, OwnSects.Building.VEIN_ARRAY, bl);
            built(s, OwnSects.Building.SPIRIT_FIELDS, bl);
            built(s, OwnSects.Building.PILL_HALL, bl);
            if (grade != OwnSects.Grade.MINOR) {
                built(s, OwnSects.Building.MISSION_HALL, 1);
                built(s, OwnSects.Building.SECT_VAULT, 1);
            }
            if (grade == OwnSects.Grade.GREAT) {
                built(s, OwnSects.Building.FORGE, 3);
                built(s, OwnSects.Building.PROTECTIVE_ARRAY, 1);
                built(s, OwnSects.Building.MARTIAL_HALL, 1);
                s.heads.put("PILL_HALL", elderId);
                s.heads.put("VEIN_ARRAY", elderId + 1);
            }
        }
        double sum = 0, pill = 0, vein = 0, stip = 0;
        for (int m = 1; m <= 12; m++) {
            s.treasury = 1e12;
            s.titheDue = 0;
            s.stock.clear();
            OwnSects.Ledger l = OwnSects.works(s, a, WORKS, region, lookup, founderLevel, 30 * m, new Rng(11L * m + tier));
            sum += s.titheDue + (s.treasury - 1e12);
            pill += l.byBuilding().getOrDefault(OwnSects.Building.PILL_HALL.name(), 0L);
            vein += l.vein();
            stip += l.stipends();
        }
        return new double[]{sum / 12, pill / 12, vein / 12, stip / 12};
    }

    /**
     * A fully maxed Great sect at a seat of its own realm (tier = realm): the Vein Array at 3 and eight slotted buildings
     * at their top (Spirit Fields, Mine where there's ore, else the Mission Hall; Pill Hall, Forge, Protective Array,
     * Martial Hall, Arena; the Training Hall at the realm), 22 Outer, 10 Inner, 5 Core and 2 Elders heading the Pill
     * Hall and the Vein Array, at realm-typical layers (Outer top −8, Inner −5, Core −2, Elders at the top). Returns
     * {month's profit with the Arena's year spread over it, stipends, income}.
     */
    static double[] maxedMonth(RegionCatalog.Region region, int tier) {
        PEOPLE.clear();
        IntFunction<Npc> lookup = PEOPLE::get;
        Abode a = Abodes.open(new Abodes.Vein("region:" + region.id(), region.id(), "Seat", Abodes.Grade.MAJOR, tier), 0);
        OwnSect s = OwnSects.found("e", "Econ", a, "water", 0, 1, 0);
        s.region = region.id();
        s.tier = tier;
        s.grade = OwnSects.Grade.GREAT;
        int top = 10 * tier;
        int id = 1;
        for (int i = 0; i < 22; i++) add(s, id++, top - 8, Sects.Rank.OUTER);
        int job = Math.min(10, Math.max(1, 2 * tier - 1));
        for (int i = 0; i < 10; i++) {
            Npc n = npc(id, top - 5);
            n.jobs.put(Jobs.ALCHEMY, Jobs.xpAt(job));
            n.jobs.put(Jobs.CRAFT, Jobs.xpAt(job));
            OwnSects.take(s, id++, 0).rank = Sects.Rank.INNER;
        }
        for (int i = 0; i < 5; i++) add(s, id++, top - 2, Sects.Rank.CORE);
        int elderId = id;
        for (int i = 0; i < 2; i++) add(s, id++, top, Sects.Rank.ELDER);
        built(s, OwnSects.Building.VEIN_ARRAY, 3);
        built(s, OwnSects.Building.SPIRIT_FIELDS, 3);
        if (WORKS.hasOre(region)) built(s, OwnSects.Building.MINE, 3);
        else built(s, OwnSects.Building.MISSION_HALL, 3);
        built(s, OwnSects.Building.PILL_HALL, 3);
        built(s, OwnSects.Building.FORGE, 3);
        built(s, OwnSects.Building.PROTECTIVE_ARRAY, 3);
        built(s, OwnSects.Building.MARTIAL_HALL, 3);
        built(s, OwnSects.Building.ARENA, 3);
        built(s, OwnSects.Building.TRAINING_HALL, tier);
        s.heads.put("PILL_HALL", elderId);
        s.heads.put("VEIN_ARRAY", elderId + 1);
        double sum = 0, stip = 0;
        for (int m = 1; m <= 12; m++) {
            s.treasury = 1e12;
            s.titheDue = 0;
            s.stock.clear();
            OwnSects.Ledger l = OwnSects.works(s, a, WORKS, region, lookup, top + 3, 30 * m, new Rng(13L * m + tier));
            sum += s.titheDue + (s.treasury - 1e12);
            stip += l.stipends();
        }
        double arena = OwnSects.arenaFees(s, 30 * 12) / 12;
        double profit = sum / 12 + arena;
        return new double[]{profit, stip / 12, profit + stip / 12};
    }

    static Npc npc(int id, int level) {
        Npc n = new Npc();
        n.id = id;
        n.name = "Disciple " + id;
        n.kind = "disciple";
        n.level = level;
        PEOPLE.put(id, n);
        return n;
    }

    static void add(OwnSect s, int id, int level, Sects.Rank rank) {
        OwnSects.take(s, npc(id, level).id, 0).rank = rank;
    }

    static void built(OwnSect s, OwnSects.Building b, int level) {
        s.buildings.put(b.name(), level);
        s.readyDay.put(b.name(), 0);
    }

    // ---- Time ----

    /** Years a realm takes meditating fed, at a place multiplier (a speed-1 root), from its first layer to its peak. */
    static double realmYears(int realm, double place) {
        double days = 0;
        for (int level = 10 * (realm - 1); level < 10 * realm; level++) {
            double cycles = Cultivation.layerCost(level + 1) / (Cultivation.perCycle(Math.max(1, level)) * place);
            days += cycles * Cultivation.daysPerCycle(Math.max(1, level));
        }
        return days / Cultivation.DAYS_PER_YEAR / (1 - EXPLORE_SHARE);
    }

    // ---- The run ----

    @Test
    void economy() throws Exception {
        double eventD = eventD();
        StringBuilder md = new StringBuilder("# Economy simulation\n\n");
        md.append(String.format(Locale.ROOT, "Explore days rolled per region and art: %d (arts: %s). The player explores %.0f%% of its days and meditates the rest. Events are worth %.2f × D(L) each on average (the stone-paying choice half the time). Coverage = stones a month ÷ what a month of meditation absorbs (30 × the absorption share × D(L)), D(L) = 2 × 1.2^(L−1) at the realm's middle layer.%n%n",
                DAYS, ARTS, EXPLORE_SHARE * 100, eventD));
        md.append("## Explore income per explore day (× D(L))\n\n| Realm | Regions | Fights | Gather | Events | Total | Fights lost |\n|---|---|---|---|---|---|---|\n");
        double[] perDay = new double[7];
        for (int realm = 1; realm <= 6; realm++) {
            int level = 10 * realm - 5;
            double D = Encounters.stonesPerDay(level);
            List<String> names = new ArrayList<>();
            Day sum = new Day();
            int n = 0;
            for (RegionCatalog.Region region : REGIONS.regions()) {
                if (region.tier() != realm || region.fights().isEmpty() || region.levelRange() == null) continue;
                int at = Math.max(region.levelRange().lo(), Math.min(region.levelRange().hi(), level));
                Day d = exploreDay(region, at, eventD, 1000L * realm + n);
                double scale = D / Encounters.stonesPerDay(at);
                sum.fights += d.fights * scale;
                sum.gather += d.gather * scale;
                sum.events += d.events * scale;
                sum.fightsPlayed += d.fightsPlayed;
                sum.fightsLost += d.fightsLost;
                names.add(region.id());
                n++;
            }
            if (n == 0) continue;
            perDay[realm] = sum.total() / n / D;
            md.append(String.format(Locale.ROOT, "| %d | %s | %.2f | %.2f | %.2f | **%.2f** | %.0f%% |%n", realm, String.join(", ", names),
                    sum.fights / n / D, sum.gather / n / D, sum.events / n / D, perDay[realm],
                    100.0 * sum.fightsLost / Math.max(1, sum.fightsPlayed)));
        }

        md.append("\n## Coverage by realm\n\n| Realm | Layer | D(L) | Absorbed a month | Solo (explore only) | + joined sect's stipend (rank) | + abode (best vein, Gathering Array) | Founded: Minor | Middling | Great | Pill Hall share (Minor) | Years in realm: wild / abode |\n|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (int realm = 1; realm <= 6; realm++) {
            int level = 10 * realm - 5;
            double D = Encounters.stonesPerDay(level);
            double absorbed = 30 * Cultivation.stonesPerDay(level);
            double explore = perDay[realm] * D * 30 * EXPLORE_SHARE;
            double stipend = stipendMonth(realm, level);
            double abode = abodeMonth(realm);
            String minor = "–", middling = "–", great = "–", share = "–";
            if (realm >= 4) {
                final int tierR = realm;
                RegionCatalog.Region seat = REGIONS.regions().stream().filter(r -> r.tier() == tierR && !r.gather().isEmpty()).findFirst()
                        .orElse(REGIONS.regions().stream().filter(r -> r.tier() == tierR).findFirst().orElseThrow());
                double[] mi = sectMonth(seat, realm, OwnSects.Grade.MINOR, 4, 1, 0, 0, level + 3);
                double[] md2 = sectMonth(seat, realm, OwnSects.Grade.MIDDLING, 8, 3, 1, 0, level + 3);
                double[] gr = sectMonth(seat, realm, OwnSects.Grade.GREAT, 25, 8, 4, 2, level + 3);
                minor = String.format(Locale.ROOT, "%.2f (%,.0f)", (explore + mi[0]) / absorbed, mi[0]);
                middling = String.format(Locale.ROOT, "%.2f (%,.0f)", (explore + md2[0]) / absorbed, md2[0]);
                great = String.format(Locale.ROOT, "%.2f (%,.0f)", (explore + gr[0]) / absorbed, gr[0]);
                share = String.format(Locale.ROOT, "%.0f%%", mi[0] <= 0 ? 0 : 100 * mi[1] / (mi[1] + mi[2]));
            }
            md.append(String.format(Locale.ROOT, "| %d | %d | %,.0f | %,.0f | %.2f | %.2f (%s) | %.2f | %s | %s | %s | %s | %.1f / %.1f |%n",
                    realm, level, D, absorbed, explore / absorbed, (explore + stipend) / absorbed, rankAt(realm),
                    (explore + abode) / absorbed, minor, middling, great, share,
                    realmYears(realm, 1), realmYears(realm, realm <= 1 ? 2 : realm <= 3 ? 2.5 : 3)));
        }
        md.append("\n## A fully maxed Great sect at a seat of its own realm\n\n| Tier | Seat | Income a month | Stipends a month | Profit a month | Profit over stipends |\n|---|---|---|---|---|---|\n");
        for (int tier = 4; tier <= 6; tier++) {
            final int tt = tier;
            RegionCatalog.Region seat = REGIONS.regions().stream().filter(r -> r.tier() == tt && WORKS.hasOre(r)).findFirst()
                    .orElse(REGIONS.regions().stream().filter(r -> r.tier() == tt).findFirst().orElseThrow());
            double[] mx = maxedMonth(seat, tier);
            md.append(String.format(Locale.ROOT, "| %d | %s | %,.0f | %,.0f | %,.0f | %+.0f%% |%n", tier, seat.id(), mx[2], mx[1], mx[0], 100 * mx[0] / mx[1]));
        }
        md.append("\nTargets (29-abodes-founding-and-lords.md): solo 0.8–1.0 early, 0.7 Core Formation, 0.6 Nascent Soul, 0.5 Soul Transformation, 0.35 Ascension; with an abode about +0.4; Minor sect 1.0–1.4; Middling 1.6; Great 1.5–2.0.\n");
        Path out = Path.of("target", "xianxia-sim", "economy.md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, md.toString());
        System.out.println(md);
    }
}
