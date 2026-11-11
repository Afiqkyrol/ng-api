package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Numbers in the calculation that only Appraisal Eye may show: someone else's HP, level, armor or resistances. They're stored marked
 * with whose sheet section they belong to, and shown only once that section is appraised, so appraising later uncovers past turns too.
 */
public final class Hidden {

    public static final String HP_LEVEL = "hp_level";
    public static final String COMBAT = "combat";
    public static final String AFFINITY = "affinity";
    public static final String UNKNOWN = "?";

    private static final Pattern MARK = Pattern.compile("⟦(enemy|person):(\\d+):([a-z_]+):([^⟧]*)⟧");

    private Hidden() {
    }

    public static String of(DtEncounterEnemy enemy, String section, Object value) {
        // An enemy who is a known person has the person's sheet.
        if (enemy.getNpc() != null) return mark(Appraisal.PERSON, enemy.getNpc().getId(), section, value);
        return mark(Appraisal.ENEMY, enemy.getId(), section, value);
    }

    /** The avatar's own numbers are never hidden. */
    public static String of(DtCharacter person, String section, Object value) {
        if (Boolean.TRUE.equals(person.getIsPlayer())) return String.valueOf(value);
        return mark(Appraisal.PERSON, person.getId(), section, value);
    }

    private static String mark(String kind, Long id, String section, Object value) {
        return "⟦" + kind + ":" + id + ":" + section + ":" + value + "⟧";
    }

    /** The text the player sees: each marked number, or ? where that section hasn't been appraised. */
    public static String reveal(String text, Predicate<String> flagSet) {
        if (text == null || text.indexOf('⟦') < 0) return text;
        Map<String, Boolean> known = new HashMap<>();
        Matcher m = MARK.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String key = "appraised:" + m.group(1) + ":" + m.group(2) + ":" + m.group(3);
            boolean seen = known.computeIfAbsent(key, flagSet::test);
            m.appendReplacement(out, Matcher.quoteReplacement(seen ? m.group(4) : UNKNOWN));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Every number shown, for the engine's own use. */
    public static String plain(String text) {
        return reveal(text, key -> true);
    }
}
