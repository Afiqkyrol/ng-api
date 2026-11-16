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

    public static String stipend(com.cerouno.mythrift.games.xianxia.world.sect.Sects.Stipend pay, String rank) {
        return "The sect's steward counts out your stipend as " + ("AEIOU".indexOf(rank.charAt(0)) >= 0 ? "an " : "a ") + rank.toLowerCase() + ": "
                + pay.stones() + (pay.stones() == 1 ? " spirit stone" : " spirit stones")
                + (pay.weeks() == 1 ? " for the week." : " for " + pay.weeks() + " weeks.");
    }

    public static String meditation(Cultivation.Meditation m, CharacterSheet sheet) {
        String root = rootName(m.root());
        StringBuilder text = new StringBuilder("You meditate on " + root + " for " + span(m.days()) + ".");
        if (m.stonesUsed() > 0) {
            text.append(" ").append(m.stonesUsed()).append(m.stonesUsed() == 1 ? " spirit stone crumbles" : " spirit stones crumble")
                    .append(" to dust as you draw their Qi.");
        }
        if (m.slowDays() > 0) {
            text.append(m.stonesUsed() > 0 ? " Then the stones run out, and " : " Without spirit stones, ")
                    .append(m.stonesUsed() > 0 ? "for " + span(m.slowDays()) + " the thin Qi of the air comes slowly."
                            : "you draw only the thin Qi of the air: a quarter of the speed.");
        }
        if (m.toLevel() > m.fromLevel()) {
            int gained = m.toLevel() - m.fromLevel();
            text.append(gained == 1 ? " One layer opens." : " " + gained + " layers open.");
            text.append(" ").append(realmName(m.root(), m.toLevel())).append(", layer ").append(layer(m.toLevel())).append(".");
        }
        switch (m.stop()) {
            case BREAKTHROUGH_READY -> text.append(" Your ").append(root).append(" presses against the edge of its realm. A breakthrough waits.");
            case MAX_LEVEL -> text.append(" There is nowhere further for it to go.");
            case OLD_AGE -> text.append(" Your breath grows thin. You never open your eyes again.");
            case STONES_SPENT -> text.append(" The stones you set out are spent, and you open your eyes.");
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
            case TRIBULATION -> heart + "The Qi folds and holds, and the sky notices. Clouds gather over you, black and turning. "
                    + "Heaven's Tribulation: survive the lightning and " + realmName(b.root(), b.toLevel()) + " is yours. There is no running.";
        };
    }

    /** The heart demon of a life's first breakthrough, by where the life began (28-first-hour.md). */
    public static String heartDemon(String origin, boolean fatherMissing, boolean passed) {
        String key = origin == null ? "" : origin;
        return switch (key) {
            case "village_orphan" -> "In the dark behind your eyes the headman's son is at the well again, grinning, holding your bowl "
                    + "just out of reach. \"Nobody,\" he says. \"You were always nobody.\" "
                    + (passed ? "You look at him until he's only a boy, and then only a memory. The bowl was never worth the fight."
                    : "Your hands curl. You'd trade the breakthrough for one more chance at him, and for a moment, you do.");
            case "hunter" -> (fatherMissing
                    ? "Your father stands at the treeline with his bow unstrung, the way he did the morning he didn't come back. "
                    : "Your father stands at the treeline with his bow unstrung, watching you the way he watches deer. ")
                    + "He doesn't say anything. He never did. "
                    + (passed ? "You let him walk into the trees. Whatever's out there, you'll meet it with your eyes open."
                    : "You follow him into the trees, and your Qi follows you, away from where it should go.");
            case "outer_disciple" -> "Zhao Wen's laugh, the first morning at the gate, the broom in your hands. It echoes until it "
                    + "fills the whole cave. "
                    + (passed ? "Let him laugh. The broom is in a corner somewhere, and you are here."
                    : "You can't stop hearing it. Every breath you draw, he's laughing at it.");
            default -> "Every doubt you've carried since sixteen comes to sit with you in the dark. "
                    + (passed ? "You let them talk until they run out of things to say."
                    : "One of them is right, and you can't stop listening.");
        };
    }

    /** The night of the world's first breakthrough that holds: the first glimpse of the Unbroken Thread. */
    public static String firstThreadDream() {
        return "That night you dream of a valley of broken swords under a red sky. Through all of it runs a single thread of light, "
                + "taut, as if something at the far end is pulling. You wake with your face wet, and no idea why.";
    }

    public static String tribulationPassed(String root, int level, int daoHeart) {
        return "The last bolt breaks on you and the clouds tear open on a clear sky. " + realmName(root, level)
                + ". What came through the lightning is harder than what went in: Dao Heart +" + daoHeart + ".";
    }

    public static String tribulationHeld() {
        return "The clouds thin before the last bolt falls. Heaven has not finished with you, but it has stopped for now. "
                + "The breakthrough didn't hold; try again when you are ready.";
    }

    public static String ascensionCalled() {
        return "You stand at the lip of the Rift and let your Qi rise. The crack in the sky answers: the last tribulation, "
                + "the one that has killed every cultivator for three thousand years. There is no running.";
    }

    public static String ascended(CharacterSheet sheet) {
        return "The last bolt passes through you and keeps going, into the ground, into the past. You are still standing. "
                + "The Rift opens like a door, and " + sheet.name + " steps through it. The first Ascension in three thousand years. "
                + "The Wheel turns, but it will remember this one.";
    }

    public static String rest(int days, boolean healed) {
        return "You rest for " + span(days) + "." + (healed ? " The injury has healed." : "");
    }

    /** Shown once per realm when a life reaches 90% of its lifespan (07-death-and-reincarnation.md). */
    public static String oldAgeWarning(CharacterSheet sheet, int day) {
        int left = Cultivation.lifespanYears(sheet) - Cultivation.age(sheet, day);
        return "Your hair has gone white at the temples, and the cold reaches your bones sooner than it used to. "
                + (left <= 1 ? "A year at most, unless you break through." : "Perhaps " + left + " years remain, unless you break through.");
    }

    public static String death(CharacterSheet sheet, int age) {
        return sheet.name + " dies of old age at " + age + ". The Wheel turns.";
    }

    // ---- Exploring, travel and fights ----

    /** "green_reed_sect" → "Green Reed Sect". */
    /** "a" or "an" before a word, by its first letter. */
    public static String article(String word) {
        return word != null && !word.isEmpty() && "AEIOUaeiou".indexOf(word.charAt(0)) >= 0 ? "an" : "a";
    }

    /** An English plural of a name's last word: Grey Wolf → Grey Wolves, Mine Corpse → Mine Corpses, Crab → Crabs. */
    public static String plural(String name) {
        if (name == null || name.isEmpty()) return "";
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith("man")) return name.substring(0, name.length() - 3) + "men";
        if (lower.endsWith("lf") || lower.endsWith("af")) return name.substring(0, name.length() - 1) + "ves";
        if (lower.endsWith("s") || lower.endsWith("x") || lower.endsWith("ch") || lower.endsWith("sh")) return name + "es";
        if (lower.endsWith("y") && lower.length() > 1 && "aeiou".indexOf(lower.charAt(lower.length() - 2)) < 0) {
            return name.substring(0, name.length() - 1) + "ies";
        }
        return name + "s";
    }

    public static String label(String id) {
        if (id == null || id.isBlank()) return "";
        StringBuilder out = new StringBuilder();
        for (String word : id.split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase());
        }
        return out.toString();
    }

    /** "wolf_pelt@MID" → "Wolf Pelt (Mid)". */
    public static String itemName(String id) {
        int tilde = id.indexOf('~');
        if (tilde > 0) return itemName(id.substring(0, tilde)) + ", " + label(id.substring(tilde + 1)).toLowerCase(java.util.Locale.ROOT);
        int at = id.indexOf('@');
        return at < 0 ? label(id) : label(id.substring(0, at)) + " (" + label(id.substring(at + 1)) + ")";
    }

    public static String items(java.util.Map<String, Integer> items) {
        return String.join(", ", items.entrySet().stream()
                .map(e -> itemName(e.getKey()) + (e.getValue() > 1 ? " ×" + e.getValue() : "")).toList());
    }

    private static String ordinalDay(int n) {
        String[] words = {"first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth"};
        return n >= 1 && n <= words.length ? words[n - 1] : n + "th";
    }

    /**
     * @param fightOnDay the day of the outing a fight broke out on, or 0
     */
    public static String explore(String region, int days, java.util.Map<String, Integer> gathered, int fightOnDay, String fightLabel) {
        StringBuilder text = new StringBuilder();
        if (fightOnDay > 0) {
            text.append(fightOnDay == 1 ? "You set out into " + region + "." : "You spend " + span(fightOnDay - 1) + " in " + region + ".");
        } else {
            text.append("You spend ").append(span(days)).append(" exploring ").append(region).append(".");
        }
        if (!gathered.isEmpty()) text.append(" You gather ").append(items(gathered)).append(".");
        if (fightOnDay > 0) {
            text.append(fightOnDay == 1 ? " Before the day is out, " : " On the " + ordinalDay(fightOnDay) + " day, ")
                    .append(lower(fightLabel)).append(single(fightLabel) ? " finds you." : " find you.");
        } else if (gathered.isEmpty()) {
            text.append(" Nothing comes of it.");
        }
        return text.toString();
    }

    public static String travel(String from, String to, int days, boolean arrived) {
        return arrived ? "You take the road from " + from + ". " + span(days) + " later you reach " + to + "."
                : "You take the road from " + from + " toward " + to + ".";
    }

    public static String roadFight(String to, int dayOnRoad, String fightLabel) {
        return "On the " + ordinalDay(dayOnRoad) + " day of the road to " + to + ", " + lower(fightLabel) + (single(fightLabel) ? " blocks the way." : " block the way.");
    }

    public static String arrive(String to, int days) {
        return days > 0 ? span(days) + " more on the road, and you reach " + to + "." : "You reach " + to + ".";
    }

    public static String fightEnd(String label, int rounds, com.cerouno.mythrift.games.xianxia.world.explore.Encounters.Aftermath a) {
        StringBuilder text = new StringBuilder();
        switch (a.outcome()) {
            case PLAYER_WIN -> text.append("It's over in ").append(rounds).append(rounds == 1 ? " round. " : " rounds. ")
                    .append(label).append(", dealt with.");
            case ENEMY_FLED -> text.append("After ").append(rounds).append(rounds == 1 ? " round" : " rounds")
                    .append(" they break and run.");
            case PLAYER_FLED -> {
                if (a.injury() == null) text.append("You get away clean. Nothing gained, nothing lost but breath.");
                else text.append("You get away, but not whole. A ").append(a.injury().label()).append(" injury.");
            }
            case DRAW -> text.append("After ").append(rounds).append(" rounds both sides draw back, too tired to finish it.");
            case ENEMY_WIN -> {
                // A rival's duel to first blood: the only defeat that leaves a Light injury and nothing taken
                if (a.injury() == com.cerouno.mythrift.games.xianxia.world.life.Injury.LIGHT && a.layerLost() == null) {
                    text.append("First blood goes to them. They step back, satisfied, and leave you to your pride. A ")
                            .append(a.injury().label()).append(" injury.");
                    break;
                }
                text.append(a.stones() < 0 ? "You go down. When you come to, they're gone, and so is some of your purse." : "You go down. When you come to, they're gone.");
                if (a.injury() != null) text.append(" A ").append(a.injury().label()).append(" injury.");
                if (a.stones() < 0) text.append(" ").append(-a.stones()).append(" stones lost.");
                if (a.itemsLost() != null && !a.itemsLost().isEmpty()) {
                    text.append(" They took ").append(items(a.itemsLost())).append(".");
                }
            }
        }
        if (a.layerLost() != null) {
            var loss = a.layerLost();
            text.append(" Your ").append(rootName(loss.root())).append(" falls from ")
                    .append(realmName(loss.root(), loss.fromLevel())).append(", layer ").append(layer(loss.fromLevel()))
                    .append(", to ").append(realmName(loss.root(), loss.toLevel())).append(", layer ").append(layer(loss.toLevel()))
                    .append(": a layer of cultivation lost.");
        }
        if (a.gain() != null && a.cycles() > 0) {
            text.append(String.format(java.util.Locale.ROOT, " The fight settles into your %s (%.1f cycles).", rootName(a.gain().root()), a.cycles()));
            if (a.gain().toLevel() > a.gain().fromLevel()) {
                text.append(" ").append(realmName(a.gain().root(), a.gain().toLevel())).append(", layer ").append(layer(a.gain().toLevel())).append(".");
            }
        }
        if (!a.items().isEmpty()) text.append(" You take ").append(items(a.items())).append(".");
        if (a.stones() > 0) text.append(" ").append(a.stones()).append(" spirit stones.");
        return text.toString();
    }

    /** A killer's fight begins: it means to kill, it can be fled, losing is death. */
    public static String lethal(String label) {
        return label + (single(label) ? " means" : " mean") + " to kill you. This is a fight to the death: if it goes"
                + " badly, flee while you can.";
    }

    private static boolean single(String label) {
        return label.startsWith("A ") || label.startsWith("An ");
    }

    private static String lower(String label) {
        return label.isEmpty() ? label : Character.toLowerCase(label.charAt(0)) + label.substring(1);
    }

    private static int layer(int level) {
        return (level - 1) % 10 + 1;
    }
}
