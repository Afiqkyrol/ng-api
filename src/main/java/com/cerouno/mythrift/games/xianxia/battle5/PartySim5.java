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

/**
 * Party fights on the v0.5 rules (05-combat.md, Sides and Enemies): a party of 4 (the player at the band's level and
 * 3 companions 2 layers below, 11-sects-and-factions.md) against a boss, a single cultivator of one art some levels
 * higher, playing by the same rules and AI; and party against party. Every fighter is played by the {@link Planner}.
 *
 * <p>The parties: a base party with no healer (Thunder, Spear, Corpse, Shadow) and the same party with Water in each
 * seat in turn, so Water's worth to a party shows as the difference.
 *
 * <pre>java ... battle5.PartySim5 --fights 40 --levels 5,15,25,35,45,55 --gaps 3,6,9 --out party.md</pre>
 */
public final class PartySim5 {

    static final int COMPANION_BELOW = 2;
    static final List<String> BASE = List.of("thunder", "spear", "corpse", "shadow");
    static final List<String> BOSSES = List.of("thunder", "spear", "corpse", "shadow", "water");

    /** The parties: the base, then Water in each seat. */
    static Map<String, List<String>> parties() {
        Map<String, List<String>> out = new LinkedHashMap<>();
        out.put("Base", BASE);
        for (int i = 0; i < BASE.size(); i++) {
            List<String> p = new ArrayList<>(BASE);
            p.set(i, "water");
            out.put("Water for " + Sim5.cap(BASE.get(i)), p);
        }
        // Iron Body, the tank, in place of each base art; and a tank and a healer together
        for (int i = 0; i < BASE.size(); i++) {
            List<String> p = new ArrayList<>(BASE);
            p.set(i, "iron");
            out.put("Iron for " + Sim5.cap(BASE.get(i)), p);
        }
        out.put("Iron + Water for Spear, Shadow", List.of("thunder", "iron", "corpse", "water"));
        return out;
    }

    static List<Fighter> party(List<String> arts, int level, int side, String tag) {
        List<Fighter> out = new ArrayList<>();
        for (int i = 0; i < arts.size(); i++) {
            int lv = i == 0 ? level : Math.max(1, level - COMPANION_BELOW);
            out.add(Sim5.fighter(Sim5.build(arts.get(i), lv, 1), side, tag + Sim5.cap(arts.get(i)) + (i == 0 ? " (you)" : "")));
        }
        return out;
    }

    static final class Tally {
        int fights, wins, draws;
        long rounds;
        double healing;

        synchronized void add(int winner, int side, int r, double heal) {
            fights++;
            if (winner == side) wins++;
            if (winner == -1) draws++;
            rounds += r;
            healing += heal;
        }

        double rate() {
            return fights == 0 ? 0 : (wins + 0.5 * draws) / fights;
        }
    }

