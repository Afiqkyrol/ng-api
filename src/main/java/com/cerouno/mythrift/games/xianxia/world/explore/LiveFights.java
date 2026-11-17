package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.battle5.Attr;
import com.cerouno.mythrift.games.xianxia.battle5.Build;
import com.cerouno.mythrift.games.xianxia.battle5.DamageType;
import com.cerouno.mythrift.games.xianxia.battle5.FightItem;
import com.cerouno.mythrift.games.xianxia.battle5.Fighter;
import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.battle5.Kit;
import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;
import com.cerouno.mythrift.games.xianxia.battle5.MonsterKit;
import com.cerouno.mythrift.games.xianxia.battle5.MultiKit;
import com.cerouno.mythrift.games.xianxia.battle5.Profile;
import com.cerouno.mythrift.games.xianxia.battle5.Sim5;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The live game's fights on battle5 (30-engine-switch.md, stage 4): what each fighter is when a fight opens (a
 * {@link Spec}, stored in the {@link OpenFight} so every replay is the same), the fighters built from them, the enemies'
 * v0.5 builds (people on an art, beasts and undead on a monster family), and the fight items the player carries.
 */
public final class LiveFights {

    private LiveFights() {
    }

    /**
     * Layers a beast or undead fights above its level: a beast of a layer is stronger than a cultivator of it (its body is
     * its weapon), never a stat multiplier (stage 4 tuning).
     */
    public static final int MONSTER_EDGE = Integer.getInteger("xianxia.monsterEdge", 0);

    /** The planner's look-ahead in live fights. */
    public static final int BEAM = 3;

    /**
     * A fighter as it came into the fight. Exactly one of these shapes:
     * <ul>
     *   <li>the player (or anyone with placed attributes): {@code attrs}, {@code arts}, {@code loadout}, its gear;</li>
     *   <li>a person on an art: {@code art} (its simulation build at {@code level}) and {@code arts} (its art's level);</li>
     *   <li>a beast or undead: {@code family}.</li>
     * </ul>
     *
     * @param hp the share of its HP it starts with (1: full)
     */
    public record Spec(String name, int level, Map<Attr, Double> attrs, Map<String, Integer> arts, List<String> loadout,
                       Gear.Weapon weapon, Gear.Armour armour, String art, String family, double hp,
                       List<com.cerouno.mythrift.games.xianxia.common.Element> roots) {

        public Spec withHp(double share) {
            return new Spec(name, level, attrs, arts, loadout, weapon, armour, art, family, share, roots);
        }
    }

    // ---- Specs ----

    /** A person on one art at {@code artLevel}, with the simulation's build for that art at {@code level}. */
    public static Spec person(String name, String art, int level, int artLevel) {
        String a = ArtCatalog.shared().isArt(art) ? art : ArtCatalog.nearest(art);
        // A cultivator's roots, rolled from who it is (SpiritRoots.rollFor): about half favour its art
        return new Spec(name, Math.max(1, level), null, Map.of(a, Math.max(1, Math.min(60, artLevel))), List.of(), null, null, a, null, 1,
                com.cerouno.mythrift.games.xianxia.world.life.SpiritRoots.rollFor(name, a));
    }

    /** A beast or undead of a family. */
    public static Spec monster(String name, MonsterKit.Family family, int level) {
        return new Spec(name, Math.max(1, level), null, null, null, null, null, null, family.name(), 1, List.of());
    }

    /** An enemy from a bestiary template: a monster family for its beasts and undead, else a person on the nearest new art. */
    public static Spec enemy(Bestiary.Template t, int level, boolean alpha, String label, Rng rng) {
        String branch = t.branches().size() == 1 ? t.branches().getFirst() : rng.pick(t.branches());
        // A tribulation's bolts are heaven's lightning, not cultivators on Thunder
        if ("tribulation_lightning".equals(t.id())) return monster(label, MonsterKit.Family.LIGHTNING, level);
        if ("monster".equals(branch)) return monster(label, family(t), level);
        int artLevel = alpha || "FULL".equals(t.depth()) ? level : Math.max(1, level / 2);
        return person(label, branch, level, artLevel);
    }

