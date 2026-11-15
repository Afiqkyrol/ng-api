package com.cerouno.mythrift.games.xianxia.sim;

import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.xianxia.battle.engine.Move;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.*;
import com.cerouno.mythrift.games.xianxia.service.XianxiaWorldService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * The progression simulation (docs/games/xianxia/19-build-plan.md, milestone 3): bots play whole lives through the real
 * service, on a scratch database, and the report says how long realms take, what fights and breakthroughs cost and what
 * a life earns. Not part of the normal test run:
 *
 * <pre>./mvnw test -Dtest=ProgressionSimulationTest -Dxianxia.sim=true [-Dxianxia.sim.lives=4]</pre>
 *
 * The report goes to {@code target/xianxia-sim/progression.md}.
 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "xianxia.sim", matches = "true")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/xianxia_sim?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC&sessionVariables=sql_log_bin=0",
        "logging.level.root=WARN"
})
class ProgressionSimulationTest {

    private static final long USER = 1L;
    private static final int MAX_ACTIONS = 4000;
    private static final int TARGET_REALM = 3;

    @Autowired
    XianxiaWorldService svc;
    @Autowired
    JdbcTemplate jdbc;

    @AfterAll
    void dropScratchDatabase() {
        jdbc.execute("DROP DATABASE IF EXISTS xianxia_sim");
    }

    enum Policy {
        /** Only meditates; breaks through with whatever it has. */
        MEDITATE,
        /** Explores 10 days, then meditates a layer; sells loot, buys and takes pills, buys breakthrough items. */
        EXPLORE,
        /** As EXPLORE, but out exploring 30% of its days, as the good player of 26-pacing.md. */
        EXPLORE_HEAVY
    }

    /** What happened in one life. */
    static final class Life {
        String start;
        Policy policy;
        Integer daysToRealm2;
        Integer daysToRealm3;
        int breakthroughs;
        int breakthroughWins;
        int heartDemonFails;
        int fights;
        int defeats;
        int fled;
        int events;
        long sold;
        long maxStones;
        int pillsTaken;
        int itemsBought;
        int chanceSum;
        int withItem;
        /** Spirit stones absorbed by meditation, paid by the sect stipend; meditations, and those that ran short of stones. */
        long absorbed;
        long stipend;
        int meditations;
        int starved;
        double exploreBudget;
        /** Stones gained (loot, sales, rewards) while in realm 1 and in realm 2, and the years spent in each. */
        long[] gainedInRealm = new long[4];
        double[] yearsInRealm = new double[4];
        long lastStones = -1;
        int lastDay = -1;
        boolean died;
        int endDay;
        int actions;
        String end;
    }

