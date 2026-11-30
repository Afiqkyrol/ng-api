package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The world reaching him inside his space (phase 2 step 5 of docs/games/cultivation/01-design.md, §9). */
class CultivationInboxTest {

    private static final int DAY_10 = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");

    private static Space home() {
        return new Space("Lin Family House", "house", null, null, "owner", 0, Map.of(), 2, List.of(), List.of(), List.of(), true, List.of(), DAY_10);
    }

    private static Sheet hero() {
        return new Sheet(null, "Lin Feng", 1, 1, 0.0, "average", null, "Azure Breath", 0, "righteous", 0, DAY_10 - 16 * 360,
                List.of(), null, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static CultState state(List<Sheet> people, Map<String, Boolean> settings) {
        return new CultState(hero(), people, 8 * 60, null, DAY_10, List.of(), List.of(), null, home(), null, null, settings, List.of(), null);
    }

    private static StoryCast.Card friend(long id) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = "Xiao Hu";
        c.nameKnown = true;
        c.feeling = "a loyal friend who trusts him";
        return c;
    }

    /** The first day the friend comes by after DAY_10, the same way the code rolls it. */
    private static int firstVisit(long storyId, long cardId) {
        for (int d = DAY_10 + 1; d < DAY_10 + 3650; d++) {
            if (CultivationRules.seeded(storyId * 1_000_003L + cardId * 7919L + d).nextDouble() < CultivationSpace.VISIT_CHANCE) return d;
        }
        throw new AssertionError("no visit in ten years");
    }

    @Test
    void aVisitorAtTheDoorStopsALongMeditationOnTheirDay() {
        StoryCast.Card xiao = friend(5);
        int visit = firstVisit(1L, 5L);
        CultivationSpace.Done d = CultivationSpace.act(1L, state(List.of(), null), "meditate", 16.0 * 3650, false, null, true, DAY_10,
                Chapters.EMPTY, List.of(xiao));
        assertNotNull(d.interrupt());
        assertTrue(d.interrupt().contains("Xiao Hu is at the door"));
        assertEquals(visit, d.day(), "he stopped on the day they came");
        InboxItem door = d.state().inboxOrEmpty().get(d.state().inboxOrEmpty().size() - 1);
        assertTrue(door.openNow());
        // Let in: a guest; the door is answered
        CultState in = CultivationSpace.answered(d.state(), 5L, true, List.of(xiao));
        assertTrue(in.here().guestsOrEmpty().contains(5L));
        assertFalse(in.inboxOrEmpty().stream().anyMatch(InboxItem::openNow));
        assertNull(CultivationSpace.answered(in, 5L, true, List.of(xiao)), "nobody is at the door now");
    }

    @Test
    void withVisitorsTurnedOffTheyGoToTheInbox() {
        StoryCast.Card xiao = friend(5);
        CultivationSpace.Done d = CultivationSpace.act(1L, state(List.of(), Map.of("visitors", false)), "meditate", 16.0 * 360, false,
                null, true, DAY_10, Chapters.EMPTY, List.of(xiao));
        assertNull(d.interrupt(), "a year undisturbed");
        assertTrue(d.state().inboxOrEmpty().stream().anyMatch(i -> "visit".equals(i.kind()) && i.text().startsWith("Xiao Hu came by")));
        String note = CultivationSpace.leaveNote(d.state(), "Lin Feng", null, d.day(), List.of(xiao));
        assertTrue(note.contains("What reached him while inside: Xiao Hu came by"));
    }

    @Test
    void someoneCloseDyingOfOldAgeStopsHim() {
        StoryCast.Card grandpa = new StoryCast.Card();
        grandpa.id = 3L;
        grandpa.name = "Grandfather Lin";
        grandpa.nameKnown = true;
        grandpa.role = "his grandfather";
        grandpa.status = "alive";
        Sheet old = new Sheet(3L, "Grandfather Lin", 0, 0, 0.0, "average", null, null, null, "righteous", 0, DAY_10 - 80 * 360 + 100,
                List.of(), null, null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        // He lives there, so he never comes to the door; his death still reaches him
        Space withHim = new Space("Lin Family House", "house", null, null, "owner", 0, Map.of(), 2, List.of(), List.of(3L), List.of(), true,
                List.of(), DAY_10);
        CultState c = new CultState(hero(), List.of(old), 8 * 60, null, DAY_10, List.of(), List.of(), null, withHim, null, null, null, List.of(), null);
        CultivationSpace.Done d = CultivationSpace.act(1L, c, "meditate", 16.0 * 360, false, null, true, DAY_10, Chapters.EMPTY, List.of(grandpa));
        assertNotNull(d.interrupt());
        assertTrue(d.interrupt().contains("Grandfather Lin has passed away"));
        assertEquals(DAY_10 + 101, d.day());
    }

    @Test
    void theBusyHoursThatFitBeforeAnEvent() {
        assertEquals(16, CultivationSpace.busyWithin(24, 16));
        assertEquals(16 + 4, CultivationSpace.busyWithin(28, 16));
        assertEquals(30, CultivationSpace.busyWithin(30, 24));
        // Short actions and people who aren't close are left alone
        StoryCast.Card stranger = friend(9);
        stranger.feeling = "barely knows him";
        List<InboxItem> quiet = new ArrayList<>();
        assertNull(CultivationSpace.firstInterrupt(1L, state(List.of(), null), List.of(stranger), home(), DAY_10, DAY_10 + 3000, quiet));
        assertTrue(quiet.isEmpty());
    }
}