    /** A beast or undead template's family (MonsterKit): by what it is. */
    public static MonsterKit.Family family(Bestiary.Template t) {
        String id = t.id();
        if (t.kind() == Bestiary.Kind.UNDEAD) return MonsterKit.Family.UNDEAD;
        if (id.contains("wolf") || id.contains("monkey") || id.contains("hound") || id.contains("jackal")) return MonsterKit.Family.PACK;
        if (id.contains("snake") || id.contains("spider") || id.contains("scorpion") || id.contains("serpent") || id.contains("toad")) {
            return MonsterKit.Family.VENOMOUS;
        }
        if (id.contains("bat") || id.contains("crane") || id.contains("eagle") || id.contains("hawk") || id.contains("crow")) {
            return MonsterKit.Family.FLYER;
        }
        return MonsterKit.Family.BRUTE;
    }

    /** A monster family's build: attribute weights, root, armour and natural weapon. */
    static Build monsterBuild(String name, MonsterKit.Family f, int level) {
        return switch (f) {
            case PACK -> new Build(name, "pack", level, false, Build.split(Attr.STRENGTH, 35, Attr.AGILITY, 20, Attr.VITALITY, 25,
                    Attr.PHYSIQUE, 10, Attr.COMPREHENSION, 10), "LIGHT", "BLADE", 1);
            case BRUTE -> new Build(name, "brute", level, false, Build.split(Attr.VITALITY, 35, Attr.STRENGTH, 30, Attr.PHYSIQUE, 25,
                    Attr.AGILITY, 5, Attr.COMPREHENSION, 5), "HEAVY", "BLADE", 1);
            case VENOMOUS -> new Build(name, "venomous", level, true, Build.split(Attr.ESSENCE, 35, Attr.AGILITY, 20, Attr.VITALITY, 25,
                    Attr.DIVINE_SENSE, 10, Attr.COMPREHENSION, 10), "LIGHT", "FOCUS", 1);
            case FLYER -> new Build(name, "flyer", level, false, Build.split(Attr.STRENGTH, 30, Attr.AGILITY, 30, Attr.VITALITY, 20,
                    Attr.COMPREHENSION, 10, Attr.PHYSIQUE, 10), "LIGHT", "BLADE", 1);
            case UNDEAD -> new Build(name, "undead", level, true, Build.split(Attr.VITALITY, 30, Attr.ESSENCE, 30, Attr.DIVINE_SENSE, 25,
                    Attr.PHYSIQUE, 15), "HEAVY", "FOCUS", 1);
            case LIGHTNING -> new Build(name, "lightning", level, true, Build.split(Attr.ESSENCE, 45, Attr.VITALITY, Double.parseDouble(System.getProperty("xianxia.boltVit", "5")), Attr.DIVINE_SENSE, 25,
                    Attr.COMPREHENSION, 20), "LIGHT", "FOCUS", 1);
        };
    }

    /**
     * The player as they come into a fight: attributes on {@code day} (an injury lowers them), every art within its root
     * cap, the loadout (empty: every skill learned) and the gear worn (null: bare hands, no armour).
     */
    public static Spec player(com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet sheet, int day, List<String> loadout,
                              Gear.Weapon weapon, Gear.Armour armour) {
        Map<Attr, Double> attrs = com.cerouno.mythrift.games.xianxia.world.life.Cultivation.stats(sheet, day).fight();
        Map<String, Integer> levels = new LinkedHashMap<>();
        for (ArtCatalog.ArtDef art : ArtCatalog.shared().all()) {
            int level = Math.min(sheet.level(art.id()), com.cerouno.mythrift.games.xianxia.world.life.Cultivation.branchCap(sheet, art));
            if (level > 0) levels.put(art.id(), level);
        }
        return new Spec(sheet.name, Encounters.playerLevel(sheet), attrs, levels, loadout == null ? List.of() : loadout, weapon, armour,
                null, null, 1, sheet.spiritRoots);
    }

