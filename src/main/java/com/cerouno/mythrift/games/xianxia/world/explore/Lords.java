package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle5.MonsterKit;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Region Lords (docs/games/xianxia/29-abodes-founding-and-lords.md, section 5), read from {@code lords.json}: the strongest
 * power holding each region. Until this life beats it, a region is <b>contested</b>: travel, exploring, fights and
 * gathering go on, but its town services, its veins and its roads to higher tiers are closed, and the lord's men stop
 * you now and then (a toll or a patrol). Pure rules; the service checks the free regions and plays the fights.
 */
public final class Lords {

    /** A lord's kind: a sect's appointed warden (a sanctioned duel unless the sect is demonic), a great beast, a person, an undead. */
    public enum Kind { WARDEN, BEAST, PERSON, UNDEAD }

    /** The chance each day in a contested region that the lord's men stop you. */
    public static final double STOP_CHANCE = 0.10;
    /** A toll: 2 × D(tier). */
    public static final double TOLL_D = 2;
    /** Shops in a region whose lord this life beat: −10%. */
    public static final double DISCOUNT = 0.10;
    /** Standing with the warden's sect: +10 for a sanctioned duel won, −20 for beating a demonic sect's warden. */
    public static final int SANCTIONED_STANDING = 10, DEMONIC_STANDING = -20;
    /** A founder's sect gains this much reputation when its founder beats a lord. */
    public static final int REPUTATION = 10;

    /**
     * A lord. {@code art} (a person, an undead cultivator or a beast with an art) or {@code family} (a beast or undead
     * on its monster family); the same for its 2 followers. {@code adjust}: levels added to the set piece's party level
     * (the sweep's tuning, 0 by default); {@code edge}: levels the lord alone stands above rule (b), never past the party's realm (a great
     * beast or an undead lord on a monster family is weaker than a cultivator of its level; the sweep tunes it);
     * {@code followerEdge}: the same for its followers (for a lord already at its realm's top). {@code drop}: the slot its signature treasure fills (WEAPON, FOCUS, ARMOUR).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Lord(String region, String name, Kind kind, String sect, boolean demonic, boolean deathFight, String art,
                       String family, String follower, String followerArt, String followerFamily, int adjust, int edge, int followerEdge, String drop,
                       String line) {

        /** A sanctioned duel: a righteous sect's warden, fought by the sect's leave. */
        public boolean sanctioned() {
            return kind == Kind.WARDEN && !demonic;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<Lord> lords) {
    }

    private final Map<String, Lord> byRegion = new LinkedHashMap<>();

    private Lords(File file) {
        for (Lord l : file.lords()) byRegion.put(l.region(), l);
    }

