package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;
import com.cerouno.mythrift.games.xianxia.world.realm.SecretRealms;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a stretch of seclusion costs in the world, so that time is felt: the secret realm openings that close while you
 * sit, and the people you know who reach the end of their years. The meditation preview asks it about the days ahead;
 * the seclusion report about the days just spent. Pure rules over the world's state.
 */
public final class Seclusion {

    private Seclusion() {
    }

    /** Facts that make an NPC someone whose old age is worth a warning. */
    static final Set<String> CLOSE = Set.of("master", "disciple", "friend", "sworn", "owes_you", "you_owe", "grudge",
            "sworn_enemy", "rival");

    /** Openings listed per realm before they're summed up as a count. */
    private static final int MAX_LISTED = 1;

    /** A secret realm opening that closes inside the window. {@code count} openings of it do. */
    public record Closing(String realm, int firstStart, int firstEnd, int count) {
    }

    /**
     * The openings of the secret realms this character may enter (its realm cap and sect allow it) that end inside
     * {@code (from, to]} and haven't been entered.
     */
    public static List<Closing> realmsClosing(List<SecretRealms.Realm> realms, Map<String, Boolean> flags, CharacterSheet sheet,
                                              int from, int to) {
        List<Closing> out = new ArrayList<>();
        for (SecretRealms.Realm realm : realms) {
            if (realm.sect() != null && !realm.sect().equals(sheet.sect)) continue;
            if (Realms.realm(Math.max(1, sheet.qi())) > realm.realmCap() || Realms.realm(Math.max(1, sheet.body())) > realm.realmCap()) continue;
            SecretRealms.Opening o = SecretRealms.next(realm, from);
            SecretRealms.Opening first = null;
            int count = 0;
            // Openings come every cycleYears (at least a year), so a long window is counted, not walked opening by opening
            while (o.endDay() <= to) {
                if (o.endDay() > from && !Boolean.TRUE.equals(flags.get(SecretRealms.enteredFlag(realm, o.index())))) {
                    if (first == null) first = o;
                    count++;
                }
                o = SecretRealms.next(realm, o.endDay());
                if (count > 200) break;
            }
            if (first != null) out.add(new Closing(realm.name(), first.startDay(), first.endDay(), count));
        }
        return out;
    }

    /** A person you know who reaches the end of their years inside the window. */
    public record Passing(String name, int ageThen, int day) {
    }

    /** NPCs who hold something about you (a master, a friend, a grudge, a rival) whose lifespan ends in {@code (from, to]}. */
    public static List<Passing> passings(List<Npc> npcs, Set<Integer> companions, int from, int to) {
        List<Passing> out = new ArrayList<>();
        for (Npc n : npcs) {
            if (!n.alive) continue;
            if (!companions.contains(n.id) && n.facts.stream().noneMatch(CLOSE::contains)) continue;
            int lifespan = NpcTicks.lifespan(n);
            int end = n.bornDay + lifespan * Cultivation.DAYS_PER_YEAR;
            if (end > from && end <= to) out.add(new Passing(n.name, lifespan, end));
        }
        out.sort(java.util.Comparator.comparingInt(Passing::day));
        return out;
    }

    /** The preview's lines: what the days ahead would cost, said from today. */
    public static List<String> warnings(List<Closing> closing, List<Passing> passing, List<String> other, int from) {
        List<String> out = new ArrayList<>(other);
        for (Closing c : closing) {
            String when = c.firstStart() <= from ? "is open now" : "opens in " + PlainText.span(c.firstStart() - from);
            out.add(c.count() <= MAX_LISTED
                    ? c.realm() + " " + when + " and closes before you're done."
                    : c.realm() + " opens and closes " + c.count() + " times while you sit.");
        }
        for (Passing p : passing) {
            out.add(p.name() + " reaches the end of their years (" + p.ageThen() + ") in " + PlainText.span(p.day() - from) + ".");
        }
        return out;
    }

    /** The report's lines: what the days just spent cost, said in the past. */
    public static List<String> missed(List<Closing> closing) {
        List<String> out = new ArrayList<>();
        for (Closing c : closing) {
            out.add(c.count() == 1
                    ? c.realm() + " opened and closed without you."
                    : c.realm() + " opened and closed " + c.count() + " times without you.");
        }
        return out;
    }
}
