package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SoulWeaponDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.StartingWeaponDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.WeaponLevelDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.WeaponLevelProgressDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The 6 soul-bound starting weapons (design doc 14). Each is a multiple of a good weapon of the avatar's level, so it grows every level
 * and stays two or three times what an ordinary fighter carries. Its abilities unlock at the same character levels as the starting skills.
 */
public final class SoulWeaponCatalog {

    public static final String KATANA = "katana";
    public static final String GREATSWORD = "greatsword";
    public static final String ARCHMAGE_STAFF = "archmage_staff";
    public static final String SWORD_AND_SHIELD = "sword_and_shield";
    public static final String DEMON_BLADE = "demon_blade";
    public static final String RIFT_REVOLVER = "rift_revolver";

    public static final int ULTIMATE_MULTIPLIER = 5;
    public static final int REVOLVER_ULTIMATE_MULTIPLIER = 6;

    /** What each weapon level's base is worth against level 1's, for the level list. Damage itself comes from {@link #baseDamage}. */
    private static final double[] MULTIPLIERS = {1.0, 1.18, 1.47, 1.86, 2.35};
    /** A good ordinary weapon is a rare one: 1.4 times a common weapon of the same level. */
    private static final double GOOD_WEAPON = 1.4;
    /** The staff's own spells hit all enemies at 70% of a single bolt. Other spells cast through it deal 50% more. */
    public static final double STAFF_OTHER_SPELLS = 1.5;

    private static final List<StartingWeaponDto> WEAPONS = List.of(
            weapon(KATANA, "Katana", "DEX", "finesse",
                    "A blade of impossible sharpness, bound to your soul. It cuts through armor as if it weren't there.",
                    "Cuts through half of any armor. Your first attack in every fight always hits and crits.",
                    "Every hit makes the enemy bleed for 5% of its max HP each turn.",
                    "30% chance to dodge any enemy hit.",
                    "Your slashes reach enemies at any distance.",
                    "Any enemy left below 25% HP by your hit dies instantly."),
            weapon(GREATSWORD, "Greatsword", "STR", "heavy",
                    "A slab of soul-forged steel that makes no difference between one enemy and an army.",
                    "Every swing hits all enemies at full damage. Each kill restores 20% of your HP.",
                    "Enemies you hit have a 30% chance to lose their next attack.",
                    "Your damage rises as your HP falls, up to double.",
                    "Each hit shatters the enemy's armor for the rest of the fight.",
                    "Once per day, unleash a swing that deals 5× damage to every enemy and can't miss."),
            weapon(ARCHMAGE_STAFF, "Archmage Staff", "INT", "heavy",
                    "A staff that remembers every spell ever cast through it, and shares them with your soul.",
                    "Teaches Arcane Bolt, which grows with you. Other spells cast through it deal 50% more. Halves MP costs, and restores 20% of your MP every turn.",
                    "Teaches Arcane Lance, a spell that hits all enemies.",
                    "Your spells ignore elemental resistance.",
                    "Cast each attack spell twice in one action.",
                    "Your spells cost no MP."),
            weapon(SWORD_AND_SHIELD, "Sword and Shield", "STR", "heavy",
                    "A sword and a shield that move before you think, guarding you and everyone beside you.",
                    "Blocks 35% of enemy hits and strikes back with every block. Heals 10% of your HP every turn.",
                    "Your allies take half damage.",
                    "Status effects can't touch you.",
                    "Blocks 45% of enemy hits.",
                    "Once per day, a fatal hit leaves you at half your HP instead."),
            weapon(DEMON_BLADE, "Demon Blade", "STR", "heavy",
                    "A living blade with the highest damage of all, and it drinks from its wielder with every swing.",
                    "Each swing costs 5% of your max HP, but can't kill you. Each kill restores 30% of your HP.",
                    "Each hit heals you for 10% of the damage dealt.",
                    "Enemies you hit have a 25% chance to lose their next attack, frozen by fear.",
                    "Each swing costs only 2% of your max HP.",
                    "Once per day, unleash a free swing that deals 5× damage to one enemy and can't miss."),
            weapon(RIFT_REVOLVER, "Rift Revolver", "DEX", "ranged",
                    "A gun from your old world that fell through the rift inside you. Nothing in this world has ever seen one.",
                    "Never misses and cuts through half of any armor. Fires 6 shots, then spends one attack reloading.",
                    "Each shot ricochets into another enemy for 50% damage.",
                    "Fires 12 shots before reloading.",
                    "+30% crit chance.",
                    "Once per day, fan the hammer: all shots at once for 6× damage on one enemy, with no reload.")
    );

    private SoulWeaponCatalog() {
    }