    public static void main(String[] args) throws IOException {
        int fights = 40, beam = 5;
        int[] levels = {5, 15, 25, 35, 45, 55};
        int[] gaps = {3, 6, 9};
        String out = "party-report.md";
        boolean bosses = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--fights" -> fights = Integer.parseInt(args[++i]);
                case "--beam" -> beam = Integer.parseInt(args[++i]);
                case "--levels" -> levels = java.util.Arrays.stream(args[++i].split(",")).mapToInt(Integer::parseInt).toArray();
                case "--gaps" -> gaps = java.util.Arrays.stream(args[++i].split(",")).mapToInt(Integer::parseInt).toArray();
                case "--out" -> out = args[++i];
                case "--bosses" -> bosses = true;
                default -> throw new IllegalArgumentException(args[i]);
            }
        }
        long start = System.currentTimeMillis();
        Map<String, List<String>> parties = parties();
        Map<String, Tally> tallies = new ConcurrentHashMap<>();
        record Task(String kind, String party, String boss, int level, int gap, int i) {
        }
        List<Task> tasks = new ArrayList<>();
        if (bosses) {
            // (a) A party near its realm's peak against a boss at the next realm's first layer;
            // (b) a boss up to 5 levels up inside the party's realm, with 2 or 3 followers at the companions' level
            for (int realm = 1; realm <= 5; realm++) {
                int peak = realm * 10;
                for (int lv = peak - 4; lv <= peak; lv++) for (String b : BOSSES) for (int i = 0; i < fights; i++) tasks.add(new Task("edge", "Base", b, lv, peak + 1 - lv, i));
            }
            for (int level : levels) for (int followers = 2; followers <= 3; followers++) for (int up = 3; up <= 5; up += 2)
                for (String b : BOSSES) for (int i = 0; i < fights; i++) tasks.add(new Task("retinue" + followers, "Base", b, level, up, i));
        }
        for (int level : bosses ? new int[0] : levels) {
            for (String p : parties.keySet()) {
                for (int gap : gaps) for (String b : BOSSES) for (int i = 0; i < fights; i++) tasks.add(new Task("boss", p, b, level, gap, i));
                if (!p.equals("Base")) for (int i = 0; i < fights; i++) tasks.add(new Task("pvp", p, "Base", level, 0, i));
            }
        }
        final int beamF = beam;
        tasks.parallelStream().forEach(t -> {
            long seed = (t.kind().hashCode() * 31L + t.party().hashCode()) * 1_000_003L + t.boss().hashCode() * 7919L
                    + t.level() * 104_729L + t.gap() * 613L + t.i();
            List<Fighter> fs = new ArrayList<>(party(parties.get(t.party()), t.level(), 0, ""));
            if (t.kind().equals("boss") || t.kind().equals("edge")) {
                int lv = Math.min(60, t.level() + t.gap());
                fs.add(Sim5.fighter(Sim5.build(t.boss(), lv, 1), 1, "Boss " + Sim5.cap(t.boss())));
            } else if (t.kind().startsWith("retinue")) {
                int top = ((t.level() + 9) / 10) * 10;
                fs.add(Sim5.fighter(Sim5.build(t.boss(), Math.min(top, t.level() + t.gap()), 1), 1, "Boss " + Sim5.cap(t.boss())));
                int n = t.kind().charAt(7) - '0';
                for (int k = 0; k < n; k++) {
                    String art = BOSSES.get((BOSSES.indexOf(t.boss()) + 1 + k + t.i()) % BOSSES.size());
                    fs.add(Sim5.fighter(Sim5.build(art, Math.max(1, t.level() - COMPANION_BELOW), 1), 1, "Follower " + Sim5.cap(art) + " " + k));
                }
            } else {
                fs.addAll(party(BASE, t.level(), 1, "Rival "));
            }
            // Alternate which side is listed first, so initiative ties don't favour one
            int heroSide = 0;
            if (t.i() % 2 == 1) {
                for (Fighter f : fs) f.side = 1 - f.side;
                heroSide = 1;
            }
            Fight fight = new Fight(fs, seed, false);
            int w = fight.run(new Planner(beamF));
            double heal = 0;
            for (Map.Entry<String, double[]> u : fight.usage.entrySet()) if (u.getKey().startsWith("water:")) heal += u.getValue()[2];
            String key = t.kind() + "|" + t.level() + "|" + t.gap() + "|" + t.party() + "|" + t.boss();
            tallies.computeIfAbsent(key, k -> new Tally()).add(w, heroSide, fight.round, heal);
        });
        String report = bosses ? bossReport(tallies, levels, fights, beam, (System.currentTimeMillis() - start) / 1000.0)
                : report(tallies, parties, levels, gaps, fights, beam, (System.currentTimeMillis() - start) / 1000.0);
        Files.writeString(Path.of(out), report);
        System.out.println(report);
    }

    /** The two boss rules: (a) placement across the realm line, (b) a boss with followers inside the realm. */
    static String bossReport(Map<String, Tally> t, int[] levels, int fights, double beam, double secs) {
        StringBuilder sb = new StringBuilder("# Boss placement and retinues (v0.5)\n\n");
        sb.append(String.format(Locale.ROOT, "%d fights a cell, %.0f s. The base party (Thunder, Spear, Corpse, Shadow): you at the level shown, 3 companions %d below. "
                + "The party's win rate, averaged over the five boss arts (Thunder, Spear, Corpse, Shadow, Water).%n", fights, secs, COMPANION_BELOW));
        sb.append("\n## (a) A boss at the next realm's first layer\n\n| Boss | Party at peak −4 | −3 | −2 | −1 | at the peak |\n|---|---|---|---|---|---|\n");
        for (int realm = 1; realm <= 5; realm++) {
            int peak = realm * 10;
            sb.append("| Lv ").append(peak + 1).append(" | ");
            for (int lv = peak - 4; lv <= peak; lv++) {
                double sum = 0, n = 0;
                for (String b : BOSSES) {
                    Tally x = t.get("edge|" + lv + "|" + (peak + 1 - lv) + "|Base|" + b);
                    if (x != null) {
                        sum += x.rate();
                        n++;
                    }
                }
                sb.append(String.format(Locale.ROOT, "%.0f%% (Lv %d) | ", 100 * sum / Math.max(1, n), lv));
            }
            sb.append("\n");
        }
        sb.append("\n## (b) A boss inside the party's realm, with followers at the companions' level\n\n| Party | Boss +3, 2 followers | Boss +5, 2 followers | Boss +3, 3 followers | Boss +5, 3 followers |\n|---|---|---|---|---|\n");
        for (int level : levels) {
            sb.append("| Lv ").append(level).append(" | ");
            for (int followers = 2; followers <= 3; followers++) {
                for (int up = 3; up <= 5; up += 2) {
                    double sum = 0, n = 0, rounds = 0;
                    for (String b : BOSSES) {
                        Tally x = t.get("retinue" + followers + "|" + level + "|" + up + "|Base|" + b);
                        if (x != null) {
                            sum += x.rate();
                            rounds += (double) x.rounds / Math.max(1, x.fights);
                            n++;
                        }
                    }
                    sb.append(String.format(Locale.ROOT, "%.0f%% · %.1f r | ", 100 * sum / Math.max(1, n), rounds / Math.max(1, n)));
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    static String report(Map<String, Tally> t, Map<String, List<String>> parties, int[] levels, int[] gaps, int fights,
                         int beam, double secs) {
        StringBuilder sb = new StringBuilder("# Party simulation (v0.5)\n\n");
        sb.append(String.format(Locale.ROOT, "%d fights a cell, planner beam %d, %.0f s. A party is the player at the band's level "
                + "and 3 companions %d layers below. Win rates count a draw as half.%n", fights, beam, secs, COMPANION_BELOW));
        sb.append("\nParties: **Base** = Thunder (you), Spear, Corpse, Shadow. **Water for X** = the same with Water in X's seat.\n");
        sb.append("\n## Party against a boss (the party's win rate, averaged over the five boss arts)\n\n| Level | Boss | ");
        for (String p : parties.keySet()) sb.append(p).append(" | ");
        sb.append("\n|---|---|");
        for (int i = 0; i < parties.size(); i++) sb.append("---|");
        sb.append("\n");
        for (int level : levels) {
            for (int gap : gaps) {
                sb.append(String.format(Locale.ROOT, "| %d | Lv %d | ", level, Math.min(60, level + gap)));
                for (String p : parties.keySet()) {
                    double sum = 0, rounds = 0, n = 0;
                    for (String b : BOSSES) {
                        Tally x = t.get("boss|" + level + "|" + gap + "|" + p + "|" + b);
                        if (x == null) continue;
                        sum += x.rate();
                        rounds += x.fights == 0 ? 0 : (double) x.rounds / x.fights;
                        n++;
                    }
                    sb.append(String.format(Locale.ROOT, "%.0f%% · %.1f r | ", 100 * sum / Math.max(1, n), rounds / Math.max(1, n)));
                }
                sb.append("\n");
            }
        }
        sb.append("\n### The base party against each boss art\n\n| Level | Boss | ");
        for (String b : BOSSES) sb.append(Sim5.cap(b)).append(" | ");
        sb.append("\n|---|---|");
        for (int i = 0; i < BOSSES.size(); i++) sb.append("---|");
        sb.append("\n");
        for (int level : levels) {
            for (int gap : gaps) {
                sb.append(String.format(Locale.ROOT, "| %d | Lv %d | ", level, Math.min(60, level + gap)));
                for (String b : BOSSES) {
                    Tally x = t.get("boss|" + level + "|" + gap + "|Base|" + b);
                    sb.append(x == null ? "– | " : String.format(Locale.ROOT, "%.0f%% | ", 100 * x.rate()));
                }
                sb.append("\n");
            }
        }
        sb.append("\n## Party against party (each Water party's win rate against the base party)\n\n| Level | ");
        for (String p : parties.keySet()) if (!p.equals("Base")) sb.append(p).append(" | ");
        sb.append("Water's healing a fight |\n|---|");
        for (int i = 1; i < parties.size(); i++) sb.append("---|");
        sb.append("---|\n");
        for (int level : levels) {
            sb.append("| ").append(level).append(" | ");
            double heal = 0, n = 0;
            for (String p : parties.keySet()) {
                if (p.equals("Base")) continue;
                Tally x = t.get("pvp|" + level + "|0|" + p + "|Base");
                sb.append(x == null ? "– | " : String.format(Locale.ROOT, "%.0f%% · %.1f r | ", 100 * x.rate(), (double) x.rounds / Math.max(1, x.fights)));
                if (x != null && x.fights > 0) {
                    heal += x.healing / x.fights;
                    n++;
                }
            }
            sb.append(String.format(Locale.ROOT, "%.0f |%n", heal / Math.max(1, n)));
        }
        return sb.toString();
    }
}
