package com.cerouno.mythrift.games.xianxia.world.realm;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.event.Names;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.sect.Sects;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SecretRealmsTest {
    static final Items ITEMS = new Items(ItemCatalog.load());
    static final Bestiary BESTIARY = Bestiary.load();
    static final SecretRealms REALMS = SecretRealms.load(ITEMS.catalog(), BESTIARY);
    static final Sects SECTS = Sects.load(ITEMS);
    static final Names NAMES = Names.load();

    static SecretRealms.Realm palace() {
        return REALMS.realm("sunken_palace");
    }

    static CharacterSheet entrant() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.region = "sunken_palace_lake";
        sheet.levels.put(Realms.QI, 25);
        sheet.addItem("palace_token", 1);
        return sheet;
    }

    static int openDay() {
        return palace().firstYear() * Cultivation.DAYS_PER_YEAR + 3;
    }

    @Test
    void everyInheritanceManualIsARealArt() {
        ArtCatalog arts = ArtCatalog.load();
        for (SecretRealms.Realm r : REALMS.all()) {
            for (String art : r.inheritance().manuals().keySet()) {
                assertNotNull(arts.find(art), r.id() + " grants a manual for " + art + ", which is no art");
            }
        }
    }

    @Test
    void thePalaceOpensEverySevenYearsForThirtyDays() {
        SecretRealms.Realm r = palace();
        int first = r.firstYear() * Cultivation.DAYS_PER_YEAR;
        assertNull(SecretRealms.current(r, first - 1));
        assertEquals(first, SecretRealms.next(r, first - 1).startDay());
        assertNotNull(SecretRealms.current(r, first));
        assertNotNull(SecretRealms.current(r, first + 29));
        assertNull(SecretRealms.current(r, first + 30));
        SecretRealms.Opening second = SecretRealms.next(r, first + 30);
        assertEquals(1, second.index());
        assertEquals(first + 7 * Cultivation.DAYS_PER_YEAR, second.startDay());
    }

    @Test
    void theGateWantsATokenAndKeepsOutThoseAboveTheSeal() {
        Map<String, Boolean> flags = new HashMap<>();
        CharacterSheet sheet = entrant();
        assertNull(SecretRealms.whyNotEnter(palace(), sheet, flags, openDay()));
        assertNotNull(SecretRealms.whyNotEnter(palace(), sheet, flags, openDay() + 40), "sealed after 30 days");
        sheet.levels.put(Realms.BODY, 31);
        assertNotNull(SecretRealms.whyNotEnter(palace(), sheet, flags, openDay()), "realm 4 is past the seal");
        sheet.levels.put(Realms.BODY, 0);
        sheet.addItem("palace_token", -1);
        assertNotNull(SecretRealms.whyNotEnter(palace(), sheet, flags, openDay()), "no token");
    }

    @Test
    void enteringUsesTheTokenAndRollsRivalsAndNodes() {
        Map<String, Boolean> flags = new HashMap<>();
        CharacterSheet sheet = entrant();
        SecretRealms.Run run = SecretRealms.enter(palace(), sheet, flags, openDay(), new Rng(3), SECTS, NAMES);
        assertEquals(0, sheet.itemCount("palace_token"));
        assertNotNull(SecretRealms.whyNotEnter(palace(), entrant(), flags, openDay()), "once per opening");
        assertTrue(run.rivals.size() >= 3 && run.rivals.size() <= 6);
        assertTrue(run.offered.size() >= 2 && run.offered.size() <= 3);
        assertEquals(0, run.position());
    }

    @Test
    void eachZoneEndsWithAnExitAndTheLastStepIsTheBoss() {
        CharacterSheet sheet = entrant();
        SecretRealms.Run run = SecretRealms.enter(palace(), sheet, new HashMap<>(), openDay(), new Rng(5), SECTS, NAMES);
        Rng rng = new Rng(9);
        int steps = 1;
        while (SecretRealms.step(run, palace())) {
            SecretRealms.offer(run, palace(), sheet, rng);
            boolean exit = run.offered.stream().anyMatch(n -> n.type == SecretRealms.NodeType.EXIT);
            assertEquals(run.step == SecretRealms.STEPS - 1, exit, "an exit only at a zone's last step");
            steps++;
        }
        assertEquals(palace().length(), steps);
        run.zone = palace().zones().size() - 1;
        run.step = SecretRealms.STEPS - 1;
        SecretRealms.offer(run, palace(), sheet, rng);
        assertEquals(SecretRealms.NodeType.BOSS, run.offered.getFirst().type);
    }

    @Test
    void theFirstRivalToTheHeartTakesTheInheritance() {
        CharacterSheet sheet = entrant();
        SecretRealms.Run run = SecretRealms.enter(palace(), sheet, new HashMap<>(), openDay(), new Rng(5), SECTS, NAMES);
        String took = null;
        for (int day = 0; day < 40 && took == null; day++) took = SecretRealms.advanceRivals(run, palace(), 1);
        assertNotNull(took);
        assertNotNull(run.takenBy);
        assertEquals(1, run.rivals.stream().filter(r -> r.holdsInheritance).count());
        run.zone = palace().zones().size() - 1;
        run.step = SecretRealms.STEPS - 1;
        SecretRealms.offer(run, palace(), sheet, new Rng(1));
        assertEquals(SecretRealms.NodeType.RIVAL, run.offered.getFirst().type, "the holder waits at the throne");
    }

    @Test
    void aDefeatLosesHalfOfWhatWasFound() {
        CharacterSheet sheet = entrant();
        SecretRealms.Run run = new SecretRealms.Run();
        SecretRealms.find(run, sheet, "lake_pearl@MID", 3);
        SecretRealms.find(run, sheet, "mist_jade@HIGH", 2);
        sheet.addItem("wolf_pelt@LOW", 4);
        Map<String, Integer> lost = SecretRealms.loseHalf(run, sheet, new Rng(2));
        assertEquals(2, lost.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(3, sheet.itemCount("lake_pearl@MID") + sheet.itemCount("mist_jade@HIGH"));
        assertEquals(4, sheet.itemCount("wolf_pelt@LOW"), "what you brought in is never lost");
    }

    @Test
    void rivalsMeetYouByYourSectAndKarma() {
        CharacterSheet sheet = entrant();
        sheet.sect = "azure_cloud_sect";
        assertEquals(SecretRealms.Attitude.FRIENDLY, SecretRealms.attitude(sheet, "azure_cloud_sect"));
        assertEquals(SecretRealms.Attitude.HOSTILE, SecretRealms.attitude(sheet, "blood_river_sect"));
        assertEquals(SecretRealms.Attitude.NEUTRAL, SecretRealms.attitude(sheet, "thousand_sword_sect"));
        sheet.standing.put("thousand_sword_sect", -3);
        assertEquals(SecretRealms.Attitude.HOSTILE, SecretRealms.attitude(sheet, "thousand_sword_sect"));
    }

    @Test
    void theOtherRealmsLoadAndTheSwordTombIsForItsSect() {
        assertEquals(4, REALMS.all().size());
        SecretRealms.Realm tomb = REALMS.realm("sword_tomb");
        assertEquals("sword", tomb.insightArtOr());
        CharacterSheet sheet = new CharacterSheet();
        sheet.region = "thousand_sword_peak";
        sheet.levels.put(Realms.QI, 25);
        sheet.addItem("sword_tomb_token", 1);
        int open = tomb.firstYear() * Cultivation.DAYS_PER_YEAR + 1;
        assertNotNull(SecretRealms.whyNotEnter(tomb, sheet, new HashMap<>(), open), "not a disciple");
        sheet.sect = "thousand_sword_sect";
        assertNull(SecretRealms.whyNotEnter(tomb, sheet, new HashMap<>(), open));
        assertEquals("rift_fragments", REALMS.inRegion("heavens_rift").id());
    }
}
