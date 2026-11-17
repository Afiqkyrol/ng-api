package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.world.explore.OpenFight;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Grade;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.RootGrade;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sects: ranks, contribution, the mission board and the treasury (docs/games/xianxia/11-sects-and-factions.md,
 * 27-sect-missions.md), read from {@code sects.json}. Pure rules over the sheet; the caller saves.
 */
public final class Sects {

    public enum Rank {
        SERVANT("Servant disciple", 1, 0), OUTER("Outer disciple", 1, 100), INNER("Inner disciple", 2, 500),
        CORE("Core disciple", 3, 3000), ELDER("Elder", 4, 20000);

        private final String label;
        private final int realm;
        private final int earned;

        Rank(String label, int realm, int earned) {
            this.label = label;
            this.realm = realm;
            this.earned = earned;
        }

        public String label() {
            return label;
        }

        /** The realm (in either root) a rank needs, and the contribution earned in all. */
        public int realm() {
            return realm;
        }

        public int earned() {
            return earned;
        }

        public Rank next() {
            return this == ELDER ? null : values()[ordinal() + 1];
        }

        /** The weekly stipend, in days of stone income at the disciple's level (17-economy.md, The sect stipend). */
        public double stipendDays() {
            double[] table = STIPEND_TABLE;
            return table[ordinal()];
        }
    }

    /** The weekly stipend by rank (Servant … Elder), in days of income; {@code xianxia.stipend} overrides it. */
    static final double[] STIPEND_TABLE = com.cerouno.mythrift.games.xianxia.world.life.Cultivation.doublesOf("xianxia.stipend", "0.1,0.25,0.3,0.5,1.5");

    /** Days between stipends, and the weeks a disciple away from the sect can still collect. */
    public static final int STIPEND_DAYS = 7;
    public static final int STIPEND_BANKED_WEEKS = 4;

    /** A stipend paid: how many weeks and how many stones. */
    public record Stipend(int weeks, long stones) {
    }

    /**
     * Pays the sect stipend that is due, when the disciple is at the sect (11-sects-and-factions.md). Weeks spent away
     * bank up to four; a stretch spent at the sect (meditating in its cave) is paid in full. The first call in a sect
     * starts the count. Null when nothing is paid.
     */
    public Stipend stipend(CharacterSheet sheet, int day, boolean stayedAtSect) {
        if (sheet.sect == null || sect(sheet.sect) == null) {
            sheet.stipendDay = 0;
            return null;
        }
        if (sheet.stipendDay <= 0) {
            sheet.stipendDay = day + STIPEND_DAYS;
            return null;
        }
        if (day < sheet.stipendDay || !atSect(sheet)) return null;
        int due = (day - sheet.stipendDay) / STIPEND_DAYS + 1;
        sheet.stipendDay += due * STIPEND_DAYS;
        int weeks = stayedAtSect ? due : Math.min(due, STIPEND_BANKED_WEEKS);
        double perWeek = rank(sheet).stipendDays() * com.cerouno.mythrift.games.xianxia.world.explore.Encounters.stonesPerDay(
                com.cerouno.mythrift.games.xianxia.world.explore.Encounters.playerLevel(sheet));
        long stones = Math.max(weeks, Math.round(weeks * perWeek));
        return new Stipend(weeks, stones);
    }

    public enum MissionType { HUNT, GATHER, DELIVER, GUARD }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Mission(String id, String title, MissionType type, String template, String region, String item, Grade grade,
                          Integer count, Integer days, int reward, Integer stones, int deadline, Rank rank, Integer tier) {
        public int countOrOne() {
            return count == null ? 1 : count;
        }

        public boolean hall() {
            return id.contains(HALL);
        }
    }

    /** Hall missions' ids: "<sect>.hall.<tier>.hunt". */
    public static final String HALL = ".hall.";

    /** A treasury shelf entry: a manual's volumes, or an item by its key. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Treasure(String manual, List<Integer> volumes, String item) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sect(String id, String name, String region, RootGrade rootGradeMin, double cave, List<String> teaches,
                       List<Treasure> treasury, List<Mission> missions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Sect> sects) {
    }

    /** A mission taken: when, by when, and how far along. */
    public record Active(String id, int taken, int deadline, int progress) {
        Active advance(int by) {
            return new Active(id, taken, deadline, progress + by);
        }
    }

    public static final int MAX_ACTIVE = 2;
    /** Days before a finished mission is on the board again. */
    public static final int BOARD_COOLDOWN = 30;

