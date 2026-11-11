package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every ordinary skill is one of these templates at one of four tiers. The AI picks the template and tier and writes the name and
 * description; every number comes from here (doc 12). The starting skills and soul weapon powers stay outside this.
 */
public final class SkillTemplates {

    public static final String SPELL = "spell";
    public static final String PHYSICAL = "physical_skill";

    public static final String DAMAGE = "damage";
    public static final String HEAL = "heal";
    public static final String AFFLICT = "afflict";
    public static final String GUARD = "guard";

    /** What a skill does. A status of "element" means whichever one fits the skill's element. */
    public record Template(String code, String type, String target, String effect, double power, double cost, int extraCooldown, String status) {
    }

    private static final String BY_ELEMENT = "element";

    private static final List<Template> TEMPLATES = List.of(
            new Template("strike", PHYSICAL, "single", DAMAGE, 1.0, 1.0, 0, null),
            new Template("heavy_strike", PHYSICAL, "single", DAMAGE, 1.25, 1.25, 1, null),
            new Template("sweep", PHYSICAL, "area", DAMAGE, 0.7, 1.5, 0, null),
            new Template("bleeding_strike", PHYSICAL, "single", DAMAGE, 0.8, 1.0, 0, "bleed"),
            new Template("stunning_strike", PHYSICAL, "single", DAMAGE, 0.8, 1.0, 0, "stun"),
            new Template("guard", PHYSICAL, "single", GUARD, 0, 0.5, 2, "guard"),
            new Template("bolt", SPELL, "single", DAMAGE, 1.0, 1.0, 0, null),
            new Template("elemental_bolt", SPELL, "single", DAMAGE, 0.8, 1.0, 0, BY_ELEMENT),
            new Template("blast", SPELL, "area", DAMAGE, 0.7, 1.5, 0, null),
            new Template("elemental_blast", SPELL, "area", DAMAGE, 0.6, 1.5, 1, BY_ELEMENT),
            new Template("heal", SPELL, "single", HEAL, 1.0, 1.0, 1, null),
            new Template("hex", SPELL, "single", AFFLICT, 0, 0.75, 1, BY_ELEMENT),
            new Template("ward", SPELL, "single", GUARD, 0, 0.75, 2, "guard"));

    /** A spell costs MP, so it hits a little harder than a free blow of the same level: 1.3 times, before defenses. */
    public static final double SPELL_BONUS = 1.3;
    /** A spell's base by tier, as a share of a common weapon of the caster's level. */
    private static final double[] SPELL_TIER = {1.0, 1.3, 1.7, 2.2};
    /** A physical skill by tier, as a multiple of the user's own plain blow. */
    private static final double[] BLOW_TIER = {1.3, 1.6, 2.0, 2.5};

    /** Skills made from a template grow with whoever uses them. Older powers keep the numbers they were made with. */
    public static boolean scales(PowerDef def) {
        return def != null && find(def.template()).isPresent();
    }

    private static double templatePower(PowerDef def) {
        return find(def.template()).map(Template::power).filter(p -> p > 0).orElse(1.0);
    }

    /** A spell's base at the caster's level, before INT and affinity. It includes the spell bonus. */
    public static double spellBase(PowerDef def, int casterLevel) {
        if (!scales(def)) return basePowerOf(def) * SPELL_BONUS;
        return SPELL_BONUS * SPELL_TIER[tierIndex(def.tier())] * templatePower(def) * RulesHelper.commonWeapon(casterLevel);
    }

    /** What a physical skill multiplies the user's plain blow by. 1 for anything that isn't one. */
    public static double blowMultiplier(PowerDef def) {
        if (!scales(def)) return 1.0;
        return BLOW_TIER[tierIndex(def.tier())] * templatePower(def);
    }

    /** A heal follows the same rule as a spell, so it grows with the healer's level and INT. */
    public static int healAmount(PowerDef def, int casterLevel, int intel) {
        if (!scales(def)) return (int) Math.round(def.healAmount() * 1.2);
        return (int) Math.round(spellBase(def, casterLevel) + intel * 2);
    }

