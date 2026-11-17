package com.cerouno.mythrift.games.xianxia.world.realm;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.world.event.Names;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.sect.Sects;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Secret realms (docs/games/xianxia/14-secret-realms.md), read from {@code secret_realms.json}: when they open, who may
 * enter, and the run through their zones. A zone is {@link #STEPS} steps; each step offers 2–3 nodes rolled from the
 * zone's pool. Rival parties move on by a share of a node a day; the first to the heart takes the inheritance. Pure
 * rules; the service plays the fights and saves.
 */
public final class SecretRealms {

    /** Steps per zone: each is one node picked from those offered. */
    public static final int STEPS = 3;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Zone(String name, List<Integer> levels, List<String> fights, List<String> treasure, List<String> trials) {
        public int lo() {
            return levels.get(0);
        }

        public int hi() {
            return levels.get(1);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Boss(String template, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Inheritance(String text, Map<String, Integer> manuals, Map<String, Integer> items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    /**
     * @param sect       only its members may enter (null: anyone with a token)
     * @param insightArt the art an insight stele teaches (its next volume, up to {@code insightMax})
     * @param outside    where it throws you out to ("the lake shore")
     * @param enterText  the line on entering; {@code closeText} the line when its time runs out
     */
    public record Realm(String id, String name, String region, String token, int firstYear, int cycleYears, int openDays,
                        int realmCap, List<String> rivalSects, List<Zone> zones, Boss boss, Inheritance inheritance,
                        String sect, String insightArt, Integer insightMax, String outside, String enterText, String closeText) {
        public String insightArtOr() {
            return insightArt == null ? "water" : insightArt;
        }

        public int insightMaxOr() {
            return insightMax == null ? 3 : insightMax;
        }

        public String outsideOr() {
            return outside == null ? "the world outside" : outside;
        }
        /** The steps of the whole realm; the last one is the boss. */
        public int length() {
            return zones.size() * STEPS;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Realm> realms) {
    }

    /** One opening: the n-th since the first, the day it opens and the day it closes (not included). */
    public record Opening(int index, int startDay, int endDay) {
    }

    // ---- The run, kept in the world's state ----

    public enum NodeType { FIGHT, TREASURE, TRIAL, RIVAL, REST, EXIT, BOSS }

    public enum Attitude { FRIENDLY, NEUTRAL, HOSTILE }

    /** A node on offer: what it is, and what it holds (a template, a treasure key, a trial, a rival's index). */
    public static class Node {
        public NodeType type;
        public String detail;
        public boolean guarded;
        public int count;
        public String label;
        public String about;

        public Node() {
        }
    }

    public static class Rival {
        public String name;
        public String sect;
        public String sectName;
        public int size;
        public double progress;
        public double speed;
        public Attitude attitude;
        public boolean beaten;
        /** Met already (a friendly party shares once). */
        public boolean met;
        public boolean holdsInheritance;
        /** A rival of yours who came in too (15-npcs.md, Rivals), by NPC id; null for a sect's party. */
        public Integer npcId;

        public Rival() {
        }
    }

    public static class Run {
        public String id;
        public int opening;
        public int enteredDay;
        public int closesDay;
        public int zone;
        public int step;
        public List<Node> offered = new ArrayList<>();
        /** What was found inside (key → count), half of which is lost when thrown out by a defeat. */
        public Map<String, Integer> found = new LinkedHashMap<>();
        public List<Rival> rivals = new ArrayList<>();
        /** The rival who reached the heart first and holds the inheritance, or null. */
        public String takenBy;
        public boolean bossBeaten;
        /** The share of HP the next fight starts without; a rest node clears it. */
        public double hurt;
        /** The node whose fight is open. */
        public Node pending;

        public Run() {
        }

        public int position() {
            return zone * STEPS + step;
        }
    }

    private final Map<String, Realm> realms = new LinkedHashMap<>();

    private SecretRealms(File file, ItemCatalog items, Bestiary bestiary) {
        for (Realm realm : file.realms()) {
            if (items.find(realm.token()) == null) throw new IllegalArgumentException(realm.id() + ": unknown token " + realm.token());
            bestiary.template(realm.boss().template());
            for (Zone zone : realm.zones()) {
                for (String t : zone.fights()) bestiary.template(t);
                for (String key : zone.treasure()) items.item(key);
            }
            for (String key : realm.inheritance().items().keySet()) items.item(key);
            realms.put(realm.id(), realm);
        }
    }

    public static SecretRealms load(ItemCatalog items, Bestiary bestiary) {
        return new SecretRealms(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "secret_realms.json", new TypeReference<File>() {
        }), items, bestiary);
    }

    public Realm realm(String id) {
        Realm realm = realms.get(id);
        if (realm == null) throw new IllegalArgumentException("Unknown secret realm " + id);
        return realm;
    }

    /** The secret realm whose entrance is in a region, or null. */
    public Realm inRegion(String region) {
        return realms.values().stream().filter(r -> r.region().equals(region)).findFirst().orElse(null);
    }

    public List<Realm> all() {
        return List.copyOf(realms.values());
    }

    // ---- The schedule ----

    /** The opening going on now, or null. */
    public static Opening current(Realm realm, int day) {
        int year = day / Cultivation.DAYS_PER_YEAR;
        if (year < realm.firstYear()) return null;
        int index = (year - realm.firstYear()) / realm.cycleYears();
        int start = (realm.firstYear() + index * realm.cycleYears()) * Cultivation.DAYS_PER_YEAR;
        return day < start + realm.openDays() ? new Opening(index, start, start + realm.openDays()) : null;
    }

    /** The opening going on now, or the next one. */
    public static Opening next(Realm realm, int day) {
        Opening now = current(realm, day);
        if (now != null) return now;
        int year = day / Cultivation.DAYS_PER_YEAR;
        int index = year < realm.firstYear() ? 0 : (year - realm.firstYear()) / realm.cycleYears() + 1;
        int start = (realm.firstYear() + index * realm.cycleYears()) * Cultivation.DAYS_PER_YEAR;
        return new Opening(index, start, start + realm.openDays());
    }

    /** The flag that marks an opening as entered (once per opening, for the world). */
    public static String enteredFlag(Realm realm, int opening) {
        return "realm." + realm.id() + "." + opening;
    }

    /** Why the character can't enter now, or null when they can. */
    public static String whyNotEnter(Realm realm, CharacterSheet sheet, Map<String, Boolean> flags, int day) {
        if (!realm.region().equals(sheet.region)) return "its gate is at " + realm.region();
        Opening now = current(realm, day);
        if (now == null) return "it's sealed until " + com.cerouno.mythrift.games.xianxia.world.narrate.PlainText.date(next(realm, day).startDay());
        if (Boolean.TRUE.equals(flags.get(enteredFlag(realm, now.index())))) return "you've already been inside this opening";
        if (Realms.realm(sheet.qi()) > realm.realmCap() || Realms.realm(sheet.body()) > realm.realmCap()) {
            return "the seal keeps out anyone past realm " + realm.realmCap();
        }
        if (realm.sect() != null && !realm.sect().equals(sheet.sect)) return "only disciples of its sect may enter";
        if (sheet.itemCount(realm.token()) <= 0) return "you need a token to pass the gate";
        if (sheet.injuredOn(day) && sheet.injury.blocksBreakthrough()) return "heal your injury first";
        return null;
    }

    /** Enters: uses the token, rolls the rival parties and the first nodes. */
    public static Run enter(Realm realm, CharacterSheet sheet, Map<String, Boolean> flags, int day, Rng rng, Sects sects,
                            Names names) {
        Opening now = current(realm, day);
        sheet.addItem(realm.token(), -1);
        flags.put(enteredFlag(realm, now.index()), true);
        Run run = new Run();
        run.id = realm.id();
        run.opening = now.index();
        run.enteredDay = day;
        run.closesDay = now.endDay();
        List<String> pool = new ArrayList<>(realm.rivalSects());
        int parties = 3 + rng.nextInt(4);
        for (int i = 0; i < parties && !pool.isEmpty(); i++) {
            String sect = pool.remove(rng.nextInt(pool.size()));
            Rival rival = new Rival();
            rival.sect = sect;
            rival.sectName = sects.sect(sect).name();
            rival.name = names.name(rng.nextInt(2) == 0 ? "male" : "female", rng);
            rival.size = 1 + rng.nextInt(3);
            // They entered when it opened: a head start of the days already gone
            rival.speed = 0.55 + rng.nextInt(40) / 100.0;
            rival.progress = Math.min(realm.length() - 2, (day - now.startDay()) * rival.speed);
            rival.attitude = attitude(sheet, sect);
            run.rivals.add(rival);
        }
        offer(run, realm, sheet, rng);
        return run;
    }

    /** How a party from a sect meets you (14-secret-realms.md, Rivals). */
    public static Attitude attitude(CharacterSheet sheet, String sect) {
        if (sect.equals(sheet.sect)) return Attitude.FRIENDLY;
        int standing = sheet.standing.getOrDefault(sect, 0);
        boolean demonic = sect.equals("blood_river_sect");
        if (standing < 0) return Attitude.HOSTILE;
        if (demonic && sheet.karma >= 0) return Attitude.HOSTILE;
        if (!demonic && sheet.karma <= -20) return Attitude.HOSTILE;
        if (standing >= 10) return Attitude.FRIENDLY;
        return Attitude.NEUTRAL;
    }

    /** Rolls the nodes on offer at the run's step: the boss at the end, an exit at each zone's last step. */
    public static void offer(Run run, Realm realm, CharacterSheet sheet, Rng rng) {
        run.offered = new ArrayList<>();
        Zone zone = realm.zones().get(run.zone);
        if (run.position() == realm.length() - 1) {
            Rival holder = run.rivals.stream().filter(r -> r.holdsInheritance && !r.beaten).findFirst().orElse(null);
            if (holder != null) {
                run.offered.add(rivalNode(holder, run.rivals.indexOf(holder), zone, true));
            } else {
                Node boss = new Node();
                boss.type = NodeType.BOSS;
                boss.detail = realm.boss().template();
                boss.count = 1;
                boss.label = realm.boss().name();
                boss.about = "The heart of the realm, and its guardian. Beat it for the inheritance.";
                run.offered.add(boss);
            }
            run.offered.add(exit());
            return;
        }
        int count = 2 + rng.nextInt(2);
        List<NodeType> kinds = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            NodeType kind = rollKind(run, zone, rng);
            if (kind == NodeType.RIVAL && kinds.contains(NodeType.RIVAL)) kind = NodeType.FIGHT;
            kinds.add(kind);
        }
        for (NodeType kind : kinds) run.offered.add(node(kind, run, zone, rng));
        if (run.step == STEPS - 1) run.offered.add(exit());
    }

    private static NodeType rollKind(Run run, Zone zone, Rng rng) {
        boolean rivalNear = nearRival(run) != null;
        int roll = rng.nextInt(100);
        if (roll < 32) return NodeType.FIGHT;
        if (roll < 60) return NodeType.TREASURE;
        if (roll < 76) return zone.trials().isEmpty() ? NodeType.TREASURE : NodeType.TRIAL;
        if (roll < 90) return rivalNear ? NodeType.RIVAL : NodeType.FIGHT;
        return NodeType.REST;
    }

    /** A party within two nodes of you that you haven't beaten or met, or null. */
    public static Rival nearRival(Run run) {
        for (Rival r : run.rivals) {
            if (!r.beaten && !r.met && !r.holdsInheritance && Math.abs(r.progress - run.position()) <= 2) return r;
        }
        return null;
    }

    private static Node node(NodeType kind, Run run, Zone zone, Rng rng) {
        Node node = new Node();
        node.type = kind;
        String levels = com.cerouno.mythrift.games.xianxia.common.Realms.stageRange(zone.lo(), zone.hi());
        switch (kind) {
            case FIGHT -> {
                node.detail = rng.pick(zone.fights());
                node.count = 1 + rng.nextInt(2);
                node.label = "Guardians";
                node.about = (node.count == 1 ? "One guardian" : "Two guardians") + " of the " + zone.name() + ", " + levels + ".";
            }
            case TREASURE -> {
                node.detail = rng.pick(zone.treasure());
                node.guarded = rng.nextInt(100) < 40;
                if (node.guarded) {
                    node.count = 1;
                    node.label = "A guarded treasure";
                    node.about = "Something glints behind a guardian (" + levels + ").";
                } else {
                    node.label = "A treasure";
                    node.about = "Something glints in a side chamber. Rivals ahead may have emptied it.";
                }
            }
            case TRIAL -> {
                node.detail = rng.pick(zone.trials());
                node.label = switch (node.detail) {
                    case "HEART" -> "Heart trial";
                    case "INSIGHT" -> "Insight stele";
                    case "BODY" -> "Body trial";
                    default -> "Sword trial";
                };
                node.about = switch (node.detail) {
                    case "HEART" -> "An illusion of your past. A Dao Heart check: pass for Dao Heart, fail for a heart demon.";
                    case "INSIGHT" -> "A stele carved with an old master's insight. A Comprehension check: a manual volume or cultivation.";
                    case "BODY" -> "A crushing current. A Physique check: Body cultivation, or a Light injury.";
                    default -> "The projection of an old swordsman. A duel for a Sword manual volume.";
                };
            }
            case RIVAL -> {
                Rival r = nearRival(run);
                return rivalNode(r, run.rivals.indexOf(r), zone, false);
            }
            case REST -> {
                node.label = "A quiet chamber";
                node.about = "Rest 2 days: the next fight starts at full strength. Injuries don't heal here.";
            }
            default -> {
                return exit();
            }
        }
        return node;
    }

    private static Node rivalNode(Rival r, int index, Zone zone, boolean holder) {
        Node node = new Node();
        node.type = NodeType.RIVAL;
        node.detail = String.valueOf(index);
        node.count = r.size;
        node.label = r.name + " of the " + r.sectName;
        String party = r.size == 1 ? "alone" : "with a party of " + r.size;
        node.about = holder
                ? r.name + " got to the throne first and holds the inheritance, " + party + ". Take it from them"
                + (r.attitude == Attitude.FRIENDLY ? " in a duel." : ", in a death fight.")
                : switch (r.attitude) {
            case FRIENDLY -> r.name + ", " + party + ", is friendly: trade what you know and share a find.";
            case NEUTRAL -> r.name + ", " + party + ", will duel you for a treasure (not to the death).";
            case HOSTILE -> r.name + ", " + party + ", is hostile: an ambush, a death fight.";
        };
        return node;
    }

    private static Node exit() {
        Node node = new Node();
        node.type = NodeType.EXIT;
        node.label = "The zone's exit";
        node.about = "Leave the realm with everything you found.";
        return node;
    }

    /** Rival parties move on by their speed for the days that passed; the first to the heart takes the inheritance. */
    public static String advanceRivals(Run run, Realm realm, int days) {
        String took = null;
        for (Rival r : run.rivals) {
            if (r.beaten) continue;
            r.progress = Math.min(realm.length(), r.progress + days * r.speed);
            if (r.progress >= realm.length() && run.takenBy == null && !run.bossBeaten) {
                run.takenBy = r.name;
                r.holdsInheritance = true;
                took = r.name + " of the " + r.sectName + " has reached the throne first. The inheritance is theirs, for now.";
            }
        }
        return took;
    }

    /** The parties that are ahead of you: each makes an unguarded treasure likelier to be gone. */
    public static int rivalsAhead(Run run) {
        return (int) run.rivals.stream().filter(r -> !r.beaten && r.progress > run.position()).count();
    }

    /** Moves on one step; returns false when the run has gone past the heart. */
    public static boolean step(Run run, Realm realm) {
        run.step++;
        if (run.step >= STEPS) {
            run.step = 0;
            run.zone++;
        }
        return run.position() < realm.length();
    }

    /** Adds a find to the pack and to what was found inside. */
    public static void find(Run run, CharacterSheet sheet, String key, int count) {
        sheet.addItem(key, count);
        run.found.merge(key, count, Integer::sum);
    }

    /** Thrown out by a defeat: half of what was found inside (rounded down, at random) is lost. Returns what was lost. */
    public static Map<String, Integer> loseHalf(Run run, CharacterSheet sheet, Rng rng) {
        List<String> units = new ArrayList<>();
        run.found.forEach((key, n) -> {
            if (sheet.bound.contains(key)) return;
            for (int i = 0; i < Math.min(n, sheet.itemCount(key)); i++) units.add(key);
        });
        Map<String, Integer> lost = new LinkedHashMap<>();
        for (int i = 0; i < units.size() / 2; i++) {
            String key = units.remove(rng.nextInt(units.size()));
            sheet.addItem(key, -1);
            lost.merge(key, 1, Integer::sum);
        }
        return lost;
    }
}
