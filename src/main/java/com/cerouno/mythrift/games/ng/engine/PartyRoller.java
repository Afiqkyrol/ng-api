package com.cerouno.mythrift.games.ng.engine;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Rolls the ingredients of the opening party before the AI writes it. Left alone, the AI keeps landing on the same shield fighter,
 * sharp-tongued mage, teasing scout and gentle healer.
 */
@Component
public class PartyRoller {

    private static final List<String> ROLES = List.of("duelist", "axe fighter", "shield fighter", "archer", "trapper", "thief", "bard", "alchemist",
            "necromancer", "exorcist", "beast tamer", "runesmith", "ex-noble with a family sword", "disgraced city guard", "priest", "battle mage",
            "healer", "knife fighter", "herbalist", "cartographer", "bounty hunter", "spear fighter");

    private static final List<String> TEMPERAMENTS = List.of("cheerful", "bitter", "reckless", "anxious", "vain", "cold", "kind", "sarcastic", "dreamy",
            "stern", "blunt", "shy", "greedy", "devout", "hot-tempered", "world-weary", "curious", "formal");

    private static final List<String> GROUP_STORIES = List.of(
            "they are working off one shared debt", "they are sisters and the friends who got dragged along", "they are a failing guild team on their last contract",
            "they were strangers hired for this one job", "they are survivors of a pilgrimage that went wrong", "they are escorting something they aren't allowed to open",
            "they deserted the same garrison together", "they are hunting the one who wronged them all", "they are students who ran away from the same academy",
            "they are a troupe of performers who took up adventuring to eat");

    private static final List<String> TENSIONS = List.of(
            "one of them is secretly reporting on the others", "two of them can't stand each other", "the leader is not the most capable, and everyone knows it",
            "one of them wants to quit and hasn't said so", "one has lied about why they are really here", "they disagree about how to split what they earn",
            "one blames another for someone they lost", "one has lost faith in what they are all doing");

    /** Left to itself the AI gives almost everyone a dead brother, so the kind of wound is rolled. */
    public static final List<String> WOUND_KINDS = List.of(
            "a friend they betrayed to save themself", "a promise they broke and are still paying for", "a public humiliation they've never lived down",
            "someone who abandoned them when they needed help", "a debt they ran from, which someone else had to pay", "an order they obeyed and shouldn't have",
            "a lie they told that ruined someone's life", "a home they were driven out of", "a teacher they worshipped who turned out to be a fraud",
            "a rival they beat by cheating", "someone who took the blame for them", "a gift or talent they once had and lost",
            "being the one nobody came back for", "a marriage or betrothal they ran away from", "a mistake in their trade that hurt strangers",
            "being given up by their own family to settle a debt, and made to work it off", "a moment they froze while someone needed them", "the death of someone close, which they caused or could have stopped");

    private final DiceHelper dice;

    public PartyRoller(DiceHelper dice) {
        this.dice = dice;
    }

    /** The instructions for this game's party, added to what the AI is told about the avatar. */
    public String roll(List<String> usedNames) {
        List<String> roles = pickDifferent(ROLES);
        List<String> temperaments = pickDifferent(TEMPERAMENTS);
        List<String> wounds = pickDifferent(WOUND_KINDS);
        StringBuilder out = new StringBuilder("\n\nThis game's party was rolled. Build it from these ingredients:\n");
        for (int i = 0; i < 4; i++) {
            out.append("- Member ").append(i + 1).append(": a ").append(temperaments.get(i)).append(' ').append(roles.get(i)).append(", whose wound comes from ").append(wounds.get(i)).append('\n');
        }
        out.append("- Why they're together: ").append(dice.pick(GROUP_STORIES)).append('\n');
        out.append("- The tension between them: ").append(dice.pick(TENSIONS)).append('\n');
        if (!usedNames.isEmpty()) {
            out.append("- Don't use these names from earlier games, or names that start the same way: ").append(String.join(", ", usedNames)).append('\n');
        }
        return out.toString();
    }

    private List<String> pickDifferent(List<String> options) {
        List<String> pool = new ArrayList<>(options);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String picked = dice.pick(pool);
            pool.remove(picked);
            out.add(picked);
        }
        return out;
    }
}
