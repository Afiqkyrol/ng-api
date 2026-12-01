package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Boon;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Condition;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Milestone;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Mod;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Simulation;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The System (phase 4, docs/games/cultivation/01-design.md §11): hidden, cold, and moved only by events. Each stage he
 * reaches gives a milestone (1 of 3 rewards, 2 grade steps above his stage's norm, past the realm gate); birth and each
 * new realm give a Life Simulation (a possible life to his death, then 1 of 3 rewards one step better). The code draws
 * the rewards and applies them; the simulator's lines are the only AI part.
 */
final class CultivationSystem {

    private CultivationSystem() {
    }

    static final int KEPT_LOG = 30;

    /** A stage as one number: realm × 10 + stage (Mortal is 0). */
    static int index(Sheet h) {
        return h.realmNow() <= 0 ? 0 : h.realmNow() * 10 + h.stageNow();
    }

    // ----- What gives a milestone or a simulation -----

    /**
     * After anything that moved his cultivation: a milestone for each stage he reached for the first time, and a simulation
     * to run on entering a new realm. Stages he had already reached (a rewind, an undo, a fall) give nothing again.
     */
    static SystemState after(long storyId, SystemState sys, Sheet before, Sheet now, Integer day) {
        return after(storyId, sys, before, now, day, java.util.Set.of());
    }

    /** has: the blessings already on him, which aren't offered again (the 30 Nov test offered Widened Meridians twice). */
    static SystemState after(long storyId, SystemState sys, Sheet before, Sheet now, Integer day, java.util.Set<String> has) {
        SystemState s = sys == null ? SystemState.EMPTY : sys;
        int from = Math.max(index(before), s.highest() == null ? index(before) : s.highest());
        int to = index(now);
        if (to <= from) return s;
        List<Milestone> pending = new ArrayList<>(s.pendingOrEmpty());
        List<Simulation> sims = new ArrayList<>(s.simsOrEmpty());
        // Each stage between, in order (a long seclusion can pass several)
        int realm = before.realmNow(), stage = before.stageNow();
        while (true) {
            if (realm <= 0) {
                realm = 1;
                stage = 1;
            } else if (stage < CultivationRules.stages(realm)) {
                stage++;
            } else {
                realm++;
                stage = 1;
            }
            int idx = realm * 10 + stage;
            if (idx > to || realm > CultivationRules.TOP_REALM) break;
            if (idx > from) {
                String why = CultivationRules.realmName(realm, stage);
                pending.add(new Milestone("m" + idx, why, idx, day, rewards(storyId, now, realm, stage, idx, 2, has)));
                if (stage == 1) sims.add(new Simulation("s" + realm, "Entered " + CultivationRules.REALMS[realm], realm, day, List.of(), List.of(), null));
            }
            if (idx >= to) break;
        }
        return new SystemState(to, pending.size() > 12 ? pending.subList(pending.size() - 12, pending.size()) : pending, sims, s.log(), s.regions());
    }

    // ----- First entries: a new region, a hidden realm (§11) -----

    private static final java.util.regex.Pattern GENERIC = java.util.regex.Pattern.compile(
            "\\b(the|a|an|of|region|prefecture|province|county|kingdom|empire|lands?|territory|territories|domain|realm|area|state)\\b");

    /** "The Jinghe Prefecture" and "Jinghe" are one land. */
    static String regionKey(String name) {
        if (name == null) return "";
        String t = name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N} ]", " ");
        return GENERIC.matcher(t).replaceAll(" ").replaceAll("\\s+", " ").trim();
    }

    /**
     * The story took him into a land: his first is home (no milestone); a new one, or a hidden realm, gives a milestone.
     * The reply must name it (the memory step can't invent a land the story never showed), and a land counts once.
     */
    static SystemState entered(long storyId, SystemState sys, String region, Boolean hidden, String newest, Sheet h, Integer day,
                               java.util.Set<String> has) {
        if (sys == null || region == null || region.isBlank()) return sys;
        String key = regionKey(region);
        if (key.length() < 3) return sys;
        if (newest != null && !told(region, newest)) return sys;
        List<String> regions = new ArrayList<>(sys.regionsOrEmpty());
        for (String k : regions) if (k.equals(key) || k.contains(key) || key.contains(k)) return sys;
        regions.add(key);
        if (regions.size() == 1 && !Boolean.TRUE.equals(hidden)) {
            return new SystemState(sys.highest(), sys.pendingOrEmpty(), sys.simsOrEmpty(), sys.log(), regions);
        }
        List<Milestone> pending = new ArrayList<>(sys.pendingOrEmpty());
        String why = (Boolean.TRUE.equals(hidden) ? "First entry into the hidden realm " : "First entry into ") + region.trim();
        int seed = 5000 + Math.abs(key.hashCode() % 100_000);
        pending.add(new Milestone("r:" + key, why, null, day, rewards(storyId, h, Math.max(1, h.realmNow()), Math.max(1, h.stageNow()), seed, 2, has)));
        return new SystemState(sys.highest(), pending.size() > 12 ? pending.subList(pending.size() - 12, pending.size()) : pending,
                sys.simsOrEmpty(), sys.log(), regions);
    }

    /** The reply names the land: its longest word is in it. */
    private static boolean told(String region, String newest) {
        String best = "";
        for (String w : regionKey(region).split(" ")) if (w.length() > best.length()) best = w;
        return best.length() >= 3 && newest.toLowerCase(Locale.ROOT).contains(best);
    }

    // ----- Names: the AI names a System art or method in the world's style; the code keeps its type, element and grade -----

    /** The art and method rewards still under their typed names, as "attack art, fire, Mortal-high grade". */
    static List<String> toName(List<Boon> options) {
        List<String> out = new ArrayList<>();
        if (options == null) return out;
        for (Boon b : options) {
            if (!("art".equals(b.kind()) || "method".equals(b.kind()))) continue;
            out.add(("method".equals(b.kind()) ? "cultivation method" : b.type() + " art") + ", " + (b.element() == null ? "none" : b.element())
                    + " element, " + CultivationRules.gradeName(b.step()) + " grade (now called " + b.title() + ")");
        }
        return out;
    }

    /** The options with their art and method renamed, in order; a blank name keeps the typed one. */
    static List<Boon> renamed(List<Boon> options, List<String[]> names) {
        if (options == null || names == null || names.isEmpty()) return options;
        List<Boon> out = new ArrayList<>();
        int i = 0;
        for (Boon b : options) {
            if (("art".equals(b.kind()) || "method".equals(b.kind())) && i < names.size()) {
                String[] n = names.get(i++);
                String name = n == null || n[0] == null ? "" : n[0].replaceAll("[\"*]", "").trim();
                if (!name.isEmpty() && name.length() <= 60) {
                    String line = n.length > 1 && n[1] != null && !n[1].isBlank() ? " " + n[1].trim() : "";
                    b = new Boon(b.kind(), name, b.detail() + line, b.type(), b.element(), b.step(), b.stat(), b.amount(), b.target());
                }
            }
            out.add(b);
        }
        return out;
    }

    /** A milestone's rewards renamed, if it still waits. */
    static SystemState renamed(SystemState sys, String id, List<String[]> names) {
        if (sys == null) return null;
        List<Milestone> pending = new ArrayList<>();
        for (Milestone m : sys.pendingOrEmpty()) {
            pending.add(m.id().equals(id) ? new Milestone(m.id(), m.why(), m.index(), m.day(), renamed(m.options(), names)) : m);
        }
        return new SystemState(sys.highest(), pending, sys.simsOrEmpty(), sys.log(), sys.regions());
    }

    /** At birth: the first simulation waits to be run. */
    static SystemState born(SystemState sys, Integer day) {
        SystemState s = sys == null ? SystemState.EMPTY : sys;
        if (s.simsOrEmpty().stream().anyMatch(x -> "s0".equals(x.id()))) return s;
        List<Simulation> sims = new ArrayList<>(s.simsOrEmpty());
        sims.add(0, new Simulation("s0", "Born", 0, day, List.of(), List.of(), null));
        return new SystemState(s.highest() == null ? 0 : s.highest(), s.pendingOrEmpty(), sims, s.log(), s.regions());
    }

    /** An undo took him back: milestones and unrun simulations past where he is now go, so they can be earned again. */
    static SystemState undone(SystemState sys, Sheet now) {
        if (sys == null) return null;
        int at = index(now);
        List<Milestone> pending = sys.pendingOrEmpty().stream().filter(m -> m.index() == null || m.index() <= at).toList();
        List<Simulation> sims = sys.simsOrEmpty().stream()
                .filter(x -> x.realm() == null || x.realm() <= now.realmNow() || !x.linesOrEmpty().isEmpty()).toList();
        return new SystemState(Math.min(sys.highest() == null ? at : sys.highest(), at), pending, sims, sys.log(), sys.regions());
    }

    // ----- The rewards -----

    /**
     * Three rewards, one of each kind: an art or a method, his talent or body, knowledge or insight. above: grade steps
     * over his stage's norm (2 for a milestone, 3 for a simulation). The same stage draws the same three (seeded).
     */
    static List<Boon> rewards(long storyId, Sheet h, int realm, int stage, int seedIndex, int above) {
        return rewards(storyId, h, realm, stage, seedIndex, above, java.util.Set.of());
    }

    /**
     * In the "has" set: his root is untested. The System knows it and still rewards it (the player, 1 Dec: untested only
     * means he doesn't know its name), but its words never name it.
     */
    static final String ROOT_HIDDEN = "#rootHidden";

    static List<Boon> rewards(long storyId, Sheet h, int realm, int stage, int seedIndex, int above, java.util.Set<String> has) {
        Random r = CultivationRules.seeded(storyId * 7_919L + seedIndex * 104_729L + above);
        int step = Math.min(15, CultivationRules.normStep(realm, Math.max(1, stage)) + above);
        List<Boon> out = new ArrayList<>();
        out.add(artOrMethod(r, h, step));
        out.add(talentOrBody(r, h, realm, step, has));
        out.add(knowledge(r, h, realm, above));
        return out;
    }

    private static final String[] TYPES = {"attack", "attack", "movement", "defence", "support"};

    private static Boon artOrMethod(Random r, Sheet h, int step) {
        String element = elementFor(r, h);
        // A method when his own is weaker than what the System offers, a third of the time
        if (r.nextInt(3) == 0 && (h.methodStep() == null || h.methodStep() < step)) {
            String name = name(r, element, "method");
            return new Boon("method", name, "A cultivation method of " + CultivationRules.gradeName(step) + " grade: it replaces his own"
                    + (h.method() == null ? "" : " (" + h.method() + ")") + " and quickens all his cultivation.", "method", element, step, null, null, null);
        }
        String type = TYPES[r.nextInt(TYPES.length)];
        String name = name(r, element, type);
        return new Boon("art", name, "A " + (element.equals("none") ? "" : element + " ") + type + " art of " + CultivationRules.gradeName(step)
                + " grade, granted whole at Initial mastery; it may be mastered past his realm.", type, element, step, null, null, null);
    }

    private static Boon talentOrBody(Random r, Sheet h, int realm, int step, java.util.Set<String> has) {
        String root = h.root() == null ? "average" : h.root().toLowerCase(Locale.ROOT);
        int pick = r.nextInt(3);
        // Root purity: one step, never past a single-element root
        if (pick == 0 && (root.equals("trash") || root.equals("average"))) {
            String to = root.equals("trash") ? "average" : "genius:" + basic(r, h);
            if (has != null && has.contains(ROOT_HIDDEN)) {
                return new Boon("root", "Root Purification", "His spiritual root is refined one step purer: he will feel it in every breath "
                        + "of Qi, though he doesn't know its name yet.", null, null, null, null, null, to);
            }
            return new Boon("root", "Root Purification", "His spiritual root is refined: " + Cultivation.rootName(h.root()) + " → "
                    + Cultivation.rootName(to) + ".", null, null, null, null, null, to);
        }
        // A physique, when he has none: rarer
        if (pick == 1 && h.physique() == null && r.nextInt(2) == 0) {
            String p = physiqueFor(r, h);
            String does = CultivationRules.physiqueEffect(p);
            return new Boon("physique", p + " Awakening", "His body awakens as a " + p + (does == null ? "." : ": " + does + "."),
                    null, null, null, null, null, p);
        }
        // A lasting blessing on his body, one of a kind each realm
        String[][] tempers = {
                {"Tempered Bones", "bp", "+5% battle prowess"},
                {"Widened Meridians", "speed", "+5% cultivation speed"},
                {"Spirit Marrow", "heal", "+10% healing"}};
        String realmName = CultivationRules.REALMS[Math.max(1, Math.min(CultivationRules.TOP_REALM, realm))];
        int first = r.nextInt(tempers.length);
        String[] t = null;
        for (int i = 0; i < tempers.length && t == null; i++) {
            String[] cand = tempers[(first + i) % tempers.length];
            if (!has.contains(cand[0] + " (" + realmName + ")")) t = cand;
        }
        // Every blessing of this realm already his: a flash of insight instead
        if (t == null) return new Boon("insight", "Body and Dao in Harmony", "A flash of the Dao: +30% of a stage of cultivation.", null,
                null, null, null, 30.0, null);
        double amount = t[1].equals("heal") ? 0.10 : 0.05;
        return new Boon("temper", t[0] + " (" + realmName + ")", "A lasting blessing on his body: " + t[2] + ".", null, null, null, t[1],
                amount, null);
    }

    private static Boon knowledge(Random r, Sheet h, int realm, int above) {
        int pick = r.nextInt(3);
        Art best = null;
        for (Art a : h.artsOrEmpty()) if (a.masteryNow() >= 1 && a.masteryNow() < 3 && (best == null || a.stepNow() > best.stepNow())) best = a;
        if (pick == 0 && best != null) {
            return new Boon("mastery", "Insight: " + best.name(), "Understanding floods in: " + best.name() + " rises one mastery level ("
                    + CultivationRules.masteryName(best.masteryNow()) + " → " + CultivationRules.masteryName(best.masteryNow() + 1) + ").",
                    null, null, null, null, null, best.name());
        }
        if (pick == 1 && realm >= 1) {
            String[] crafts = {CultivationCraft.ALCHEMY, CultivationCraft.FORGING, CultivationCraft.TALISMANS, CultivationCraft.FORMATIONS};
            String craft = crafts[r.nextInt(crafts.length)];
            int now = CultivationCraft.level(h, craft);
            if (now < 9) {
                return new Boon("craft", "Inheritance of " + cap(craft), "The knowledge of a master: " + craft + " level " + now + " → "
                        + (now + 1) + ".", null, null, null, null, null, craft);
            }
        }
        double pct = above >= 3 ? 50 : 30;
        return new Boon("insight", "Dao Insight", "A flash of the Dao: +" + Math.round(pct) + "% of a stage of cultivation.", null, null,
                null, null, pct, null);
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** An element his root carries, so the art can be mastered whole. */
    private static String elementFor(Random r, Sheet h) {
        String root = h.root() == null ? "average" : h.root().toLowerCase(Locale.ROOT);
        if (root.startsWith("genius:")) return root.substring(7);
        if (root.startsWith("variant:")) return root.substring(8);
        return r.nextInt(4) == 0 ? "none" : basic(r, h);
    }

    private static String basic(Random r, Sheet h) {
        for (Art a : h.artsOrEmpty()) {
            if (a.element() != null && List.of("metal", "wood", "water", "fire", "earth").contains(a.element())) return a.element();
        }
        String[] five = {"metal", "wood", "water", "fire", "earth"};
        return five[r.nextInt(five.length)];
    }

    private static String physiqueFor(Random r, Sheet h) {
        List<String> list = new ArrayList<>(CultivationEffects.PHYSIQUES);
        // He is a man: the yin body is a woman's; the Chaos Body is too rare for a reward
        list.remove("Nine Yin Body");
        list.remove("Chaos Body");
        list.removeAll(CultivationEffects.NO_EFFECT_PHYSIQUES);
        return list.get(r.nextInt(list.size()));
    }

    private static final Map<String, String[]> WORDS = new LinkedHashMap<>();
    static {
        WORDS.put("fire", new String[]{"Blazing Sun", "Crimson Flame", "Scorching Phoenix", "Nine Suns"});
        WORDS.put("water", new String[]{"Azure Tide", "Deep Sea", "Flowing River", "Black Water"});
        WORDS.put("wood", new String[]{"Verdant Spring", "Ironwood", "Thousand Vines", "Evergreen"});
        WORDS.put("metal", new String[]{"Golden Edge", "White Tiger", "Ten Thousand Blades", "Iron Will"});
        WORDS.put("earth", new String[]{"Mountain King", "Stone Bastion", "Yellow Earth", "Great Ridge"});
        WORDS.put("thunder", new String[]{"Nine Heavens Thunder", "Thunderclap", "Purple Lightning", "Storm God"});
        WORDS.put("ice", new String[]{"Frost Moon", "Glacier Heart", "Snow Lotus", "Winter Void"});
        WORDS.put("wind", new String[]{"Swallow Gale", "Heavenly Wind", "Cloud Piercing", "Whirlwind"});
        WORDS.put("space", new String[]{"Void Fold", "Starless Distance", "Shattered Space", "Boundless"});
        WORDS.put("time", new String[]{"Eternal Moment", "Turning Years", "Still Hourglass", "Ancient Dawn"});
        WORDS.put("darkness", new String[]{"Shadow Abyss", "Night Sovereign", "Moonless", "Ink Shadow"});
        WORDS.put("light", new String[]{"Radiant Dawn", "Holy Light", "Sunrise", "Glorious Day"});
        WORDS.put("none", new String[]{"Formless", "Heaven's", "Primordial", "Myriad Dao"});
    }
    private static final Map<String, String[]> NOUNS = Map.of(
            "attack", new String[]{"Palm", "Fist", "Sword Art", "Spear Technique", "Finger"},
            "movement", new String[]{"Step", "Shadow Steps", "Cloud Walk", "Flash"},
            "defence", new String[]{"Body", "Golden Bell", "Shield Art", "Armour Technique"},
            "support", new String[]{"Eye", "Breathing Art", "Heart Sense", "Spirit Gaze"},
            "method", new String[]{"Scripture", "Sutra", "Heart Method", "Canon"});

    private static String name(Random r, String element, String type) {
        String[] w = WORDS.getOrDefault(element, WORDS.get("none"));
        String[] n = NOUNS.getOrDefault(type, NOUNS.get("attack"));
        return w[r.nextInt(w.length)] + " " + n[r.nextInt(n.length)];
    }

    // ----- Taking one -----

    /** The result of a pick: the state, and the line for the log ("[Ding!] …"). */
    record Taken(CultState state, String line) {
    }

    /**
     * Why this reward would give him nothing, or null: then it isn't taken and stays waiting for another pick (the 1 Dec QA:
     * Spirit Marrow picked twice gave nothing the second time, and a second method quietly replaced the first).
     */
    static String refusal(CultState c, Boon b) {
        Sheet h = c.hero();
        switch (b.kind()) {
            case "temper" -> {
                for (Condition k : c.fxOrEmpty().conditionsOrEmpty()) {
                    if (k.name().equalsIgnoreCase(b.title())) return "He already has " + b.title() + ": pick another of the three.";
                }
            }
            case "method" -> {
                if (h.method() != null && h.methodStep() != null && b.step() != null && h.methodStep() >= b.step()) {
                    return "His own method, " + h.method() + " (" + CultivationRules.gradeName(h.methodStep()) + "), is as good or better: pick another of the three.";
                }
            }
            case "physique" -> {
                if (h.physique() != null) return "His body already has its nature (" + h.physique() + "): pick another of the three.";
            }
            case "mastery" -> {
                Art a = Cultivation.artNamed(h.artsOrEmpty(), b.target());
                if (a == null || a.masteryNow() >= 3) return "Nothing is left to understand in " + b.target() + ": pick another of the three.";
            }
            default -> {
            }
        }
        return null;
    }

    /**
     * A chapter seen through gives its hidden reward (the player, 1 Dec): the writer chose what fits the situation, the code
     * sets its worth by his realm. qi: half a stage; manual: a manual one grade above his norm; pill: two cultivation pills
     * (healing when it says so) at his norm; recipe: a recipe of his band he doesn't hold; gear: a weapon a grade above his
     * norm; stones: ten days of his realm's stones in low-grade; blessing: a lasting +5% to cultivation speed.
     */
    static Taken chapterReward(CultState c, com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.ChapterReward r, String chapter) {
        Sheet h = c.hero();
        int norm = CultivationRules.normStep(Math.max(0, h.realmNow()), Math.max(1, h.stageNow()));
        String name = r.name();
        String head = "📜 Chapter reward (" + chapter + "): ";
        switch (r.kind()) {
            case "manual" -> {
                String n = name.toLowerCase(Locale.ROOT).contains("manual") || name.toLowerCase(Locale.ROOT).contains("scripture") ? name : name + " Manual";
                return new Taken(c.withHero(Cultivation.withItems(h, plus(h, new Item(n, "manual", Math.min(15, norm + 1), null, 1)))),
                        head + n + " (" + CultivationRules.gradeName(Math.min(15, norm + 1)) + " manual)");
            }
            case "pill" -> {
                String k = name.toLowerCase(Locale.ROOT).matches(".*(heal|mend|recover|restor).*") ? "pill:healing" : "pill:cultivation";
                return new Taken(c.withHero(Cultivation.withItems(h, plus(h, new Item(name, k, norm, null, 2)))),
                        head + "2 × " + name + " (" + CultivationRules.gradeName(norm) + " " + k + ")");
            }
            case "recipe" -> {
                java.util.Set<String> held = new java.util.HashSet<>();
                for (Item i : h.itemsOrEmpty()) if (i.name() != null) held.add(i.name().toLowerCase(Locale.ROOT));
                CultivationCraft.Recipe pick = CultivationCraft.RECIPES.stream()
                        .filter(x -> !x.kind().startsWith("facility") && !x.kind().equals("pill:breakthrough"))
                        .filter(x -> !held.contains(("Recipe: " + x.name()).toLowerCase(Locale.ROOT)))
                        .min(java.util.Comparator.comparingInt(x -> Math.abs(x.step() - norm))).orElse(null);
                if (pick == null) break;
                String n = "Recipe: " + pick.name();
                return new Taken(c.withHero(Cultivation.withItems(h, plus(h, new Item(n, "recipe", pick.step(), null, 1)))),
                        head + n + " (" + name + ")");
            }
            case "gear" -> {
                return new Taken(c.withHero(Cultivation.withItems(h, plus(h, new Item(name, "gear:weapon", Math.min(15, norm + 1), null, 1)))),
                        head + name + " (" + CultivationRules.gradeName(Math.min(15, norm + 1)) + " weapon)");
            }
            case "stones" -> {
                long low = 10 * Math.max(1, CultivationRules.stonesPerDay(Math.max(1, h.realmNow())));
                Money m = CultivationRules.add(h.moneyOrZero(), 0, 0, 0, low, 0, 0, 0);
                return new Taken(c.withHero(Cultivation.withMoney(h, m)), head + name + ": " + low + " low-grade stones");
            }
            case "blessing" -> {
                Boon b = new Boon("temper", name, "+5% cultivation speed", null, null, null, "speed", 0.05, null);
                if (refusal(c, b) == null) return new Taken(take(c, b, null).state(), head + name + " (a lasting blessing: +5% cultivation speed)");
            }
            default -> {
            }
        }
        // qi, and what couldn't be given otherwise: half a stage
        Boon insight = new Boon("insight", name, "", null, null, null, null, 50.0, null);
        Taken t = take(c, insight, null);
        return new Taken(t.state(), head + name + ": " + t.line().replaceFirst("^\\[Ding!\\] [^:]*: ", "Qi, now "));
    }

    private static List<Item> plus(Sheet h, Item i) {
        List<Item> out = new ArrayList<>(h.itemsOrEmpty());
        out.add(i);
        return out;
    }

    /** Applies one reward to him. System things are gifts: past the realm gate and his root. */
    static Taken take(CultState c, Boon b, Integer today) {
        Sheet h = c.hero();
        String line = "[Ding!] " + b.title();
        switch (b.kind()) {
            case "art" -> {
                List<Art> arts = new ArrayList<>(h.artsOrEmpty());
                String name = b.title();
                if (Cultivation.artNamed(arts, name) != null) name = name + " II";
                arts.add(new Art(name, b.type(), b.element(), b.step(), 1, 0.0, 0.0, true));
                return new Taken(c.withHero(Cultivation.withArts(h, arts)), "[Ding!] " + name + " (" + CultivationRules.gradeName(b.step()) + ", Initial)");
            }
            case "method" -> {
                Sheet s = new Sheet(h.cardId(), h.name(), h.realm(), h.stage(), h.progress(), h.root(), h.physique(), b.title(), b.step(), h.path(),
                        h.heartMarks(), h.bornDay(), h.arts(), h.weapon(), h.armour(), h.accessories(), h.items(), h.wound(), h.lasting(),
                        h.money(), h.crafts(), h.pillsThisStage(), h.gateFrom(), h.dead(), h.undyingUsedAt());
                return new Taken(c.withHero(s), line + ": cultivation method (" + CultivationRules.gradeName(b.step()) + ")"
                        + (h.method() == null ? "" : ", in place of " + h.method()));
            }
            case "root" -> {
                Sheet s = new Sheet(h.cardId(), h.name(), h.realm(), h.stage(), h.progress(), b.target(), h.physique(), h.method(), h.methodStep(),
                        h.path(), h.heartMarks(), h.bornDay(), h.arts(), h.weapon(), h.armour(), h.accessories(), h.items(), h.wound(), h.lasting(),
                        h.money(), h.crafts(), h.pillsThisStage(), h.gateFrom(), h.dead(), h.undyingUsedAt());
                // Untested: refined, still unnamed until a test in the story shows it
                return new Taken(c.withHero(s), line + (Cultivation.rootHidden(c) ? ": his root is purer, its name still unknown to him"
                        : ": " + Cultivation.rootName(b.target())));
            }
            case "physique" -> {
                if (h.physique() != null) return new Taken(c, line + ": his body already has its nature; it faded");
                Sheet s = new Sheet(h.cardId(), h.name(), h.realm(), h.stage(), h.progress(), h.root(), b.target(), h.method(), h.methodStep(),
                        h.path(), h.heartMarks(), h.bornDay(), h.arts(), h.weapon(), h.armour(), h.accessories(), h.items(), h.wound(), h.lasting(),
                        h.money(), h.crafts(), h.pillsThisStage(), h.gateFrom(), h.dead(), h.undyingUsedAt());
                String does = CultivationRules.physiqueEffect(b.target());
                return new Taken(c.withHero(s), does == null ? line : line + ": " + does);
            }
            case "temper" -> {
                Fx fx = c.fxOrEmpty();
                List<Condition> list = new ArrayList<>(fx.conditionsOrEmpty());
                list.removeIf(k -> k.name().equalsIgnoreCase(b.title()));
                list.add(new Condition(b.title(), List.of(new Mod(b.stat(), b.amount())), null, null));
                return new Taken(c.withFx(new Fx(fx.closeness(), fx.welcome(), fx.facts(), List.copyOf(list), fx.itemMods(), fx.itemCures(), fx.sect(),
                        fx.rank(), fx.stipendDay(), fx.ended(), fx.undo(), fx.actions())), line);
            }
            case "mastery" -> {
                List<Art> arts = new ArrayList<>(h.artsOrEmpty());
                Art a = Cultivation.artNamed(arts, b.target());
                if (a == null || a.masteryNow() >= 3) return new Taken(c, line + ": nothing left to understand");
                // A System insight passes the realm gate: the art becomes a gift for its mastery
                arts.set(arts.indexOf(a), new Art(a.name(), a.type(), a.element(), a.step(), a.masteryNow() + 1, 0.0, a.studied(), true));
                return new Taken(c.withHero(Cultivation.withArts(h, arts)), line + ": " + a.name() + " " + CultivationRules.masteryName(a.masteryNow() + 1));
            }
            case "craft" -> {
                Map<String, Integer> crafts = new LinkedHashMap<>(h.crafts() == null ? Map.of() : h.crafts());
                int now = CultivationCraft.level(h, b.target());
                crafts.put(b.target(), Math.min(9, now + 1));
                crafts.put(b.target() + ".xp", 0);
                Sheet s = new Sheet(h.cardId(), h.name(), h.realm(), h.stage(), h.progress(), h.root(), h.physique(), h.method(), h.methodStep(),
                        h.path(), h.heartMarks(), h.bornDay(), h.arts(), h.weapon(), h.armour(), h.accessories(), h.items(), h.wound(), h.lasting(),
                        h.money(), crafts, h.pillsThisStage(), h.gateFrom(), h.dead(), h.undyingUsedAt());
                return new Taken(c.withHero(s), line + ": " + b.target() + " level " + Math.min(9, now + 1));
            }
            default -> {
                // insight: % of a stage; a realm's peak holds at its gate
                double[] a = CultivationRules.advance(h.realmNow(), h.stageNow(), h.progressNow(), b.amount() == null ? 30 : b.amount());
                Sheet s = Cultivation.withRealm(h, (int) a[0], (int) a[1], a[2]);
                return new Taken(c.withHero(s), line + ": " + CultivationRules.shortRealm(s.realmNow(), s.stageNow()) + " " + Math.round(s.progressNow()) + "%");
            }
        }
    }

    static SystemState logged(SystemState s, String line, Integer day) {
        List<String> log = new ArrayList<>(s.logOrEmpty());
        log.add((day == null ? "" : StoryServiceImpl.dateOfDay(day) + " ") + line);
        return new SystemState(s.highest(), s.pendingOrEmpty(), s.simsOrEmpty(), log.size() > KEPT_LOG ? log.subList(log.size() - KEPT_LOG, log.size()) : log, s.regions());
    }

    static SystemView view(SystemState s) {
        if (s == null) return null;
        int waiting = s.pendingOrEmpty().size() + (int) s.simsOrEmpty().stream().filter(x -> x.chosen() == null).count();
        return new SystemView(s.pendingOrEmpty(), s.simsOrEmpty(), s.logOrEmpty(), waiting);
    }

    /** For the narrator: the System is his alone, and a simulated life is only a possibility. */
    static String noteLine(SystemState s) {
        if (s == null) return null;
        boolean simulated = s.simsOrEmpty().stream().anyMatch(x -> !x.linesOrEmpty().isEmpty());
        StringBuilder b = new StringBuilder("He has a System only he can see or hear (cold panel text, \"[Ding!]\"): nobody can sense it, "
                + "ever; it never speaks in the story unless he looks at it.");
        if (simulated) b.append(" It has shown him simulated possible futures: none of it has happened, and none of it must happen.");
        if (!s.logOrEmpty().isEmpty()) b.append(" Lately it gave him: ").append(String.join("; ", s.logOrEmpty().subList(Math.max(0, s.logOrEmpty().size() - 3),
                s.logOrEmpty().size()))).append(".");
        return b.toString();
    }
}