    private final Map<String, Sect> sects = new LinkedHashMap<>();
    private final Items items;

    private Sects(File file, Items items) {
        this.items = items;
        for (Sect sect : file.sects()) sects.put(sect.id(), sect);
        for (Sect sect : sects.values()) {
            for (Treasure t : sect.treasury()) if (t.item() != null) items.catalog().item(t.item());
        }
    }

    /** These sects with a world's own added (sects found past the map's edge, 21-ai-discovery.md). */
    public Sects with(List<Sect> extra) {
        if (extra == null || extra.isEmpty()) return this;
        List<Sect> all = new java.util.ArrayList<>(sects.values());
        all.addAll(extra);
        return new Sects(new File(all), items);
    }

    /**
     * A sect for a discovered region: it teaches 2–3 arts (from the existing ones), keeps their manuals up to the
     * region's tier + 1 and pills of its tier in its treasury, and posts a hunt, a gathering, a guard duty and a delivery.
     */
    public static Sect generate(String id, String name, String region, int tier, String fromRegion, List<String> arts,
                                String huntTemplate, String gatherItem, List<String> treasureItems) {
        List<Treasure> treasury = new java.util.ArrayList<>();
        List<Integer> volumes = new java.util.ArrayList<>();
        for (int v = 1; v <= Math.min(6, tier + 1); v++) volumes.add(v);
        for (String art : arts) treasury.add(new Treasure(art, List.copyOf(volumes), null));
        for (String item : treasureItems) treasury.add(new Treasure(null, null, item));
        int pay = 20 * tier;
        List<Mission> missions = new java.util.ArrayList<>();
        if (huntTemplate != null) missions.add(new Mission(id + ".hunt", "Clear the beasts from the sect's hills", MissionType.HUNT,
                huntTemplate, region, null, null, 5, null, pay + 20, null, 60, null, null));
        if (gatherItem != null) missions.add(new Mission(id + ".gather", "Gather for the sect's furnace", MissionType.GATHER, null, null,
                gatherItem, Grade.MID, 4, null, pay, null, 90, null, null));
        missions.add(new Mission(id + ".guard", "Keep the mountain gate", MissionType.GUARD, null, null, null, null, null, 30,
                Math.max(15, pay / 2), null, 60, null, null));
        if (fromRegion != null) missions.add(new Mission(id + ".deliver", "Carry the sect's letters to the old roads", MissionType.DELIVER,
                null, fromRegion, null, null, null, null, pay, tier, 20, null, null));
        return new Sect(id, name, region, null, 1.4 + 0.1 * tier, List.copyOf(arts), treasury, missions);
    }

    /**
     * Every sect with its hall missions added: for each of the six tiers, a hunt in a region of that tier and a gathering
     * of what such a region yields, paid by the tier. The board shows a disciple those of their own realm, so a Core
     * Formation disciple isn't sent after Grey Wolves; the written missions stay for the juniors. Chosen per sect and
     * tier, so a mission taken keeps its id after you rise. Sects that have them already are left alone.
     */
    public Sects withHalls(com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog regions) {
        List<Sect> all = new ArrayList<>();
        for (Sect s : sects.values()) {
            if (s.missions().stream().anyMatch(Mission::hall)) {
                all.add(s);
                continue;
            }
            List<Mission> missions = new ArrayList<>(s.missions());
            for (int tier = 1; tier <= 6; tier++) missions.addAll(hallMissions(s, tier, regions));
            all.add(new Sect(s.id(), s.name(), s.region(), s.rootGradeMin(), s.cave(), s.teaches(), s.treasury(), List.copyOf(missions)));
        }
        return new Sects(new File(all), items);
    }

    static final int HALL_HUNT_COUNT = 4;
    static final int HALL_GATHER_COUNT = 3;

    /** A region's normal fights that none of the sect's written hunts already asks for there. */
    private static List<com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.FightEntry> freshHunts(Sect s,
            com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.Region region) {
        return region.fights().stream().filter(f -> !f.elite()).filter(f -> s.missions().stream().noneMatch(m -> !m.hall()
                && m.type() == MissionType.HUNT && region.id().equals(m.region()) && f.template().equals(m.template()))).toList();
    }

