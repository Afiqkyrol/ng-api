package com.cerouno.mythrift.games.xianxia.world.life;

import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * How a life ends and what the next one keeps (docs/games/xianxia/07-death-and-reincarnation.md): escapes from a lost
 * death fight, merit, past-life insight, the Dao Heart carried over and legacy sites. Pure rules; the caller saves.
 */
public final class Reincarnation {

    private Reincarnation() {
    }

    /** Insight is offered for branches at this level or higher. */
    public static final int INSIGHT_MIN_LEVEL = 20;
    /** The share of the old Dao Heart the next life starts with. */
    public static final double DAO_HEART_KEPT = 0.25;

    // ---- Escapes ----

    /** How a lost death fight was survived, or null when it wasn't. */
    public enum Escape {
        TALISMAN("An escape talisman burns to ash in your hand, and the world folds. You come to far away, broken, alive."),
        NASCENT_SOUL("Your Nascent Soul tears free of the dying body and flees. It drags what's left of you back together, slowly."),
        UNDYING_BODY("Your body refuses to die. It holds on at the last thread, and you crawl out of the killing ground.");

        private final String text;

        Escape(String text) {
            this.text = text;
        }

        public String text() {
            return text;
        }
    }

    /**
     * After a lost death fight: uses the cheapest escape there is (a talisman, then a root escape once per realm). An
     * escape leaves a Crippling injury and costs the current layer's progress; with none, the life ends (null).
     */
    public static Escape escape(CharacterSheet sheet, int day) {
        Escape used = null;
        String talisman = sheet.items.keySet().stream().filter(k -> k.startsWith("escape_talisman")).findFirst().orElse(null);
        if (talisman != null) {
            sheet.addItem(talisman, -1);
            used = Escape.TALISMAN;
        } else if (sheet.qi() >= 31 && sheet.escapesUsed.add(Realms.QI + ":" + Realms.realm(sheet.qi()))) {
            used = Escape.NASCENT_SOUL;
        } else if (sheet.body() >= 31 && sheet.escapesUsed.add(Realms.BODY + ":" + Realms.realm(sheet.body()))) {
            used = Escape.UNDYING_BODY;
        }
        if (used == null) return null;
        Cultivation.injure(sheet, Injury.CRIPPLING, day);
        sheet.progress.put(Realms.QI, 0.0);
        sheet.progress.put(Realms.BODY, 0.0);
        return used;
    }

    // ---- What a death leaves ----

    /** The merit an Ascension gives, above any root level. */
    public static final int ASCENSION_MERIT = 80;

    /** Merit: the highest root level the life reached, plus its deeds (below), at most 79 short of Ascension. */
    public static int merit(CharacterSheet sheet) {
        return Math.min(ASCENSION_MERIT - 1, Math.max(sheet.qi(), sheet.body()) + deedMerit(sheet));
    }

    /**
     * Merit from deeds (07-death-and-reincarnation.md, decided 2026-11-14): a sect rank (inner +2, core +5, elder +10),
     * each tribulation passed (+3: realms 4 to 6 reached), a secret realm's inheritance claimed (+5), each rival beaten
     * in this life (+1, at most 4).
     */
    public static int deedMerit(CharacterSheet sheet) {
        int merit = 0;
        if (sheet.sect != null && sheet.sectRank != null) {
            merit += switch (sheet.sectRank) {
                case "INNER" -> 2;
                case "CORE" -> 5;
                case "ELDER" -> 10;
                default -> 0;
            };
        }
        merit += 3 * Math.max(0, sheet.highestRealm() - 3);
        merit += 5 * (int) sheet.flags.stream().filter(f -> f.startsWith("deed:inheritance")).count();
        merit += (int) Math.min(4, sheet.flags.stream().filter(f -> f.startsWith("deed:rival:")).count());
        return merit;
    }

    /** The branches at Lv 20 or higher that the next life may take as its insight. */
    public static List<WorldState.Insight> insightOffer(CharacterSheet sheet, Content content) {
        List<WorldState.Insight> offer = new ArrayList<>();
        for (Map.Entry<String, Integer> e : sheet.levels.entrySet()) {
            // The v0.5 arts (30-engine-switch.md): only the 11 arts carry an insight
            if (ArtCatalog.shared().isArt(e.getKey()) && e.getValue() >= INSIGHT_MIN_LEVEL) {
                offer.add(new WorldState.Insight(e.getKey(), e.getValue()));
            }
        }
        return offer;
    }

