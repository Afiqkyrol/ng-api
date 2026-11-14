package com.cerouno.mythrift.games.xianxia.world.narrate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlainTextTest {

    @Test
    void pluralsReadLikeEnglish() {
        assertEquals("Grey Wolves", PlainText.plural("Grey Wolf"));
        assertEquals("Mine Corpses", PlainText.plural("Mine Corpse"));
        assertEquals("River Crabs", PlainText.plural("River Crab"));
        assertEquals("Swordsmen", PlainText.plural("Swordsman"));
        assertEquals("Foxes", PlainText.plural("Fox"));
        assertEquals("Harpies", PlainText.plural("Harpy"));
        assertEquals("Monkeys", PlainText.plural("Monkey"));
    }

    @Test
    void anBeforeAVowel() {
        assertEquals("an", PlainText.article("Alchemy Furnace"));
        assertEquals("a", PlainText.article("Talisman Brush"));
    }
}
