package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Gear;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cultivation Life's numbers, all from docs/games/cultivation/01-design.md (the player confirmed them 2026-11-30): battle
 * prowess, fights by ratio, wounds and healing, cultivation per hour, realm gates and tribulations, grades and prices.
 * Pure functions: the AI never does this arithmetic.
 */
final class CultivationRules {

    private CultivationRules() {
    }

    static final String[] REALMS = {"Mortal", "Qi Condensation", "Foundation Establishment", "Golden Core", "Nascent Soul",
            "Spirit Severing", "Void Refining", "Body Integration", "Mahayana", "Tribulation Transcendence"};
    static final int TOP_REALM = 9;
    private static final String[] STAGES = {"early", "middle", "late", "peak"};
    static final String[] GRADES = {"Mortal", "Earth", "Heaven", "Immortal"};
    private static final String[] STEPS = {"low", "mid", "high", "peak"};

    /**
     * A Random for a fixed seed whose first draws differ for neighbouring seeds: java.util.Random's first draw is nearly
     * the same for seeds one apart, so day-by-day visit rolls never came up (the 30 Nov tests).
     */
    static java.util.Random seeded(long seed) {
        return new java.util.Random(new java.util.SplittableRandom(seed).nextLong());
    }

    // ----- Realms and stages -----

    static int stages(int realm) {
        return realm == 0 ? 1 : realm == 1 ? 9 : 4;
    }

    static String realmName(int realm, int stage) {
        if (realm <= 0) return "Mortal";
        if (realm == 1) return "Qi Condensation " + ordinal(stage) + " layer";
        return REALMS[Math.min(realm, TOP_REALM)] + ", " + STAGES[Math.max(0, Math.min(3, stage - 1))] + " stage";
    }

    static String shortRealm(int realm, int stage) {
        if (realm <= 0) return "Mortal";
        if (realm == 1) return "QC" + stage;
        String[] abbr = {"", "QC", "Foundation", "Golden Core", "Nascent Soul", "Spirit Severing", "Void Refining",
                "Body Integration", "Mahayana", "Tribulation"};
        return abbr[Math.min(realm, TOP_REALM)] + " " + STAGES[Math.max(0, Math.min(3, stage - 1))];
    }

    private static String ordinal(int n) {
        String[] o = {"", "1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th"};
        return n >= 1 && n <= 9 ? o[n] : n + "th";
    }

    /** Lifespan in years by realm: mortal 80 … Tribulation Transcendence 32,000. */
    static int lifespan(int realm) {
        int[] years = {80, 120, 200, 500, 1000, 2000, 4000, 8000, 16000, 32000};
        return years[Math.max(0, Math.min(TOP_REALM, realm))];
    }

    private static final Pattern QC_LAYER = Pattern.compile("(?i)(\\d)\\s*(?:st|nd|rd|th)?\\s*(?:layer|level|stage)|(?:layer|level)\\s*(\\d)");
    private static final String[] ORDINAL_WORDS = {"first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth"};

