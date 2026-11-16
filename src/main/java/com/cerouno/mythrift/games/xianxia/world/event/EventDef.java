package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

/**
 * One event template, read from {@code events/*.json} (docs/games/xianxia/13-events-and-narrator.md, Event templates).
 * Every part but {@code id}, {@code summary} and {@code choices} is optional.
 *
 * @param regions    where it can happen (empty: any region of its tiers)
 * @param tiers      the region tiers it can happen in (empty: any)
 * @param weight     how likely it is against the other events that fit (default 10)
 * @param repeatable can happen again in the same life, after {@code cooldown} days; otherwise once per life
 * @param worldOnce  once per world: never again in a later life either
 * @param followUp   only happens as a follow-up or a chain's next step, never from exploring
 * @param roles      the NPCs it needs, by role name; {@code {role}} in the texts becomes the NPC's name
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventDef(String id, List<String> regions, List<Integer> tiers, Conditions conditions, Integer weight,
                       boolean repeatable, Integer cooldown, boolean worldOnce, boolean followUp, Map<String, Role> roles,
                       String summary, List<Choice> choices) {

    public EventDef {
        regions = regions == null ? List.of() : List.copyOf(regions);
        tiers = tiers == null ? List.of() : List.copyOf(tiers);
        roles = roles == null ? Map.of() : Map.copyOf(roles);
        choices = choices == null ? List.of() : List.copyOf(choices);
    }

    public int weightOrDefault() {
        return weight == null ? 10 : weight;
    }

    /**
     * When an event (or a choice) is on offer. Every part given must hold.
     *
     * @param minRealm  the character's highest realm at least this
     * @param maxRealm  at most this
     * @param rootMin   root levels at least these ({@code qi}, {@code body})
     * @param branchMin branch levels at least these
     * @param flags     life or world flags that must be set
     * @param notFlags  flags that must not be set
     * @param countMin  counters at least these
     * @param karmaMin  karma at least this
     * @param karmaMax  karma at most this
     * @param origins   one of these origins
     * @param sect      the character's sect ({@code "any"}: any sect; {@code "none"}: no sect)
     * @param standingMin standing with factions at least these
     * @param items     items carried (an id without a grade matches any grade)
     * @param stones    spirit stones carried at least this many × D(level)
     * @param rootGradeMin the spirit root grade at least this ({@code HEAVENLY, EARTH, HUMAN, MIXED, NONE})
     * @param rootGradeMax at most this
     * @param any       at least one of these must hold
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Conditions(Integer minRealm, Integer maxRealm, Map<String, Integer> rootMin, Map<String, Integer> branchMin,
                             List<String> flags, List<String> notFlags, Map<String, Integer> countMin, Integer karmaMin,
                             Integer karmaMax, List<String> origins, String sect, Map<String, Integer> standingMin,
                             List<String> items, Double stones, String rootGradeMin, String rootGradeMax,
                             List<Conditions> any, String site, Boolean foundSect) {
    }

    /**
     * An NPC an event needs.
     *
     * @param key   a fixed named NPC (e.g. {@code hunter_bai}): the same person every time; null: someone new
     * @param name  the fixed NPC's name, or a title for a new one ("the dock master"); null: a generated name
     * @param kind  mortal, cultivator, monk, merchant, demonic, disciple
     * @param level a fixed NPC's root level when first met (null: rolled by kind)
     * @param age   a fixed NPC's age when first met (null: rolled by kind)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Role(String key, String name, String kind, String gender, Integer level, Integer age) {
    }

    /**
     * @param requires hides the choice when it doesn't hold
     * @param check    optional; without one the choice always succeeds
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(String id, String label, Conditions requires, Check check, Outcome success, Outcome failure) {
    }

    /**
     * A stat-share check: succeeds with 50% + 100% × (share − target), limited to 5–95%. {@code DAO_HEART} is the Dao
     * Heart check.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Check(Attribute stat, double target) {
    }

    /**
     * What a choice does. Every part is optional.
     *
     * @param text      a line of what happens, shown before the effects
     * @param cult      cultivation in cycles of meditation, without calendar time
     * @param stones    × D(level) spirit stones (negative: paid)
     * @param items     items gained (negative: lost)
     * @param injury    LIGHT, HEAVY or CRIPPLING
     * @param days      days that pass
     * @param flags     life flags set; {@code world:} in front makes a world flag that outlives the life
     * @param clearFlags flags cleared
     * @param count     counters raised
     * @param facts     facts written on the role's NPC ({@code met}, {@code owes_you}, {@code grudge}…)
     * @param standing  standing changes per faction
     * @param stats     bonus stats (Dao Heart +1)
     * @param joinSect  joins a sect
     * @param fight     a fight, with what follows a win, a loss or fleeing
     * @param next      an event that opens right after
     * @param followUp  an event that comes back later
     * @param manuals   manual volumes gained per branch (a manual is what lets a branch be raised)
     * @param focus     sets the stat focus (the first manual sets it from its branch, 28-first-hour.md)
     * @param region    moves the character to a region (an escape, a journey)
     * @param sectRank  the rank {@code joinSect} joins at (default OUTER; SERVANT for a servant's place)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Outcome(String text, Double cult, Double stones, Map<String, Integer> items, String injury, Integer karma,
                          Integer days, List<String> flags, List<String> clearFlags, Map<String, Integer> count,
                          Map<String, String> facts, Map<String, Integer> standing, Map<Attribute, Integer> stats,
                          String joinSect, Fight fight, String next, FollowUp followUp, Map<String, Integer> manuals,
                          Map<Attribute, Integer> focus, String region, String sectRank) {
    }

    /**
     * A fight an event starts: {@code count} of a bestiary template, sized to the player like any group.
     *
     * @param name a name for them here ("Tax Enforcer")
     * @param hurt  the player starts the fight with this share of HP lost
     * @param death a death fight: no fleeing, and losing ends the life unless an escape saves it (07-death-and-reincarnation.md)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Fight(String template, Integer count, String name, boolean elite, Double hurt, Outcome win, Outcome lose,
                        Outcome flee, boolean death) {
    }

    /** An event that comes back between {@code minDays} and {@code maxDays} later, the next time you explore. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FollowUp(String event, int minDays, int maxDays) {
    }
}