    private static StartingWeaponDto weapon(String id, String name, String mainStat, String style, String description, String... summaries) {
        List<WeaponLevelDto> levels = IntStream.range(0, summaries.length)
                .mapToObj(i -> new WeaponLevelDto(i + 1, RulesHelper.POWER_UNLOCK_LEVELS[i], MULTIPLIERS[i], summaries[i])).toList();
        return new StartingWeaponDto(id, name, mainStat, style, description, levels);
    }

    public static List<StartingWeaponDto> all() {
        return WEAPONS;
    }

    public static Optional<StartingWeaponDto> find(String weaponId) {
        return WEAPONS.stream().filter(w -> w.weaponId().equals(weaponId)).findFirst();
    }

    public static int level(int avatarLevel) {
        return RulesHelper.skillLevel(avatarLevel);
    }

    public static double damageMultiplier(int weaponLevel) {
        return MULTIPLIERS[RulesHelper.clamp(weaponLevel, 1, 5) - 1];
    }

    /** How many good weapons of the avatar's level each soul weapon is worth. Tuned in the fight simulator. */
    public static double goodWeaponMultiple(String weaponId) {
        return switch (weaponId) {
            case KATANA -> 2.2;
            case GREATSWORD, RIFT_REVOLVER, ARCHMAGE_STAFF -> 2.0;
            case SWORD_AND_SHIELD -> 1.5;
            case DEMON_BLADE -> 3.0;
            default -> 0;
        };
    }

    /** The staff's blows are an ordinary staff's. Its strength is in its own spells. */
    public static int baseDamage(String weaponId, int avatarLevel) {
        if (ARCHMAGE_STAFF.equals(weaponId)) return RulesHelper.commonWeapon(avatarLevel);
        return (int) Math.round(goodWeaponMultiple(weaponId) * GOOD_WEAPON * RulesHelper.commonWeapon(avatarLevel));
    }

    /** Arcane Bolt's base, or Arcane Lance's, which hits everyone at 70%. */
    public static int staffSpellBase(int avatarLevel, boolean area) {
        double bolt = goodWeaponMultiple(ARCHMAGE_STAFF) * GOOD_WEAPON * RulesHelper.commonWeapon(avatarLevel);
        return (int) Math.round(area ? bolt * 0.7 : bolt);
    }

    public static String style(String weaponId) {
        return find(weaponId).map(StartingWeaponDto::style).orElse("heavy");
    }

    /** The katana and revolver count only half of any armor. */
    public static boolean piercesArmor(String weaponId) {
        return KATANA.equals(weaponId) || RIFT_REVOLVER.equals(weaponId);
    }

    public static boolean hasAttackUltimate(String weaponId, int weaponLevel) {
        return weaponLevel >= 5 && (GREATSWORD.equals(weaponId) || DEMON_BLADE.equals(weaponId) || RIFT_REVOLVER.equals(weaponId));
    }

    public static int revolverCapacity(int weaponLevel) {
        return weaponLevel >= 3 ? 12 : 6;
    }

    public static int blockPercent(int weaponLevel) {
        return weaponLevel >= 4 ? 45 : 35;
    }

    /** What the status panel shows. Null for games created before weapons existed. */
    public static SoulWeaponDto describe(String weaponId, int avatarLevel) {
        Optional<StartingWeaponDto> found = weaponId == null ? Optional.empty() : find(weaponId);
        if (found.isEmpty()) return null;
        int level = level(avatarLevel);
        List<String> unlocked = new ArrayList<>();
        List<WeaponLevelProgressDto> levels = new ArrayList<>();
        Integer next = null;
        for (WeaponLevelDto entry : found.get().levels()) {
            if (entry.level() <= level) unlocked.add(entry.summary());
            else if (next == null) next = entry.unlocksAtCharacterLevel();
            levels.add(new WeaponLevelProgressDto(entry.level(), entry.unlocksAtCharacterLevel(), entry.damageMultiplier(), entry.summary(), entry.level() <= level));
        }
        // Damage now grows through the base itself, so nothing multiplies it on top.
        return new SoulWeaponDto(weaponId, found.get().name(), found.get().mainStat(), found.get().description(), level, 1.0, next, unlocked, levels);
    }

    /** One line for the AI: what the weapon is and what it can do right now. */
    public static String describeForAi(String weaponId, int avatarLevel) {
        SoulWeaponDto weapon = describe(weaponId, avatarLevel);
        if (weapon == null) return null;
        return weapon.name() + " (weapon level " + weapon.level() + "), summoned from the avatar's soul at will. It can't be stolen, dropped, "
                + "broken or taken away by anything. Powers: " + String.join(" ", weapon.unlockedPowers());
    }
}
