package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle5.MonsterKit;
import com.cerouno.mythrift.games.xianxia.common.Realms;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Region Lords (29-abodes-founding-and-lords.md, section 5): the table, the set piece's levels, tolls and the per-life state. */
class LordsTest {
    private static final Bestiary BESTIARY = Bestiary.load();
    private static final RegionCatalog REGIONS = RegionCatalog.load(BESTIARY);
    private static final Lords LORDS = Lords.load();

    @Test
    void everyRegionButStonebrookHasALordOnARealArtOrFamily() {
        int n = 0;
        for (RegionCatalog.Region r : REGIONS.regions()) {
            Lords.Lord lord = LORDS.of(r, null, null, false);
            if (Lords.FREE_REGION.equals(r.id())) {
                assertNull(lord, "Stonebrook has no lord");
                continue;
            }
            assertNotNull(lord, r.id() + " has a lord");
            n++;
            if (lord.art() != null) assertTrue(ArtCatalog.shared().isArt(lord.art()), lord.name() + "'s art " + lord.art());
            else assertNotNull(MonsterKit.Family.valueOf(lord.family()));
            if (lord.followerArt() != null) assertTrue(ArtCatalog.shared().isArt(lord.followerArt()));
            else assertNotNull(MonsterKit.Family.valueOf(lord.followerFamily()));
            assertTrue(lord.kind() != Lords.Kind.WARDEN || lord.sect() != null, lord.name() + " is a warden of a sect");
        }
        assertEquals(13, n);
    }

    @Test
    void theSetPieceIsRuleBHeldInsideTheRealm() {
        for (RegionCatalog.Region r : REGIONS.regions()) {
            Lords.Lord lord = LORDS.all().get(r.id());
            if (lord == null) continue;
            int top = Lords.top(r);
            int party = Lords.partyLevel(lord, top);
            int level = Lords.lordLevel(lord, top);
            int followers = Lords.followerLevel(lord, top);
            assertTrue(level >= party, r.id() + ": the lord stands above the party");
            assertEquals(Realms.realm(Math.max(1, party - Encounters.FOLLOWERS_BELOW)), Realms.realm(level),
                    r.id() + ": the lord stays in the party's realm (" + party + " vs " + level + ")");
            assertTrue(followers <= level, r.id() + ": followers below the lord");
            OpenFight fight = Lords.challenge(lord, r, 7, 0);
            assertEquals(3, fight.enemies.size());
            assertEquals(r.id(), fight.lordRegion);
            assertTrue(fight.boss);
            assertEquals(lord.deathFight(), fight.deathFight);
            OpenFight patrol = Lords.patrol(lord, r, 7, 0);
            assertEquals(2, patrol.enemies.size());
            assertTrue(patrol.patrol);
        }
    }

    @Test
    void sanctionedDuelsAreRighteousWardensAndOneLordFightsToTheDeath() {
        assertTrue(LORDS.all().get("cloudrest_city").sanctioned());
        assertFalse(LORDS.all().get("old_iron_mine").sanctioned(), "the Blood River's warden is a real fight");
        assertFalse(LORDS.all().get("black_wind_forest").sanctioned(), "a beast isn't a duel");
        assertEquals(1, LORDS.all().values().stream().filter(Lords.Lord::deathFight).count());
    }

    @Test
    void tollsFollowTheTierAndTheMenComeOftenerTheLongerYouStay() {
        assertEquals(Math.round(2 * Items.tierD(3)), Lords.toll(3));
        assertTrue(Lords.toll(4) > Lords.toll(2));
        int one = 0, sixty = 0;
        for (int i = 0; i < 2000; i++) {
            if (Lords.stoppedIn(1, new Rng(i))) one++;
            if (Lords.stoppedIn(60, new Rng(i + 50_000))) sixty++;
        }
        assertEquals(0.10, one / 2000.0, 0.03);
        assertTrue(sixty / 2000.0 > 0.95, "two months among the lord's men: they find you");
        assertFalse(Lords.stoppedIn(0, new Rng(1)));
    }

    @Test
    void aNewLifeStartsWithNoLordBeaten() {
        CharacterSheet sheet = new CharacterSheet();
        assertTrue(sheet.lordsDown.isEmpty(), "lords are per life: a new sheet has beaten none");
        assertTrue(sheet.payTolls);
        sheet.lordsDown.add("cloudrest_city");
        assertTrue(Lords.down(sheet, "cloudrest_city"));
        assertFalse(Lords.down(new CharacterSheet(), "cloudrest_city"));
    }

    @Test
    void aDiscoveredRegionGetsAWardenOrABeastFromTheSkeleton() {
        RegionCatalog.Region r = REGIONS.region("cloudrest_city");
        RegionCatalog.Region fake = new RegionCatalog.Region("found_vale", "Found Vale", 3, "some_sect", "", r.encounters(), r.fights(),
                r.gather(), 1, 1, java.util.List.of(20, 27), null);
        Lords.Lord warden = LORDS.of(fake, "Some Sect", "sword", false);
        assertEquals(Lords.Kind.WARDEN, warden.kind());
        assertTrue(warden.sanctioned());
        Lords.Lord beast = LORDS.of(fake, null, null, false);
        assertEquals(Lords.Kind.BEAST, beast.kind());
    }
}