    /** A skill that can leave a status behind always waits at least this long before it can be used again. */
    public static final int STATUS_MIN_COOLDOWN = 2;

    private static final int STORY_STAT = 5;

    public static final List<String> TIERS = List.of("basic", "intermediate", "advanced", "ultimate");
    private static final int[] TIER_POWER = {22, 45, 90, 185};
    private static final int[] TIER_MP = {20, 50, 110, 225};
    private static final int[] TIER_STAMINA = {15, 28, 45, 68};
    private static final int[] TIER_COOLDOWN = {0, 1, 2, 4};
    private static final int[] TIER_REQUIRED_STAT = {5, 20, 40, 70};
    private static final int[] TIER_REQUIRED_AFFINITY = {1, 21, 51, 81};
    /** Nobody below these levels gets a skill of that tier from the AI. */
    private static final int[] TIER_MIN_LEVEL = {1, 20, 40, 70};

    /** How a status works on anyone it lands on, whether that's the avatar, an ally or an enemy. */
    public record Status(String code, String name, String word, String category, int duration, double damageShare, List<String> blocks, int chance,
                         int hitPenalty, int easierToHit, double incomingMultiplier) {

        public boolean hurtsOverTime() {
            return damageShare > 0;
        }
    }

    private static final List<Status> STATUSES = List.of(
            new Status("burn", "Burn", "burning", "damage_over_time", 3, 0.25, List.of(), 100, 0, 0, 1.0),
            new Status("poison", "Poison", "poisoned", "damage_over_time", 5, 0.15, List.of(), 100, 0, 0, 1.0),
            new Status("bleed", "Bleed", "bleeding", "damage_over_time", 3, 0.2, List.of(), 100, 0, 0, 1.0),
            new Status("stun", "Stun", "stunned", "control", 1, 0, List.of("act"), 30, 0, 0, 1.0),
            new Status("paralysis", "Paralysis", "paralyzed", "control", 1, 0, List.of("act"), 30, 0, 0, 1.0),
            new Status("blind", "Blind", "blinded", "debuff", 2, 0, List.of(), 100, 30, 0, 1.0),
            new Status("silence", "Silence", "silenced", "debuff", 2, 0, List.of("cast_spells"), 100, 0, 0, 1.0),
            new Status("slow", "Slow", "slowed", "debuff", 3, 0, List.of(), 100, 15, 15, 1.0),
            new Status("guard", "Guard", "guarded", "buff", 2, 0, List.of(), 100, 0, 0, 0.5));

    private static final Map<String, String> ELEMENT_STATUS = Map.of(
            "fire", "burn", "dark", "poison", "wind", "bleed", "earth", "stun", "thunder", "paralysis",
            "light", "blind", "space", "silence", "water", "slow", "time", "slow");

    private SkillTemplates() {
    }

    public static Optional<Template> find(String code) {
        return code == null ? Optional.empty() : TEMPLATES.stream().filter(t -> t.code().equalsIgnoreCase(code.trim())).findFirst();
    }

    public static Optional<Status> status(String code) {
        return code == null ? Optional.empty() : STATUSES.stream().filter(s -> s.code().equals(code)).findFirst();
    }

    public static String typeOf(Template template) {
        return template.type();
    }

    private static int tierIndex(String tier) {
        int index = tier == null ? -1 : TIERS.indexOf(tier.trim().toLowerCase());
        return Math.max(index, 0);
    }

    /** The tier the AI asked for, or the highest someone of this level can really have. */
    public static String tierForLevel(String tier, int level) {
        int index = tierIndex(tier);
        while (index > 0 && level < TIER_MIN_LEVEL[index]) index--;
        return TIERS.get(index);
    }

    private static String statusFor(Template template, List<String> elements) {
        if (!BY_ELEMENT.equals(template.status())) return template.status();
        return elements.isEmpty() ? null : ELEMENT_STATUS.get(elements.getFirst());
    }

