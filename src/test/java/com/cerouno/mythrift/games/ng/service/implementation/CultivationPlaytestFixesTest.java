package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bugs from the 30 Nov browser playtest of story #1 (story 61, a newborn in the Lin side branch). */
class CultivationPlaytestFixesTest {

    private static final int DAY_1 = StoryServiceImpl.dayNumber("Day 1, Month 1, Year 1");

    private static Sheet baby() {
        return new Sheet(null, "Lin Feng", 0, 0, 0.0, "trash", null, null, 0, "righteous", 0, DAY_1, List.of(), null, null, List.of(),
                List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static Space courtyard() {
        return new Space("the side-branch courtyard", "courtyard", "his father", null, "dweller", 0, Map.of(), 4, List.of("father", "mother"),
                List.of(), List.of(), true, List.of(), DAY_1);
    }

    private static CultState state(Space s) {
        return new CultState(baby(), List.of(), 14 * 60 + 15, 0, DAY_1, List.of(), List.of(), null, s, null, null, null, List.of(), null);
    }

    private static StoryCast.Card card(long id, String name, String role, String sex, boolean family, String feeling) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        c.role = role;
        c.sex = sex;
        c.family = family;
        c.feeling = feeling;
        return c;
    }

    private static final List<StoryCast.Card> HOUSE = List.of(
            card(1, "Lin Haoran", "Head of the side-branch household of the Lin Clan", "male", true, "loves his son"),
            card(2, "Wei Ruo", "Household manager of the Lin side-branch", "female", true, "loves her son"),
            card(3, "Lin Mian", "Elder of the Lin side-branch household, his grandmother", "female", true, "dotes on him"));

    @Test
    void theMarketListsEachMaterialOnce() {
        // A newborn's market spans steps 0 and 1, both Mortal grade
        var stock = CultivationCraft.stock(61L, 0, 0, DAY_1);
        Set<String> names = new HashSet<>();
        for (var o : stock) assertTrue(names.add(o.name()), "listed twice: " + o.name());
    }

    @Test
    void aVisitorComesAtEightInTheMorning() {
        StoryCast.Card ancestor = card(5, "Ancestor Lin", "Ancestor of the Lin Clan", "male", false, "a warm, loyal elder who dotes on the boy");
        CultivationSpace.Done d = CultivationSpace.act(61L, state(courtyard()), "meditate", 99_999.0, false, null, true, DAY_1,
                Chapters.EMPTY, List.of(ancestor));
        assertNotNull(d.interrupt(), "someone came in the years asked for");
        assertEquals(8 * 60, d.minute(), "at the door at 08:00, not in the night");
    }

    @Test
    void aBabysBodyIsToldToTheNarratorAndHeIsCarriedOut() {
        assertTrue(Cultivation.body(0).contains("can't stand, walk"));
        assertTrue(Cultivation.body(2).contains("toddler"));
        assertNull(Cultivation.body(7));
        String note = Cultivation.note(61L, state(courtyard()), List.of(), DAY_1, "Lin Feng", "I get up and walk to the market", 3);
        assertTrue(note.contains("His body: a baby"), note);
        String leave = CultivationSpace.leaveNote(state(courtyard()), "Lin Feng", "", DAY_1, HOUSE);
        assertTrue(leave.contains("can't walk out on his own") && leave.contains("carries him"), leave);
        assertFalse(leave.contains(", alone"));
        String home = CultivationSpace.homeNote(state(courtyard()), "Lin Feng", DAY_1);
        assertTrue(home.contains("carried"), home);
        assertTrue(CultivationSpace.view(state(courtyard()), HOUSE, DAY_1, Chapters.EMPTY, null).carried());
        // A grown man walks out alone
        CultState grown = new CultState(baby(), List.of(), 8 * 60, 0, DAY_1 + 20 * 360, List.of(), List.of(), null, courtyard(), null, null, null, List.of(), null);
        assertTrue(CultivationSpace.leaveNote(grown, "Lin Feng", "", DAY_1 + 20 * 360, HOUSE).contains(", alone"));
    }

    @Test
    void theScreenAndTheNarratorAgreeWhoHisParentsAre() {
        var view = CultivationSpace.view(state(courtyard()), HOUSE, DAY_1, Chapters.EMPTY, null);
        var ruo = view.people().stream().filter(p -> p.name().equals("Wei Ruo")).findFirst().orElseThrow();
        assertTrue(ruo.role().startsWith("his mother"), ruo.role());
        var haoran = view.people().stream().filter(p -> p.name().equals("Lin Haoran")).findFirst().orElseThrow();
        assertTrue(haoran.role().startsWith("his father"), haoran.role());
        String line = CultivationSpace.familyLine(state(courtyard()), HOUSE);
        assertTrue(line.contains("Lin Haoran is his father") && line.contains("Wei Ruo is his mother"), line);
        assertFalse(line.contains("Lin Mian is his mother"), "the grandmother is never his mother");
    }

    @Test
    void aStoryFactSaysFactOnce() {
        var lines = new java.util.ArrayList<String>();
        CultivationEffects.fact(state(courtyard()), new Effect("fact", "event", "the world", "reincarnation with memories", null, null, null,
                "gain", null, null, null, null, null, null, null, null, null), DAY_1, lines);
        assertEquals("Story fact: reincarnation with memories (the world)", lines.get(0));
    }

    @Test
    void aGrandfathersBondDoesntMakeHimTheFather() {
        // Story 62: Lin Biao's bond reads "Father of Lin Yuzhu"; Lin Yuzhu's feeling says he is Lin Feng's father
        StoryCast.Card biao = card(1, "Lin Biao", "Retired clan scout", "male", true, null);
        StoryCast.Bond b = new StoryCast.Bond();
        b.bond = "Father of Lin Yuzhu";
        b.with = "Lin Yuzhu";
        biao.bonds.add(b);
        StoryCast.Card meili = card(2, "Song Meili", "Weaver and Homemaker", "female", true, "She is Lin Feng's mother.");
        StoryCast.Card yuzhu = card(3, "Lin Yuzhu", "Scribe and low-level guard of the Lin Clan side branch", "male", true,
                "He is Lin Feng's father, a stalled cultivator.");
        List<StoryCast.Card> house = List.of(biao, meili, yuzhu);
        assertEquals("Lin Yuzhu", CultivationSpace.familyMember(house, "father").name);
        assertEquals("Song Meili", CultivationSpace.familyMember(house, "mother").name);
        // "father of Lin Feng" (the hero has no card) still counts
        yuzhu.feeling = "He is the father of Lin Feng.";
        assertEquals("Lin Yuzhu", CultivationSpace.familyMember(house, "father").name);
    }
}