    public static Lords load() {
        return new Lords(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(),
                "lords.json", new TypeReference<File>() {
                }));
    }

    /** The lords of the written map, by region. */
    public Map<String, Lord> all() {
        return byRegion;
    }

    /**
     * The region's lord: the written one, or for a discovered region one from the engine's skeleton (a warden of its
     * controlling sect on the sect's first art, else a great beast); null for Stonebrook Valley (no lord).
     */
    public Lord of(RegionCatalog.Region region, String sectName, String sectArt, boolean demonicSect) {
        if (region == null || FREE_REGION.equals(region.id())) return null;
        Lord written = byRegion.get(region.id());
        if (written != null) return written;
        if (region.levelRange() == null) return null;
        if (sectArt != null) {
            String art = ArtCatalog.shared().isArt(sectArt) ? sectArt : ArtCatalog.nearest(sectArt);
            return new Lord(region.id(), "The Warden of " + region.name() + (sectName == null ? "" : " for the " + sectName), Kind.WARDEN,
                    region.controller(), demonicSect, false, art, null, "warden's disciple", art, null, 0, 0, 0, "WEAPON",
                    "The sect that holds " + region.name() + " keeps a warden on its roads.");
        }
        return new Lord(region.id(), "The Old Beast of " + region.name(), Kind.BEAST, null, false, false, null, "BRUTE",
                "young beast", null, "PACK", 0, 0, 0, "ARMOUR", "Something old and hungry rules " + region.name() + ".");
    }

    /** The region with no lord at all (the first region: no sect cares about it). */
    public static final String FREE_REGION = "stonebrook_valley";

    // ---- The fight ----

    /** The level the lord stands at: rule (b) for a party at the region's natural level, held inside that party's realm. */
    public static int lordLevel(Lord lord, int top) {
        int party = partyLevel(lord, top);
        int realmTop = Realms.realm(Math.max(1, party - Encounters.FOLLOWERS_BELOW)) * 10;
        int edge = Integer.getInteger("xianxia.lordEdge." + lord.region(), lord.edge());
        return Math.max(1, Math.min(Math.min(60, realmTop), party + Encounters.BOSS_ABOVE + edge));
    }

    /** The party's natural level against this lord: the region's top − 3 (Encounters.lordPartyLevel), plus the lord's adjust. */
    public static int partyLevel(Lord lord, int top) {
        return Math.max(1, Encounters.lordPartyLevel(top) + lord.adjust());
    }

    /** Its followers' level: the party's natural level − 2 (the region's top − 5). */
    public static int followerLevel(Lord lord, int top) {
        int edge = Integer.getInteger("xianxia.followerEdge." + lord.region(), lord.followerEdge());
        return Math.max(1, Math.min(lordLevel(lord, top), partyLevel(lord, top) - Encounters.FOLLOWERS_BELOW + edge));
    }

    public static LiveFights.Spec lordSpec(Lord lord, int level) {
        if (lord.art() != null) return LiveFights.person(lord.name(), lord.art(), level, level);
        return LiveFights.monster(lord.name(), MonsterKit.Family.valueOf(lord.family()), level);
    }

    public static LiveFights.Spec followerSpec(Lord lord, int level, String label) {
        if (lord.followerArt() != null) return LiveFights.person(label, lord.followerArt(), level, level);
        return LiveFights.monster(label, MonsterKit.Family.valueOf(lord.followerFamily() == null ? "BRUTE" : lord.followerFamily()), level);
    }

    /** The lord's set piece (CHALLENGE_LORD): the lord at the region's top with 2 followers at top − 5. */
    public static OpenFight challenge(Lord lord, RegionCatalog.Region region, long seed, int day) {
        int top = top(region);
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = region.id();
        fight.startedDay = day;
        fight.elite = true;
        fight.boss = true;
        fight.lordRegion = region.id();
        fight.deathFight = lord.deathFight();
        int level = lordLevel(lord, top);
        fight.enemies.add(new OpenFight.Enemy("lord:" + region.id(), kind(lord), level, null, lordSpec(lord, level)));
        int fl = followerLevel(lord, top);
        for (int i = 0; i < 2; i++) {
            String label = cap(lord.follower()) + " " + (char) ('A' + i);
            fight.enemies.add(new OpenFight.Enemy("lord_follower:" + region.id(), followerKind(lord), fl, null, followerSpec(lord, fl, label)));
        }
        fight.label = lord.name() + " and 2 " + plural(lord.follower());
        return fight;
    }

    /** A patrol of the lord's men in a contested region: 2 followers, a normal fight. */
    public static OpenFight patrol(Lord lord, RegionCatalog.Region region, long seed, int day) {
        int top = top(region);
        OpenFight fight = new OpenFight();
        fight.seed = seed;
        fight.region = region.id();
        fight.startedDay = day;
        fight.patrol = true;
        int fl = followerLevel(lord, top);
        for (int i = 0; i < 2; i++) {
            String label = cap(lord.follower()) + " " + (char) ('A' + i);
            fight.enemies.add(new OpenFight.Enemy("lord_follower:" + region.id(), followerKind(lord), fl, null, followerSpec(lord, fl, label)));
        }
        fight.label = cap(plural(lord.follower())) + " of " + lord.name();
        return fight;
    }

    /** The toll the lord's men ask in a region of this tier. */
    public static long toll(int tier) {
        return Math.max(1, Math.round(TOLL_D * Items.tierD(Math.max(1, tier))));
    }

    /** Whether the lord's men stop you today (one roll a day spent in a contested region). */
    public static boolean stopped(Rng rng) {
        return rng.chance(STOP_CHANCE);
    }

    /** Whether they stop you at least once in a stretch of {@code days} days (meditating, resting). */
    public static boolean stoppedIn(int days, Rng rng) {
        if (days <= 0) return false;
        return rng.chance(1 - Math.pow(1 - STOP_CHANCE, Math.min(days, 60)));
    }

    /** The region's top level (its range's top, or a level from its tier). */
    public static int top(RegionCatalog.Region region) {
        RegionCatalog.LevelRange range = region.levelRange();
        return range != null ? range.hi() : Math.min(60, 10 * region.tier() - 2);
    }

    private static Bestiary.Kind kind(Lord lord) {
        return switch (lord.kind()) {
            case BEAST -> Bestiary.Kind.BEAST;
            case UNDEAD -> Bestiary.Kind.UNDEAD;
            default -> Bestiary.Kind.PERSON;
        };
    }

    private static Bestiary.Kind followerKind(Lord lord) {
        if (lord.followerArt() != null) return lord.kind() == Kind.UNDEAD ? Bestiary.Kind.UNDEAD : Bestiary.Kind.PERSON;
        return "UNDEAD".equals(lord.followerFamily()) || "LIGHTNING".equals(lord.followerFamily()) ? Bestiary.Kind.UNDEAD : Bestiary.Kind.BEAST;
    }

    static String cap(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String plural(String s) {
        if (s == null) return "followers";
        if (s.endsWith("s")) return s;
        if (s.endsWith("y")) return s.substring(0, s.length() - 1) + "ies";
        return s + "s";
    }

    /** Whether this life has beaten the region's lord (cleared at death: the sheet is the life's). */
    public static boolean down(CharacterSheet sheet, String regionId) {
        return sheet.lordsDown.contains(regionId);
    }
}
