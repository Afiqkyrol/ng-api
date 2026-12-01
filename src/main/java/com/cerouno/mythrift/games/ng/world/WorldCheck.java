package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * R11, the check each turn: where the story's own words (his role, the narrator's last reply) disagree with the blocks,
 * a small direct question settles it, and the answer is written back as a change. The replay of 1 Dec dropped the sect
 * join in 7 of 12 runs; his role said "core candidate of the Azure Mist Sect" all along.
 */
public final class WorldCheck {

    private WorldCheck() {
    }

    /** A yes-or-no question, and the change a yes writes. */
    public record Question(String ask, Change ifYes) {
    }

    private static final Pattern GROUP = Pattern.compile(
            "((?:the\\s+)?(?:\\p{Lu}[\\p{L}'-]*\\s+){1,4}(?:Sect|Clan|Family|Pavilion|Palace|Hall|Valley|Guild|Academy|Society|Order|Temple|Monastery|Manor|House|School|Gate|Mountain|Peak|Alliance|Brotherhood))\\b");
    private static final Pattern RANK = Pattern.compile(
            "(?i)\\b((?:outer|inner|core|elite|true|direct|personal|registered|honorary|servant|probationary|handyman)?\\s*(?:disciple|candidate|elder|member|apprentice|student|son|daughter|heir|deacon|steward|guest elder|protector|young master|young lady)s?)\\s+(?:of|in|at)\\s+(?:the\\s+)?$");

    /** Questions for every group his role names that he is not a member of. */
    public static List<Question> roleQuestions(World w, String role) {
        List<Question> out = new ArrayList<>();
        if (role == null || role.isBlank()) return out;
        Set<String> seen = new LinkedHashSet<>();
        Matcher m = GROUP.matcher(role);
        while (m.find()) {
            String group = m.group(1).replaceFirst("^(?i)the\\s+", "").trim();
            String key = World.key(group);
            if (!seen.add(key)) continue;
            String before = role.substring(0, m.start(1));
            if (before.matches("(?is).*\\b(not|never|left|expelled|former(ly)?|ex-|rejected|enemy|enemies|rival|against|hunted by|wanted by|fled)\\b[^;.,]{0,40}$")) continue;
            Matcher r = RANK.matcher(before);
            if (!r.find()) continue;
            // the whole phrase of his place in it ("Core Legacy Candidate of the …"), from the start of its clause
            String clause = before.substring(Math.max(0, Math.max(before.lastIndexOf(';'), Math.max(before.lastIndexOf(','), before.lastIndexOf('.'))) + 1));
            String rank = clause.replaceFirst("(?i)\\s+(?:of|in|at)\\s+(?:the\\s+)?$", "").trim();
            if (rank.isEmpty() || rank.split("\\s+").length > 5) rank = r.group(1).trim();
            boolean member = w.memberships(World.HERO).stream()
                    .anyMatch(x -> w.thing(x.group()).map(t -> t.name() != null && World.key(t.name()).equals(key)).orElse(false));
            if (member) continue;
            String hero = w.hero().called();
            out.add(new Question("Does his role place " + hero + " in the " + group + " in any standing at all, as " + rank
                    + "? (A candidate awaiting induction, a probationary, registered or outer disciple: each counts as belonging, in that rank.)",
                    Change.of("join").who(World.HERO).group(group).rank(rank).build()));
        }
        return out;
    }
}