    /**
     * A realm and stage from a line the story or a card wrote ("Qi Condensation 5th layer", "early Foundation
     * Establishment", "Golden Core, late stage"), or null when it names no realm.
     */
    static int[] parseRealm(String text) {
        if (text == null || text.isBlank()) return null;
        String t = text.toLowerCase(Locale.ROOT);
        int realm;
        if (t.contains("tribulation")) realm = 9;
        else if (t.contains("mahayana") || t.contains("great vehicle")) realm = 8;
        else if (t.contains("body integration") || t.contains("integration")) realm = 7;
        else if (t.contains("void refining") || t.contains("void")) realm = 6;
        else if (t.contains("spirit severing") || t.contains("soul severing") || t.contains("severing")) realm = 5;
        else if (t.contains("nascent")) realm = 4;
        else if (t.contains("golden core") || t.contains("core formation") || t.contains("core realm")) realm = 3;
        else if (t.contains("foundation")) realm = 2;
        else if (t.contains("qi condensation") || t.contains("qi refining") || t.contains("qi gathering") || t.matches(".*\\bqc\\s*\\d.*")) realm = 1;
        else if (t.contains("mortal") || t.contains("no cultivation") || t.contains("not a cultivator")) return new int[]{0, 0};
        else return null;
        int stage = 1;
        if (realm == 1) {
            Matcher m = QC_LAYER.matcher(t);
            if (m.find()) stage = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2));
            else {
                Matcher qc = Pattern.compile("qc\\s*(\\d)").matcher(t);
                if (qc.find()) stage = Integer.parseInt(qc.group(1));
                else for (int i = 0; i < ORDINAL_WORDS.length; i++) if (t.contains(ORDINAL_WORDS[i])) stage = i + 1;
                if (t.contains("peak") || t.contains("great circle") || t.contains("perfection")) stage = 9;
            }
            stage = Math.max(1, Math.min(9, stage));
        } else {
            if (t.contains("peak") || t.contains("perfection") || t.contains("great circle") || t.contains("consummation")) stage = 4;
            else if (t.contains("late")) stage = 3;
            else if (t.contains("middle") || t.contains("mid")) stage = 2;
        }
        return new int[]{realm, stage};
    }

    // ----- Grades: 4 grades × low / mid / high / peak = steps 0–15 -----

    static String gradeName(int step) {
        int s = Math.max(0, Math.min(15, step));
        return GRADES[s / 4] + "-" + STEPS[s % 4];
    }

    /** A grade step from what the story wrote ("Earth-grade mid", "Heaven high", "Mortal"); a bare grade is its low step. */
    static Integer parseGrade(String text) {
        if (text == null || text.isBlank()) return null;
        String t = text.toLowerCase(Locale.ROOT);
        int g = t.contains("immortal") ? 3 : t.contains("heaven") ? 2 : t.contains("earth") ? 1 : t.contains("mortal") ? 0 : -1;
        if (g < 0) return null;
        int sub = t.contains("peak") || t.contains("supreme") ? 3 : t.contains("high") || t.contains("upper") ? 2
                : t.contains("mid") || t.contains("middle") ? 1 : 0;
        return g * 4 + sub;
    }

    /** The grade ordinary cultivators of a realm and stage use (§4). */
    static int normStep(int realm, int stage) {
        return switch (Math.max(0, Math.min(TOP_REALM, realm))) {
            case 0 -> 0;
            case 1 -> stage <= 2 ? 0 : stage <= 4 ? 1 : stage <= 7 ? 2 : 3;
            case 2 -> stage <= 2 ? 4 : 5;
            case 3 -> stage <= 2 ? 6 : 7;
            case 4 -> stage <= 2 ? 8 : 9;
            case 5 -> stage <= 2 ? 10 : 11;
            case 6 -> 12;
            case 7 -> 13;
            case 8 -> 14;
            default -> 15;
        };
    }

    /** The realm a grade step needs for its full effect; below it gear gives half and an art stops at Medium. */
    static int requiredRealm(int step) {
        int s = Math.max(0, Math.min(15, step));
        if (s <= 3) return 1;
        if (s <= 5) return 2;
        if (s <= 7) return 3;
        if (s <= 9) return 4;
        if (s <= 11) return 5;
        return s - 6;
    }

    // ----- Battle prowess (§5) -----

    private static final double[] FULL = {8, 12, 16, 20, 25, 30, 35, 40, 50, 60, 70, 80, 100, 115, 130, 150};

    /** An attack art's or a weapon's bonus at Full, as a fraction (Earth-low +25% → 0.25). */
    static double fullValue(int step) {
        return FULL[Math.max(0, Math.min(15, step))] / 100.0;
    }

    static double baseBp(int realm, int stage) {
        if (realm <= 0) return 10;
        if (realm == 1) return 100 + 12.5 * (Math.max(1, Math.min(9, stage)) - 1);
        double[] f = {1.0, 1.3, 1.6, 2.0};
        return 1000 * Math.pow(10, Math.min(realm, TOP_REALM) - 2) * f[Math.max(0, Math.min(3, stage - 1))];
    }

    /** A mortal's prowess by age: a baby 1, a child 5, an adult 10–20. */
    static double mortalBp(double ageYears) {
        if (ageYears < 3) return 1;
        if (ageYears < 12) return 5;
        return 15;
    }

    static double methodMultiplier(Integer step) {
        if (step == null) return 1.0;
        double[] g = {1.0, 1.1, 1.25, 1.5};
        int s = Math.max(0, Math.min(15, step));
        return g[s / 4] + 0.02 * (s % 4);
    }

    /** The mastery an art can reach at his realm: below the realm its grade needs it stops at Medium, unless the System gave it. */
    static int masteryCap(Art a, int realm) {
        return Boolean.TRUE.equals(a.gift()) || realm >= requiredRealm(a.stepNow()) ? 3 : 2;
    }

    /** The elements an art may have (the memory step picks one for an art the story gives). */
    static final List<String> ELEMENTS = List.of("none", "metal", "wood", "water", "fire", "earth", "thunder", "ice", "wind",
            "space", "time", "darkness", "light", "yin", "yang");

    /**
     * Whether his root carries an art's element (§7): the five elements live in mixed and single roots of that element; a
     * variant art needs that variant root; yin, yang and no element suit anyone; the Chaos Body takes every element.
     */
    static boolean elementFits(String element, String root, String physique) {
        if (element == null || element.isBlank()) return true;
        String el = elementOf(element, null);
        if (el.equals("none") || el.equals("yin") || el.equals("yang")) return true;
        if (physique != null && physique.toLowerCase(Locale.ROOT).contains("chaos")) return true;
        String r = root == null ? "average" : root.toLowerCase(Locale.ROOT);
        boolean basic = List.of("metal", "wood", "water", "fire", "earth").contains(el);
        if (r.startsWith("genius:")) return r.substring(7).equals(el);
        if (r.startsWith("variant:")) return r.substring(8).equals(el);
        // A mixed root (average three, trash five elements) holds the basic elements, never a variant
        return basic;
    }

    /** The words a story uses for each element; a variant comes before the basic elements so "lightning" isn't "light". */
    private static final java.util.LinkedHashMap<String, java.util.regex.Pattern> ELEMENT_WORDS = new java.util.LinkedHashMap<>();
    static {
        String[][] words = {
                {"thunder", "thunder|lightning|thunderbolt"},
                {"ice", "ice|frost|frozen|snow|glacier|glacial|cold"},
                {"wind", "wind|gale|storm|breeze|tempest|cyclone"},
                {"space", "space|spatial|void"},
                {"time", "time|temporal|chrono"},
                {"darkness", "darkness|dark|shadow|shade|night|abyss"},
                {"light", "light|radiant|radiance|holy|dawn"},
                {"yin", "yin"},
                {"yang", "yang"},
                {"fire", "fire|flame|flames|blaze|blazing|burning|inferno|scorching|ember"},
                {"water", "water|wave|waves|tide|river|rain|ocean|sea"},
                {"earth", "earth|stone|mountain|rock|soil"},
                {"wood", "wood|vine|leaf|forest|tree|plant|verdant"},
                {"metal", "metal|steel|iron|bronze|golden metal"},
        };
        for (String[] w : words) ELEMENT_WORDS.put(w[0], java.util.regex.Pattern.compile("(?i)\\b(" + w[1] + ")\\b"));
    }

    /**
     * An art's element from what the memory step wrote, or from its name: "lightning" is thunder, "Shadow Claw" darkness.
     * Nothing that names an element is "none" (the 30 Nov QA: an unknown word was saved as no element and skipped the root rule).
     */
    static String elementOf(String element, String name) {
        for (String text : new String[]{element, name}) {
            if (text == null || text.isBlank()) continue;
            String t = text.toLowerCase(Locale.ROOT).trim();
            if (ELEMENTS.contains(t)) return t;
            for (var w : ELEMENT_WORDS.entrySet()) if (w.getValue().matcher(t).find()) return w.getKey();
        }
        return "none";
    }

    /** The mastery an art can reach for him: the realm gate, and past Medium only with a root that carries its element. */
    static int masteryCap(Art a, Sheet s) {
        int cap = masteryCap(a, s.realmNow());
        if (!Boolean.TRUE.equals(a.gift()) && !elementFits(a.element(), s.root(), s.physique())) cap = Math.min(cap, 2);
        return cap;
    }

    static double artValue(Art a, int realm, String physique) {
        return artValue(a, realm, physique, null);
    }

    static double artValue(Art a, int realm, String physique, String root) {
        int m = Math.min(a.masteryNow(), masteryCap(a, realm));
        if (root != null && !Boolean.TRUE.equals(a.gift()) && !elementFits(a.element(), root, physique)) m = Math.min(m, 2);
        if (m <= 0) return 0;
        double v = fullValue(a.stepNow()) * m / 3.0;
        // Nine Yin, Nine Yang and Pure Yang bodies: their element's arts +30%
        String el = a.element() == null ? "" : a.element().toLowerCase(Locale.ROOT);
        String p = physique == null ? "" : physique.toLowerCase(Locale.ROOT);
        if (p.contains("nine yin") && (el.contains("ice") || el.contains("water") || el.contains("yin"))) v *= 1.3;
        if ((p.contains("nine yang") || p.contains("pure yang")) && (el.contains("fire") || el.contains("light") || el.contains("yang"))) v *= 1.3;
        // The Thunder Body: thunder arts +30% (§11)
        if (p.contains("thunder") && el.contains("thunder")) v *= 1.3;
        return v;
    }

    private static double gearValue(Gear g, int realm, double share) {
        if (g == null) return 0;
        double v = fullValue(g.stepNow()) * share;
        return realm >= requiredRealm(g.stepNow()) ? v : v / 2;
    }

    /** Each accessory gives +2% and +0.5% a grade step, storage rings nothing; both together at most +10%. */
    static double accessoriesValue(List<Gear> accessories, int realm) {
        double sum = 0;
        for (Gear g : accessories) {
            if (g == null) continue;
            if (g.effect() != null && g.effect().toLowerCase(Locale.ROOT).contains("storage")) continue;
            double v = 0.02 + 0.005 * g.stepNow();
            sum += realm >= requiredRealm(g.stepNow()) ? v : v / 2;
        }
        return Math.min(0.10, sum);
    }

    static double woundFactor(double wound) {
        if (wound <= 0) return 1;
        if (wound <= 20) return 0.9;
        if (wound <= 45) return 0.75;
        if (wound <= 70) return 0.5;
        return 0.2;
    }

    static String woundLevel(double wound) {
        if (wound <= 0) return "Healthy";
        if (wound <= 20) return "Light";
        if (wound <= 45) return "Moderate";
        if (wound <= 70) return "Heavy";
        if (wound < 100) return "Crippled";
        return "Dead";
    }

    /** BP = Base × Method × (1 + best attack + ½ second + weapon + ⅓ armour + accessories + physique) × wound. */
    static double bp(Sheet s, double ageYears) {
        int realm = s.realmNow();
        double base = realm <= 0 ? mortalBp(ageYears) : baseBp(realm, s.stageNow());
        List<Double> attacks = s.artsOrEmpty().stream().filter(a -> isAttack(a.type()))
                .map(a -> artValue(a, realm, s.physique(), s.root() == null ? "average" : s.root())).sorted(Comparator.reverseOrder()).toList();
        double bonus = (attacks.isEmpty() ? 0 : attacks.get(0)) + (attacks.size() > 1 ? attacks.get(1) / 2 : 0)
                + gearValue(s.weapon(), realm, 1.0)
                + gearValue(s.armour(), realm, physiqueIs(s, "vajra") ? 0.5 : 1.0 / 3)
                + accessoriesValue(s.accessoriesOrEmpty(), realm)
                + (physiqueIs(s, "sword body") && s.weapon() != null && s.weapon().name() != null
                && s.weapon().name().toLowerCase(Locale.ROOT).contains("sword") ? 0.2 : 0);
        return base * (realm <= 0 ? 1 : methodMultiplier(s.methodStep())) * (1 + bonus) * woundFactor(s.woundNow());
    }

    static boolean isAttack(String type) {
        return type == null || type.isBlank() || type.toLowerCase(Locale.ROOT).startsWith("attack");
    }

    /**
     * What a physique does, in the numbers this class uses (the player, 30 Nov: "I got a Star Body and the game never said
     * what it does"). Null for a body the code gives nothing to.
     */
    static String physiqueEffect(String physique) {
        if (physique == null || physique.isBlank()) return null;
        String p = physique.toLowerCase(Locale.ROOT);
        if (p.contains("star body")) return "cultivates twice as fast at night, 20:00 to 05:00";
        if (p.contains("chaos")) return "cultivates 30% faster and can learn arts of every element";
        if (p.contains("heavenly dao")) return "studies and practises arts in half the time";
        if (p.contains("immortal bone")) return "heals twice as fast";
        if (p.contains("undying")) return "once each realm, a killing blow leaves him alive";
        if (p.contains("vajra")) return "armour guards him 50% better, and every wound is 20% lighter";
        if (p.contains("thunder")) return "thunder arts 30% stronger, and tribulation lightning 30% weaker on him";
        if (p.contains("nine yang") || p.contains("pure yang")) return "fire, light and yang arts 30% stronger";
        if (p.contains("nine yin")) return "ice, water and yin arts 30% stronger";
        if (p.contains("sword body")) return "+20% battle prowess while he wields a sword";
        if (p.contains("spirit eye")) return "senses cultivators one realm above his own";
        if (p.contains("wind spirit")) return "his movement arts count one grade higher";
        if (p.contains("hundred poison")) return "poisons don't take hold, and cultivation pills tire his body half as fast";
        return null;
    }

    /** "Star Body (cultivates 25% faster …)", or the name alone when the code gives it nothing. */
    static String physiqueText(String physique) {
        if (physique == null || physique.isBlank()) return physique;
        String e = physiqueEffect(physique);
        return e == null ? physique : physique + " (" + e + ")";
    }

    static boolean physiqueIs(Sheet s, String name) {
        return s.physique() != null && s.physique().toLowerCase(Locale.ROOT).contains(name);
    }

    /** What an ordinary cultivator of a realm and stage fights with: a method and an attack art (Medium) and a weapon at the norm. */
    static double typicalBp(int realm, int stage) {
        if (realm <= 0) return 15;
        int n = normStep(realm, stage);
        return baseBp(realm, stage) * methodMultiplier(n) * (1 + fullValue(n) * 2 / 3 + fullValue(n));
    }

    /** A side's prowess: the strongest, half the second, a quarter of each other (numbers don't beat quality). */
    static double sideBp(List<Double> members) {
        List<Double> sorted = members.stream().sorted(Comparator.reverseOrder()).toList();
        double sum = 0;
        for (int i = 0; i < sorted.size(); i++) sum += sorted.get(i) * (i == 0 ? 1 : i == 1 ? 0.5 : 0.25);
        return sum;
    }

    // ----- Fights by ratio (§6) -----

    enum Band {
        CRUSHING("Crushing", 0, 0), SUPERIOR("Superior", 0, 10), EVEN("Even", 10, 40), OUTCLASSED("Outclassed", 30, 60),
        HOPELESS("Hopeless", 60, 100);

        final String label;
        final int woundLow, woundHigh;

        Band(String label, int woundLow, int woundHigh) {
            this.label = label;
            this.woundLow = woundLow;
            this.woundHigh = woundHigh;
        }
    }

    static Band band(double ratio) {
        if (ratio >= 2.0) return Band.CRUSHING;
        if (ratio >= 1.3) return Band.SUPERIOR;
        if (ratio >= 0.77) return Band.EVEN;
        if (ratio >= 0.5) return Band.OUTCLASSED;
        return Band.HOPELESS;
    }

    /** The chance he wins an Even fight: ½ at a ratio of 1, weighted by the ratio, kept between 10% and 90%. */
    static double evenWinChance(double ratio) {
        return Math.max(0.1, Math.min(0.9, 0.5 + (ratio - 1) * 1.5));
    }

    /**
     * One fight's result from two rolls in [0,1): who wins, and the wound each side takes before armour. reduction is the
     * share of his wound his armour and defence arts stop (at most 70%).
     */
    record Outcome(Band band, boolean won, double heroWound, double foeWound) {
    }

    /**
     * An Even fight played with a real plan from the player (a feint, the ground, an opening he makes) wins this much more
     * often (the player, 1 Dec: the design's "his tactics can shift the roll", which the code never let them do).
     */
    static final double TACTICS = 0.15;

    /** The same fight with his tactics: an Even one's win roll eased by TACTICS; any other band is as it was. */
    static Outcome withTactics(double heroBp, double foeBp, double winRoll, double woundRoll, double reduction) {
        return fight(heroBp, foeBp, Math.max(0, winRoll - TACTICS), woundRoll, reduction);
    }

    static Outcome fight(double heroBp, double foeBp, double winRoll, double woundRoll, double reduction) {
        double r = foeBp <= 0 ? 10 : heroBp / foeBp;
        Band b = band(r);
        boolean won = switch (b) {
            case CRUSHING, SUPERIOR -> true;
            case EVEN -> winRoll < evenWinChance(r);
            default -> false;
        };
        double raw = b.woundLow + (b.woundHigh - b.woundLow) * woundRoll;
        // Even fights cut both sides; the loser takes the heavier end
        if (b == Band.EVEN) raw = won ? b.woundLow + (raw - b.woundLow) * 0.5 : raw;
        double hero = raw * (1 - Math.min(0.7, Math.max(0, reduction)));
        Band foeSide = band(r <= 0 ? 10 : 1 / r);
        double foe = foeSide.woundLow + (foeSide.woundHigh - foeSide.woundLow) * (1 - woundRoll);
        if (won && b != Band.EVEN) foe = Math.max(foe, 30 + 40 * woundRoll);
        return new Outcome(b, won, Math.round(hero * 10) / 10.0, Math.round(foe * 10) / 10.0);
    }

    /** The share of a wound his armour and defence arts stop: armour 5/15/25/35% by grade, defence arts 10/20/30/40% at Full. */
    static double woundReduction(Sheet s) {
        double r = 0;
        if (s.armour() != null) {
            double[] a = {0.05, 0.15, 0.25, 0.35};
            r += a[s.armour().stepNow() / 4] * (physiqueIs(s, "vajra") ? 1.5 : 1);
        }
        double best = 0;
        for (Art a : s.artsOrEmpty()) {
            if (a.type() == null || !a.type().toLowerCase(Locale.ROOT).startsWith("defen")) continue;
            double[] d = {0.10, 0.20, 0.30, 0.40};
            best = Math.max(best, d[a.stepNow() / 4] * Math.min(a.masteryNow(), masteryCap(a, s)) / 3.0);
        }
        r += best;
        if (physiqueIs(s, "vajra")) r += 0.2;
        return Math.min(0.7, r);
    }

    /** His best movement art's grade step, or -1 with none. */
    static int movementStep(Sheet s) {
        int best = -1;
        for (Art a : s.artsOrEmpty()) {
            if (a.type() == null || !a.type().toLowerCase(Locale.ROOT).startsWith("move") || a.masteryNow() <= 0) continue;
            best = Math.max(best, a.stepNow() + (physiqueIs(s, "wind spirit") ? 1 : 0));
        }
        return best;
    }

    // ----- Healing (§6) -----

    /** Wound points healed an hour: by realm a day (mortal 0.5, QC 1, Foundation 1.5, Core 2, Nascent 3, then +1), × rest. */
    static double healPerHour(Sheet s, double restFactor) {
        int realm = s.realmNow();
        double perDay = switch (realm) {
            case 0 -> 0.5;
            case 1 -> 1;
            case 2 -> 1.5;
            case 3 -> 2;
            default -> realm - 1;
        };
        if (physiqueIs(s, "immortal bone")) perDay *= 2;
        return perDay / 24 * restFactor;
    }

    // ----- Cultivation (§7) -----

    /** Hours an average root needs for one stage at a tier-0 place (8 h a day: a QC layer in 1.5 years). */
    static double hoursPerStage(int realm) {
        return switch (Math.max(0, Math.min(TOP_REALM, realm))) {
            case 0 -> 2160;
            case 1 -> 4320;
            case 2 -> 14400;
            case 3 -> 36000;
            case 4 -> 86400;
            case 5 -> 216000;
            case 6 -> 504000;
            case 7 -> 1152000;
            case 8 -> 2520000;
            default -> 5760000;
        };
    }

    static double rootSpeed(String root) {
        if (root == null) return 1;
        String r = root.toLowerCase(Locale.ROOT);
        if (r.startsWith("variant")) return 3;
        if (r.startsWith("genius")) return 2;
        if (r.startsWith("trash")) return 0.5;
        return 1;
    }

    static double methodSpeed(Integer step) {
        if (step == null) return 0.5;
        double[] g = {1, 1.5, 2, 3};
        return g[Math.max(0, Math.min(15, step)) / 4];
    }

    /** How fast he cultivates, × the place's tier (1 for the novel's wider world until spaces come). */
    static double speed(Sheet s, double place) {
        return speed(s, place, Double.NaN);
    }

    /**
     * star: the Star Body's factor for these hours (×2 at night, ×1 by day, from starFactor); NaN where
     * the hours have no clock (the novel's own time, people off-screen), which takes the 1.25 average.
     */
    static double speed(Sheet s, double place, double star) {
        double w = s.woundNow();
        if (w > 45) return 0;
        double v = rootSpeed(s.root()) * methodSpeed(s.methodStep()) * place;
        if (w > 20) v *= 0.5;
        if (physiqueIs(s, "chaos")) v *= 1.3;
        // The Star Body: ×2 at night. In his space the clock says which hours are night (the player,
        // 30 Nov: "why still 1.25 at 13:00?"); elsewhere ×1.25, the average of a day's hours
        if (physiqueIs(s, "star body")) v *= Double.isNaN(star) ? 1.25 : star;
        if ("demonic".equalsIgnoreCase(s.path())) v *= 2;
        return v;
    }

    /** % of the current stage gained an hour, for an adult (the age factor aside). */
    static double progressPerHour(Sheet s, double place) {
        return 100.0 / hoursPerStage(s.realmNow()) * speed(s, place);
    }

    // ----- Qi (the player's question, 30 Nov): a stage needs its Qi; meditation earns Qi an hour -----

    /** The Qi a stage of a realm needs: its hours at speed 1. */
    static double qiNeeded(int realm) {
        return hoursPerStage(realm);
    }

    /**
     * A young body draws in little Qi (the 30 Nov playtest: a genius baby meditated to the peak of Qi Condensation by 9).
     * ×0.1 under 3, ×0.25 to 6, ×0.5 to 12, ×0.75 to 16, whole from 16.
     */
    static double ageFactor(double years) {
        if (years < 3) return 0.1;
        if (years < 6) return 0.25;
        if (years < 12) return 0.5;
        if (years < 16) return 0.75;
        return 1;
    }

    private static final double[] AGE_STEPS = {3, 6, 12, 16};

    /** Qi an hour: his speed (root, method, wounds, body, path) × the place × his age. */
    static double qiPerHour(Sheet s, double place, double ageYears) {
        return speed(s, place) * ageFactor(ageYears);
    }

    /** Qi an hour right now: the Star Body by the clock. */
    static double qiPerHourAt(Sheet s, double place, double ageYears, int minute) {
        return speed(s, place, starFactor(s, minute, 0, 24)) * ageFactor(ageYears);
    }

    /**
     * How his Qi an hour is worked out, one factor a line, the same factors as qiPerHour and speed (the player, 30 Nov: show
     * how the System comes to the number). The place and his blessings come after, from the caller.
     */
    static List<String> qiSteps(Sheet s, double ageYears) {
        return qiSteps(s, ageYears, null);
    }

    /** minute: the clock now, for the Star Body (null: its average). */
    static List<String> qiSteps(Sheet s, double ageYears, Integer minute) {
        List<String> out = new java.util.ArrayList<>();
        String root = s.root() == null ? "average" : s.root();
        out.add("Root: " + Cultivation.rootName(root) + " ×" + num(rootSpeed(root)));
        out.add("Method: " + (s.method() == null ? "none (a cultivation method doubles this)" : s.method() + ", "
                + gradeName(s.methodStep() == null ? 0 : s.methodStep())) + " ×" + num(methodSpeed(s.methodStep())));
        double w = s.woundNow();
        if (w > 45) out.add("Wounds: " + woundLevel(w) + " (over 45): he can't cultivate ×0");
        else if (w > 20) out.add("Wounds: " + woundLevel(w) + " (over 20) ×0.5");
        if (physiqueIs(s, "chaos")) out.add("Body: " + s.physique() + " ×1.3");
        if (physiqueIs(s, "star body")) {
            if (minute == null) out.add("Body: " + s.physique() + " ×1.25 (×2 at night, ×1 by day: this is the day's average)");
            else if (isNight(minute)) out.add("Body: " + s.physique() + " ×2 (night: 20:00 to 05:00)");
            else out.add("Body: " + s.physique() + " ×1 (daytime: ×2 from 20:00 to 05:00)");
        }
        if ("demonic".equalsIgnoreCase(s.path())) out.add("Path: demonic ×2");
        double af = ageFactor(ageYears);
        out.add("Age " + Cultivation.ageText(ageYears) + ": ×" + num(af) + (af < 1
                ? " (a young body draws in little Qi: ×0.1 under 3, ×0.25 to 6, ×0.5 to 12, ×0.75 to 16, whole from 16)" : ""));
        return out;
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 1000) / 1000.0);
    }

    /**
     * Spirit stones set out while he meditates (the player, 1 Dec): bought by the day in one place, kept there as hours, used
     * only by the hours he meditates there. By grade: low +50%, mid +100%, high +200%, top +400% Qi an hour. The best grade
     * set out there is drawn first.
     */
    static final List<String> STONE_GRADES = List.of("top", "high", "mid", "low");

    static double stoneBonus(String grade) {
        return switch (grade == null ? "" : grade) {
            case "top" -> 4;
            case "high" -> 2;
            case "mid" -> 1;
            case "low" -> 0.5;
            default -> 0;
        };
    }

    /** One stone of a grade in low-grade stones. */
    static long stoneLow(String grade) {
        return switch (grade == null ? "" : grade) {
            case "top" -> 1_000_000;
            case "high" -> 10_000;
            case "mid" -> 100;
            default -> 1;
        };
    }

    /** Stones a day of the boost takes, of whatever grade he sets out: 1 in Qi Condensation, ×3 each realm; -1 for a mortal. */
    static long stonesPerDay(int realm) {
        return realm < 1 ? -1 : Math.round(Math.pow(3, realm - 1));
    }

    /** The factor over a stretch of busy hours in a place, drawing its best stones first. */
    static double stoneFactor(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState c, String place, double busyHours) {
        if (c == null || place == null || busyHours <= 0) return 1;
        double left = busyHours, sum = 0;
        for (String g : STONE_GRADES) {
            double u = Math.min(left, c.boostAt(place, g));
            sum += stoneBonus(g) * u;
            left -= u;
        }
        return 1 + sum / busyHours;
    }

    /** The best grade of stones set out in a place, or null. */
    static String bestStone(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState c, String place) {
        if (c == null || place == null) return null;
        for (String g : STONE_GRADES) if (c.boostAt(place, g) > 0) return g;
        return null;
    }

    /** The state after busy hours drew on a place's stones, best first; used gets "N h of mid" lines. */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState drawStones(
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState c, String place, double busyHours, List<String> used) {
        double left = busyHours;
        var out = c;
        for (String g : STONE_GRADES) {
            double have = c.boostAt(place, g), u = Math.min(left, have);
            if (u <= 0) continue;
            out = out.withBoost(place, g, have - u);
            left -= u;
            used.add(Math.round(u * 10) / 10.0 + " h of " + g + "-grade (+" + Math.round(stoneBonus(g) * 100) + "%)");
        }
        return out;
    }

    /** Night for the Star Body: 20:00 to 05:00. */
    static final int NIGHT_FROM = 20 * 60, NIGHT_TO = 5 * 60;

    static boolean isNight(int minute) {
        int m = Math.floorMod(minute, 1440);
        return m >= NIGHT_FROM || m < NIGHT_TO;
    }

    /** Night minutes in a stretch of the clock from start, length minutes long (at most a day). */
    private static int nightMinutes(int start, int length) {
        int n = 0;
        for (int i = 0; i < Math.min(length, 1440); i++) if (isNight(start + i)) n++;
        return n;
    }

    /**
     * The Star Body's factor over a stretch of busy hours from the clock's start minute: ×2 for each night hour, ×1 for
     * each day hour, averaged. Busy hours run from the same clock time each day, up to perDay a day (the way
     * CultivationSpace lays them out). 1 for any other body. Anywhere, a cave abode too (the player, 30 Nov: a building just
     * to let the stars in isn't worth it).
     */
    static double starFactor(Sheet s, int startMinute, double busyHours, double perDay) {
        if (!physiqueIs(s, "star body")) return 1;
        if (busyHours <= 0) return isNight(startMinute) ? 2 : 1;
        double night;
        if (perDay >= 24) {
            int days = (int) Math.floor(busyHours / 24);
            night = days * nightMinutes(0, 1440) + nightMinutes(startMinute + days * 1440, (int) Math.round((busyHours - days * 24) * 60));
        } else {
            int days = (int) Math.floor(busyHours / perDay);
            night = days * nightMinutes(startMinute, (int) Math.round(perDay * 60))
                    + nightMinutes(startMinute, (int) Math.round((busyHours - days * perDay) * 60));
        }
        return 1 + night / (busyHours * 60);
    }

    /** % of the current stage an hour, with his age. */
    static double progressPerHour(Sheet s, double place, double ageYears) {
        return 100.0 / qiNeeded(s.realmNow()) * qiPerHour(s, place, ageYears);
    }

    /**
     * The Qi of a long stretch: busy hours at up to perDay a day, his age moving on as the days pass, so a meditation that
     * runs from 2 to 7 years old is counted at each age's factor.
     */
    static double qiOver(Sheet s, double place, double ageYears, double busyHours, double perDay) {
        return qiOver(s, place, ageYears, busyHours, perDay, Double.NaN);
    }

    static double qiOver(Sheet s, double place, double ageYears, double busyHours, double perDay, double star) {
        double qi = 0, age = ageYears, left = busyHours;
        double rate = speed(s, place, star);
        while (left > 1e-9) {
            double next = Double.MAX_VALUE;
            for (double b : AGE_STEPS) if (b > age + 1e-9) { next = b; break; }
            double toNext = next == Double.MAX_VALUE ? left : (next - age) * 360 * perDay;
            double h = Math.min(left, toNext);
            qi += h * rate * ageFactor(age);
            left -= h;
            age += h / perDay / 360;
        }
        return qi;
    }

    /** The busy hours a stretch needs to gather this much Qi (the inverse of qiOver), or -1 when he gathers none. */
    static double hoursFor(Sheet s, double place, double ageYears, double qi, double perDay) {
        return hoursFor(s, place, ageYears, qi, perDay, Double.NaN);
    }

    static double hoursFor(Sheet s, double place, double ageYears, double qi, double perDay, double star) {
        double rate = speed(s, place, star);
        if (rate <= 0 || qi <= 0) return qi <= 0 ? 0 : -1;
        double hours = 0, age = ageYears, left = qi;
        while (left > 1e-9) {
            double next = Double.MAX_VALUE;
            for (double b : AGE_STEPS) if (b > age + 1e-9) { next = b; break; }
            double perHour = rate * ageFactor(age);
            double span = next == Double.MAX_VALUE ? Double.MAX_VALUE : (next - age) * 360 * perDay;
            double need = left / perHour;
            if (need <= span) return hours + need;
            hours += span;
            left -= span * perHour;
            age = next;
        }
        return hours;
    }

    /** The Qi still needed for the next stage. */
    static double qiToNext(Sheet s) {
        return Math.max(0, (100 - s.progressNow()) / 100 * qiNeeded(s.realmNow()));
    }

    /**
     * Adds Qi; what is left over after a stage carries into the next at that stage's own need (the 30 Nov fix: a mortal's
     * gain was a % of Mortal, so past it the Qi Condensation layers, which need twice the Qi, filled twice as fast).
     * Returns {realm, stage, progress, stagesGained} as advance does.
     */
    static double[] advanceQi(int realm, int stage, double progress, double qi) {
        int stagesGained = 0;
        double left = qi;
        double p = progress;
        while (left > 1e-9) {
            double need = qiNeeded(realm) * (100 - p) / 100;
            if (left < need) {
                p += left / qiNeeded(realm) * 100;
                left = 0;
                break;
            }
            left -= need;
            if (realm == 0) {
                realm = 1;
                stage = 1;
                p = 0;
                stagesGained++;
            } else if (stage < stages(realm)) {
                stage++;
                p = 0;
                stagesGained++;
            } else {
                p = 100;
                break;
            }
        }
        return new double[]{realm, stage, Math.round(Math.min(100, p) * 1000) / 1000.0, stagesGained};
    }

    /** Hours a day an NPC cultivates: the young train hard, grown people have work and families, the old slow down. */
    static double npcHoursPerDay(double ageYears) {
        if (ageYears < 20) return 8;
        if (ageYears < 40) return 4;
        return 2;
    }

    /** Hours of cultivation a day: 12 under age 6, 16 until Foundation, 24 after. */
    static double dailyCap(double ageYears, int realm) {
        if (ageYears < 6) return 12;
        return realm < 2 ? 16 : 24;
    }

    /**
     * Adds progress; stages inside a realm break through on their own, a mortal who senses Qi fully enters Qi Condensation,
     * and the last stage of a realm holds at 100% until he passes the gate. Returns {realm, stage, progress, stagesGained}.
     */
    static double[] advance(int realm, int stage, double progress, double gained) {
        int stagesGained = 0;
        double p = progress + gained;
        while (p >= 100) {
            if (realm == 0) {
                realm = 1;
                stage = 1;
                p -= 100;
                stagesGained++;
            } else if (stage < stages(realm)) {
                stage++;
                p -= 100;
                stagesGained++;
            } else {
                p = 100;
                break;
            }
        }
        return new double[]{realm, stage, Math.round(p * 1000) / 1000.0, stagesGained};
    }

    static boolean atGate(Sheet s) {
        return s.realmNow() >= 1 && s.realmNow() < TOP_REALM && s.stageNow() >= stages(s.realmNow()) && s.progressNow() >= 100;
    }

    /** The realm gate's chance, %: 30 + 30 key pill + 10 genius / 20 variant + 10 insight − 10 a heart-demon mark, 5–95. */
    static int gateChance(Sheet s, boolean keyPill, boolean insight) {
        int c = 30 + (keyPill ? 30 : 0) + (insight ? 10 : 0);
        String root = s.root() == null ? "" : s.root().toLowerCase(Locale.ROOT);
        if (root.startsWith("variant")) c += 20;
        else if (root.startsWith("genius")) c += 10;
        c -= 10 * (s.heartMarks() == null ? 0 : s.heartMarks());
        return Math.max(5, Math.min(95, c));
    }

    /** The key pill a realm gate takes: the Foundation Pill for Foundation, and so on. */
    static String keyPill(int toRealm) {
        return switch (toRealm) {
            case 2 -> "Foundation Establishment Pill";
            case 3 -> "Core Condensing Pill";
            case 4 -> "Nascent Soul Pill";
            default -> REALMS[Math.min(toRealm, TOP_REALM)] + " Pill";
        };
    }

    /**
     * The heavenly tribulation on entering Golden Core and after: lightning as strong as the new realm's early base,
     * against his prowess as if he had broken through; the Thunder Body takes it at ×0.7. Returns the survival chance in
     * [0,1]: sure at a ratio of 1.2, 50% + (r − 1) × 200% between, nothing below 0.8.
     */
    static double tribulationSurvival(double bpAfter, int toRealm, boolean thunderBody) {
        if (toRealm < 3) return 1;
        double power = baseBp(toRealm, 1) * (thunderBody ? 0.7 : 1);
        double r = bpAfter / power;
        if (r >= 1.2) return 1;
        if (r < 0.8) return 0;
        return Math.max(0, Math.min(1, 0.5 + (r - 1) * 2));
    }

    // ----- Arts: study and mastery (§7) -----

    /** Study hours to reach Initial: Mortal 20, Earth 80, Heaven 300, Immortal 1,000, +25% a step within the grade. */
    static double studyHours(int step, String physique) {
        double[] g = {20, 80, 300, 1000};
        int s = Math.max(0, Math.min(15, step));
        double h = g[s / 4] * (1 + 0.25 * (s % 4));
        return physique != null && physique.toLowerCase(Locale.ROOT).contains("heavenly dao") ? h / 2 : h;
    }

    /** Practice hours for the next mastery: Initial → Medium Mortal 40 … Immortal 2,000; Medium → Full twice that. */
    static double masteryHours(int step, int mastery, String physique) {
        double[] g = {40, 160, 600, 2000};
        int s = Math.max(0, Math.min(15, step));
        double h = g[s / 4] * (1 + 0.25 * (s % 4)) * (mastery >= 2 ? 2 : 1);
        return physique != null && physique.toLowerCase(Locale.ROOT).contains("heavenly dao") ? h / 2 : h;
    }

    static String masteryName(int mastery) {
        return switch (mastery) {
            case 0 -> "studying";
            case 1 -> "Initial";
            case 2 -> "Medium";
            default -> "Full";
        };
    }

    // ----- Pills (§7) -----

    /** A cultivation pill's share of a stage: 5/10/20/40% at his norm grade, ¼ a grade below, halved for each one before it in the stage. */
    static double cultivationPill(int pillStep, int realm, int stage, int takenThisStage, boolean poisonBody) {
        double[] g = {5, 10, 20, 40};
        double v = g[Math.max(0, Math.min(15, pillStep)) / 4];
        if (pillStep / 4 < normStep(realm, stage) / 4) v /= 4;
        int halvings = poisonBody ? takenThisStage / 2 : takenThisStage;
        return v / Math.pow(2, halvings);
    }

    /** Wound points a healing pill takes away: 10/20/40/80 by grade, half below his norm. */
    static double healingPill(int pillStep, int realm, int stage) {
        double[] g = {10, 20, 40, 80};
        double v = g[Math.max(0, Math.min(15, pillStep)) / 4];
        return pillStep / 4 < normStep(realm, stage) / 4 ? v / 2 : v;
    }

    /** A talisman's shift of the ratio for one fight: ×1.2/1.3/1.4/1.5 by grade. */
    static double talismanFactor(int step) {
        return 1.2 + 0.1 * (Math.max(0, Math.min(15, step)) / 4);
    }

    /** A fight pill's boost for one fight: +20/30/50/80% by grade. */
    static double fightPillFactor(int step) {
        double[] g = {1.2, 1.3, 1.5, 1.8};
        return g[Math.max(0, Math.min(15, step)) / 4];
    }

    // ----- Money and prices (§12) -----

    /** A pill's base price in low spirit stones: 1 at Mortal-low, ×2.2 a step; manuals ×10, gear ×5, materials ×0.3. */
    static double price(int step, String kind) {
        double p = Math.pow(2.2, Math.max(0, Math.min(15, step)));
        String k = kind == null ? "" : kind.toLowerCase(Locale.ROOT);
        if (k.startsWith("manual") || k.startsWith("recipe")) p *= 10;
        else if (k.startsWith("gear") || k.startsWith("weapon") || k.startsWith("armour") || k.startsWith("accessory")) p *= 5;
        else if (k.startsWith("material")) p *= 0.3;
        return p;
    }

    /** Value in copper: 100 copper a silver, 100 silver a gold, 10 gold a low stone, 100 a stone grade. */
    static long copperValue(Money m) {
        long low = 100_000L;
        return m.copper() + m.silver() * 100 + m.gold() * 10_000 + m.low() * low + m.mid() * low * 100 + m.high() * low * 10_000
                + m.top() * low * 1_000_000;
    }

    /**
     * Adds a change coin by coin; a coin that would go below zero is paid from the next larger ones held, the change kept
     * in the smaller coin. Returns null when he can't pay at all.
     */
    static Money add(Money m, long copper, long silver, long gold, long low, long mid, long high, long top) {
        long[] c = {m.copper() + copper, m.silver() + silver, m.gold() + gold, m.low() + low, m.mid() + mid, m.high() + high, m.top() + top};
        long[] rate = {100, 100, 10, 100, 100, 100};
        for (int i = 0; i < c.length - 1; i++) {
            while (c[i] < 0) {
                int j = i + 1;
                while (j < c.length && c[j] <= 0) j++;
                if (j >= c.length) return null;
                // Break one coin of the next held denomination down to coin i
                c[j]--;
                for (int k = j - 1; k > i; k--) c[k] += rate[k] - 1;
                c[i] += rate[i];
            }
        }
        if (c[c.length - 1] < 0) return null;
        return new Money(c[0], c[1], c[2], c[3], c[4], c[5], c[6]);
    }

    static String moneyText(Money m) {
        StringBuilder b = new StringBuilder();
        long[] v = {m.top(), m.high(), m.mid(), m.low(), m.gold(), m.silver(), m.copper()};
        String[] n = {"top-grade stones", "high-grade stones", "mid-grade stones", "low-grade stones", "gold", "silver", "copper"};
        for (int i = 0; i < v.length; i++) {
            if (v[i] == 0) continue;
            if (!b.isEmpty()) b.append(", ");
            b.append(v[i]).append(' ').append(n[i]);
        }
        return b.isEmpty() ? "nothing" : b.toString();
    }
}
