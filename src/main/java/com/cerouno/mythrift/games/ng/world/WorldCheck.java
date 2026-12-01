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
            World.Member member = w.memberships(World.HERO).stream()
                    .filter(x -> w.thing(x.group()).map(t -> t.name() != null && World.key(t.name()).equals(key)).orElse(false))
                    .findFirst().orElse(null);
            String hero = w.hero().called();
            if (member != null) {
                // a rank the role gives that the record doesn't (an outer disciple made inner, a disciple made elder): phase 8
                String now = tier(member.rank()), said = tier(rank);
                if (said != null && !said.equals(now)) {
                    out.add(new Question("Does his role show " + hero + "'s standing in the " + group + " is now " + rank
                            + " (the record has " + (member.rank() == null ? "no rank" : member.rank()) + ")?",
                            Change.of("rise").who(World.HERO).group(group).rank(rank).build()));
                }
                continue;
            }
            out.add(new Question("Does his role place " + hero + " in the " + group + " in any standing at all, as " + rank
                    + "? (A candidate awaiting induction, a probationary, registered or outer disciple: each counts as belonging, in that rank.)",
                    Change.of("join").who(World.HERO).group(group).rank(rank).build()));
        }
        // a group the record has him in that the role says he left or was thrown out of (phase 8)
        for (World.Member mine : w.memberships(World.HERO)) {
            String group = w.called(mine.group());
            if (group == null || group.isBlank()) continue;
            Pattern left = Pattern.compile("(?i)\\b(former(ly)?|ex-|left|quit|expelled|cast out|thrown out|banished|renounced|no longer)\\b[^;.]{0,40}"
                    + Pattern.quote(group.replaceFirst("(?i)^the\\s+", "")));
            if (!left.matcher(role).find()) continue;
            out.add(new Question("Does his role show " + w.hero().called() + " is no longer of the " + group + " (left it or was expelled)?",
                    Change.of("leave").who(World.HERO).group(group).how(role.toLowerCase().contains("expel") || role.toLowerCase().contains("cast out")
                            || role.toLowerCase().contains("banish") ? "expelled" : "left").build()));
        }
        return out;
    }

    /** A rank's tier, to tell a real change from wording: outer, inner, core, elder, master; null when none is said. */
    static String tier(String rank) {
        if (rank == null) return null;
        String r = rank.toLowerCase();
        if (r.matches(".*\\b(sect master|sect leader|patriarch|matriarch|head)\\b.*")) return "master";
        if (r.matches(".*\\b(elder|deacon|protector|steward)\\b.*")) return "elder";
        if (r.matches(".*\\b(core|true|direct|personal|elite|legacy)\\b.*")) return "core";
        if (r.matches(".*\\binner\\b.*")) return "inner";
        if (r.matches(".*\\b(outer|registered|probationary|servant|handyman)\\b.*")) return "outer";
        return null;
    }
}
