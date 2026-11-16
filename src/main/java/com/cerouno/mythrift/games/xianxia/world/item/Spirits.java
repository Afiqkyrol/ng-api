package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle5.Attr;
import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.common.Rng;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Artifact spirits (docs/games/xianxia/29-abodes-founding-and-lords.md, section 4): a named treasure may carry a dormant
 * spirit that wakes after fights won with it worn and grows in stages. The engine sets every number; the spirit's name
 * and voice are flavour (a name table here, with a hook for the AI card writer, 21-ai-discovery.md).
 */
public final class Spirits {

    private Spirits() {
    }

    /** Fights won with the treasure worn: to wake (half if soul-bound), to be Aware, to be Kindred. */
    public static final int AWAKEN = 30, AWAKEN_BOUND = 15, AWARE = 100, KINDRED = 250;
    /** The chance an auction lot of tier 4 or higher carries a dormant spirit. */
    public static final double LOT_CHANCE = 0.05;
    public static final int LOT_MIN_TIER = 4;
    /** Aware and Kindred each add this share to the fight attributes the treasure leans on. */
    public static final double STAGE_SHARE = 0.05;

    public enum Stage { DORMANT, AWAKENED, AWARE, KINDRED }

    /** A spirit in a treasure (by the item's key, kept in step when the item is refined). */
    public static class Spirit {
        public String item;
        public String name;
        /** Its temper: how it speaks (proud, gentle, wry, fierce, ancient). */
        public String temper;
        public int wins;
        public Stage stage = Stage.DORMANT;
        /** The treasure was worn through a breakthrough (Kindred needs it). */
        public boolean throughBreakthrough;

        public Spirit() {
        }
    }

    private static final String[] FIRST = {"Ember", "Frost", "Jade", "Iron", "Cloud", "Moon", "Thunder", "Ash", "Dawn", "Silent",
            "Crimson", "Azure", "Old", "Hollow", "Bright"};
    private static final String[] SECOND = {"Whisper", "Fang", "Heart", "Wing", "Eye", "Sorrow", "Lotus", "Bell", "Tide", "Scale",
            "Root", "Flame", "Shadow", "Crane", "Echo"};
    private static final String[] TEMPERS = {"proud", "gentle", "wry", "fierce", "ancient"};

    /** A new dormant spirit for a treasure: its name and temper from the table (the AI may rename and voice it). */
    public static Spirit create(String itemKey, Rng rng) {
        Spirit s = new Spirit();
        s.item = itemKey;
        s.name = FIRST[rng.nextInt(FIRST.length)] + " " + SECOND[rng.nextInt(SECOND.length)];
        s.temper = TEMPERS[rng.nextInt(TEMPERS.length)];
        return s;
    }

    public static Spirit of(List<Spirit> spirits, String itemKey) {
        if (itemKey == null) return null;
        for (Spirit s : spirits) if (s.item.equals(itemKey)) return s;
        return null;
    }

    /** Fights still to win before its next stage, or 0 at the top (or when only a breakthrough is missing). */
    public static int toNext(Spirit s, boolean bound) {
        return switch (s.stage) {
            case DORMANT -> Math.max(0, (bound ? AWAKEN_BOUND : AWAKEN) - s.wins);
            case AWAKENED -> Math.max(0, AWARE - s.wins);
            case AWARE -> Math.max(0, KINDRED - s.wins);
            case KINDRED -> 0;
        };
    }

    /**
     * A fight won: every spirit whose treasure is worn counts it and may grow. Only one spirit is awake at a time: a
     * second stays dormant however many fights it has. Returns the lines to show (a spirit waking or growing).
     */
    public static List<String> onWin(List<Spirit> spirits, Collection<String> worn, Set<String> bound, Set<String> owned) {
        List<String> lines = new ArrayList<>();
        for (Spirit s : spirits) {
            if (!worn.contains(s.item)) continue;
            s.wins++;
            Stage before = s.stage;
            boolean isBound = bound.contains(s.item);
            if (s.stage == Stage.DORMANT && s.wins >= (isBound ? AWAKEN_BOUND : AWAKEN) && !otherAwake(spirits, s, owned)) {
                s.stage = Stage.AWAKENED;
            }
            if (s.stage == Stage.AWAKENED && s.wins >= AWARE) s.stage = Stage.AWARE;
            if (s.stage == Stage.AWARE && s.wins >= KINDRED && s.throughBreakthrough) s.stage = Stage.KINDRED;
            if (s.stage != before) lines.add(voice(s));
        }
        return lines;
    }

    /** A breakthrough taken with the treasure worn: Kindred needs one. Returns lines for spirits that grow from it. */
    public static List<String> onBreakthrough(List<Spirit> spirits, Collection<String> worn) {
        List<String> lines = new ArrayList<>();
        for (Spirit s : spirits) {
            if (!worn.contains(s.item)) continue;
            s.throughBreakthrough = true;
            if (s.stage == Stage.AWARE && s.wins >= KINDRED) {
                s.stage = Stage.KINDRED;
                lines.add(voice(s));
            }
        }
        return lines;
    }

    private static boolean otherAwake(List<Spirit> spirits, Spirit self, Set<String> owned) {
        for (Spirit s : spirits) if (s != self && s.stage != Stage.DORMANT && owned.contains(s.item)) return true;
        return false;
    }