    private List<Mission> hallMissions(Sect s, int tier, com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog regions) {
        List<com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.Region> fit = regions.regions().stream()
                .filter(r -> r.tier() == tier && r.fights() != null && r.fights().stream().anyMatch(f -> !f.elite())).toList();
        List<Mission> out = new ArrayList<>();
        if (fit.isEmpty()) return out;
        int pick = Math.floorMod((s.id() + ":" + tier).hashCode(), fit.size());
        // Not what the written board already asks for (a copy of "Whatever walks in the old mine" was on the board twice):
        // the picked region first, then the others of the tier
        com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.Region region = null;
        List<com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.FightEntry> fights = List.of();
        for (int i = 0; i < fit.size() && fights.isEmpty(); i++) {
            region = fit.get((pick + i) % fit.size());
            fights = freshHunts(s, region);
        }
        if (fights.isEmpty()) return out;
        var fight = fights.get(Math.floorMod((s.id() + ":hunt:" + tier).hashCode(), fights.size()));
        String hall = s.id() + HALL + tier;
        out.add(new Mission(hall + ".hunt", "Hall commission: " + PlainText.label(region.id()), MissionType.HUNT,
                fight.template(), region.id(), null, null, HALL_HUNT_COUNT, null, 30 * tier, null, 90, null, tier));
        if (region.gather() != null && !region.gather().isEmpty()) {
            String item = region.gather().get(Math.floorMod((s.id() + ":gather:" + tier).hashCode(), region.gather().size())).item();
            if (items.catalog().items().stream().anyMatch(i -> i.id().equals(item))) {
                out.add(new Mission(hall + ".gather", "Hall stores: " + PlainText.label(item), MissionType.GATHER, null, null,
                        item, Grade.MID, HALL_GATHER_COUNT, null, 20 * tier, null, 120, null, tier));
            }
        }
        return out;
    }

    /** A mission's tier: a hall mission's own; a written one's by its region, else the sect's (1 if unknown). */
    public int tierOf(Sect sect, Mission m, com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog regions) {
        if (m.tier() != null) return m.tier();
        String region = m.region() != null ? m.region() : sect.region();
        return region != null && regions.has(region) ? regions.region(region).tier() : 1;
    }

