package com.cerouno.mythrift.games.xianxia.world.sect;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.OpenFight;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Sect ranks, missions and the treasury (docs/games/xianxia/11-sects-and-factions.md, 27-sect-missions.md). */
class SectsTest {

    private static final Content CONTENT = Content.load();
    private static final Items ITEMS = new Items(ItemCatalog.load(), CONTENT);
    private static final Sects SECTS = Sects.load(ITEMS);
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);

    private static CharacterSheet disciple() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Lin";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.WOOD, Element.WATER, Element.EARTH));
        sheet.levels.put(Realms.QI, 8);
        sheet.region = "riverbend_town";
        Sects.join(sheet, "green_reed_sect", Sects.Rank.OUTER);
        return sheet;
    }

    @Test
    void huntsCountKillsOfTheirTemplateInTheirRegion() {
        CharacterSheet sheet = disciple();
        SECTS.take(sheet, "gr.crabs", 0);
        OpenFight crabs = Encounters.openGroup(sheet, "riverbend_town", BESTIARY.template("river_crab"), 2, null, false, CONTENT, new Rng(1), 1, 0);
        assertTrue(SECTS.onFightWon(sheet, crabs, 5).isEmpty());
        assertEquals(2, sheet.missions.getFirst().progress());
        OpenFight elsewhere = Encounters.openGroup(sheet, "stonebrook_valley", BESTIARY.template("river_crab"), 2, null, false, CONTENT, new Rng(1), 1, 0);
        SECTS.onFightWon(sheet, elsewhere, 6);
        assertEquals(2, sheet.missions.getFirst().progress(), "only crabs under the sect's pier count");
        List<String> done = SECTS.onFightWon(sheet, crabs, 7);
        assertEquals(1, done.size());
        assertTrue(sheet.missions.isEmpty());
        assertEquals(15, sheet.contribution);
        assertEquals(15, sheet.contributionEarned);
        assertEquals(1, sheet.standing.get("green_reed_sect"));
        assertNotNull(SECTS.takeProblem(sheet, SECTS.mission("green_reed_sect", "gr.crabs"), 10), "back on the board after 30 days");
        assertNull(SECTS.takeProblem(sheet, SECTS.mission("green_reed_sect", "gr.crabs"), 40));
    }

    @Test
    void gatherDeliverAndGuardMissions() {
        CharacterSheet sheet = disciple();
        SECTS.take(sheet, "gr.reed_roots", 0);
        SECTS.take(sheet, "gr.letter", 0);
        assertThrows(IllegalStateException.class, () -> SECTS.take(sheet, "gr.night_watch", 0), "two at a time");
        sheet.addItem("river_reed_root@LOW", 3);
        sheet.addItem("river_reed_root@MID", 3);
        assertThrows(IllegalStateException.class, () -> SECTS.handIn(sheet, "gr.letter", 1));
        SECTS.handIn(sheet, "gr.reed_roots", 1);
        assertEquals(0, sheet.itemCount("river_reed_root@LOW"), "the lowest grades go first");
        assertEquals(1, sheet.itemCount("river_reed_root@MID"));
        assertTrue(SECTS.onArrive(sheet, "stonebrook_valley", 2).isEmpty());
        assertEquals(1, SECTS.onArrive(sheet, "misty_pine_hills", 3).size());
        assertEquals(30, sheet.contribution);
        assertTrue(sheet.stones > 0, "the letter pays stones too");

        sheet.region = "riverbend_town";
        SECTS.take(sheet, "gr.night_watch", 4);
        Sects.Guarded guarded = SECTS.guard(sheet, "gr.night_watch", 4);
        assertEquals(30, guarded.days());
        assertEquals(40, sheet.contribution);
    }

    @Test
    void lateMissionsFail() {
        CharacterSheet sheet = disciple();
        sheet.contribution = 30;
        SECTS.take(sheet, "gr.letter", 0);
        assertTrue(SECTS.expire(sheet, 15).isEmpty());
        assertEquals(1, SECTS.expire(sheet, 16).size());
        assertTrue(sheet.missions.isEmpty());
        assertEquals(23, sheet.contribution, "half of the 15 reward lost");
        assertEquals(-2, sheet.standing.get("green_reed_sect"));
    }

    @Test
    void theTreasuryGivesTheFirstVolumeFreeAndLocksByRank() {
        CharacterSheet sheet = disciple();
        List<Sects.Offer> shelf = SECTS.treasury(sheet);
        Sects.Offer fist1 = shelf.stream().filter(o -> o.key().equals("manual:fist:1")).findFirst().orElseThrow();
        assertEquals(0, fist1.price());
        SECTS.buy(sheet, "manual:fist:1");
        assertEquals(1, sheet.manuals.get("fist"));
        Sects.Offer fist2 = SECTS.treasury(sheet).stream().filter(o -> o.key().equals("manual:fist:2")).findFirst().orElseThrow();
        assertEquals(200, fist2.price());
        assertNull(fist2.locked(), "an outer disciple can buy volume 2");
        assertThrows(IllegalStateException.class, () -> SECTS.buy(sheet, "manual:fist:2"), "not enough contribution");
        Sects.Offer pill = SECTS.treasury(sheet).stream().filter(o -> o.key().equals("foundation_pill@MID")).findFirst().orElseThrow();
        assertEquals(40, pill.price(), "27-sect-missions.md: a tier 1 breakthrough item (Mid) is 40");
        sheet.contribution = 40;
        SECTS.buy(sheet, "foundation_pill@MID");
        assertEquals(1, sheet.itemCount("foundation_pill@MID"));
        assertEquals(0, sheet.contribution);
    }

    @Test
    void ranksNeedTheirRealmAndContributionEarned() {
        CharacterSheet sheet = disciple();
        assertNotNull(SECTS.promotionProblem(sheet));
        sheet.contributionEarned = 600;
        assertTrue(SECTS.promotionProblem(sheet).contains("realm 2"));
        sheet.levels.put(Realms.QI, 11);
        assertEquals(Sects.Rank.INNER, SECTS.promote(sheet));
        CharacterSheet servant = disciple();
        servant.sectRank = Sects.Rank.SERVANT.name();
        servant.contributionEarned = 100;
        assertEquals(Sects.Rank.OUTER, SECTS.promote(servant));
    }
    @Test
    void everySectHasHallMissionsForEachTierThatHuntWhatTheRegionHolds() {
        var regions = com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.load(BESTIARY);
        Sects halls = SECTS.withHalls(regions);
        for (Sects.Sect sect : halls.all()) {
            for (int tier = 1; tier <= 6; tier++) {
                final int t = tier;
                Sects.Mission hunt = sect.missions().stream().filter(m -> m.hall() && m.tier() == t && m.type() == Sects.MissionType.HUNT)
                        .findFirst().orElse(null);
                assertNotNull(hunt, sect.id() + " has a tier " + tier + " hall hunt");
                var region = regions.region(hunt.region());
                assertEquals(tier, region.tier());
                assertTrue(region.fights().stream().anyMatch(f -> f.template().equals(hunt.template())), "it hunts what " + region.id() + " holds");
                assertEquals(30 * tier, hunt.reward());
            }
        }
        assertEquals(halls.sect("green_reed_sect").missions().size(), halls.withHalls(regions).sect("green_reed_sect").missions().size(),
                "adding halls twice adds nothing");
    }

    @Test
    void theStipendIsPaidWeeklyByRankAtTheSectAndBanksFourWeeksAway() {
        CharacterSheet sheet = disciple();
        String home = SECTS.sect("green_reed_sect").region();
        sheet.region = home;
        assertNull(SECTS.stipend(sheet, 10, true), "joining starts the count");
        assertEquals(17, sheet.stipendDay);
        assertNull(SECTS.stipend(sheet, 16, true));
        double perWeek = 0.25 * Encounters.stonesPerDay(Encounters.playerLevel(sheet));
        Sects.Stipend week = SECTS.stipend(sheet, 17, true);
        assertEquals(1, week.weeks());
        assertEquals(Math.max(1, Math.round(perWeek)), week.stones());

        // A year in the cave: every week is paid
        Sects.Stipend year = SECTS.stipend(sheet, 17 + 52 * 7, true);
        assertEquals(52, year.weeks());

        // Away for ten weeks: nothing until back, then four
        sheet.region = "stonebrook_valley";
        int from = sheet.stipendDay;
        assertNull(SECTS.stipend(sheet, from + 70, false));
        sheet.region = home;
        assertEquals(4, SECTS.stipend(sheet, from + 70, false).weeks());

        // A core disciple is paid twelve times an outer one
        sheet.sectRank = Sects.Rank.CORE.name();
        Sects.Stipend core = SECTS.stipend(sheet, sheet.stipendDay, true);
        assertEquals(Math.round(3 * Encounters.stonesPerDay(Encounters.playerLevel(sheet))), core.stones());
    }
}
