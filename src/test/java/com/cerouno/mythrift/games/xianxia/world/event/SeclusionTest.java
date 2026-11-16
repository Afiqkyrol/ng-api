package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.realm.SecretRealms;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SeclusionTest {

    private static final int YEAR = Cultivation.DAYS_PER_YEAR;

    /** A realm open for 30 days every 5 years from year 2, for realm 1–2 cultivators. */
    private static SecretRealms.Realm realm(String sect) {
        return new SecretRealms.Realm("azure", "the Azure Cloud Realm", "somewhere", "token", 2, 5, 30, 2, List.of(), List.of(),
                null, null, sect, null, null, null, null, null);
    }

    private static CharacterSheet sheet() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.levels.put(Realms.QI, 5);
        return sheet;
    }

    @Test
    void anOpeningThatClosesWhileYouSitIsCountedOnce() {
        List<Seclusion.Closing> closing = Seclusion.realmsClosing(List.of(realm(null)), Map.of(), sheet(), 0, 3 * YEAR);
        assertEquals(1, closing.size());
        assertEquals(1, closing.getFirst().count());
        assertEquals(2 * YEAR, closing.getFirst().firstStart());
        assertTrue(Seclusion.warnings(closing, List.of(), List.of(), 0).getFirst().contains("opens in 2 years"));
    }

    @Test
    void aLongWindowCountsEveryOpeningButNotOnesEntered() {
        Map<String, Boolean> flags = new HashMap<>();
        flags.put(SecretRealms.enteredFlag(realm(null), 0), true);
        // Openings in years 2, 7, 12, 17 end inside 20 years; the first was entered
        List<Seclusion.Closing> closing = Seclusion.realmsClosing(List.of(realm(null)), flags, sheet(), 0, 20 * YEAR);
        assertEquals(3, closing.getFirst().count());
        assertEquals("the Azure Cloud Realm opened and closed 3 times without you.", Seclusion.missed(closing).getFirst());
    }

    @Test
    void realmsYouCantEnterAreLeftOut() {
        CharacterSheet strong = sheet();
        strong.levels.put(Realms.QI, 25);
        assertTrue(Seclusion.realmsClosing(List.of(realm(null)), Map.of(), strong, 0, 20 * YEAR).isEmpty());
        assertTrue(Seclusion.realmsClosing(List.of(realm("other_sect")), Map.of(), sheet(), 0, 20 * YEAR).isEmpty());
    }

    @Test
    void someoneYouKnowWhoseYearsRunOutIsWarnedAbout() {
        Npc friend = new Npc();
        friend.id = 1;
        friend.name = "Elder Mo";
        friend.level = 5;
        friend.facts.add("friend");
        friend.bornDay = -95 * YEAR;
        Npc stranger = new Npc();
        stranger.id = 2;
        stranger.name = "A stranger";
        stranger.level = 5;
        stranger.bornDay = -95 * YEAR;
        List<Seclusion.Passing> passing = Seclusion.passings(List.of(friend, stranger), Set.of(), 0, 10 * YEAR);
        assertEquals(1, passing.size());
        assertEquals("Elder Mo", passing.getFirst().name());
        assertEquals(5 * YEAR, passing.getFirst().day());
        // A companion counts even without a fact about you
        assertEquals(2, Seclusion.passings(List.of(friend, stranger), Set.of(2), 0, 10 * YEAR).size());
    }
}