    /** What the death leaves in the world's state: the insight offer, the Dao Heart to carry, and a legacy site. */
    public static void onDeath(CharacterSheet sheet, WorldState state, int lifeNumber, int daoHeart, Content content) {
        state.insightOffer = insightOffer(sheet, content);
        state.daoHeartCarry = (int) Math.round(Math.max(0, daoHeart) * DAO_HEART_KEPT);
        WorldState.Legacy legacy = new WorldState.Legacy();
        legacy.life = lifeNumber;
        legacy.region = sheet.region;
        legacy.items.putAll(sheet.items);
        sheet.equipped.values().forEach(key -> legacy.items.merge(key, 1, Integer::sum));
        legacy.items.keySet().removeIf(k -> k.equals("sect_token"));
        legacy.stones = sheet.stones;
        if (!legacy.items.isEmpty() || legacy.stones > 0) state.legacies.add(legacy);
    }

    /**
     * Between lives: each unfound legacy site may be looted first, 20%, or 40% with over 500 stones' worth of stones in
     * it (a rough stand-in for "more for valuable items").
     */
    public static void lootLegacies(WorldState state, Rng rng) {
        for (WorldState.Legacy legacy : state.legacies) {
            if (legacy.found || legacy.looted) continue;
            legacy.looted = rng.chance(legacy.stones > 500 ? 0.4 : 0.2);
        }
    }

    // ---- The next life ----

    /**
     * The next life begins with what the last one left: the insight (the one kept, or a new one from the offer) and the
     * Dao Heart carried over.
     *
     * @param chosen a branch from the offer to take as the new insight, or null to keep the old one
     */
    public static void begin(CharacterSheet sheet, WorldState state, String chosen) {
        if (chosen != null) {
            WorldState.Insight pick = state.insightOffer.stream().filter(i -> i.branch().equals(chosen)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("That insight isn't on offer."));
            state.insight = pick;
        }
        state.insightOffer = new ArrayList<>();
        if (state.insight != null) {
            sheet.insightBranch = state.insight.branch();
            sheet.insightCap = state.insight.level() / 2;
        }
        if (state.daoHeartCarry > 0) sheet.bonusStats.merge(Stat.DAO_HEART, state.daoHeartCarry, Integer::sum);
        state.daoHeartCarry = 0;
    }

    /**
     * Past-life merit improves the 3 options: 11–30 makes one a good root (two roots), 31–50 makes one a rare root (one
     * root, or a rare element), 51+ two of them (07-death-and-reincarnation.md, The new life's start).
     */
    public static List<StartingOption> options(OriginCatalog catalog, Rng rng, int merit) {
        List<StartingOption> options = new ArrayList<>(StartingOptions.rolled(catalog, rng));
        int improved = merit >= 51 ? 2 : merit >= 11 ? 1 : 0;
        for (int i = 0; i < improved; i++) {
            StartingOption o = options.get(i);
            List<Element> roots;
            String line;
            if (merit >= 31) {
                roots = List.of(rng.chance(0.5) ? rng.pick(List.of(Element.LIGHTNING, Element.ICE, Element.WIND))
                        : rng.pick(List.of(Element.METAL, Element.WOOD, Element.WATER, Element.FIRE, Element.EARTH)));
                line = "A rare root. Your last life's merit shows.";
            } else {
                List<Element> pool = new ArrayList<>(List.of(Element.METAL, Element.WOOD, Element.WATER, Element.FIRE, Element.EARTH));
                Element a = rng.pick(pool);
                pool.remove(a);
                roots = List.of(a, rng.pick(pool));
                line = "A good root. Your last life's merit shows.";
            }
            options.set(i, new StartingOption(o.key(), o.title(), line, o.origin(), roots, o.constitution(), o.perk()));
        }
        return options;
    }

    /**
     * Branch points spent on the insight branch: 1 extra level for every 2 points, until it reaches half its old level.
     * Returns the extra levels these points gave.
     */
    public static int insightBonus(CharacterSheet sheet, String branchId, int points, int levelBefore) {
        if (!branchId.equals(sheet.insightBranch)) return 0;
        int bonus = 0;
        int level = levelBefore;
        for (int i = 0; i < points; i++) {
            level++;
            if (level >= sheet.insightCap) continue;
            sheet.insightCarry++;
            if (sheet.insightCarry >= 2) {
                sheet.insightCarry = 0;
                level++;
                bonus++;
            }
        }
        return bonus;
    }
}
