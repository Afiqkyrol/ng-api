package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.service.implementation.StoryLoraPool.Entry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Character LoRAs for women's faces (the player, 2026-11-26): random, kept, never shared, beauties for the beauty. */
class StoryLoraPoolTest {

    private static Entry e(String name, boolean beauty, boolean nonHuman, String... alike) {
        return new Entry(name, "urn:air:sdxl:lora:civitai:1@" + Math.abs(name.hashCode()), 1.0, name.toLowerCase(), "female",
                "young woman", "young woman", List.of(alike), beauty, nonHuman);
    }

    private static final List<Entry> POOL = List.of(e("Velvet", true, false, "Gyokuyou"), e("Gyokuyou", true, false, "Velvet"),
            e("Jane Doe", true, true), e("Mana", false, false), e("Marian", false, false));

    @Test
    void theRealPoolLoadsWithTheBeautiesAndOnlyWomen() {
        StoryLoraPool pool = new StoryLoraPool();
        assertTrue(pool.entries().size() >= 35, "the pool file loads");
        assertEquals(16, pool.entries().stream().filter(Entry::beauty).count());
        assertTrue(pool.entries().stream().allMatch(x -> "female".equals(x.sex())));
        assertTrue(pool.named("jane doe").nonHuman());
        assertEquals("jane doe \\(zenless zone zero\\)", pool.named("Jane Doe").trigger(), "parentheses stay escaped");
    }

    @Test
    void theBeautyTakesABeautyAndOthersTakeTheRest() {
        Random r = new Random(1);
        for (int i = 0; i < 50; i++) {
            assertTrue(StoryLoraPool.pick(POOL, true, false, List.of(), r).beauty());
            assertFalse(StoryLoraPool.pick(POOL, false, false, List.of(), r).beauty());
        }
    }

    @Test
    void neverUsedTwiceNorALookAlikeAndAnimalPartsOnlyWhereAllowed() {
        Random r = new Random(2);
        for (int i = 0; i < 50; i++) {
            // Gyokuyou is Velvet's look-alike and Jane Doe has a tail: no beauty is free, so she takes a plain face
            Entry b = StoryLoraPool.pick(POOL, true, false, List.of("Velvet"), r);
            assertFalse(b.beauty(), b.name());
        }
        assertNull(StoryLoraPool.pick(POOL, false, false, List.of("Velvet", "Mana", "Marian"), r), "nothing left but a look-alike and Jane");
        assertEquals("Jane Doe", StoryLoraPool.pick(POOL, true, true, List.of("Velvet"), r).name());
        // Everyone else first takes the plain faces, then any beauty left, until none is free
        Set<String> used = new HashSet<>();
        List<String> order = new ArrayList<>();
        Entry x;
        while ((x = StoryLoraPool.pick(POOL, false, false, used, r)) != null) {
            assertTrue(used.add(x.name()), "never twice");
            order.add(x.name());
        }
        assertEquals(Set.of("Mana", "Marian"), Set.copyOf(order.subList(0, 2)));
        assertEquals(3, order.size(), "Velvet or Gyokuyou, never both; never Jane Doe");
    }

    @Test
    void onlyAdultWomenWhoDontReadOldTakeAFace() {
        assertTrue(StoryLoraPool.takesFace("female", true, "about thirty", "tall"));
        assertTrue(StoryLoraPool.takesFace("Female", true, null, null));
        assertTrue(StoryLoraPool.takesFace("female", true, "300, looks thirty", null), "an immortal who looks young");
        assertFalse(StoryLoraPool.takesFace("male", true, "30", null));
        assertFalse(StoryLoraPool.takesFace("female", false, "12", null));
        assertFalse(StoryLoraPool.takesFace("female", true, "62", null));
        assertFalse(StoryLoraPool.takesFace("female", true, null, "old woman, grey hair"));
        assertFalse(StoryLoraPool.takesFace("female", true, "a grandmother", null));
    }
}
