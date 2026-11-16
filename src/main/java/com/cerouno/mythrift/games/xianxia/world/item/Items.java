package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Grade;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.ItemDef;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Kind;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Prices, using items outside fights, and what gear adds (docs/games/xianxia/09-items-and-equipment.md,
 * 17-economy.md, 06-progression.md "Pills and impurities"). Pure rules over the sheet; the caller saves.
 */
public final class Items {

    public static final String WEAPON = "weapon";
    public static final String ARMOUR = "armour";
    /** Share of a shop's price paid when selling to it. */
    public static final double SELL_SHARE = 0.4;

    private final ItemCatalog catalog;
    private final double[] refAttack = new double[7];
    private final double[] refPhysDef = new double[7];
    private final double[] refSpellDef = new double[7];

    /**
     * Gear's reference values per tier: a High-grade weapon adds about 12% to the attack of a typical cultivator at
     * the middle layer of its tier, High armour about 12% to their defense (09-items-and-equipment.md, What gear gives).
     * The typical cultivator is the average of a Qi Refiner focused on Essence and a Body Refiner focused on Physique at
     * that layer: players specialise, and an even focus made gear worth about 2% (the playtest of milestone 8).
     */
    public Items(ItemCatalog catalog, Content content) {
        this.catalog = catalog;
        for (int tier = 1; tier <= 6; tier++) {
            int layer = 10 * tier - 5;
            double attack = 0;
            double phys = 0;
            double spell = 0;
            for (String root : List.of(Realms.QI, Realms.BODY)) {
                Map<com.cerouno.mythrift.games.xianxia.battle.model.Stat, Integer> focus = Map.of(root.equals(Realms.QI)
                        ? com.cerouno.mythrift.games.xianxia.battle.model.Stat.ESSENCE : com.cerouno.mythrift.games.xianxia.battle.model.Stat.PHYSIQUE, 1);
                Profile p = ProfileCalculator.compute(new Build("typical", null, Map.of(root, layer), Map.of(), focus, List.of()), content);
                attack += p.attack().values().stream().mapToInt(Integer::intValue).max().orElse(0) / 2.0;
                phys += p.physDef() / 2.0;
                spell += p.spellDef() / 2.0;
            }
            refAttack[tier] = 0.12 * attack;
            refPhysDef[tier] = 0.12 * phys;
            refSpellDef[tier] = 0.12 * spell;
        }
    }

    public ItemCatalog catalog() {
        return catalog;
    }

    // ---- Prices (17-economy.md) ----

    /** D(tier): an item's tier priced at the middle layer of its realm, 10 × tier − 5. */
    public static double tierD(int tier) {
        return Encounters.stonesPerDay(10 * tier - 5);
    }

    /** A shop's price in Low stones for an item of a grade, or 0 when it's not for sale. A manual is its next volume. */
    public long price(ItemDef def, Grade grade, int volume) {
        double d = tierD(def.tierOrOne());
        double g = grade.priceFactor();
        double price = switch (def.kind()) {
            case CULT_PILL -> def.values().get(grade.ordinal()) * d * 1.5;
            case BREAKTHROUGH -> 20 * d * g;
            case HEAL_PILL, CLEANSE_PILL -> 2 * d * g;
            case FIGHT_ITEM, MATERIAL -> (def.price() == null ? 1 : def.price()) * d * g;
            case WEAPON, FOCUS, ARMOUR -> 30 * d * g;
            case MANUAL -> 50 * tierD(Math.max(1, volume));
            // A job book (10-crafting.md): 20 days of income at its tier
            case BOOK -> 20 * d;
            case TOOL, FLAG -> (def.price() == null ? 10 : def.price()) * d * g;
            // A key item sells only when it has a price (a recipe scroll); otherwise it is not for sale
            case KEY -> def.price() == null ? 0 : def.price() * d;
        };
        return Math.max(def.kind() == Kind.KEY ? 0 : 1, Math.round(price));
    }

