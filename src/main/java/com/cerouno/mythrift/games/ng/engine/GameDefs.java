package com.cerouno.mythrift.games.ng.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/**
 * Typed forms of the JSON stored in the "definition" columns.
 */
public final class GameDefs {

    /** Definitions saved by older versions lack fields added since, and those must read as 0 or false rather than fail. */
    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .build();

    private GameDefs() {
    }

    public static String write(Object value) {
        return JSON.writeValueAsString(value);
    }

    public static <T> T read(String json, Class<T> type) {
        return JSON.readValue(json, type);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PowerDef(String tier, String target, int basePower, int mpCost, int staminaCost, long moneyCost,
                           int cooldownTurns, String scalingStat, int requiredStat, int requiredAffinity,
                           int healAmount, String description, boolean startingSkill, String template, String status) {

        public PowerDef(String tier, String target, int basePower, int mpCost, int staminaCost, long moneyCost, int cooldownTurns, String scalingStat,
                        int requiredStat, int requiredAffinity, int healAmount, String description, boolean startingSkill) {
            this(tier, target, basePower, mpCost, staminaCost, moneyCost, cooldownTurns, scalingStat, requiredStat, requiredAffinity, healAmount, description, startingSkill, null, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WeakPointDef(String part, String requires) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MonsterDef(int str, int dex, int vit, int intel, int agi, int luk, Map<String, Integer> elements,
                             List<String> weaknesses, List<String> resistances, List<WeakPointDef> weakPoints,
                             String weaponName, int weaponBase, int armorBase, String behavior, boolean intelligent,
                             List<String> skills, String kind) {

        public MonsterDef(int str, int dex, int vit, int intel, int agi, int luk, Map<String, Integer> elements, List<String> weaknesses, List<String> resistances,
                          List<WeakPointDef> weakPoints, String weaponName, int weaponBase, int armorBase, String behavior, boolean intelligent, List<String> skills) {
            this(str, dex, vit, intel, agi, luk, elements, weaknesses, resistances, weakPoints, weaponName, weaponBase, armorBase, behavior, intelligent, skills, null);
        }

        public RulesHelper.Attrs attrs() {
            return new RulesHelper.Attrs(str, dex, vit, intel, agi, luk);
        }
    }

    /** One enemy's own numbers, rolled within its kind's range. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EnemyStats(int str, int dex, int vit, int intel, int agi, int luk, int weaponBase, int armorBase) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemDef(int weaponBase, String weaponStyle, boolean twoHanded, int armorBase, String equipSlot,
                          int maxDurability, int hpRestore, int mpRestore, boolean fullRestore,
                          Map<String, Integer> statBonuses, String description, int foodHours, int wardBase) {

        public ItemDef(int weaponBase, String weaponStyle, boolean twoHanded, int armorBase, String equipSlot, int maxDurability, int hpRestore,
                       int mpRestore, boolean fullRestore, Map<String, Integer> statBonuses, String description, int foodHours) {
            this(weaponBase, weaponStyle, twoHanded, armorBase, equipSlot, maxDurability, hpRestore, mpRestore, fullRestore, statBonuses, description, foodHours, 0);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatusDef(String category, String element, int durationTurns, int damagePctMaxHp,
                            List<String> blocks, String stacking, List<String> cures) {
    }
}
