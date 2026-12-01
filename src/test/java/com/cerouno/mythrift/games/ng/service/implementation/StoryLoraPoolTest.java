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

    /** LoRA first (the player, 2 Dec): three faces kept free, the same until one is used, and a new woman takes the one she was written with. */
    @Test
    void theNarratorIsOfferedFacesAndTheNewWomanTakesTheOneSheWasWrittenWith() {
        StoryLoraPool real = new StoryLoraPool();
        var offer = real.reserve(76L, false, List.of());
        assertEquals(3, offer.size());
        assertFalse(offer.get(0).face().beauty());
        assertFalse(StoryLoraPool.thirties(offer.get(0).face()));
        assertTrue(StoryLoraPool.thirties(offer.get(1).face()));
        assertTrue(offer.get(2).face().beauty());
        assertEquals(3, offer.stream().map(r -> r.face().name()).distinct().count());
        assertEquals(offer, real.reserve(76L, false, List.of()), "the same offer from turn to turn");
        // one used: the other two stay offered
        var after = real.reserve(76L, false, List.of(offer.get(0).face().name()));
        assertNotEquals(offer.get(0).face().name(), after.get(0).face().name());
        assertEquals(offer.get(1).face().name(), after.get(1).face().name());
        assertEquals(offer.get(2).face().name(), after.get(2).face().name());
        assertTrue(real.reserve(76L, false, List.of()).stream().noneMatch(r -> r.face().nonHuman()));
        // the narrator's words: no age tag, no body sizes
        Entry evelyn = real.named("Evelyn Chevalier");
        assertEquals("purple eyes, mole under eye, blonde hair, long hair, sidelocks, asymmetrical bangs, braided bun", StoryLoraPool.plain(evelyn));
        // a description written from the offer takes that face; one that ignored it takes none
        List<Entry> offered = List.of(evelyn, real.named("Psylocke"), real.named("Mavuika"));
        assertEquals(evelyn, StoryLoraPool.matchReserved(offered,
                "a young woman, long blonde hair in a braided bun, sidelocks, purple eyes, a small mole under one eye"));
        assertEquals(real.named("Psylocke"), StoryLoraPool.matchReserved(offered, "purple hair in a high ponytail, purple eyes"));
        assertNull(StoryLoraPool.matchReserved(offered, "short black hair, brown eyes, freckles"));
        assertNull(StoryLoraPool.matchReserved(offered, "blonde hair"), "her hair alone is not enough to say she was written from it");
    }

    /** Phase 6 (the player, 2 Dec): the purple-haired woman takes a purple-haired face, or none. */
    @Test
    void herFaceKeepsTheHairAndEyesTheStoryGaveHer() {
        StoryLoraPool real = new StoryLoraPool();
        Random r = new Random(3);
        for (int i = 0; i < 30; i++) {
            Entry purple = StoryLoraPool.pick(real.entries(), false, false, false, List.of(), r, "long violet hair, violet eyes, slender");
            assertNotNull(purple);
            assertTrue(StoryLoraPool.colours(purple.looks(), "hair").contains("purple"), purple.name());
            assertTrue(StoryLoraPool.colours(purple.looks(), "eyes").contains("purple"), purple.name() + " keeps her eyes too, where one can");
        }
        // hair said, eyes nowhere in the pool with it: the hair still wins
        Entry silver = StoryLoraPool.pick(real.entries(), false, null, false, List.of(), r, "silver hair, green eyes");
        assertNotNull(silver);
        assertTrue(StoryLoraPool.colours(silver.looks(), "hair").contains("white"));
        // no free face with her hair: none, and she keeps her own looks
        List<String> allAqua = real.entries().stream().filter(x -> StoryLoraPool.colours(x.looks(), "hair").contains("aqua")).map(Entry::name).toList();
        assertNull(StoryLoraPool.pick(real.entries(), false, null, true, allAqua, r, "teal hair"));
        // nothing said: any face, as before
        assertNotNull(StoryLoraPool.pick(real.entries(), false, null, false, List.of(), r, "a calm smile"));
        assertEquals(Set.of("blonde"), StoryLoraPool.colours("golden hair, blue eyes", "hair"));
        assertEquals(Set.of("blue"), StoryLoraPool.colours("golden hair, blue eyes", "eyes"));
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

    private static Entry aged(String name, boolean beauty, String band) {
        return new Entry(name, "urn:air:sdxl:lora:civitai:2@" + Math.abs(name.hashCode()), 1.0, name.toLowerCase(), "female",
                band, band, List.of(), beauty, false);
    }

    @Test
    void herAgeBandPicksTheLorasBand() {
        // The player, 2026-11-27: the "mature" LoRAs are the thirties faces, the rest the twenties
        List<Entry> pool = List.of(aged("Mavuika", true, "mature"), aged("Seiko", false, "mature"),
                aged("Yi Xuan", true, "young woman"), aged("Mana", false, "young woman"));
        Random r = new Random(3);
        for (int i = 0; i < 30; i++) {
            assertEquals("Mavuika", StoryLoraPool.pick(pool, true, true, false, List.of(), r).name());
            assertEquals("Seiko", StoryLoraPool.pick(pool, false, true, false, List.of(), r).name());
            assertEquals("Yi Xuan", StoryLoraPool.pick(pool, true, false, false, List.of(), r).name());
            assertEquals("Mana", StoryLoraPool.pick(pool, false, false, false, List.of(), r).name());
        }
        // Her band first, even over the beauty: a thirties beauty takes the plain thirties face before a twenties beauty
        assertEquals("Seiko", StoryLoraPool.pick(pool, true, true, false, List.of("Mavuika"), r).name());
        // Only when her band is used up does she cross over
        assertTrue(List.of("Yi Xuan", "Mana").contains(StoryLoraPool.pick(pool, true, true, false, List.of("Mavuika", "Seiko"), r).name()));
    }

    @Test
    void readsThirtiesFromTheCardsAge() {
        assertTrue(StoryLoraPool.inThirties("34"));
        assertTrue(StoryLoraPool.inThirties("mid-thirties"));
        assertTrue(StoryLoraPool.inThirties("early forties"));
        assertTrue(StoryLoraPool.inThirties("a middle-aged widow"));
        assertTrue(StoryLoraPool.inThirties("300, looks 32"));
        assertFalse(StoryLoraPool.inThirties("300, looks 25"));
        assertFalse(StoryLoraPool.inThirties("21"));
        assertFalse(StoryLoraPool.inThirties("late twenties"));
        assertFalse(StoryLoraPool.inThirties(null));
        assertFalse(StoryLoraPool.inThirties("young"));
    }

    @Test
    void theRealPoolHasEightThirtiesFaces() {
        List<String> thirties = new StoryLoraPool().entries().stream().filter(StoryLoraPool::thirties).map(Entry::name).toList();
        assertEquals(8, thirties.size(), thirties.toString());
        assertTrue(thirties.containsAll(List.of("Mavuika", "Gyaru Mom", "Mitsuki Bakugo")));
    }
}