    /** What a shop pays for one: 40% of its price; a key item its own flat price, or 0 when it can't be sold. */
    public long sellPrice(String key) {
        ItemDef def = catalog.find(key);
        if (def == null) return 0;
        if (def.kind() == Kind.KEY) return def.sell() == null ? 0 : def.sell();
        if (def.kind() == Kind.MANUAL) return 0;
        if (def.kind() == Kind.BOOK) return Math.max(1, Math.round(price(def, Grade.LOW, 1) * SELL_SHARE));
        return Math.max(1, Math.round(price(def, ItemCatalog.gradeOf(key), 1) * SELL_SHARE));
    }

    // ---- Using items outside fights ----

    /** What using an item did: its scene text and the calendar days it took. */
    public record Used(String text, int days) {
    }

    public Used use(CharacterSheet sheet, String key, int day, Rng rng) {
        if (sheet.itemCount(key) <= 0) throw new IllegalStateException("You don't have that.");
        ItemDef def = catalog.item(key);
        Grade grade = ItemCatalog.gradeOf(key);
        String name = PlainText.itemName(key);
        return switch (def.kind()) {
            case CULT_PILL -> usePill(sheet, key, def, grade, name, day, rng);
            case HEAL_PILL -> {
                if (!sheet.injuredOn(day)) throw new IllegalStateException("You're not injured.");
                double share = def.values().get(grade.ordinal()) / 100.0;
                int left = sheet.injuryUntil - day;
                int cut = Math.max(1, (int) Math.round(left * share));
                sheet.injuryUntil -= cut;
                sheet.addItem(key, -1);
                Cultivation.heal(sheet, day);
                yield new Used("You swallow the " + name + ". The injury eases: " + PlainText.span(cut) + " sooner.", 0);
            }
            case CLEANSE_PILL -> {
                if (sheet.impurities <= 0) throw new IllegalStateException("There are no impurities to purge.");
                int purge = (int) Math.round(def.values().get(grade.ordinal()));
                int before = sheet.impurities;
                sheet.impurities = Math.max(0, sheet.impurities - purge);
                sheet.addItem(key, -1);
                yield new Used("The " + name + " burns through you. " + (before - sheet.impurities) + " impurities purged.", 0);
            }
            case BREAKTHROUGH -> throw new IllegalStateException("It's used by a breakthrough, not on its own.");
            case FIGHT_ITEM -> throw new IllegalStateException("It's for fights: use it from the Items row during one.");
            case WEAPON, FOCUS, ARMOUR -> throw new IllegalStateException("Equip it instead.");
            case TOOL -> throw new IllegalStateException("It is used when you craft, from the Craft tab.");
            case BOOK -> {
                String job = def.branch();
                int before = Jobs.level(sheet, job);
                int gained = Jobs.read(sheet, job, def.tierOrOne());
                if (gained <= 0) {
                    throw new IllegalStateException("There's nothing left in it for you: a tier " + def.tierOrOne() + " book teaches "
                            + Jobs.label(job) + " up to Lv " + Jobs.topLevel(def.tierOrOne()) + ".");
                }
                sheet.addItem(key, -1);
                int after = Jobs.level(sheet, job);
                yield new Used("You read the " + name + " through, twice. " + Jobs.label(job) + " +" + gained + " XP"
                        + (after > before ? ": " + Jobs.label(job) + " rises to Lv " + after + "." : "."), 2);
            }
            case FLAG -> {
                int days = (int) Math.round(def.values().get(grade.ordinal()));
                sheet.addItem(key, -1);
                if (def.id().equals("concealment_flags")) {
                    sheet.concealUntil = Math.max(sheet.concealUntil, day) + days;
                    yield new Used("You plant the " + name + " in a ring and step inside. For " + PlainText.span(days)
                            + " nothing that hunts will find you while you search.", 0);
                }
                sheet.gatherUntil = Math.max(sheet.gatherUntil, day) + days;
                yield new Used("You set the " + name + " around your seat. The Qi thickens: meditation away from a sect goes ×1.2 for "
                        + PlainText.span(days) + ".", 0);
            }
            default -> throw new IllegalStateException("It can't be used.");
        };
    }

