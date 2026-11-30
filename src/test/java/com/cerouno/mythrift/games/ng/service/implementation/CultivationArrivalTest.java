package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Going home stops at the door, he goes in by a click (the player's wish, 30 Nov); asking people to come along. */
class CultivationArrivalTest {

    private static final int DAY = 500;

    private static Space home(boolean inside) {
        return new Space("the side-branch courtyard", "courtyard", "his father", 1L, "dweller", 0, Map.of(), 4, List.of("father", "mother"),
                List.of(1L, 2L), List.of(), inside, List.of(), inside ? DAY : null);
    }

    private static CultState state(Space s, Where at) {
        Sheet h = new Sheet(null, "Lin Feng", 1, 3, 0.0, "average", null, null, null, "righteous", 0, DAY - 16 * 360, List.of(), null, null,
                List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        return new CultState(h, List.of(), 18 * 60, 0, DAY, List.of(), List.of(), null, s, null, at, null, List.of(), null);
    }

    @Test
    void atTheDoorOfHisHomeOnly() {
        // The owner's card as host, or the home's own name
        assertTrue(CultivationSpace.atHome(state(home(false), new Where("Courtyard of Waning Fragrance", "Lin Haoran", 1L, DAY)), DAY));
        assertTrue(CultivationSpace.atHome(state(home(false), new Where("The Side-Branch Courtyard", null, null, DAY)), DAY));
        // Somewhere else, or long ago, or already inside: no door
        assertFalse(CultivationSpace.atHome(state(home(false), new Where("the night market", null, null, DAY)), DAY));
        assertFalse(CultivationSpace.atHome(state(home(false), new Where("Xiao Hu's cave", "Xiao Hu", 9L, DAY)), DAY), "a friend's home is a visit");
        assertFalse(CultivationSpace.atHome(state(home(false), new Where("the side-branch courtyard", null, null, DAY - 5)), DAY));
        assertFalse(CultivationSpace.atHome(state(home(true), new Where("the side-branch courtyard", null, null, DAY)), DAY));
        // /home with no place reported: at the door
        CultState door = CultivationSpace.atDoor(state(home(false), null), DAY);
        assertTrue(CultivationSpace.atHome(door, DAY));
        // The view offers Enter there, and not a guest visit at his own home
        var v = Cultivation.view(1L, door, DAY, "Day 1", List.of(), Chapters.EMPTY);
        assertEquals("the side-branch courtyard", v.canEnter());
        assertNull(v.canVisit());
        // Going in clears the door
        CultState in = CultivationSpace.entered(door, DAY, List.of());
        assertFalse(CultivationSpace.atHome(in, DAY));
        assertNull(Cultivation.view(1L, in, DAY, "Day 1", List.of(), Chapters.EMPTY).canEnter());
    }

    @Test
    void theHomeNoteStopsAtTheDoor() {
        String note = CultivationSpace.homeNote(state(home(false), null), "Lin Feng", DAY);
        assertTrue(note.contains("reaches its door, before he goes in"), note);
        assertTrue(note.contains("If something on the way stops him"));
    }

    @Test
    void theChatCallKnowsAnArrivalAndAnAsk() {
        SpacePerson mother = new SpacePerson(2L, "Song Meili", "his mother", "resident", "at the loom");
        String arrival = CultivationChat.input(state(home(true), null), "Lin Feng", "the side-branch courtyard", "Day 1, 22:30", 16, List.of(mother),
                List.of(), CultivationChat.GROUP, List.of(), null, List.of(), null, List.of("he is hurt: moderate", "it is late: 22:30"), List.of());
        assertTrue(arrival.contains("He has just come home") && arrival.contains("he is hurt: moderate"));
        assertTrue(arrival.contains("Nobody at all is fine"));
        assertFalse(arrival.contains("His message now"));
        String ask = CultivationChat.input(state(home(true), null), "Lin Feng", "the side-branch courtyard", "Day 1, 18:00", 16, List.of(mother),
                List.of(), CultivationChat.GROUP, List.of(), "Mother, come to the market with me?", List.of(mother), null, null, List.of(mother));
        assertTrue(ask.contains("He is asking Song Meili to come along") && ask.contains("in going says yes or no"));
    }
}