    public static Sects load(Items items) {
        return new Sects(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "sects.json", new TypeReference<File>() {
        }), items);
    }

    public java.util.Collection<Sect> all() {
        return java.util.Collections.unmodifiableCollection(sects.values());
    }

    public Sect sect(String id) {
        return id == null ? null : sects.get(id);
    }

    public Rank rank(CharacterSheet sheet) {
        return sheet.sectRank == null ? Rank.OUTER : Rank.valueOf(sheet.sectRank);
    }

    /** Whether the character is in their own sect's region: its cave, protector and board are here. */
    public boolean atSect(CharacterSheet sheet) {
        Sect sect = sect(sheet.sect);
        return sect != null && sect.region().equals(sheet.region);
    }

    /** Joins a sect at a rank: contribution and missions start over. */
    public static void join(CharacterSheet sheet, String sectId, Rank rank) {
        sheet.sect = sectId;
        sheet.sectRank = rank.name();
        sheet.stipendDay = 0;
        sheet.contribution = 0;
        sheet.contributionEarned = 0;
        sheet.missions.clear();
        sheet.dutyYear = 0;
        sheet.dutyStrikes = 0;
    }

    // ---- Ranks ----

    /** Why the next rank can't be had yet, or null when it can. */
    public String promotionProblem(CharacterSheet sheet) {
        Rank next = rank(sheet).next();
        if (sheet.sect == null) return "You belong to no sect.";
        if (next == null) return "There's no higher rank.";
        if (sheet.highestRealm() < next.realm()) return next.label() + " needs realm " + next.realm() + ".";
        if (sheet.contributionEarned < next.earned()) {
            return next.label() + " needs " + next.earned() + " contribution earned (you have " + sheet.contributionEarned + ").";
        }
        return null;
    }

    public Rank promote(CharacterSheet sheet) {
        String problem = promotionProblem(sheet);
        if (problem != null) throw new IllegalStateException(problem);
        Rank next = rank(sheet).next();
        sheet.sectRank = next.name();
        return next;
    }

    // ---- The treasury (27-sect-missions.md) ----

    /** One thing on the treasury's shelf: a key ({@code manual:fist:2} or an item key) and its price in contribution. */
    public record Offer(String key, String name, int price, String about, String locked) {
    }

    public List<Offer> treasury(CharacterSheet sheet) {
        Sect sect = sect(sheet.sect);
        if (sect == null) return List.of();
        int allowedTier = rank(sheet).realm() + 1;
        List<Offer> out = new ArrayList<>();
        for (Treasure t : sect.treasury()) {
            if (t.manual() != null) {
                int have = sheet.manuals.getOrDefault(t.manual(), 0);
                for (int volume : t.volumes()) {
                    if (volume != have + 1) continue;
                    int price = volume == 1 ? 0 : 100 * volume;
                    String locked = volume > allowedTier ? "Needs a higher rank" : null;
                    out.add(new Offer("manual:" + t.manual() + ":" + volume, PlainText.label(t.manual()) + " manual, volume " + volume, price,
                            volume == 1 ? "Free to a disciple" : "Lets " + PlainText.label(t.manual()) + " pass Lv " + 10 * (volume - 1), locked));
                }
            } else {
                ItemCatalog.ItemDef def = items.catalog().item(t.item());
                Grade grade = ItemCatalog.gradeOf(t.item());
                int tier = def.tierOrOne();
                int price = (int) Math.max(1, Math.round(items.price(def, grade, 1) / Items.tierD(tier) * 2 * tier));
                out.add(new Offer(t.item(), def.name() + " (" + PlainText.label(grade.name()) + ")", price, items.describe(def, grade),
                        tier > allowedTier ? "Needs a higher rank" : null));
            }
        }
        return out;
    }

    /** Buys from the treasury with contribution. Returns the scene text. */
    public String buy(CharacterSheet sheet, String key) {
        Offer offer = treasury(sheet).stream().filter(o -> o.key().equals(key)).findFirst()
                .orElseThrow(() -> new IllegalStateException("The treasury doesn't have that for you."));
        if (offer.locked() != null) throw new IllegalStateException(offer.locked() + ".");
        if (sheet.contribution < offer.price()) {
            throw new IllegalStateException("That needs " + offer.price() + " contribution; you have " + sheet.contribution + ".");
        }
        sheet.contribution -= offer.price();
        if (key.startsWith("manual:")) {
            String[] parts = key.split(":");
            sheet.manuals.put(parts[1], Integer.parseInt(parts[2]));
        } else {
            sheet.addItem(key, 1);
        }
        return "From the treasury: " + offer.name() + (offer.price() > 0 ? ", for " + offer.price() + " contribution." : ".");
    }

    // ---- The mission board ----

    public Mission mission(String sectId, String id) {
        Sect sect = sect(sectId);
        if (sect == null) return null;
        return sect.missions().stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
    }

    /** Why a mission can't be taken now, or null. */
    public String takeProblem(CharacterSheet sheet, Mission m, int day) {
        if (m.rank() != null && rank(sheet).ordinal() < m.rank().ordinal()) return "For " + m.rank().label() + "s and above.";
        if (sheet.missions.stream().anyMatch(a -> a.id().equals(m.id()))) return "You already have it.";
        if (sheet.missions.size() >= MAX_ACTIVE) return "You can hold " + MAX_ACTIVE + " missions at a time.";
        Integer done = sheet.missionDone.get(m.id());
        if (done != null && day - done < BOARD_COOLDOWN) return "Back on the board in " + (BOARD_COOLDOWN - (day - done)) + " days.";
        return null;
    }

    public String take(CharacterSheet sheet, String id, int day) {
        if (!atSect(sheet)) throw new IllegalStateException("The mission board is at your sect's gate.");
        Mission m = mission(sheet.sect, id);
        if (m == null) throw new IllegalStateException("That mission isn't on the board.");
        String problem = takeProblem(sheet, m, day);
        if (problem != null) throw new IllegalStateException(problem);
        sheet.missions.add(new Active(m.id(), day, day + m.deadline(), 0));
        return "You take the mission: " + m.title() + ". " + about(m) + " Within " + m.deadline() + " days.";
    }

    public static String about(Mission m) {
        return switch (m.type()) {
            case HUNT -> "Defeat " + m.countOrOne() + " " + (m.countOrOne() > 1 ? PlainText.plural(PlainText.label(m.template())) : PlainText.label(m.template())) + " in " + PlainText.label(m.region()) + ".";
            case GATHER -> "Bring " + m.countOrOne() + " " + PlainText.label(m.item()) + " of " + PlainText.label(m.grade().name()) + " grade or better.";
            case DELIVER -> "Carry a sealed letter to " + PlainText.label(m.region()) + ".";
            case GUARD -> "Stand guard for " + m.days() + " days.";
        };
    }

    /** A mission's reward paid: contribution, standing +1, any stones; it leaves the active list. */
    private String complete(CharacterSheet sheet, Mission m, int day) {
        sheet.missions.removeIf(a -> a.id().equals(m.id()));
        sheet.missionDone.put(m.id(), day);
        sheet.contribution += m.reward();
        sheet.contributionEarned += m.reward();
        sheet.standing.merge(sheet.sect, 1, Integer::sum);
        String stones = "";
        if (m.stones() != null && m.stones() > 0) {
            long paid = Math.round(m.stones() * Items.tierD(1));
            sheet.stones += paid;
            stones = " and " + paid + " spirit stones";
        }
        return "Mission done: " + m.title() + ". +" + m.reward() + " contribution" + stones + ".";
    }

    /** After a won fight: kills count toward hunts of that template in that region. Returns lines for finished hunts. */
    public List<String> onFightWon(CharacterSheet sheet, OpenFight fight, int day) {
        List<String> lines = new ArrayList<>();
        for (Active a : List.copyOf(sheet.missions)) {
            Mission m = mission(sheet.sect, a.id());
            if (m == null || m.type() != MissionType.HUNT || !m.region().equals(fight.region)) continue;
            int kills = (int) fight.enemies.stream().filter(e -> e.template().equals(m.template())).count();
            if (kills == 0) continue;
            Active next = a.advance(kills);
            sheet.missions.set(sheet.missions.indexOf(a), next);
            if (next.progress() >= m.countOrOne()) lines.add(complete(sheet, m, day));
        }
        return lines;
    }

    /** On reaching a region: deliveries there are done. */
    public List<String> onArrive(CharacterSheet sheet, String region, int day) {
        List<String> lines = new ArrayList<>();
        for (Active a : List.copyOf(sheet.missions)) {
            Mission m = mission(sheet.sect, a.id());
            if (m != null && m.type() == MissionType.DELIVER && m.region().equals(region)) lines.add(complete(sheet, m, day));
        }
        return lines;
    }

    /** Hands in a gathering mission's materials, best grades last kept: the lowest grades that qualify go first. */
    public String handIn(CharacterSheet sheet, String id, int day) {
        if (!atSect(sheet)) throw new IllegalStateException("Hand it in at your sect.");
        Mission m = activeMission(sheet, id);
        if (m.type() != MissionType.GATHER) throw new IllegalStateException("That mission isn't a gathering.");
        int need = m.countOrOne();
        List<String> keys = new ArrayList<>();
        for (Grade g : Grade.values()) {
            if (g.ordinal() < m.grade().ordinal()) continue;
            String key = m.item() + "@" + g.name();
            for (int i = 0; i < sheet.itemCount(key) && keys.size() < need; i++) keys.add(key);
        }
        if (keys.size() < need) throw new IllegalStateException("You have " + keys.size() + " of the " + need + " needed.");
        keys.forEach(k -> sheet.addItem(k, -1));
        return complete(sheet, m, day);
    }

    /** Guard duty: its days pass at the sect, then it's done. Returns the days and the text. */
    public record Guarded(int days, String text) {
    }

    public Guarded guard(CharacterSheet sheet, String id, int day) {
        if (!atSect(sheet)) throw new IllegalStateException("The post is at your sect.");
        Mission m = activeMission(sheet, id);
        if (m.type() != MissionType.GUARD) throw new IllegalStateException("That mission isn't guard duty.");
        return new Guarded(m.days(), "You stand your watch for " + PlainText.span(m.days()) + ". " + complete(sheet, m, day + m.days()));
    }

    private Mission activeMission(CharacterSheet sheet, String id) {
        if (sheet.missions.stream().noneMatch(a -> a.id().equals(id))) throw new IllegalStateException("You don't have that mission.");
        return mission(sheet.sect, id);
    }

    /** Missions past their deadline fail: half the reward lost from contribution, standing −2 (27-sect-missions.md). */
    public List<String> expire(CharacterSheet sheet, int day) {
        List<String> lines = new ArrayList<>();
        for (Active a : List.copyOf(sheet.missions)) {
            if (day <= a.deadline()) continue;
            Mission m = mission(sheet.sect, a.id());
            sheet.missions.remove(a);
            if (m == null) continue;
            int lost = Math.min(sheet.contribution, m.reward() / 2);
            sheet.contribution -= lost;
            sheet.standing.merge(sheet.sect, -2, Integer::sum);
            lines.add("Mission failed: " + m.title() + "." + (lost > 0 ? " −" + lost + " contribution," : "") + " Standing −2.");
        }
        return lines;
    }
}
