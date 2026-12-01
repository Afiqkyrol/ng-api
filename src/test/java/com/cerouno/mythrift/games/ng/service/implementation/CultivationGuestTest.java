package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Invite;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guests, residents, ownership and guest mode (phase 2 step 4 of docs/games/cultivation/01-design.md, §9). */
class CultivationGuestTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Space home(String holding, int rooms, List<Long> residents, boolean inside) {
        return new Space("Lin Family House", "house", "dweller".equals(holding) ? "his father" : null, null, holding, 0, Map.of(), rooms,
                List.of(), residents, List.of(), inside, List.of(), DAY_10);
    }

    private static Sheet hero() {
        return new Sheet(null, "Lin Feng", 1, 2, 0.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY_10 - 16 * 360,
                List.of(), null, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static StoryCast.Card card(long id, String name, String feeling) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        c.feeling = feeling;
        return c;
    }

    private static CultState state(Space s, Space visiting, Where at) {
        return new CultState(hero(), List.of(), 8 * 60, null, DAY_10, List.of(), List.of(), null, s, visiting, at, null, null, null);
    }

    @Test
    void whoMayMoveInFollowsHowHeHoldsThePlace() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "a loyal friend");
        Object[] guest = CultivationSpace.invited(home("dweller", 4, List.of(), false), xiao, "guest", false);
        assertTrue(((Space) guest[0]).guestsOrEmpty().contains(5L), "a guest may always come");
        Object[] noFather = CultivationSpace.invited(home("dweller", 4, List.of(), false), xiao, "resident", false);
        assertTrue(((String) noFather[1]).startsWith("refused: Xiao Hu can't live at Lin Family House without his father"));
        Object[] fatherSaidYes = CultivationSpace.invited(home("dweller", 4, List.of(), false), xiao, "resident", true);
        assertTrue(((Space) fatherSaidYes[0]).residentsOrEmpty().contains(5L));
        Object[] full = CultivationSpace.invited(home("owner", 1, List.of(9L), false), xiao, "resident", false);
        assertTrue(((String) full[1]).contains("no free room (1/1)"));
        Object[] room = CultivationSpace.invited(home("owner", 2, List.of(9L), false), xiao, "resident", false);
        assertTrue(((Space) room[0]).residentsOrEmpty().contains(5L));
    }

    @Test
    void aMoveInTheRulesRefuseGoesToTheNarratorAsNews() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "fond of him");
        CultUpdate u = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null,
                List.of(new Invite("Xiao Hu", "resident", true, false)), null);
        Cultivation.Applied a = Cultivation.apply(1L, state(home("dweller", 4, List.of(), false), null, null), u, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0));
        assertTrue(a.lines().get(0).startsWith("Can't move in"));
        assertTrue(a.state().newsOrEmpty().get(0).contains("it can't happen yet"));
        // Where he owns it, they move in and their card says so
        Cultivation.Applied b = Cultivation.apply(1L, state(home("owner", 2, List.of(), false), null, null), u, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0));
        assertTrue(b.state().space().residentsOrEmpty().contains(5L));
        assertEquals("lives at Lin Family House", xiao.whereabouts);
    }

    @Test
    void heGoesInAsAGuestWhereTheStoryHasHimAtSomeonesHome() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "a loyal friend who trusts him");
        CultUpdate there = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null, null,
                new Where("Xiao Hu's cave abode", "Xiao Hu", null, null));
        Cultivation.Applied a = Cultivation.apply(1L, state(home("owner", 2, List.of(), false), null, null), there, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0));
        assertEquals(5L, a.state().at().hostCardId());
        assertEquals("Xiao Hu's cave abode", Cultivation.view(1L, a.state(), DAY_10, "Day 10", List.of(xiao), Chapters.EMPTY).canVisit());
        CultState in = CultivationSpace.visit(a.state(), List.of(xiao), DAY_10);
        assertNotNull(in.here());
        assertEquals("guest", in.here().holding());
        // He may meditate there while welcome; building isn't his to do
        assertNotNull(CultivationSpace.act(1L, in, "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY).state());
        assertTrue(CultivationSpace.act(1L, in, "build", null, false, "forge", true, DAY_10, Chapters.EMPTY).warning() != null);
        // A close friend has him for a month, then it's time to go
        assertNull(CultivationSpace.guestRefusal(in.here(), DAY_10 + 20));
        assertNotNull(CultivationSpace.guestRefusal(in.here(), DAY_10 + 31));
        // Leaving ends the visit and leaves his home as it was
        CultState out = CultivationSpace.left(in);
        assertNull(out.visiting());
        assertFalse(out.space().insideNow());
    }

    /** Story 76 (1 Dec): "Trial Grounds", host "Iron Sword Sect", was offered as a guest's visit at tier 0. */
    @Test
    void aSectOrAPublicPlaceIsNoOnesHome() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "a loyal friend");
        CultUpdate trial = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null, null,
                new Where("Trial Grounds", "Iron Sword Sect", null, null));
        Cultivation.Applied a = Cultivation.apply(1L, state(home("owner", 2, List.of(), false), null, null), trial, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0));
        assertEquals("Trial Grounds", a.state().at().place(), "where he is stays");
        assertNull(a.state().at().host());
        assertNull(Cultivation.view(1L, a.state(), DAY_10, "Day 10", List.of(xiao), Chapters.EMPTY).canVisit());
        assertNull(CultivationSpace.visit(a.state(), List.of(xiao), DAY_10));
        // A save from before the fix, with the sect kept as host, isn't offered either
        CultState old = state(home("owner", 2, List.of(), false), null, new Where("Trial Grounds", "Iron Sword Sect", null, DAY_10));
        assertNull(Cultivation.view(1L, old, DAY_10, "Day 10", List.of(xiao), Chapters.EMPTY).canVisit());
        assertNull(CultivationSpace.visit(old, List.of(xiao), DAY_10));
        for (String h : List.of("the Azure Mist Sect", "Lin Clan", "Main Hall", "the market", "Third Peak"))
            assertFalse(CultivationSpace.personHost(h, null), h);
        for (String h : List.of("Xiao Hu", "Elder Han", "Old Madam Su", "his father"))
            assertTrue(CultivationSpace.personHost(h, null), h);
        assertTrue(CultivationSpace.personHost("Elder Mo of the Third Peak", 7L), "someone with a card is a person");
    }

    /** The 30 Nov local test: the filters on a live exchange rebuilt the report and dropped where he is and the invitations. */
    @Test
    void whereHeIsAndInvitationsSurviveTheChecksOnALiveExchange() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "a loyal friend");
        CultUpdate u = new CultUpdate("10:30", 0.0, List.of(), List.of(), null, List.of(), List.of(), List.of(), List.of(),
                new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins(0L, 0L, 0L, 0L, 0L, 0L, 0L), List.of(), List.of(),
                List.of(new Invite("Xiao Hu", "guest", true, false)), new Where("Xiao Hu's cave abode", "Xiao Hu", null, null));
        Cultivation.Applied a = Cultivation.apply(1L, state(home("owner", 2, List.of(), false), null, null), u, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0), "I follow Xiao Hu into his cave abode",
                "Lin Feng: I follow Xiao Hu into his cave abode\n\nNarrator:\nXiao Hu led him inside his cave abode.");
        assertEquals(5L, a.state().at().hostCardId());
        // He is out at Xiao Hu's, not home: the invitation to his place is permission to come by (the player, 2026-11-30)
        assertTrue(a.state().fxOrEmpty().welcomeOrEmpty().contains(5L));
        Cultivation.Applied opening = Cultivation.apply(1L, state(home("owner", 2, List.of(), false), null, null), u, DAY_10, DAY_10,
                List.of(xiao), new Cultivation.Rolls(1, 0, 0, 0), "(The story begins.)", "He sat in Xiao Hu's cave abode.");
        assertNotNull(opening.state().at(), "the opening's check keeps where he is");
    }

    @Test
    void someoneColdToHimWontHaveHimUseThePlace() {
        StoryCast.Card rival = card(6, "Wang Hu", "resents him and is wary");
        CultState at = state(home("owner", 2, List.of(), false), null, new Where(null, "Wang Hu", 6L, DAY_10));
        CultState in = CultivationSpace.visit(at, List.of(rival), DAY_10);
        assertTrue(CultivationSpace.act(1L, in, "meditate", 2.0, false, null, false, DAY_10, Chapters.EMPTY).warning().contains("won't have him"));
        assertEquals("Wang Hu's home", in.here().name());
    }

    @Test
    void comingHomeWithPeopleAndAskingAResidentToMoveOut() {
        StoryCast.Card xiao = card(5, "Xiao Hu", "friend");
        StoryCast.Card yue = card(7, "Lin Yue", "mother");
        assertEquals(List.of(5L, 7L), StoryServiceImpl.withWhom("/home with Xiao Hu, Lin Yue", List.of(xiao, yue)));
        CultState back = CultivationSpace.entered(state(home("owner", 2, List.of(7L), false), null, null), DAY_10, List.of(5L, 7L));
        assertEquals(List.of(5L), back.space().guestsOrEmpty(), "a resident isn't a guest in their own home");
        CultivationSpace.Done d = CultivationSpace.act(1L, back, "dismiss", null, false, "7", false, DAY_10, Chapters.EMPTY);
        assertFalse(d.state().space().residentsOrEmpty().contains(7L));
        CultState dweller = CultivationSpace.entered(state(home("dweller", 4, List.of(7L), false), null, null), DAY_10, List.of());
        assertTrue(CultivationSpace.act(1L, dweller, "dismiss", null, false, "7", false, DAY_10, Chapters.EMPTY).warning().contains("Only the owner"));
    }

    @Test
    void theNarratorIsToldTheRulesOfHisPlace() {
        String rules = CultivationSpace.rulesLine(state(home("dweller", 4, List.of(), false), null, null));
        assertTrue(rules.contains("nobody can move in unless his father agrees"));
        assertTrue(CultivationSpace.rulesLine(state(home("owner", 2, List.of(1L), false), null, null)).contains("(1/2 used)"));
    }
}