    /**
     * A cultivation pill: its cycles go straight to its root, no calendar time (a bath takes its day). The same pill
     * gives half as much each time it's used again on the same layer, and half as much per tier below your realm; each adds
     * impurities, doubled for a pill one tier above your realm; two tiers above also risks Qi deviation, a Heavy injury 30%
     * of the time.
     */
    private Used usePill(CharacterSheet sheet, String key, ItemDef def, Grade grade, String name, int day, Rng rng) {
        String root = "BODY".equals(def.root()) ? Realms.BODY : Realms.QI;
        if (sheet.level(root) <= 0) throw new IllegalStateException("Your " + PlainText.rootName(root) + " hasn't begun.");
        if (Cultivation.speed(sheet, root) <= 0) throw new IllegalStateException("Without a spirit root it does nothing.");
        String tolerance = def.id() + ":" + root + ":" + sheet.level(root);
        int before = sheet.pillUses.getOrDefault(tolerance, 0);
        int realm = Math.max(1, Realms.realm(sheet.level(root)));
        int above = def.tierOrOne() - realm;
        // Half as much for each tier the pill is below your realm: weak pills stop helping strong cultivators
        // (tuned by the progression simulation, 26-pacing.md).
        double falloff = above < 0 ? Math.pow(0.5, -above) : 1;
        double cycles = def.values().get(grade.ordinal()) / Math.pow(2, before) * falloff;
        int impurities = (def.impurities() == null ? 0 : def.impurities().get(grade.ordinal())) * (above >= 1 ? 2 : 1);
        // A pill you made yourself leaves 1 impurity less (10-crafting.md, Crafted against loot)
        boolean own = Math.min(sheet.made.getOrDefault(key, 0), sheet.itemCount(key)) > 0;
        if (own) {
            sheet.made.merge(key, -1, Integer::sum);
            impurities = Math.max(0, impurities - 1);
        }
        sheet.addItem(key, -1);
        sheet.pillUses.merge(tolerance, 1, Integer::sum);
        Cultivation.Gain gain = Cultivation.gain(sheet, root, cycles);
        sheet.impurities += impurities;
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "You take the %s: %.1f cycles of %s at once.", name, cycles,
                PlainText.rootName(root)));
        if (before > 0) text.append(" Your body has grown used to it.");
        if (above < 0) text.append(" It's a weak pill for your realm.");
        if (gain.toLevel() > gain.fromLevel()) {
            text.append(" ").append(PlainText.realmName(root, gain.toLevel())).append(", layer ").append((gain.toLevel() - 1) % 10 + 1).append(".");
        }
        if (impurities > 0) text.append(" +").append(impurities).append(" impurities.");
        if (above >= 2 && rng.chance(0.3)) {
            Injury injury = Cultivation.injure(sheet, Injury.HEAVY, day);
            text.append(" The pill is too strong: Qi deviation. A ").append(injury.label()).append(" injury.");
        }
        return new Used(text.toString(), def.days() == null ? 0 : def.days());
    }

    // ---- Gear (09-items-and-equipment.md) ----

    public static String slotOf(ItemDef def) {
        return switch (def.kind()) {
            case WEAPON, FOCUS -> WEAPON;
            case ARMOUR -> ARMOUR;
            default -> null;
        };
    }

    /** Equips a carried weapon, focus or armour, putting back what was in its slot. Gear above your realm can't be wielded. */
    public String equip(CharacterSheet sheet, String key) {
        return equip(sheet, key, null);
    }

    /**
     * A new life comes with its origin's weapon in hand, not in the pack (the hunter's bow): the basic attack strikes
     * with the weapon equipped (05-combat.md, Basic attack). Returns the weapon equipped, or null.
     */
    public String equipStartingWeapon(CharacterSheet sheet) {
        if (sheet.equipped.containsKey(WEAPON)) return null;
        for (String key : List.copyOf(sheet.items.keySet())) {
            ItemDef def = catalog.find(key);
            if (def == null || def.kind() != Kind.WEAPON || sheet.itemCount(key) <= 0) continue;
            equip(sheet, key, null);
            return key;
        }
        return null;
    }

    /** As above ({@code wanted} is ignored: one weapon and one armour, 09-items-and-equipment.md v0.2). */
    public String equip(CharacterSheet sheet, String key, String wanted) {
        if (sheet.itemCount(key) <= 0) throw new IllegalStateException("You don't have that.");
        ItemDef def = catalog.item(key);
        String slot = slotOf(def);
        if (slot == null) throw new IllegalStateException("That can't be equipped.");
        if (def.tierOrOne() > Math.max(1, sheet.highestRealm())) {
            throw new IllegalStateException("A tier " + def.tierOrOne() + " item needs realm " + def.tierOrOne() + " to wield.");
        }
        String old = sheet.equipped.get(slot);
        sheet.addItem(key, -1);
        if (old != null) sheet.addItem(old, 1);
        sheet.equipped.put(slot, key);
        return old;
    }

    /** The weapon (or focus) worn, as the fight reads it (battle5.Gear); null with bare hands. */
    public com.cerouno.mythrift.games.xianxia.battle5.Gear.Weapon weaponOf(CharacterSheet sheet) {
        String key = sheet.equipped.get(WEAPON);
        ItemDef def = key == null ? null : catalog.find(key);
        if (def == null || def.weapon() == null) return null;
        return new com.cerouno.mythrift.games.xianxia.battle5.Gear.Weapon(
                com.cerouno.mythrift.games.xianxia.battle5.Gear.WeaponType.valueOf(def.weapon()), def.tierOrOne(),
                com.cerouno.mythrift.games.xianxia.battle5.Gear.Grade.valueOf(ItemCatalog.gradeOf(key).name()));
    }

    /** The armour worn, as the fight reads it: HEAVY (plate), LIGHT (vest) or ROBE; null without armour. */
    public com.cerouno.mythrift.games.xianxia.battle5.Gear.Armour armourOf(CharacterSheet sheet) {
        String key = sheet.equipped.get(ARMOUR);
        ItemDef def = key == null ? null : catalog.find(key);
        if (def == null || def.armour() == null) return null;
        return new com.cerouno.mythrift.games.xianxia.battle5.Gear.Armour(
                com.cerouno.mythrift.games.xianxia.battle5.Gear.ArmourType.valueOf(def.armour()), def.tierOrOne(),
                com.cerouno.mythrift.games.xianxia.battle5.Gear.Grade.valueOf(ItemCatalog.gradeOf(key).name()));
    }

    /** The fight numbers on the v0.5 stats: attributes and the gear worn (Gear.profile). */
    public com.cerouno.mythrift.games.xianxia.battle5.Profile profile(CharacterSheet sheet, boolean injured) {
        return com.cerouno.mythrift.games.xianxia.world.life.Cultivation.profile(sheet, injured, weaponOf(sheet), armourOf(sheet));
    }

    public String unequip(CharacterSheet sheet, String slot) {
        String old = sheet.equipped.get(slot);
        if (old == null) throw new IllegalStateException("Nothing is equipped there.");
        if (sheet.itemCount(old) <= 0 && sheet.stacksCarried() >= sheet.carryLimit()) {
            throw new IllegalStateException("Your pack is full: there's no room to put it away.");
        }
        sheet.equipped.remove(slot);
        sheet.addItem(old, 1);
        return old;
    }

    /** What the equipped gear adds: flat attack per attack type and defense, at its tier's reference value × grade. */
    /** The weapon a fighter strikes with when it isn't using a technique: its kind ("Sword") and the attack it uses. */
    public record Weapon(String name, AttackType attack) {
    }

    /**
     * The equipped weapon as a basic attack sees it (05-combat.md, Basic attack), or null for bare hands. Its kind is
     * the last word of its id (green_steel_sword: Sword; wolf_hide_wraps: Fist); it strikes with Sword Qi if it adds
     * Sword Qi, Impact if it adds Impact, else Physical. A focus isn't a weapon.
     */
    public Weapon weapon(Map<String, String> equipped) {
        for (String key : equipped.values()) {
            ItemDef def = catalog.find(key);
            if (def == null || def.kind() != Kind.WEAPON) continue;
            String id = def.id();
            String last = id.substring(id.lastIndexOf('_') + 1);
            String name = switch (last) {
                case "wraps" -> "Fist";
                case "blade" -> id.endsWith("ring_blade") ? "Ring-blade" : "Blade";
                default -> Character.toUpperCase(last.charAt(0)) + last.substring(1);
            };
            List<AttackType> adds = def.adds() == null ? List.of() : def.adds();
            AttackType attack = adds.contains(AttackType.SWORD_QI) ? AttackType.SWORD_QI
                    : adds.contains(AttackType.IMPACT) ? AttackType.IMPACT : AttackType.PHYSICAL;
            return new Weapon(name, attack);
        }
        return null;
    }

    public record GearBonus(Map<AttackType, Integer> attack, int physDef, int spellDef) {
        public static final GearBonus NONE = new GearBonus(Map.of(), 0, 0);
    }

    public GearBonus gear(Map<String, String> equipped) {
        Map<AttackType, Integer> attack = new EnumMap<>(AttackType.class);
        int phys = 0;
        int spell = 0;
        for (String key : equipped.values()) {
            ItemDef def = catalog.find(key);
            if (def == null) continue;
            int tier = Math.min(6, def.tierOrOne());
            double share = ItemCatalog.gradeOf(key).gearShare();
            if (def.adds() != null) {
                for (AttackType type : def.adds()) attack.merge(type, (int) Math.round(refAttack[tier] * share), Integer::sum);
            }
            if (def.kind() == Kind.ARMOUR) {
                phys += (int) Math.round(refPhysDef[tier] * share * (def.physical() == null ? 0 : def.physical()));
                spell += (int) Math.round(refSpellDef[tier] * share * (def.spell() == null ? 0 : def.spell()));
                if (def.impact() != null && def.impact() > 0) {
                    attack.merge(AttackType.IMPACT, (int) Math.round(refAttack[tier] * share * def.impact()), Integer::sum);
                }
            }
        }
        return new GearBonus(attack, phys, spell);
    }

    // ---- Gear bonuses (09-items-and-equipment.md, What gear gives) ----

    /** A bonus's size by grade: Low +3%, Mid +4%, High +5%, Peak +6%. */
    private static final double[] BONUS = {0.03, 0.04, 0.05, 0.06};

    /**
     * A gear bonus: what it is, in a line, the passive the old fight code reads, and (v0.5) its id and size for the
     * battle5 fights (stage 4 of 30-engine-switch.md): art_damage (with {@code art}), damage, crit, initiative, dodge,
     * max_hp, phys_armour, spell_armour, or &lt;status&gt;_resistance.
     */
    public record Bonus(String text, com.cerouno.mythrift.games.xianxia.battle.content.Passive passive, String id, double value, String art) {
        public Bonus(String text, com.cerouno.mythrift.games.xianxia.battle.content.Passive passive) {
            this(text, passive, null, 0, null);
        }
    }

    private static com.cerouno.mythrift.games.xianxia.battle.content.Passive passive(
            com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind kind, double value, String branch,
            com.cerouno.mythrift.games.xianxia.battle.content.StatusType status) {
        return new com.cerouno.mythrift.games.xianxia.battle.content.Passive(kind, value, branch, status, null, null, null,
                false, false, 0, null);
    }

    /**
     * The bonuses of a piece of gear: one set by its type (a sword: Sword damage; a robe: Max HP), sized by its grade;
     * Peak adds a second. Fixed rather than rolled, so the same item always stacks and trades the same (decided
     * 2026-11-14; rolled bonuses wait for items that are carried one by one).
     */
    public List<Bonus> bonuses(String key) {
        ItemDef def = catalog.find(key);
        List<String> pool = def == null ? List.of() : bonusPool(def);
        if (pool.isEmpty()) return List.of();
        Grade grade = ItemCatalog.gradeOf(key);
        double v = BONUS[grade.ordinal()];
        // The rolled bonus (key~bonus) comes first; the rest of the pool fills the other slots in order
        List<String> order = new ArrayList<>();
        String rolled = ItemCatalog.bonusOf(key);
        if (rolled != null && pool.contains(rolled)) order.add(rolled);
        for (String b : pool) if (!order.contains(b)) order.add(b);
        int count = 1 + (grade == Grade.PEAK ? 1 : 0);
        String art = artOf(def);
        List<Bonus> out = new ArrayList<>();
        for (String id : order.subList(0, Math.min(count, order.size()))) {
            Bonus b = bonus(id, v, art);
            out.add(new Bonus(b.text(), b.passive(), id, v, "art_damage".equals(id) ? art : null));
        }
        return out;
    }

    /** The three bonuses a piece can have, by its type (09-items-and-equipment.md, 24-item-catalog.md, Accessories). */
    public List<String> bonusPool(ItemDef def) {
        if (def.kind() != Kind.WEAPON && def.kind() != Kind.FOCUS && def.kind() != Kind.ARMOUR) {
            return List.of();
        }
        String type = def.id().substring(def.id().lastIndexOf('_') + 1);
        if (artOf(def) != null) return List.of("art_damage", "crit", "initiative");
        return switch (type) {
            case "shield" -> List.of("phys_armour", "max_hp", "stun_resistance");
            case "blade" -> List.of("crit", "damage", "initiative");
            case "orb" -> List.of("damage", "spell_armour", "max_hp");
            case "fan" -> List.of("dodge", "initiative", "damage");
            case "bell" -> List.of("stun_resistance", "max_hp", "paralyze_resistance");
            case "robe" -> List.of("spell_armour", "max_hp", "burn_resistance");
            case "vest" -> List.of("dodge", "max_hp", "phys_armour");
            case "plate" -> List.of("phys_armour", "max_hp", "knockdown_resistance");
            default -> List.of("max_hp", "bleed_resistance", "burn_resistance");
        };
    }

    private static String artOf(ItemDef def) {
        String type = def.id().substring(def.id().lastIndexOf('_') + 1);
        return switch (type) {
            case "sword" -> "sword";
            case "saber" -> "saber";
            case "spear" -> "spear";
            case "wraps" -> "fist";
            // Needles are the dagger of Shadow Arts; staff and bow wait for their arts (30-engine-switch.md)
            case "needles" -> "shadow";
            default -> null;
        };
    }

    private static Bonus bonus(String id, double v, String art) {
        var K = com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.DAMAGE;
        int pct = (int) Math.round(v * 100);
        int small = (int) Math.max(1, Math.round(v * 67));
        return switch (id) {
            case "art_damage" -> new Bonus("+" + pct + "% " + PlainText.label(art) + " damage", passive(K, v, art, null));
            case "damage" -> new Bonus("+" + Math.round(v * 80) + "% damage", passive(K, v * 0.8, null, null));
            case "crit" -> new Bonus("+" + small + "% crit", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.CRIT, v * 0.67, null, null));
            case "initiative" -> new Bonus("+" + pct + "% initiative", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.INITIATIVE, v, null, null));
            // Armour bonuses: the old fight code has no two armours, so it reads them as max HP until stage 4
            case "phys_armour" -> new Bonus("+" + pct * 2 + "% physical armour", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.MAX_HP_PCT, v / 2, null, null));
            case "spell_armour" -> new Bonus("+" + pct * 2 + "% spell armour", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.MAX_HP_PCT, v / 2, null, null));
            case "dodge" -> new Bonus("+" + small + "% dodge", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.DODGE, v * 0.67, null, null));
            case "max_hp" -> new Bonus("+" + pct + "% max HP", passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.MAX_HP_PCT, v, null, null));
            default -> {
                String status = id.substring(0, id.indexOf('_')).toUpperCase(Locale.ROOT);
                if (status.equals("SEAL")) status = "SEALED";
                yield new Bonus("+" + pct * 2 + "% " + PlainText.label(status.toLowerCase(Locale.ROOT)) + " resistance",
                        passive(com.cerouno.mythrift.games.xianxia.battle.content.Passive.Kind.RESIST, v * 2, null,
                                com.cerouno.mythrift.games.xianxia.battle.content.StatusType.valueOf(status)));
            }
        };
    }

    /** A random bonus from a piece's pool, for loot. */
    public String rollBonus(ItemDef def, com.cerouno.mythrift.games.xianxia.battle.engine.Rng rng) {
        List<String> pool = bonusPool(def);
        return pool.isEmpty() ? null : pool.get(rng.nextInt(pool.size()));
    }

    /**
     * "Own creation" (10-crafting.md): the base value of the best self-made item you carry, added to Craft attack. A
     * piece of its tier and grade, as a weapon of that tier and grade would add.
     */
    public int ownCreation(CharacterSheet sheet) {
        int best = 0;
        for (var e : sheet.made.entrySet()) {
            if (e.getValue() <= 0 || sheet.itemCount(e.getKey()) <= 0 && !sheet.equipped.containsValue(e.getKey())) continue;
            ItemDef def = catalog.find(e.getKey());
            if (def == null) continue;
            int tier = Math.max(1, Math.min(6, def.tierOrOne()));
            best = Math.max(best, (int) Math.round(refAttack[tier] * ItemCatalog.gradeOf(e.getKey()).gearShare()));
        }
        return best;
    }

    /** Every bonus of the gear worn, as passives for a fight. */
    public List<com.cerouno.mythrift.games.xianxia.battle.content.Passive> gearPassives(Map<String, String> equipped) {
        List<com.cerouno.mythrift.games.xianxia.battle.content.Passive> out = new ArrayList<>();
        for (String key : equipped.values()) for (Bonus b : bonuses(key)) out.add(b.passive());
        return out;
    }

    private String bonusLine(ItemDef def, Grade grade) {
        return bonusLine(def.id() + "@" + grade.name());
    }

    /** The bonuses of a carried key, as " · +5% crit, +5% max HP". */
    public String bonusLine(String key) {
        List<Bonus> b = bonuses(key);
        return b.isEmpty() ? "" : " · " + String.join(", ", b.stream().map(Bonus::text).toList());
    }

    /** What a fight item does on the v0.5 rules (LiveFights.item), in a line; "For fights" when it has no v0.5 effect. */
    private String fightItemLine(ItemDef def, Grade grade) {
        var it = com.cerouno.mythrift.games.xianxia.world.explore.LiveFights.item(def.id() + "@" + grade.name(), def.id(),
                def.name(), def.tierOrOne(), grade.ordinal());
        String line = com.cerouno.mythrift.games.xianxia.world.explore.LiveFights.describe(it);
        return line == null ? "For fights" : line + " · 1 AP in a fight";
    }

    /** One line about a carried key (an item and its grade), or null when it isn't in the catalog. */
    public String describeKey(String key) {
        ItemDef def = catalog.find(key);
        return def == null ? null : describe(def, ItemCatalog.gradeOf(key));
    }

    /** One line about an item for a shop or the inventory. */
    public String describe(ItemDef def, Grade grade) {
        int g = grade.ordinal();
        return switch (def.kind()) {
            case CULT_PILL -> String.format(Locale.ROOT, "%s: %.0f cycles at once, +%d impurities", "BODY".equals(def.root()) ? "Body Refining" : "Qi Refining",
                    def.values().get(g), def.impurities().get(g));
            case BREAKTHROUGH -> "For the breakthrough out of realm " + def.tierOrOne() + " (" + ("BODY".equals(def.root()) ? "Body" : "Qi") + " Refining)";
            case HEAL_PILL -> String.format(Locale.ROOT, "Heals an injury %.0f%% faster", def.values().get(g));
            case CLEANSE_PILL -> String.format(Locale.ROOT, "Purges %.0f impurities", def.values().get(g));
            case FIGHT_ITEM -> def.id().equals("escape_talisman") ? "Saves you once from a lost death fight, by itself"
                    : fightItemLine(def, grade);
            case WEAPON, FOCUS -> {
                // The v0.5 weapon (battle5.Gear): its type, the attack it adds, its piercing
                if (def.weapon() == null) yield "Tier " + def.tierOrOne() + bonusLine(def, grade);
                var w = new com.cerouno.mythrift.games.xianxia.battle5.Gear.Weapon(
                        com.cerouno.mythrift.games.xianxia.battle5.Gear.WeaponType.valueOf(def.weapon()), def.tierOrOne(),
                        com.cerouno.mythrift.games.xianxia.battle5.Gear.Grade.valueOf(grade.name()));
                long atk = Math.round(w.attack() * w.type().attackMult);
                yield PlainText.label(w.type().name()) + ": +" + atk + (w.type().focus ? " spell" : " physical") + " attack"
                        + (w.type().pierce > 0 ? ", pierces " + Math.round(100 * w.type().pierce) + "%" : "")
                        + " · tier " + def.tierOrOne() + bonusLine(def, grade);
            }
            case ARMOUR -> {
                // The v0.5 armour: its total split between physical and spell armour by its type
                if (def.armour() == null) yield "Tier " + def.tierOrOne() + bonusLine(def, grade);
                var a = new com.cerouno.mythrift.games.xianxia.battle5.Gear.Armour(
                        com.cerouno.mythrift.games.xianxia.battle5.Gear.ArmourType.valueOf(def.armour()), def.tierOrOne(),
                        com.cerouno.mythrift.games.xianxia.battle5.Gear.Grade.valueOf(grade.name()));
                long phys = Math.round(a.total() * a.type().physShare);
                long spell = Math.round(a.total() * (1 - a.type().physShare));
                yield PlainText.label(a.type().name()) + ": +" + phys + " physical, +" + spell + " spell armour · tier "
                        + def.tierOrOne() + bonusLine(def, grade);
            }
            case MATERIAL -> "A tier " + def.tierOrOne() + " material";
            case TOOL -> "A tool for " + PlainText.label(def.branch()) + ": +" + new int[]{0, 5, 10, 20}[g] + " to the quality of what you craft";
            case MANUAL -> "Volume 1: learn " + PlainText.label(def.branch()) + " and raise it to Lv 10. Later volumes come from sects and events";
            case FLAG -> def.id().equals("concealment_flags") ? "Use: no fights find you while exploring for " + Math.round(def.values().get(grade.ordinal())) + " days" : "Use: meditation away from a sect ×1.2 for " + Math.round(def.values().get(grade.ordinal())) + " days";
            case BOOK -> "Read: +" + Jobs.bookXp(def.tierOrOne()) + " " + Jobs.label(def.branch()) + " XP, up to " + Jobs.label(def.branch()) + " Lv "
                    + Jobs.topLevel(def.tierOrOne());
            case KEY -> "";
        };
    }
}