    /** What the spirit says on reaching its stage (flavour; the AI may replace it). */
    public static String voice(Spirit s) {
        String say = switch (s.temper == null ? "" : s.temper) {
            case "proud" -> switch (s.stage) {
                case AWAKENED -> "\"Finally, a hand worth waking for.\"";
                case AWARE -> "\"I see what you see now. Try to keep up.\"";
                case KINDRED -> "\"We are one blade, one will. Don't make me regret it.\"";
                default -> "";
            };
            case "gentle" -> switch (s.stage) {
                case AWAKENED -> "\"You've carried me so far. Thank you.\"";
                case AWARE -> "\"I feel your breath when you fight. I'll guard it.\"";
                case KINDRED -> "\"Wherever you go, I go.\"";
                default -> "";
            };
            case "wry" -> switch (s.stage) {
                case AWAKENED -> "\"Thirty fights to wake me? You could have just asked.\"";
                case AWARE -> "\"Left, then right, then duck. You're welcome.\"";
                case KINDRED -> "\"Fine. You're stuck with me.\"";
                default -> "";
            };
            case "fierce" -> switch (s.stage) {
                case AWAKENED -> "\"Blood. More.\"";
                case AWARE -> "\"I know their weak points. Strike there.\"";
                case KINDRED -> "\"Nothing stands before us.\"";
                default -> "";
            };
            default -> switch (s.stage) {
                case AWAKENED -> "\"Ten thousand years I slept. Who calls?\"";
                case AWARE -> "\"Your Dao is young. I remember older ones.\"";
                case KINDRED -> "\"I will walk the Wheel beside you.\"";
                default -> "";
            };
        };
        String stage = switch (s.stage) {
            case AWAKENED -> "wakes";
            case AWARE -> "becomes Aware";
            case KINDRED -> "becomes Kindred";
            default -> "stirs";
        };
        return "The spirit in your treasure, " + s.name + ", " + stage + ". " + say;
    }

    // ---- What it does in a fight (engine numbers) ----

    /** Awakened and up: the treasure fights a grade higher (Peak stays Peak). */
    public static Gear.Weapon weapon(Gear.Weapon w, Spirit s) {
        if (w == null || s == null || s.stage == Stage.DORMANT) return w;
        return new Gear.Weapon(w.type(), w.tier(), up(w.grade()));
    }

    public static Gear.Armour armour(Gear.Armour a, Spirit s) {
        if (a == null || s == null || s.stage == Stage.DORMANT) return a;
        return new Gear.Armour(a.type(), a.tier(), up(a.grade()));
    }

    private static Gear.Grade up(Gear.Grade g) {
        return g == Gear.Grade.PEAK ? g : Gear.Grade.values()[g.ordinal() + 1];
    }

    /**
     * Aware and Kindred: the fight attributes the treasure leans on grow by 5% each stage. A weapon sharpens the hand
     * (Strength and Essence, then Agility and Comprehension at Kindred); armour hardens the body (Vitality, Physique and
     * Divine Sense, then Vitality again at Kindred).
     */
    public static Map<Attr, Double> attrs(Map<Attr, Double> base, Spirit weapon, Spirit armour) {
        Map<Attr, Double> out = new EnumMap<>(Attr.class);
        out.putAll(base);
        if (weapon != null) {
            if (weapon.stage.ordinal() >= Stage.AWARE.ordinal()) grow(out, STAGE_SHARE, Attr.STRENGTH, Attr.ESSENCE);
            if (weapon.stage == Stage.KINDRED) grow(out, STAGE_SHARE, Attr.AGILITY, Attr.COMPREHENSION);
        }
        if (armour != null) {
            if (armour.stage.ordinal() >= Stage.AWARE.ordinal()) grow(out, STAGE_SHARE, Attr.VITALITY, Attr.PHYSIQUE, Attr.DIVINE_SENSE);
            if (armour.stage == Stage.KINDRED) grow(out, STAGE_SHARE, Attr.VITALITY);
        }
        return out;
    }

    private static void grow(Map<Attr, Double> m, double share, Attr... attrs) {
        for (Attr a : attrs) m.computeIfPresent(a, (k, v) -> v * (1 + share));
    }

    /** What the stage gives, in a line for the UI. */
    public static String gives(Spirit s, boolean weapon) {
        return switch (s.stage) {
            case DORMANT -> "Dormant: nothing yet";
            case AWAKENED -> "Fights a grade higher";
            case AWARE -> "A grade higher; " + (weapon ? "Strength and Essence" : "Vitality, Physique and Divine Sense") + " +5%";
            case KINDRED -> "A grade higher; " + (weapon ? "Strength, Essence, Agility and Comprehension" : "Physique and Divine Sense +5%, Vitality") + " +5%"
                    + (weapon ? "" : " +10%");
        };
    }

    /** On death: a soul-bound treasure's spirit remembers its stage; any other falls dormant again. */
    public static Spirit remembered(Spirit s, boolean bound) {
        Spirit m = new Spirit();
        m.item = s.item;
        m.name = s.name;
        m.temper = s.temper;
        if (bound) {
            m.wins = s.wins;
            m.stage = s.stage;
            m.throughBreakthrough = s.throughBreakthrough;
        }
        return m;
    }
}
