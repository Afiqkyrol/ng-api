package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player, 1 Dec: her card stayed "Lady" after she said "I am called Mu Rong". */
class StoryCastTitleNameTest {

    private static StoryCastPerson heard(String card, String label, String name) {
        return new StoryCastPerson(card, label, name, true, null, null, null, null, null, null, null, null, null, null,
                List.of(), List.of(), List.of());
    }

    private static StoryCast.Card card(long id, String name, String label) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.label = label;
        c.nameKnown = name != null;
        c.status = "alive";
        return c;
    }

    @Test
    void titlesAreNotNames() {
        assertTrue(StoryCast.titleOnly("Lady"));
        assertTrue(StoryCast.titleOnly("my lady"));
        assertTrue(StoryCast.titleOnly("Young Master"));
        assertTrue(StoryCast.titleOnly("Senior Brother"));
        assertFalse(StoryCast.titleOnly("Brother Chen"));
        assertFalse(StoryCast.titleOnly("Elder Wu"));
        assertFalse(StoryCast.titleOnly("Mu Rong"));
        assertFalse(StoryCast.titleOnly(null));
    }

    @Test
    void aTitleHeardDoesNotNameHer() {
        StoryCast.Card her = card(1, null, "purple-haired woman");
        List<StoryCast.Card> cards = new ArrayList<>(List.of(her));
        StoryCast.applyPeople(71L, cards, List.of(heard("1", "purple-haired woman", "Lady")), 19);
        assertNull(her.name);
        assertFalse(her.nameKnown);
    }

    @Test
    void aNewPersonCalledByATitleHasNoName() {
        List<StoryCast.Card> cards = new ArrayList<>();
        StoryCast.applyPeople(71L, cards, List.of(heard("new", "purple-haired woman", "Lady")), 19);
        assertEquals(1, cards.size());
        assertNull(cards.get(0).name);
        assertEquals("purple-haired woman", cards.get(0).label);
    }

    @Test
    void herRealNameReplacesATitleTheCardTook() {
        StoryCast.Card her = card(8603, "Lady", "Huddled Villagers");
        List<StoryCast.Card> cards = new ArrayList<>(List.of(her));
        StoryCast.applyPeople(71L, cards, List.of(heard("8603", "Lady", "Mu Rong")), 27);
        assertEquals("Mu Rong", her.name);
        assertTrue(her.nameKnown);
    }

    @Test
    void aRealNameStays() {
        StoryCast.Card chen = card(5, "Brother Chen", null);
        List<StoryCast.Card> cards = new ArrayList<>(List.of(chen));
        StoryCast.applyPeople(71L, cards, List.of(heard("5", null, "Chen the Butcher")), 21);
        assertEquals("Brother Chen", chen.name);
    }
}