    /** Plays an open fight to its end with the planner on both sides (tests, sweeps); the player set from {@code player}. */
    public static LiveFight.State autoPlay(OpenFight fight, Spec player) {
        fight.player = player;
        return LiveFight.play(setup(fight, Map.of()), List.of(), true);
    }

    // ---- Fighters ----

    /** The fighter a spec describes, on a side. */
    public static Fighter fighter(Spec s, int side) {
        Fighter f = new Fighter();
        f.name = s.name();
        f.side = side;
        f.level = s.level();
        Profile p;
        if (s.family() != null) {
            MonsterKit.Family fam = MonsterKit.Family.valueOf(s.family());
            f.kit = MonsterKit.of(fam);
            p = monsterBuild(s.name(), fam, Math.min(60, s.level() + MONSTER_EDGE)).profile();
        } else {
            List<Kit> kits = new ArrayList<>();
            Map<String, Integer> arts = new LinkedHashMap<>();
            if (s.arts() != null) {
                s.arts().forEach((a, lv) -> {
                    if (lv != null && lv > 0) {
                        kits.add(Sim5.kit(a));
                        arts.put(a, lv);
                    }
                });
            }
            if (kits.isEmpty()) {
                // No art yet (a fresh life): no technique at all, only the plain Strike every fighter has (and Guard,
                // items). The kit is a placeholder at level 0, so none of its skills or passives apply.
                kits.add(Sim5.kit("fist"));
                arts.put("fist", 0);
            }
            List<String> loadout = s.loadout() == null ? List.of() : s.loadout().stream().filter(k -> {
                int c = k.indexOf(':');
                return c < 0 || arts.containsKey(k.substring(0, c));
            }).limit(MultiKit.LOADOUT).toList();
            f.kit = new MultiKit(kits, loadout);
            f.arts = arts;
            // Spirit roots: an art they favour hits harder, and Wood takes healing better
            f.artBonus = com.cerouno.mythrift.games.xianxia.world.life.SpiritRoots.bonuses(s.roots(), arts.keySet());
            f.healTaken = com.cerouno.mythrift.games.xianxia.world.life.SpiritRoots.healTaken(s.roots());
            p = s.attrs() != null ? Gear.profile(s.attrs(), s.level(), s.weapon(), s.armour()) : Sim5.build(s.art(), s.level(), 1).profile();
        }
        f.p = p;
        f.maxHp = p.maxHp();
        f.maxPa = f.pa = p.maxPa();
        f.maxSa = f.sa = p.maxSa();
        f.hp = Math.max(1, f.maxHp * (s.hp() > 0 ? Math.min(1, s.hp()) : 1));
        return f;
    }

    /**
     * The fight as battle5 plays it: the player (fighter 0), its companions, then the enemies; the fight items the player
     * carries; no fleeing in death fights.
     */
    public static LiveFight.Setup setup(OpenFight fight, Map<String, FightItem> items) {
        List<Fighter> fs = new ArrayList<>();
        Fighter me = fighter(fight.player, 0);
        me.pack.putAll(fight.pack);
        fs.add(me);
        for (OpenFight.Companion c : fight.companions) {
            Fighter cf = fighter(c.spec(), 0);
            // Its stance leans the planner (FOLLOW, PROTECT, SUPPORT, FREE), standing by the player (fighter 0)
            cf.stance = c.stance() == null ? null : c.stance().toUpperCase(java.util.Locale.ROOT);
            cf.leaderId = 0;
            cf.guardian = c.guardian();
            fs.add(cf);
        }
        // A group that couldn't be set far enough below a low-level player starts with part of its HP
        double share = fight.enemyHp > 0 && fight.enemyHp < 1 ? fight.enemyHp : 1;
        for (OpenFight.Enemy e : fight.enemies) fs.add(fighter(share < 1 ? e.spec().withHp(share) : e.spec(), 1));
        // Warned of an ambush: your side moves first in the first round
        if (fight.warned) for (Fighter f : fs) if (f.side == 0) f.actFirst = true;
        return new LiveFight.Setup(fs, 0, fight.seed, BEAM, !fight.deathFight, items);
    }

