package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.PowerLevelDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SkillLevelDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.StartingSkillDto;

import java.util.List;
import java.util.Optional;

/**
 * The 8 overpowered starting skills (design doc 10). Numbers live here and are read by the engine.
 */
public final class StartingSkillCatalog {

    public static final String TIME_STOP = "time_stop";
    public static final String APPRAISAL_EYE = "appraisal_eye";
    public static final String SKILL_COPY = "skill_copy";
    public static final String FATE_REWRITE = "fate_rewrite";
    public static final String ELEMENTAL_SOVEREIGN = "elemental_sovereign";
    public static final String DEVOUR = "devour";
    public static final String UNDYING = "undying";
    public static final String MONSTER_SOVEREIGN = "monster_sovereign";

    private static final int[] TIME_STOP_BLOW_MP = {20, 17, 15, 12, 10};
    private static final int TIME_STOP_MP = 40;
    private static final int[] COPY_SLOTS = {3, 5, 7, 10, 15};
    private static final int[] FATE_REROLLS = {1, 1, 2, 2, 3};
    private static final int[] DEVOUR_STAT = {10, 12, 15, 18, 20};
    private static final int[] UNDYING_USES = {1, 1, 1, 2, 2};
    private static final int[] UNDYING_REGEN = {10, 15, 20, 25, 30};
    private static final int[] TAME_MAX = {1, 2, 3, 5, 8};
    private static final int[] TAME_BONUS = {0, 5, 10, 15, 20};

    private static final List<StartingSkillDto> SKILLS = List.of(
            new StartingSkillDto(TIME_STOP, "Time Stop", "time", "active",
                    "Freezes time for everyone but you, for as long as you can pay. Stopping time costs MP, and each blow after that costs more. Blows during the stop always succeed and always crit, and their damage lands when time resumes. Moving and drawing your weapon are free, but anything that changes the fight costs a blow. Use it as often as your MP allows. Each blow costs twice as much against a boss. Grants Time affinity 30.",
                    levels("40 MP to stop time, 20 MP per blow", "40 MP to stop time, 17 MP per blow", "40 MP to stop time, 15 MP per blow", "40 MP to stop time, 12 MP per blow", "40 MP to stop time, 10 MP per blow")),
            new StartingSkillDto(APPRAISAL_EYE, "Appraisal Eye", null, "passive + active",
                    "Everyone starts with this at level 1, and it grows with your level. Choosing it here unlocks its highest level from the start. Click anyone's name in the story to open their sheet, then reveal a section for 5 MP. A section stays revealed for good. Anyone 20 or more levels above you can't be read.",
                    levels("HP and level", "Attributes and equipment", "Combat numbers, affinities, weaknesses and weak points", "Skills", "Character details, including exact Friendship and Affection")),
            new StartingSkillDto(SKILL_COPY, "Skill Copy", null, "passive",
                    "Learn any spell or skill after seeing it used once. You must meet its requirements to use it. Other starting skills can't be copied.",
                    levels("3 copied skills", "5 copied skills", "7 copied skills", "10 copied skills", "15 copied skills")),
            new StartingSkillDto(FATE_REWRITE, "Fate Rewrite", null, "automatic",
                    "Fate bends for you: bad rolls are rerolled automatically while you have rerolls left today. A rerolled result can't be rerolled again.",
                    levels("1 reroll/day", "1 reroll/day", "2 rerolls/day", "2 rerolls/day; can also reroll an enemy's hit on you", "3 rerolls/day; a reroll takes the better of two new rolls")),
            new StartingSkillDto(ELEMENTAL_SOVEREIGN, "Elemental Sovereign", null, "passive",
                    "Start with Low affinity in all 9 elements, and all affinity grows twice as fast. Weak at first, the strongest mage path in the long run.",
                    levels("Affinity 10 in all 9 elements", "Combination spells need 15 affinity instead of 21", "+10% spell power for combination spells", "Elemental resistance cap 60%", "Can cast three-element spells (51+ in all three)")),
            new StartingSkillDto(DEVOUR, "Devour", null, "passive",
                    "Defeated monsters can grant a permanent stat gain matching the monster, up to +5 per species, and rarely one of their skills.",
                    levels("10% stat, 1% skill", "12% stat, 2% skill", "15% stat, 3% skill", "18% stat, 4% skill", "20% stat, 5% skill")),
            new StartingSkillDto(UNDYING, "Undying", null, "passive",
                    "A fatal hit leaves you at 1 HP instead of ending your story. Heals quickly outside combat. Doesn't help against capture or curses.",
                    levels("1 save/day, +10% HP per scene", "1 save/day, +15% HP per scene", "1 save/day, +20% HP per scene, also cures status effects", "2 saves/day, +25% HP per scene", "2 saves/day, +30% HP per scene, restores 30% HP when triggered")),
            new StartingSkillDto(MONSTER_SOVEREIGN, "Monster Sovereign", null, "active",
                    "Defeated monsters can be tamed as companions on a successful roll. Bosses, unique beings and intelligent races can't be tamed.",
                    levels("1 monster, +0%", "2 monsters, +5%", "3 monsters, +10%", "5 monsters, +15%", "8 monsters, +20%"))
    );

    private StartingSkillCatalog() {
    }

    private static List<SkillLevelDto> levels(String... summaries) {
        return java.util.stream.IntStream.range(0, summaries.length)
                .mapToObj(i -> new SkillLevelDto(i + 1, summaries[i])).toList();
    }

    public static List<StartingSkillDto> all() {
        return SKILLS;
    }

    public static Optional<StartingSkillDto> find(String skillId) {
        return SKILLS.stream().filter(s -> s.skillId().equals(skillId)).findFirst();
    }

    private static int at(int[] table, int level) {
        return table[RulesHelper.clamp(level, 1, 5) - 1];
    }

    public static int timeStopBlowMp(int level) {
        return at(TIME_STOP_BLOW_MP, level);
    }

    /** Every level of a starting skill, marked with what the avatar has unlocked so far. Null if this isn't a starting skill. */
    public static List<PowerLevelDto> levelsFor(String skillId, int avatarLevel) {
        return levelsAt(skillId, RulesHelper.skillLevel(avatarLevel));
    }

    /** The same, for a skill whose level doesn't simply follow the avatar's. */
    public static List<PowerLevelDto> levelsAt(String skillId, int current) {
        Optional<StartingSkillDto> skill = find(skillId);
        if (skill.isEmpty()) return null;
        return skill.get().levels().stream().map(l -> new PowerLevelDto(l.level(), RulesHelper.POWER_UNLOCK_LEVELS[l.level() - 1], l.summary(), l.level() <= current)).toList();
    }

    public static int timeStopMp() {
        return TIME_STOP_MP;
    }

    public static int copySlots(int level) {
        return at(COPY_SLOTS, level);
    }

    public static int fateRerolls(int level) {
        return at(FATE_REROLLS, level);
    }

    public static int devourStatChance(int level) {
        return at(DEVOUR_STAT, level);
    }

    public static int devourSkillChance(int level) {
        return RulesHelper.clamp(level, 1, 5);
    }

    public static int undyingUses(int level) {
        return at(UNDYING_USES, level);
    }

    public static int undyingRegenPercent(int level) {
        return at(UNDYING_REGEN, level);
    }

    public static int tameMax(int level) {
        return at(TAME_MAX, level);
    }

    public static int tameBonus(int level) {
        return at(TAME_BONUS, level);
    }
}