    /** The numbers for a skill. Null if it can't exist, such as a spell with no element. */
    public static PowerDef build(Template template, String tierName, List<String> elements, String description) {
        boolean spell = SPELL.equals(template.type());
        if (spell && elements.isEmpty()) return null;
        int tier = tierIndex(tierName);
        String status = statusFor(template, elements);
        if (BY_ELEMENT.equals(template.status()) && status == null) return null;

        boolean heals = HEAL.equals(template.effect());
        int power = heals ? 0 : (int) Math.round(TIER_POWER[tier] * template.power());
        int heal = heals ? TIER_POWER[tier] : 0;
        int mp = spell ? (int) Math.round(TIER_MP[tier] * template.cost()) : 0;
        int stamina = spell ? 0 : (int) Math.round(TIER_STAMINA[tier] * template.cost());
        int cooldown = TIER_COOLDOWN[tier] + template.extraCooldown();
        if (status != null) cooldown = Math.max(cooldown, STATUS_MIN_COOLDOWN);

        String full = (description == null ? "" : description.trim() + " ") + summary(template, elements, status, power, heal, cooldown);
        return new PowerDef(TIERS.get(tier), template.target(), power, mp, stamina, 0, cooldown, spell ? "INT" : "STR", TIER_REQUIRED_STAT[tier],
                elements.isEmpty() ? 0 : TIER_REQUIRED_AFFINITY[tier], heal, full.trim(), false, template.code(), status);
    }

    private static String summary(Template template, List<String> elements, String statusCode, int power, int heal, int cooldown) {
        List<String> parts = new ArrayList<>();
        String element = elements.isEmpty() ? "" : String.join(" and ", elements) + " ";
        switch (template.effect()) {
            case DAMAGE -> parts.add("Deals " + element + "damage to " + ("area".equals(template.target()) ? "everyone it reaches" : "one target") + ", "
                    + (SPELL.equals(template.type()) ? "growing with your level and INT" : "about " + String.format("%.1f", BLOW_TIER[TIERS.indexOf(tierFor(power, template))] * (template.power() > 0 ? template.power() : 1)) + " times your normal blow"));
            case HEAL -> parts.add("Heals one person, growing with your level and INT");
            case GUARD -> parts.add("Halves the damage taken");
            default -> parts.add("Does no damage");
        }
        status(statusCode).filter(s -> !GUARD.equals(s.code())).ifPresent(s -> parts.add(statusSummary(s, SPELL.equals(template.type()) ? "INT" : "STR")));
        parts.add(cooldown > 0 ? "Ready again after " + cooldown + " turns" : "No cooldown");
        return String.join(". ", parts) + ".";
    }

    /** The tier a built power came from, read back from its power, for the summary. */
    private static String tierFor(int power, Template template) {
        for (int i = TIERS.size() - 1; i >= 0; i--) {
            if (power >= Math.round(TIER_POWER[i] * template.power())) return TIERS.get(i);
        }
        return TIERS.get(0);
    }

    private static String statusSummary(Status s, String stat) {
        String turns = s.duration() + (s.duration() == 1 ? " turn" : " turns");
        String chance = s.chance() < 100 ? s.chance() + "% chance to leave " : "Leaves ";
        String effect = s.hurtsOverTime() ? ", taking " + Math.round(s.damageShare() * 100) + "% of the attack's power each turn, which grows with " + stat : "";
        return chance + "the target " + s.word() + " for " + turns + effect;
    }

    /** Short enough for a line of the scene's context. */
    public static String shortEffect(PowerDef def) {
        Optional<Template> template = find(def.template());
        if (template.isEmpty()) return "";
        String area = "area".equals(template.get().target()) ? "area " : "";
        String what = switch (template.get().effect()) {
            case HEAL -> "heals";
            case GUARD -> "guards";
            case AFFLICT -> "no damage";
            default -> area + "damage";
        };
        return status(def.status()).filter(s -> !GUARD.equals(s.code())).map(s -> what + ", can leave the target " + s.word()).orElse(what);
    }