    // ---- Fight items ----

    /** The attack a talisman's spell has: twice a mid-level Qi cultivator's spell attack at the item's tier. */
    static double talismanPower(int tier) {
        return 2 * Sim5.build("mage", Math.max(1, 10 * tier - 5), 1).profile().spellAtk();
    }

    /**
     * What a carried item does in a fight, or null when it does nothing there on the v0.5 rules. {@code grade} 0–3
     * (Low–Peak) scales it ×1, ×1.5, ×2, ×2.5.
     */
    public static FightItem item(String key, String id, String name, int tier, int grade) {
        double s = 1 + 0.5 * grade;
        double power = talismanPower(tier) * s;
        return switch (id) {
            case "blood_recovery_pill" -> FightItem.pill(key, name, 0.15 * s, 0);
            case "qi_restoring_pill" -> FightItem.pill(key, name, 0, 0.2 * s);
            case "iron_skin_pill" -> FightItem.pill(key, name, 0, 0.3 * s);
            case "earth_shield_talisman" -> FightItem.pill(key, name, 0, 0.15 * s);
            case "fireball_talisman" -> FightItem.talisman(key, name, 1.5 * power, DamageType.FIRE, false, "burn", 1.0);
            case "water_talisman" -> FightItem.talisman(key, name, power, DamageType.WATER, false, "wet", 1.0);
            case "minor_killing_array" -> FightItem.talisman(key, name, 0.6 * power, DamageType.SPELL, true, "slow", 1.0);
            // 24-item-catalog.md: 3 rounds of +15 / 20 / 25 / 35% damage dealt by grade, at the price of 15% more taken
            case "berserk_pill" -> FightItem.rage(key, name, 3, new double[]{0.15, 0.20, 0.25, 0.35}[Math.max(0, Math.min(3, grade))], 0.15);
            case "antidote_pill" -> FightItem.antidote(key, name);
            // +50% to the next flee (grade adds 10% a step)
            case "divine_wind_talisman" -> FightItem.flight(key, name, 0.5 + 0.1 * grade);
            default -> null;
        };
    }

    /** What a fight item does, in a line for the player; null for none. */
    public static String describe(com.cerouno.mythrift.games.xianxia.battle5.FightItem it) {
        if (it == null) return null;
        List<String> parts = new java.util.ArrayList<>();
        if (it.heal() > 0) parts.add("heals " + Math.round(100 * it.heal()) + "% of max HP");
        if (it.armour() > 0) parts.add("restores " + Math.round(100 * it.armour()) + "% of both armours");
        if (it.damage() > 0) {
            parts.add(Math.round(it.damage()) + " " + it.type().name().toLowerCase() + " damage" + (it.area() ? " to every enemy" : ""));
        }
        if (it.status() != null) {
            parts.add((it.chance() >= 1 ? "" : Math.round(100 * it.chance()) + "% ") + it.status() + (it.area() ? " on each" : ""));
        }
        if (it.rounds() > 0) {
            parts.add(it.rounds() + " rounds of +" + Math.round(100 * it.dealtUp()) + "% damage dealt and +"
                    + Math.round(100 * it.takenUp()) + "% taken");
        }
        if (it.cleanse()) parts.add("washes out poison");
        if (it.fleeUp() > 0) parts.add("+" + Math.round(100 * it.fleeUp()) + "% to your next flee");
        if (parts.isEmpty()) return null;
        String s = String.join(", ", parts);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** A Map of attributes from the sheet's, as battle5 reads them. */
    public static Map<Attr, Double> attrs(Map<Attr, Double> in) {
        Map<Attr, Double> out = new EnumMap<>(Attr.class);
        in.forEach((k, v) -> out.put(k, v == null ? 0 : v));
        return out;
    }
}