    ActionRequest req(long w, String type) {
        return new ActionRequest(w, type, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    ActionRequest with(ActionRequest r, String field, Object value) {
        return new ActionRequest(r.worldId(), r.type(),
                field.equals("root") ? (String) value : r.root(), field.equals("until") ? (String) value : r.until(),
                r.cycles(), field.equals("days") ? (Integer) value : r.days(), r.focus(),
                field.equals("branch") ? (String) value : r.branch(), field.equals("points") ? (Integer) value : r.points(),
                field.equals("to") ? (String) value : r.to(), field.equals("move") ? (Move) value : r.move(),
                field.equals("choice") ? (String) value : r.choice(), field.equals("shop") ? (String) value : r.shop(),
                field.equals("item") ? (String) value : r.item(), field.equals("count") ? (Integer) value : r.count(), r.slot(), r.mission());
    }

    ActionResult act(Life life, ActionRequest r) {
        life.actions++;
        ActionResult result = svc.act(USER, r);
        for (SceneView s : result.scenes()) {
            switch (s.kind()) {
                case "FIGHT" -> {
                    life.fights++;
                    if (s.text().startsWith("You go down")) life.defeats++;
                    if (s.text().startsWith("You get away")) life.fled++;
                }
                case "EVENT" -> life.events++;
                case "BREAKTHROUGH" -> {
                    life.breakthroughs++;
                    if (s.text().contains("holds.")) life.breakthroughWins++;
                    if (s.text().startsWith("Old doubts")) life.heartDemonFails++;
                }
                case "DEATH" -> life.died = true;
                case "MEDITATE" -> {
                    life.meditations++;
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+) spirit stones? crumble").matcher(s.text());
                    if (m.find()) life.absorbed += Long.parseLong(m.group(1));
                    if (s.text().contains("the stones run out") || s.text().contains("Without spirit stones")) life.starved++;
                }
                case "SECT" -> {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("stipend as .*?: (\\d+) spirit stone").matcher(s.text());
                    if (m.find()) life.stipend += Long.parseLong(m.group(1));
                }
                default -> {
                }
            }
        }
        return result;
    }

    /** Tries an action; a refusal is fine. */
    boolean tryAct(Life life, ActionRequest r) {
        try {
            act(life, r);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    // ---- The bot ----

    /** Answers events with their first choice and plays fights: auto-battle, or by hand for elites. */
    void settle(Life life, long w) {
        for (int i = 0; i < 200; i++) {
            WorldView now = svc.get(USER, w);
            if (!"ALIVE".equals(now.status())) return;
            if (now.fight() != null) {
                if (!now.fight().elite() && !now.fight().death()) {
                    act(life, req(w, "AUTO_FIGHT"));
                    continue;
                }
                act(life, with(req(w, "FIGHT"), "move", handMove(now.fight())));
            } else if (now.event() != null) {
                act(life, with(req(w, "CHOOSE"), "choice", now.event().choices().getFirst().id()));
            } else {
                return;
            }
        }
    }

    /** The first skill that can hit an enemy, else a basic strike, else the end of the turn. */
    static Move handMove(FightView fight) {
        for (String type : List.of("SKILL", "BASIC")) {
            for (FightOption o : fight.options()) {
                if (!o.type().equals(type) || o.whyNot() != null) continue;
                Integer target = o.targets().isEmpty() ? null : o.targets().getFirst();
                return new Move(Move.Type.valueOf(type), o.skill(), target, null, false, null);
            }
        }
        return Move.end();
    }

    /** The layer inside its realm, 1–10. */
    static int layer(int level) {
        return (level - 1) % 10 + 1;
    }

    /** The root this life cultivates: the one its start began. */
    static String mainRoot(CharacterView c) {
        return c.body().level() > c.qi().level() ? "BODY" : "QI";
    }

    static RootView root(CharacterView c, String root) {
        return root.equals("QI") ? c.qi() : c.body();
    }

    void spendPoints(Life life, long w, CharacterView c) {
        for (String branch : c.manuals().keySet()) {
            for (int i = 0; i < 60; i++) {
                if (!tryAct(life, with(with(req(w, "SPEND_BRANCH_POINTS"), "branch", branch), "points", 1))) break;
            }
        }
    }

    void shop(Life life, long w, Policy policy) {
        WorldView now = svc.get(USER, w);
        CharacterView c = now.character();
        if (now.region() == null || now.region().shops().isEmpty()) return;
        for (ItemView item : c.inventory()) {
            if (item.sell() > 0 && !item.kind().equals("BREAKTHROUGH") && !item.kind().equals("CULT_PILL") && !item.kind().equals("HEAL_PILL")) {
                if (tryAct(life, with(with(req(w, "SELL"), "item", item.key()), "count", item.count()))) life.sold += item.sell() * item.count();
            }
        }
        if (policy == Policy.MEDITATE) return;
        // A breakthrough item for the main root, the best grade affordable; then a cultivation pill with what's left.
        c = svc.get(USER, w).character();
        String main = mainRoot(c);
        RootView r = root(c, main);
        String wanted = main.equals("QI") ? List.of("foundation_pill", "golden_core_pill").get(Math.min(1, r.realm() - 1))
                : List.of("bone_forging_elixir", "marrow_washing_bath").get(Math.min(1, r.realm() - 1));
        boolean have = c.inventory().stream().anyMatch(i -> i.key().startsWith(wanted + "@"));
        if (!have && layer(r.level()) >= 6) {
            buyBest(life, w, c.stones(), o -> o.key().startsWith(wanted + "@"));
        }
        c = svc.get(USER, w).character();
        // The realm's own pill where it's sold, else the tier 1 one (weaker above realm 1).
        List<String> pills = main.equals("QI") ? List.of("foundation_building_pill@", "qi_gathering_pill@")
                : List.of("iron_bone_paste@", "blood_essence_pill@");
        long reserve = c.inventory().stream().anyMatch(i -> i.key().startsWith(wanted + "@")) ? 0 : 200 * r.realm();
        if (c.stones() > reserve + 50) {
            String own = r.realm() >= 2 ? pills.get(0) : pills.get(1);
            int bought = life.itemsBought;
            buyBest(life, w, c.stones() - reserve, o -> o.key().startsWith(own));
            if (life.itemsBought == bought && r.realm() >= 2) buyBest(life, w, c.stones() - reserve, o -> o.key().startsWith(pills.get(1)));
        }
    }

    void buyBest(Life life, long w, long budget, java.util.function.Predicate<OfferView> which) {
        WorldView now = svc.get(USER, w);
        OfferView best = null;
        String shopId = null;
        for (ShopView shop : now.region().shops()) {
            for (OfferView o : shop.offers()) {
                if (!which.test(o) || o.price() > budget) continue;
                if (best == null || o.price() > best.price()) {
                    best = o;
                    shopId = shop.id();
                }
            }
        }
        if (best != null && tryAct(life, with(with(req(w, "BUY"), "shop", shopId), "item", best.key()))) life.itemsBought++;
    }

    /** The first region on the shortest road from one region to another (by days). */
    String nextStep(String from, String to) {
        MapView map = svc.map(null, null);
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> first = new HashMap<>();
        PriorityQueue<String> queue = new PriorityQueue<>(Comparator.comparingInt(dist::get));
        dist.put(from, 0);
        queue.add(from);
        while (!queue.isEmpty()) {
            String at = queue.poll();
            if (at.equals(to)) return first.get(at);
            for (MapRoad road : map.roads()) {
                String other = road.from().equals(at) ? road.to() : road.to().equals(at) ? road.from() : null;
                if (other == null) continue;
                int d = dist.get(at) + road.days();
                if (d < dist.getOrDefault(other, Integer.MAX_VALUE)) {
                    dist.put(other, d);
                    first.put(other, at.equals(from) ? other : first.get(at));
                    queue.remove(other);
                    queue.add(other);
                }
            }
        }
        return null;
    }

    void usePills(Life life, long w) {
        CharacterView c = svc.get(USER, w).character();
        for (ItemView item : c.inventory()) {
            if (!item.usable()) continue;
            if (item.kind().equals("HEAL_PILL") && c.injury() == null) continue;
            if (item.kind().equals("CLEANSE_PILL") && c.impurities() < 10) continue;
            if (item.kind().equals("CULT_PILL") && c.impurities() > 20) continue;
            for (int i = 0; i < item.count(); i++) {
                if (tryAct(life, with(req(w, "USE"), "item", item.key()))) life.pillsTaken++;
            }
        }
    }

    Life playLife(String start, Policy policy) {
        Life life = new Life();
        life.start = start;
        life.policy = policy;
        for (WorldSummary s : svc.list(USER)) svc.delete(USER, s.id());
        long w = svc.create(USER, new CreateWorldRequest("Sim")).id();
        svc.startLife(USER, new StartLifeRequest(w, start, "Sim", null, null, null));
        int born = svc.get(USER, w).day();
        for (int step = 0; step < MAX_ACTIONS; step++) {
            settle(life, w);
            WorldView now = svc.get(USER, w);
            if (!"ALIVE".equals(now.status())) {
                life.end = "died of old age";
                life.endDay = now.day() - born;
                break;
            }
            CharacterView c = now.character();
            life.maxStones = Math.max(life.maxStones, c.stones());
            int realmNow = Math.min(3, Math.max(c.qi().realm(), c.body().realm()));
            if (life.lastStones >= 0 && c.stones() > life.lastStones) life.gainedInRealm[realmNow] += c.stones() - life.lastStones;
            if (life.lastDay >= 0) life.yearsInRealm[realmNow] += (now.day() - life.lastDay) / 360.0;
            life.lastStones = c.stones();
            life.lastDay = now.day();
            int realm = Math.max(c.qi().realm(), c.body().realm());
            if (realm >= 2 && life.daysToRealm2 == null) life.daysToRealm2 = now.day() - born;
            if (realm >= TARGET_REALM) {
                life.daysToRealm3 = now.day() - born;
                life.end = "reached realm " + TARGET_REALM;
                life.endDay = now.day() - born;
                break;
            }
            String main = mainRoot(c);
            RootView r = root(c, main);
            spendPoints(life, w, c);
            if (c.injury() != null) {
                usePills(life, w);
                if (svc.get(USER, w).character().injury() != null) act(life, with(req(w, "REST"), "days", 5));
                continue;
            }
            // Near a realm's peak without its breakthrough item: go where it's sold (Riverbend's guild).
            String market = r.realm() <= 1 ? "riverbend_town" : "cloudrest_city";
            if (policy != Policy.MEDITATE && layer(r.level()) >= 8 && r.breakthroughItem() == null && c.stones() >= 100 * r.realm()
                    && !market.equals(c.region())) {
                String next = nextStep(c.region(), market);
                if (next != null) {
                    act(life, with(req(w, "TRAVEL"), "to", next));
                    continue;
                }
            }
            shop(life, w, policy);
            usePills(life, w);
            c = svc.get(USER, w).character();
            r = root(c, main);
            if (r.breakthroughReady()) {
                if (r.breakthroughChance() != null) life.chanceSum += r.breakthroughChance();
                if (r.breakthroughItem() != null) life.withItem++;
                if (!tryAct(life, with(req(w, "BREAKTHROUGH"), "root", main))) {
                    life.end = "stuck: " + r.realmName();
                    life.endDay = now.day() - born;
                    break;
                }
                continue;
            }
            if (policy == Policy.EXPLORE) {
                act(life, with(req(w, "EXPLORE"), "days", 10));
                settle(life, w);
                if (!"ALIVE".equals(svc.get(USER, w).status())) continue;
            }
            if (policy == Policy.EXPLORE_HEAVY && life.exploreBudget >= 1) {
                // 30% of days out (26-pacing.md, the good player): outings of up to 30 days until the budget is spent.
                int before = svc.get(USER, w).day();
                act(life, with(req(w, "EXPLORE"), "days", (int) Math.min(30, Math.ceil(life.exploreBudget))));
                settle(life, w);
                life.exploreBudget -= Math.max(1, svc.get(USER, w).day() - before);
                continue;
            }
            int before = svc.get(USER, w).day();
            act(life, with(with(req(w, "MEDITATE"), "root", main), "until", "LAYER"));
            life.exploreBudget += (svc.get(USER, w).day() - before) * 0.43;
        }
        if (life.end == null) {
            life.end = "out of actions";
            life.endDay = svc.get(USER, w).day() - born;
        }
        svc.delete(USER, w);
        return life;
    }

    @Test
    void progression() throws Exception {
        int lives = Integer.getInteger("xianxia.sim.lives", 4);
        List<Life> all = new ArrayList<>();
        long started = System.nanoTime();
        for (Policy policy : Policy.values()) {
            for (String start : List.of("sect_way", "hard_road", "hunters_eye")) {
                for (int i = 0; i < lives; i++) all.add(playLife(start, policy));
            }
        }
        Path out = Path.of("target", "xianxia-sim", "progression.md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, report(all, lives, (System.nanoTime() - started) / 1e9));
        System.out.println("SIM report: " + out.toAbsolutePath());
        System.out.println(Files.readString(out));
    }

    // ---- The report ----

    static String years(OptionalDouble days) {
        return days.isPresent() ? String.format(Locale.ROOT, "%.1f", days.getAsDouble() / 360) : "–";
    }

    /** Stones gained per year spent in a realm, over a group of lives (what was spent doesn't subtract). */
    static double rate(List<Life> g, int realm) {
        double years = g.stream().mapToDouble(l -> l.yearsInRealm[realm]).sum();
        return years <= 0 ? 0 : g.stream().mapToLong(l -> l.gainedInRealm[realm]).sum() / years;
    }

    static double median(List<Integer> values) {
        if (values.isEmpty()) return Double.NaN;
        List<Integer> sorted = values.stream().sorted().toList();
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    static String report(List<Life> all, int lives, double seconds) {
        StringBuilder md = new StringBuilder("# Progression simulation\n\n");
        md.append(String.format(Locale.ROOT, "%d lives per start and policy, played through the service (%.0f s). Years are calendar years from age 16.%n%n", lives, seconds));
        md.append("| Policy | Start | Realm 2 (years, median) | Reached | Realm 3 (years, median) | Reached | Breakthroughs per success | Heart demon fails | Fights / year | Lost | Fled | Events | Sold (stones) | Most stones | Pills | Bought | Avg chance shown | Tries with an item | Stones / year in realm 1 | in realm 2 | Absorbed | Stipend | Meditations short of stones | Ends |\n");
        md.append("|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|\n");
        Map<String, List<Life>> groups = new LinkedHashMap<>();
        for (Life l : all) groups.computeIfAbsent(l.policy + "|" + l.start, k -> new ArrayList<>()).add(l);
        for (var e : groups.entrySet()) {
            List<Life> g = e.getValue();
            List<Integer> r2 = g.stream().map(l -> l.daysToRealm2).filter(Objects::nonNull).toList();
            List<Integer> r3 = g.stream().map(l -> l.daysToRealm3).filter(Objects::nonNull).toList();
            int bt = g.stream().mapToInt(l -> l.breakthroughs).sum();
            int btWins = g.stream().mapToInt(l -> l.breakthroughWins).sum();
            int fights = g.stream().mapToInt(l -> l.fights).sum();
            double years = g.stream().mapToInt(l -> l.endDay).sum() / 360.0;
            Map<String, Long> ends = new TreeMap<>();
            g.forEach(l -> ends.merge(l.end, 1L, Long::sum));
            md.append(String.format(Locale.ROOT, "| %s | %s | %s | %d/%d | %s | %d/%d | %s | %d | %.2f | %d | %d | %d | %d | %d | %d | %d | %s | %d/%d | %.0f | %.0f | %d | %d | %d/%d | %s |%n",
                    g.getFirst().policy, g.getFirst().start,
                    r2.isEmpty() ? "–" : String.format(Locale.ROOT, "%.1f", median(r2) / 360), r2.size(), g.size(),
                    r3.isEmpty() ? "–" : String.format(Locale.ROOT, "%.1f", median(r3) / 360), r3.size(), g.size(),
                    btWins == 0 ? (bt == 0 ? "–" : bt + " tries, none held") : String.format(Locale.ROOT, "%.1f", bt / (double) btWins),
                    g.stream().mapToInt(l -> l.heartDemonFails).sum(),
                    years == 0 ? 0 : fights / years,
                    g.stream().mapToInt(l -> l.defeats).sum(), g.stream().mapToInt(l -> l.fled).sum(),
                    g.stream().mapToInt(l -> l.events).sum(), g.stream().mapToLong(l -> l.sold).sum(),
                    g.stream().mapToLong(l -> l.maxStones).max().orElse(0), g.stream().mapToInt(l -> l.pillsTaken).sum(),
                    g.stream().mapToInt(l -> l.itemsBought).sum(),
                    bt == 0 ? "–" : String.format(Locale.ROOT, "%.0f%%", g.stream().mapToInt(l -> l.chanceSum).sum() / (double) bt),
                    g.stream().mapToInt(l -> l.withItem).sum(), bt,
                    rate(g, 1), rate(g, 2),
                    g.stream().mapToLong(l -> l.absorbed).sum(), g.stream().mapToLong(l -> l.stipend).sum(),
                    g.stream().mapToInt(l -> l.starved).sum(), g.stream().mapToInt(l -> l.meditations).sum(),
                    ends.toString()));
        }
        md.append("\nPer life:\n\n| Policy | Start | Realm 2 (y) | Realm 3 (y) | Breakthroughs | Held | Fights | Lost | Actions | End |\n|---|---|---|---|---|---|---|---|---|---|\n");
        for (Life l : all) {
            md.append(String.format(Locale.ROOT, "| %s | %s | %s | %s | %d | %d | %d | %d | %d | %s at %.1f y |%n", l.policy, l.start,
                    l.daysToRealm2 == null ? "–" : String.format(Locale.ROOT, "%.1f", l.daysToRealm2 / 360.0),
                    l.daysToRealm3 == null ? "–" : String.format(Locale.ROOT, "%.1f", l.daysToRealm3 / 360.0),
                    l.breakthroughs, l.breakthroughWins, l.fights, l.defeats, l.actions, l.end, l.endDay / 360.0));
        }
        return md.toString();
    }
}