    // ----- Statuses kept as text on an enemy, such as "burn:3,slow:2" -----

    private static List<String> entries(String statuses) {
        return statuses == null || statuses.isBlank() ? List.of() : Arrays.asList(statuses.split(","));
    }

    public static List<String> codes(String statuses) {
        return entries(statuses).stream().map(e -> e.split(":")[0]).toList();
    }

    public static int turnsLeft(String entry) {
        String[] parts = entry.split(":");
        return parts.length < 2 ? 0 : Integer.parseInt(parts[1]);
    }

    public static List<String> list(String statuses) {
        return entries(statuses);
    }

    /** A new status replaces the same one already there, so it refreshes rather than stacks. */
    public static String with(String statuses, Status status, Integer damagePerTurn) {
        List<String> all = new ArrayList<>(entries(statuses).stream().filter(e -> !e.startsWith(status.code() + ":")).toList());
        all.add(status.code() + ":" + status.duration() + (damagePerTurn == null ? "" : ":" + damagePerTurn));
        return String.join(",", all);
    }

    public static String with(String statuses, Status status) {
        return with(statuses, status, null);
    }

    public static int damageOf(String entry) {
        String[] parts = entry.split(":");
        return parts.length < 3 ? 0 : Integer.parseInt(parts[2]);
    }

    /** One rule for every burn, poison and bleed: each turn takes a share of the attack power of whatever caused it, before armor, crits or resistance. */
    public static double damagePerTurn(Status status, double attackPower) {
        return attackPower * status.damageShare();
    }

    /** A hex does no damage of its own, so what it leaves behind is sized by its tier. */
    public static int basePowerOf(PowerDef def) {
        return def.basePower() > 0 ? def.basePower() : TIER_POWER[tierIndex(def.tier())];
    }

    /** With no caster, such as a story's poisoned wine, it hurts like a basic skill from someone ordinary. */
    public static int storyDamagePerTurn(Status status) {
        return Math.max(1, (int) Math.round((TIER_POWER[0] + STORY_STAT * 2) * status.damageShare()));
    }

    public static String join(List<String> entries) {
        return entries.isEmpty() ? null : String.join(",", entries);
    }

    /** For the story: "burning, slowed". */
    public static String describe(String statuses) {
        return String.join(", ", codes(statuses).stream().map(code -> status(code).map(Status::word).orElse(code)).toList());
    }

    // ----- What statuses do -----

    public static int hitPenalty(Collection<String> codes) {
        return codes.stream().map(SkillTemplates::status).flatMap(Optional::stream).mapToInt(Status::hitPenalty).sum();
    }

    public static int easierToHit(Collection<String> codes) {
        return codes.stream().map(SkillTemplates::status).flatMap(Optional::stream).mapToInt(Status::easierToHit).sum();
    }

    public static double incomingMultiplier(Collection<String> codes) {
        return codes.stream().map(SkillTemplates::status).flatMap(Optional::stream).mapToDouble(Status::incomingMultiplier).reduce(1.0, (a, b) -> a * b);
    }

    public static boolean losesAction(Collection<String> codes) {
        return codes.stream().map(SkillTemplates::status).flatMap(Optional::stream).anyMatch(s -> s.blocks().contains("act"));
    }

    public static boolean silenced(Collection<String> codes) {
        return codes.stream().map(SkillTemplates::status).flatMap(Optional::stream).anyMatch(s -> s.blocks().contains("cast_spells"));
    }

    /** For the AI, which picks one by its code. */
    public static String choices() {
        return "strike, heavy_strike, sweep (hits everyone), bleeding_strike, stunning_strike, guard, bolt, elemental_bolt (a spell that also leaves its element's status, such as fire leaving a burn), "
                + "blast (hits everyone), elemental_blast (hits everyone and leaves its element's status), heal, hex (only leaves its element's status), ward";
    }
}
