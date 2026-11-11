package com.cerouno.mythrift.games.ng.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Short cards for nameless enemies. They come from this fixed set instead of the AI, so they cost nothing. The narrator adapts the
 * flavor to the enemy, while the engine reads breaksWhen and losingAction to decide when one really breaks.
 */
public final class EnemyTemplates {

    public static final String PEOPLE = "people";
    public static final String BEAST = "beast";
    public static final String MINDLESS = "mindless";

    public static final String FLEE = "flee";
    public static final String SURRENDER = "surrender";
    public static final String STAY = "stay";

    public static final String NEVER = "never";
    public static final String FIRST_DEATH = "first_death";
    public static final String HURT = "hurt";
    public static final String BADLY_HURT = "badly_hurt";
    public static final String HALF_DOWN = "half_down";
    public static final String IMPOSSIBLE = "impossible";
    public static final String TROUBLE = "trouble";

    public record Template(String code, String kind, String name, String habit, String manner, String wants, String whenLosing,
                           String breaksWhen, String losingAction) {
    }

    private static final List<Template> ALL = List.of(
            new Template("hungry_conscript", PEOPLE, "Hungry Conscript", "armor that doesn't fit", "whines and complains", "to get paid and survive", "drops the weapon and begs", FIRST_DEATH, SURRENDER),
            new Template("loud_bully", PEOPLE, "Loud Bully", "bangs the weapon and shouts", "loud, crude taunts", "to look tough", "runs, blaming the others", BADLY_HURT, FLEE),
            new Template("veteran", PEOPLE, "Veteran", "quiet, watches the avatar's hands", "terse orders to the others", "to finish the job alive", "retreats in order, dragging the wounded", HALF_DOWN, FLEE),
            new Template("fanatic", PEOPLE, "Fanatic", "mutters a prayer or chant", "talks to something that isn't there", "to die for the cause", "fights on, with one last desperate attack", NEVER, STAY),
            new Template("greedy_looter", PEOPLE, "Greedy Looter", "stares at the avatar's gear", "prices everything aloud", "the avatar's valuables", "bargains and offers information", HURT, SURRENDER),
            new Template("green_recruit", PEOPLE, "Green Recruit", "hands shaking", "stammers, asks questions nobody answers", "to prove themselves", "freezes, then bolts", IMPOSSIBLE, FLEE),
            new Template("loyal_friend", PEOPLE, "Loyal Friend", "stays beside one companion", "pleads with the friend, ignores everyone else", "to protect that friend", "surrenders if it might save the friend, goes wild if not", HALF_DOWN, SURRENDER),
            new Template("cruel_one", PEOPLE, "Cruel One", "smiles too much", "soft, pleased, unhurried", "to enjoy this", "scrambles away, spitting threats", BADLY_HURT, FLEE),
            new Template("back_liner", PEOPLE, "Back-Liner", "hangs behind the others", "pushes others forward with a word", "someone else to die first", "abandons the group", TROUBLE, FLEE),
            new Template("tired_sellsword", PEOPLE, "Tired Sellsword", "bored, checks the sky", "flat, professional, unimpressed", "the pay", "negotiates, and may switch sides for coin", HALF_DOWN, SURRENDER),
            new Template("deserter", PEOPLE, "Deserter", "keeps looking at the way out", "mutters about leaving", "to quit and go home", "throws down the weapon and says they're done", TROUBLE, SURRENDER),
            new Template("show_off", PEOPLE, "Show-Off", "wants everyone to watch", "grand challenges for an audience", "a one-on-one duel to brag about", "yields with a bow, already telling the story", BADLY_HURT, SURRENDER),

            new Template("starving", BEAST, "Starving", "goes for the weakest target", "", "food", "grabs what it can and flees", HURT, FLEE),
            new Template("pack_hunter", BEAST, "Pack Hunter", "circles and tests, attacks from behind", "", "to bring down prey together", "the pack scatters", FIRST_DEATH, FLEE),
            new Template("territorial", BEAST, "Territorial", "warns first, attacks if approached", "", "the intruder gone", "backs off once the intruder leaves", NEVER, STAY),
            new Template("protective_parent", BEAST, "Protective Parent", "stands guard over its young", "", "to keep its young safe", "fights to the death", NEVER, STAY),

            new Template("bound_servant", MINDLESS, "Bound Servant", "follows one order exactly", "", "to carry out its order", "keeps going", NEVER, STAY),
            new Template("relentless_dead", MINDLESS, "Relentless Dead", "slow, ignores pain", "", "nothing anymore", "keeps going", NEVER, STAY),
            new Template("swarm", MINDLESS, "Swarm", "attacks in a mass", "", "to overwhelm", "scatters", HALF_DOWN, FLEE));

    private EnemyTemplates() {
    }

    public static Optional<Template> find(String code) {
        return ALL.stream().filter(t -> t.code().equals(code)).findFirst();
    }

    public static List<Template> all() {
        return ALL;
    }

    public static String normalizeKind(String kind, boolean intelligent) {
        String value = kind == null ? "" : kind.trim().toLowerCase();
        if (List.of(PEOPLE, BEAST, MINDLESS).contains(value)) return value;
        return intelligent ? PEOPLE : BEAST;
    }

    /** A mixed group: one type for one or two enemies, two or three for more, so one fight gives several small stories. */
    public static List<Template> forGroup(DiceHelper dice, String kind, int count) {
        List<Template> pool = new ArrayList<>(ALL.stream().filter(t -> t.kind().equals(kind)).toList());
        int types = count <= 1 ? 1 : count <= 2 ? 2 : Math.min(3, pool.size());
        List<Template> chosen = new ArrayList<>();
        for (int i = 0; i < types && !pool.isEmpty(); i++) {
            Template picked = dice.pick(pool);
            pool.remove(picked);
            chosen.add(picked);
        }
        List<Template> group = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            group.add(i < chosen.size() ? chosen.get(i) : dice.pick(chosen));
        }
        return group;
    }
}
