package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pace in Qi with the age factor (the 30 Nov balance fix): a whole childhood of meditation, and NPC growth. */
class CultivationPaceTest {

    private static final int DAY_1 = StoryServiceImpl.dayNumber("Day 1, Month 1, Year 1");

    private static Sheet baby(String root) {
        return new Sheet(null, "Lin Feng", 0, 0, 0.0, root, null, null, null, "righteous", 0, DAY_1, List.of(), null, null, List.of(),
                List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static Space home() {
        return new Space("home", "courtyard", null, null, "owner", 0, Map.of(), 4, List.of(), List.of(), List.of(), true, List.of(), DAY_1);
    }

    /** Meditates every waking hour allowed, in one-year stretches, from birth to the given age; his realm then. */
    private static Sheet meditateTo(String root, int years) {
        CultState c = new CultState(baby(root), List.of(), 6 * 60, 0, DAY_1, List.of(), List.of(), null, home(), null, null,
                Map.of("visitors", false, "deaths", false), List.of(), null);
        int day = DAY_1;
        while (day < DAY_1 + years * 360) {
            double age = (day - DAY_1) / 360.0;
            double cap = CultivationRules.dailyCap(age, c.hero().realmNow());
            if (CultivationRules.atGate(c.hero())) break;
            int left = DAY_1 + years * 360 - day;
            if (left < 2) break;
            CultivationSpace.Done d = CultivationSpace.act(1L, c, "meditate", cap * Math.min(360, left - 1), false, null, true, day, Chapters.EMPTY, List.of());
            c = new CultState(d.state().hero(), List.of(), d.minute(), 0, d.day(), List.of(), List.of(), null, d.state().space(), null, null,
                    Map.of("visitors", false, "deaths", false), List.of(), null);
            day = d.day();
        }
        return c.hero();
    }

    @Test
    void aChildhoodOfMeditation() {
        StringBuilder out = new StringBuilder();
        for (String root : List.of("trash", "average", "genius:water", "variant:thunder")) {
            out.append(root).append(":");
            for (int years : new int[]{3, 6, 12, 16, 20}) {
                Sheet h = meditateTo(root, years);
                out.append("  ").append(years).append("y ").append(CultivationRules.shortRealm(h.realmNow(), h.stageNow()))
                        .append(" ").append(Math.round(h.progressNow())).append("%");
            }
            out.append("\n");
        }
        System.out.println("PACE (no method, a plain home, every waking hour):\n" + out);
        // The playtest's genius was at the peak of Qi Condensation at 9; now he is far from it at 12
        Sheet genius12 = meditateTo("genius:water", 12);
        assertTrue(genius12.realmNow() < 1 || genius12.stageNow() <= 5, "genius at 12: " + genius12.realmNow() + "/" + genius12.stageNow());
        // A baby senses Qi only after years
        assertEquals(0, meditateTo("genius:water", 3).realmNow(), "no Qi Condensation before 3");
    }

    @Test
    void qiCarriesOverAtEachStagesOwnNeed() {
        // 2,160 Qi finishes Mortal; 4,320 more is exactly one Qi Condensation layer
        double[] a = CultivationRules.advanceQi(0, 0, 0, 2160 + 4320);
        assertEquals(1, (int) a[0]);
        assertEquals(2, (int) a[1]);
        assertEquals(0, a[2], 1e-6);
        // Half a layer
        double[] b = CultivationRules.advanceQi(1, 1, 0, 2160);
        assertEquals(50, b[2], 1e-6);
        // The gate holds
        double[] g = CultivationRules.advanceQi(1, 9, 90, 1e9);
        assertEquals(9, (int) g[1]);
        assertEquals(100, g[2], 1e-6);
        // hoursFor is qiOver's inverse across the age steps
        Sheet s = baby("average");
        double h = CultivationRules.hoursFor(s, 1, 2.5, 500, 12);
        assertEquals(500, CultivationRules.qiOver(s, 1, 2.5, h, 12), 1e-6);
    }

    @Test
    void grownPeopleGrowSlowly() {
        // A side-branch father of 35 at Qi Condensation 2nd layer, ten years on
        StoryCast.Card card = new StoryCast.Card();
        card.id = 9L;
        card.name = "Lin Biao";
        card.level = "Qi Condensation 2nd layer";
        Sheet father = new Sheet(9L, "Lin Biao", 1, 2, 0.0, "average", null, "the clan method", 0, "righteous", 0, DAY_1 - 35 * 360,
                List.of(), null, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        CultState c = new CultState(baby("average"), List.of(father), 8 * 60, 0, DAY_1, List.of(), List.of(), null, home(), null, null, null, List.of(), null);
        CultState later = Cultivation.growPeople(1L, c, List.of(card), DAY_1 + 10 * 360);
        Sheet f = later.peopleOrEmpty().get(0);
        System.out.println("PACE father 35 → 45: QC2 → " + CultivationRules.shortRealm(f.realmNow(), f.stageNow()) + " " + Math.round(f.progressNow()) + "%");
        assertTrue(f.realmNow() == 1 && f.stageNow() <= 6, "a grown man with work and family: a few layers in ten years, not the peak");
    }
}
