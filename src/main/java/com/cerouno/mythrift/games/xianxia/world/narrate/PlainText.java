package com.cerouno.mythrift.games.xianxia.world.narrate;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;

/**
 * The plain-text lines shown when a scene isn't narrated (docs/games/xianxia/13-events-and-narrator.md): short,
 * in the world's voice, numbers kept to the essentials (20-setting-and-tone.md).
 */
public final class PlainText {

    /** The world's calendar starts in Year 3,012 of the Decline (20-setting-and-tone.md). */
    public static final int START_YEAR = 3012;

    private PlainText() {
    }

    public static String date(int day) {
        int year = START_YEAR + day / Cultivation.DAYS_PER_YEAR;
        return "Year " + String.format("%,d", year) + " of the Decline, day " + (day % Cultivation.DAYS_PER_YEAR + 1);
    }

    public static String rootName(String root) {
        return root.equals(Realms.QI) ? "Qi Refining" : "Body Refining";
    }

    public static String realmName(String root, int level) {
        int realm = Realms.realm(level);
        return root.equals(Realms.QI) ? Realms.qiName(realm) : Realms.bodyName(realm);
    }

    public static String birth(CharacterSheet sheet, String originName) {
        return sheet.name + ", sixteen years old. " + originName + ". The road starts here.";
    }

    public static String span(int days) {
        if (days >= Cultivation.DAYS_PER_YEAR * 2) return String.format("%,d years", days / Cultivation.DAYS_PER_YEAR);
        if (days >= 60) return (days / 30) + " months";
        return days + (days == 1 ? " day" : " days");
    }

    public static String meditation(Cultivation.Meditation m, CharacterSheet sheet) {
        String root = rootName(m.root());
        StringBuilder text = new StringBuilder("You meditate on " + root + " for " + span(m.days()) + ".");
        if (m.toLevel() > m.fromLevel()) {
            int gained = m.toLevel() - m.fromLevel();
            text.append(gained == 1 ? " One layer opens." : " " + gained + " layers open.");
            text.append(" ").append(realmName(m.root(), m.toLevel())).append(", layer ").append(layer(m.toLevel())).append(".");
        }
        switch (m.stop()) {
            case BREAKTHROUGH_READY -> text.append(" Your ").append(root).append(" presses against the edge of its realm. A breakthrough waits.");
            case MAX_LEVEL -> text.append(" There is nowhere further for it to go.");
            case OLD_AGE -> text.append(" Your breath grows thin. You never open your eyes again.");
            default -> {
            }
        }
        return text.toString();
    }

    public static String breakthrough(Cultivation.Breakthrough b) {
        String heart = b.heartDemonPassed() ? "" : "Old doubts rise in the dark, and you falter. ";
        return switch (b.outcome()) {
            case SUCCESS -> heart + "The Qi folds in on itself, once, twice, and holds. " + realmName(b.root(), b.toLevel()) + ".";
            case FAILURE -> heart + "The flow tears loose in your meridians. You fall back, bleeding from the mouth. A Heavy injury.";
            case BAD_FAILURE -> heart + "The breakthrough collapses. Your " + rootName(b.root()) + " falls back a layer, and your meridians burn. A Heavy injury.";
        };
    }

    public static String rest(int days, boolean healed) {
        return "You rest for " + span(days) + "." + (healed ? " The injury has healed." : "");
    }

    public static String death(CharacterSheet sheet, int age) {
        return sheet.name + " dies of old age at " + age + ". The Wheel turns.";
    }

    private static int layer(int level) {
        return (level - 1) % 10 + 1;
    }
}
