package com.cerouno.mythrift.games.xianxia.battle5;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/**
 * The v0.5 arts simulation: Thunder, Spear and Corpse against each other and against two baseline peers (a Brute and
 * a Mage with attacks right on the damage budget), at several levels; then each art against a group of three lesser
 * enemies and against a boss. Every fighter is played by the {@link Planner}.
 *
 * <pre>java ... battle5.Sim5 --fights 40 --beam 6 --levels 5,15,25,35,45,55 --out report.md</pre>
 */
public final class Sim5 {

    /** A group is three enemies this many layers below; a boss is a peer Brute with this much HP. */
    static final int GROUP_BELOW = 5;
    static final double BOSS_HP = 2.0;

    /** The baseline arts (01-paths-and-branches.md, Balance baseline), then the arts being tuned against them. */
    static final List<String> BASELINE = List.of("thunder", "spear", "corpse");
    static final List<String> ARTS = List.of("thunder", "spear", "corpse", "shadow", "water", "iron", "fire", "fist", "ice", "saber", "sword", "blood");
    static final List<String> FIELD = List.of("thunder", "spear", "corpse", "shadow", "water", "iron", "fire", "fist", "ice", "saber", "sword", "blood", "brute", "mage");

    public static Kit kit(String id) {
        return switch (id) {
            case "thunder" -> ThunderKit.INSTANCE;
            case "spear" -> SpearKit.INSTANCE;
            case "corpse" -> CorpseKit.INSTANCE;
            case "shadow" -> ShadowKit.INSTANCE;
            case "water" -> WaterKit.INSTANCE;
            case "iron" -> IronKit.INSTANCE;
            case "fire" -> FireKit.INSTANCE;
            case "fist" -> FistKit.INSTANCE;
            case "ice" -> IceKit.INSTANCE;
            case "saber" -> SaberKit.INSTANCE;
            case "sword" -> SwordKit.INSTANCE;
            case "blood" -> BloodKit.INSTANCE;
            case "brute" -> BasicKit.BRUTE;
            case "mage" -> BasicKit.MAGE;
            default -> throw new IllegalArgumentException(id);
        };
    }

    /** Each art's build: free points 40% to its attack, 25% Vitality, 15% its armour, the rest spread. */
    public static Build build(String kit, int level, double hpMult) {
        Map<Attr, Double> qi = Build.split(Attr.ESSENCE, 40, Attr.VITALITY, 25, Attr.DIVINE_SENSE, 15, Attr.PHYSIQUE, 10,
                Attr.AGILITY, 5, Attr.COMPREHENSION, 5);
        Map<Attr, Double> body = Build.split(Attr.STRENGTH, 40, Attr.VITALITY, 25, Attr.PHYSIQUE, 15, Attr.DIVINE_SENSE, 10,
                Attr.AGILITY, 5, Attr.COMPREHENSION, 5);
        return switch (kit) {
            case "thunder" -> new Build("Thunder", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "corpse" -> new Build("Corpse", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "sword" -> new Build("Sword", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "ice" -> new Build("Ice", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "fire" -> new Build("Fire", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "water" -> new Build("Water", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "mage" -> new Build("Mage", kit, level, true, qi, "LIGHT", "FOCUS", hpMult);
            case "spear" -> new Build("Spear", kit, level, false, body, "HEAVY", "SPEAR", hpMult);
            // The assassin leans on crits: Agility (chance) and Comprehension (damage) beside Strength
            case "shadow" -> new Build("Shadow", kit, level, false, Build.split(Attr.STRENGTH, 30, Attr.AGILITY, 20, Attr.COMPREHENSION, 15,
                    Attr.VITALITY, 20, Attr.PHYSIQUE, 10, Attr.DIVINE_SENSE, 5), "LIGHT", "DAGGER", hpMult);
            // The tank leans on Vitality and Physique beside Strength
            case "iron" -> new Build("Iron", kit, level, false, Build.split(Attr.STRENGTH, Double.parseDouble(System.getProperty("iron.str", "30")), Attr.VITALITY, Double.parseDouble(System.getProperty("iron.vit", "35")), Attr.PHYSIQUE, Double.parseDouble(System.getProperty("iron.phys", "20")),
                    Attr.DIVINE_SENSE, 10, Attr.COMPREHENSION, 5), "HEAVY", "BLADE", hpMult);
            // The combo fighter: Strength, then Agility (dodge, crit chance) beside the body
            case "fist" -> new Build("Fist", kit, level, false, Build.split(Attr.STRENGTH, FistKit.d("str", 35), Attr.VITALITY, FistKit.d("vit", 25),
                    Attr.PHYSIQUE, FistKit.d("phys", 10), Attr.DIVINE_SENSE, 10, Attr.AGILITY, FistKit.d("agi", 15), Attr.COMPREHENSION, 5),
                    System.getProperty("fist.armour", "HEAVY"), "BLADE", hpMult);
            // A heavy blade: the Body split, heavy armour, a saber (no piercing, more attack)
            case "saber" -> new Build("Saber", kit, level, false, Build.split(Attr.STRENGTH, SaberKit.d("str", 40), Attr.VITALITY, SaberKit.d("vit", 25),
                    Attr.PHYSIQUE, SaberKit.d("phys", 15), Attr.DIVINE_SENSE, 10, Attr.AGILITY, SaberKit.d("agi", 5), Attr.COMPREHENSION, 5), "HEAVY", "SABER", hpMult);
            // The berserker: HP is what it pays with, so Vitality beside Strength; light armour, a blade
            case "blood" -> new Build("Blood", kit, level, false, Build.split(Attr.STRENGTH, BloodKit.d("str", 35), Attr.VITALITY, BloodKit.d("vit", 35),
                    Attr.PHYSIQUE, BloodKit.d("phys", 10), Attr.DIVINE_SENSE, 10, Attr.AGILITY, BloodKit.d("agi", 5), Attr.COMPREHENSION, 5),
                    System.getProperty("blood.armour", "HEAVY"), "BLADE", hpMult);
            case "brute" -> new Build("Brute", kit, level, false, body, "HEAVY", "BLADE", hpMult);
            default -> throw new IllegalArgumentException(kit);
        };
    }

    public static Fighter fighter(Build b, int side, String name) {
        Fighter f = new Fighter();
        f.side = side;
        f.name = name;
        f.kit = kit(b.kit());
        f.level = b.level();
        f.p = b.profile();
        f.maxHp = f.hp = f.p.maxHp();
        f.maxPa = f.pa = f.p.maxPa();
        f.maxSa = f.sa = f.p.maxSa();
        return f;
    }

    /** One fight's outcome for the first fighter's side (side 0 or 1 as set). */
    record Outcome(int winner, int rounds, double hpLeft, Map<String, double[]> usage, List<String> log) {
    }

    static Outcome fight(List<Fighter> fighters, long seed, int beam, boolean log) {
        Fight f = new Fight(fighters, seed, log);
        int w = f.run(new Planner(beam));
        Fighter hero = f.fs.getFirst();
        return new Outcome(w, f.round, hero.alive ? hero.hp / hero.maxHp : 0, f.usage, f.log);
    }

    /** Win/draw/round tallies for one matchup. */
    static final class Tally {
        int fights, wins, draws;
        long rounds;
        double hpLeft;

        synchronized void add(boolean win, boolean draw, int r, double hp) {
            fights++;
            if (win) wins++;
            if (draw) draws++;
            rounds += r;
            if (win) hpLeft += hp;
        }

        double winRate() {
            return fights == 0 ? 0 : (wins + 0.5 * draws) / fights;
        }

        double avgRounds() {
            return fights == 0 ? 0 : (double) rounds / fights;
        }

        double avgHp() {
            return wins == 0 ? 0 : hpLeft / wins;
        }
    }

    public static void main(String[] args) throws IOException {
        int fights = 40, beam = 6;
        int[] levels = {5, 15, 25, 35, 45, 55};
        String out = "battle5-report.md";
        String only = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--fights" -> fights = Integer.parseInt(args[++i]);
                case "--beam" -> beam = Integer.parseInt(args[++i]);
                case "--levels" -> levels = java.util.Arrays.stream(args[++i].split(",")).mapToInt(Integer::parseInt).toArray();
                case "--out" -> out = args[++i];
                // Only the duels of one art (tuning it): its row, no group or boss fights
                case "--only" -> only = args[++i];
                case "--coffin" -> CorpseKit.coffinFill = Double.parseDouble(args[++i]);
                case "--guard" -> Fight.GUARD_TAKEN = Double.parseDouble(args[++i]);
                default -> throw new IllegalArgumentException(args[i]);
            }
        }
        long start = System.currentTimeMillis();
        Map<String, Tally> tallies = new ConcurrentHashMap<>();
        Map<String, double[]> usage = new ConcurrentHashMap<>();
        record Task(String scenario, String a, String b, int level, int i) {
        }
        List<Task> tasks = new ArrayList<>();
        for (int level : levels) {
            for (int x = 0; x < FIELD.size(); x++) {
                for (int y = x; y < FIELD.size(); y++) {
                    if (only != null && !FIELD.get(x).equals(only) && !FIELD.get(y).equals(only)) continue;
                    for (int i = 0; i < fights; i++) tasks.add(new Task("duel", FIELD.get(x), FIELD.get(y), level, i));
                }
            }
            for (String a : ARTS) {
                if (only != null) break;
                for (int i = 0; i < fights; i++) {
                    tasks.add(new Task("group", a, "group", level, i));
                    tasks.add(new Task("boss", a, "boss", level, i));
                }
            }
        }
        final int beamF = beam;
        tasks.parallelStream().forEach(t -> {
            long seed = (t.scenario().hashCode() * 31L + t.a().hashCode()) * 1_000_003L + t.b().hashCode() * 7919L + t.level() * 104_729L + t.i();
            List<Fighter> fs = new ArrayList<>();
            boolean swap = t.i() % 2 == 1;
            switch (t.scenario()) {
                case "duel" -> {
                    fs.add(fighter(build(t.a(), t.level(), 1), 0, cap(t.a())));
                    fs.add(fighter(build(t.b(), t.level(), 1), 1, cap(t.b()) + (t.a().equals(t.b()) ? " II" : "")));
                }
                case "group" -> {
                    int low = Math.max(1, t.level() - GROUP_BELOW);
                    fs.add(fighter(build(t.a(), t.level(), 1), 0, cap(t.a())));
                    fs.add(fighter(build("brute", low, 1), 1, "Bandit"));
                    fs.add(fighter(build("mage", low, 1), 1, "Rogue Mage"));
                    fs.add(fighter(build("brute", low, 1), 1, "Bandit II"));
                }
                default -> {
                    fs.add(fighter(build(t.a(), t.level(), 1), 0, cap(t.a())));
                    fs.add(fighter(build("brute", t.level(), BOSS_HP), 1, "Boss"));
                }
            }
            // Alternate who's listed first, so ties in initiative don't favour one side
            if (swap && t.scenario().equals("duel")) {
                fs.get(0).side = 1;
                fs.get(1).side = 0;
            }
            Outcome o = fight(fs, seed, beamF, false);
            int heroSide = fs.getFirst().side;
            boolean win = o.winner() == heroSide;
            boolean draw = o.winner() == -1;
            String key = t.scenario() + "|" + t.level() + "|" + t.a() + "|" + t.b();
            tallies.computeIfAbsent(key, k -> new Tally()).add(win, draw, o.rounds(), o.hpLeft());
            for (Fighter x : fs) {
                if (x.summon) continue;
                double[] c = usage.computeIfAbsent(t.level() + "|" + x.kit.id() + ":__fights", k -> new double[3]);
                synchronized (c) {
                    c[0]++;
                }
            }
            for (Map.Entry<String, double[]> u : o.usage().entrySet()) {
                String uk = t.level() + "|" + u.getKey();
                double[] acc = usage.computeIfAbsent(uk, k -> new double[3]);
                synchronized (acc) {
                    acc[0] += u.getValue()[0];
                    acc[1] += u.getValue()[1];
                    acc[2] += u.getValue()[2];
                }
            }
        });
        String report = report(tallies, usage, levels, fights, beam, (System.currentTimeMillis() - start) / 1000.0);
        report += samples(beam);
        Files.writeString(Path.of(out), report);
        System.out.println(report.substring(0, Math.min(report.length(), 6000)));
        System.out.println("... written to " + out);
    }

    static String cap(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static Tally get(Map<String, Tally> t, String scenario, int level, String a, String b) {
        Tally direct = t.get(scenario + "|" + level + "|" + a + "|" + b);
        if (direct != null) return direct;
        Tally rev = t.get(scenario + "|" + level + "|" + b + "|" + a);
        if (rev == null) return new Tally();
        Tally flip = new Tally();
        flip.fights = rev.fights;
        flip.wins = rev.fights - rev.wins - rev.draws;
        flip.draws = rev.draws;
        flip.rounds = rev.rounds;
        return flip;
    }

    static String report(Map<String, Tally> t, Map<String, double[]> usage, int[] levels, int fights, int beam, double secs) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Arts simulation (v0.5 stats)\n\n");
        sb.append(String.format(Locale.ROOT, "%d fights a matchup, planner beam %d, %.0f s. Win rates count a draw as half. Corpse's coffin starts %.0f%% full. Guard: hits x%.2f.%n%n", fights, beam, secs, 100 * CorpseKit.coffinFill, Fight.GUARD_TAKEN));
        sb.append("## Power: average win rate against the rest of the field (" + String.join(", ", FIELD) + ")\n\n");
        sb.append("| Level |");
        for (String k : FIELD) sb.append(" ").append(cap(k)).append(" |");
        sb.append("\n|---|");
        for (int i = 0; i < FIELD.size(); i++) sb.append("---|");
        sb.append("\n");
        for (int level : levels) {
            sb.append("| ").append(level).append(" |");
            for (String a : FIELD) {
                double sum = 0;
                int n = 0;
                for (String b : FIELD) {
                    if (a.equals(b)) continue;
                    sum += get(t, "duel", level, a, b).winRate();
                    n++;
                }
                sb.append(String.format(Locale.ROOT, " %.0f%% |", 100 * sum / n));
            }
            sb.append("\n");
        }
        for (int level : levels) {
            sb.append("\n### Duels at Lv ").append(level).append(" (row's win rate · average rounds)\n\n| |");
            for (String k : FIELD) sb.append(" ").append(cap(k)).append(" |");
            sb.append("\n|---|");
            for (int i = 0; i < FIELD.size(); i++) sb.append("---|");
            sb.append("\n");
            for (String a : FIELD) {
                sb.append("| **").append(cap(a)).append("** |");
                for (String b : FIELD) {
                    Tally x = get(t, "duel", level, a, b);
                    sb.append(String.format(Locale.ROOT, " %.0f%% · %.1f |", 100 * x.winRate(), x.avgRounds()));
                }
                sb.append("\n");
            }
        }
        sb.append("\n## Against a group (3 enemies " + GROUP_BELOW + " layers lower: two Bandits, a Rogue Mage) and a boss (a peer Brute with ×" + BOSS_HP + " HP)\n\n");
        sb.append("| Level | Art | Group: win · rounds · HP left | Boss: win · rounds · HP left |\n|---|---|---|---|\n");
        for (int level : levels) {
            for (String a : ARTS) {
                Tally g = get(t, "group", level, a, "group");
                Tally b = get(t, "boss", level, a, "boss");
                sb.append(String.format(Locale.ROOT, "| %d | %s | %.0f%% · %.1f · %.0f%% | %.0f%% · %.1f · %.0f%% |%n", level, cap(a),
                        100 * g.winRate(), g.avgRounds(), 100 * g.avgHp(), 100 * b.winRate(), b.avgRounds(), 100 * b.avgHp()));
            }
        }
        sb.append("\n## What the planner used (uses per fight · share of the art's damage)\n");
        for (String a : FIELD) {
            sb.append("\n### ").append(cap(a)).append("\n\n| Level | Skills |\n|---|---|\n");
            for (int level : levels) {
                Map<String, double[]> mine = new LinkedHashMap<>();
                double uses = 0, dmg = 0;
                for (Map.Entry<String, double[]> e : usage.entrySet()) {
                    String[] k = e.getKey().split("\\|");
                    if (!k[0].equals(String.valueOf(level)) || !k[1].startsWith(a + ":")) continue;
                    if (k[1].endsWith(":__fights")) {
                        uses = e.getValue()[0];
                        continue;
                    }
                    mine.put(k[1].substring(a.length() + 1), e.getValue());
                    dmg += e.getValue()[1];
                }
                final double u = Math.max(1, uses), d = Math.max(1, dmg);
                StringBuilder row = new StringBuilder();
                mine.entrySet().stream().sorted((x, y) -> Double.compare(y.getValue()[0], x.getValue()[0])).forEach(e ->
                        row.append(String.format(Locale.ROOT, "%s %.1f · %.0f%%; ", e.getKey(), e.getValue()[0] / u, 100 * e.getValue()[1] / d)));
                sb.append("| ").append(level).append(" | ").append(row).append("|\n");
            }
        }
        return sb.toString();
    }

    static String samples(int beam) {
        StringBuilder sb = new StringBuilder("\n## Sample fights (first lines of the log)\n");
        List<Object[]> picks = List.of(
                new Object[]{"Thunder vs Spear, Lv 35", List.of("thunder", "spear"), 35, false},
                new Object[]{"Corpse vs a group, Lv 25", List.of("corpse", "group"), 25, false},
                new Object[]{"Spear vs the boss, Lv 45", List.of("spear", "boss"), 45, false});
        for (Object[] p : picks) {
            @SuppressWarnings("unchecked") List<String> who = (List<String>) p[1];
            int level = (Integer) p[2];
            List<Fighter> fs = new ArrayList<>();
            fs.add(fighter(build(who.get(0), level, 1), 0, cap(who.get(0))));
            switch (who.get(1)) {
                case "group" -> {
                    int low = Math.max(1, level - GROUP_BELOW);
                    fs.add(fighter(build("brute", low, 1), 1, "Bandit"));
                    fs.add(fighter(build("mage", low, 1), 1, "Rogue Mage"));
                    fs.add(fighter(build("brute", low, 1), 1, "Bandit II"));
                }
                case "boss" -> fs.add(fighter(build("brute", level, BOSS_HP), 1, "Boss"));
                default -> fs.add(fighter(build(who.get(1), level, 1), 1, cap(who.get(1))));
            }
            Outcome o = fight(fs, 42, beam, true);
            sb.append("\n### ").append(p[0]).append(" (winner: side ").append(o.winner()).append(", ").append(o.rounds()).append(" rounds)\n\n```\n");
            o.log().stream().limit(70).forEach(l -> sb.append(l).append("\n"));
            sb.append("```\n");
        }
        return sb.toString();
    }
}
