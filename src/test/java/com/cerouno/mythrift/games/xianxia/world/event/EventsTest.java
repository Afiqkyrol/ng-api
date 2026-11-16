package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The event runner and the tier 1 event files (docs/games/xianxia/13-events-and-narrator.md, 23-tier1-content.md). */
class EventsTest {

    private static final Content CONTENT = Content.load();
    private static final Bestiary BESTIARY = Bestiary.load(CONTENT);
    private static final EventCatalog CATALOG = EventCatalog.load(BESTIARY);
    private static final Names NAMES = Names.load();

    private static CharacterSheet sheet() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su Qing";
        sheet.origin = "village_orphan";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.WOOD, Element.WATER));
        sheet.levels.put(Realms.QI, 6);
        sheet.region = "stonebrook_valley";
        sheet.stones = 50;
        return sheet;
    }

    @Test
    void theTier1PackLoadsAndEveryRegionHasItsEvents() {
        assertTrue(CATALOG.events().size() >= 45, CATALOG.events().size() + " events");
        for (String region : List.of("stonebrook_valley", "riverbend_town", "misty_pine_hills", "old_iron_mine")) {
            long count = CATALOG.events().stream().filter(e -> e.regions().contains(region) && !e.followUp()).count();
            assertTrue(count >= 9, region + ": " + count);
        }
    }

    @Test
    void everyOutcomeOfEveryEventAppliesAndEveryFightOpens() {
        Rng rng = new Rng(1);
        for (EventDef def : CATALOG.events()) {
            for (EventDef.Choice choice : def.choices()) {
                for (EventDef.Outcome outcome : new EventDef.Outcome[]{choice.success(), choice.failure()}) {
                    if (outcome == null) continue;
                    CharacterSheet sheet = sheet();
                    WorldState state = new WorldState();
                    OpenEvent open = Events.open(def, sheet, state, sheet.region, 10, 1, NAMES, rng);
                    Events.Applied applied = Events.apply(outcome, def, open.roles, sheet, state, 10);
                    String text = Events.fill(def.summary(), def, open.roles, state);
                    assertFalse(text.contains("{"), def.id() + ": " + text);
                    if (applied.fight() != null) {
                        var t = BESTIARY.template(applied.fight().template());
                        int size = applied.fight().count() == null ? t.group().get(0) : applied.fight().count();
                        var fight = Encounters.openGroup(sheet, sheet.region, t, size, applied.fight().name(), applied.fight().elite(),
                                CONTENT, rng, 1, 10);
                        assertEquals(size, fight.enemies.size(), def.id());
                        for (EventDef.Outcome after : new EventDef.Outcome[]{applied.fight().win(), applied.fight().lose(), applied.fight().flee()}) {
                            if (after != null) Events.apply(after, def, open.roles, sheet, state, 10);
                        }
                    }
                }
            }
        }
    }

    @Test
    void conditionsAndRequirementsGateEventsAndChoices() {
        CharacterSheet sheet = sheet();
        WorldState state = new WorldState();
        List<String> fit = Events.eligible(CATALOG, sheet, state, "stonebrook_valley", 1, 0).stream().map(EventDef::id).toList();
        assertTrue(fit.contains("sb.lost_child"));
        assertFalse(fit.contains("sb.bandit_fort"), "the fort needs to be found first");
        assertFalse(fit.contains("rb.drowning_child"), "another region's event");
        assertFalse(fit.contains("sb.hunters_test.again"), "follow-ups never come from exploring");

        sheet.counters.put("sb.bandits", 2);
        assertTrue(Events.eligible(CATALOG, sheet, state, "stonebrook_valley", 1, 0).stream().anyMatch(e -> e.id().equals("sb.bandit_fort")));
        state.flags.put("sb.fort_fallen", true);
        assertTrue(Events.eligible(CATALOG, sheet, state, "stonebrook_valley", 1, 0).stream().noneMatch(e -> e.id().equals("sb.bandit_fort")));

        EventDef cliff = CATALOG.event("sb.cliff_herb");
        assertTrue(Events.offered(cliff, sheet, state).stream().anyMatch(c -> c.id().equals("qi")), "Qi Lv 6 can pluck it");
        sheet.levels.put(Realms.QI, 4);
        assertFalse(Events.offered(cliff, sheet, state).stream().anyMatch(c -> c.id().equals("qi")), "plucking needs Qi Lv 5");
    }

    @Test
    void anEventSeenIsNotSeenAgainUnlessRepeatable() {
        CharacterSheet sheet = sheet();
        WorldState state = new WorldState();
        Events.open(CATALOG.event("sb.lost_child"), sheet, state, "stonebrook_valley", 5, 1, NAMES, new Rng(2));
        Events.open(CATALOG.event("sb.bridge_toll"), sheet, state, "stonebrook_valley", 5, 1, NAMES, new Rng(2));
        List<String> later = Events.eligible(CATALOG, sheet, state, "stonebrook_valley", 1, 30).stream().map(EventDef::id).toList();
        assertFalse(later.contains("sb.lost_child"));
        assertFalse(later.contains("sb.bridge_toll"), "repeatable, but still cooling down");
        assertTrue(Events.eligible(CATALOG, sheet, state, "stonebrook_valley", 1, 60).stream().anyMatch(e -> e.id().equals("sb.bridge_toll")));
    }

    @Test
    void npcsRememberWhatYouDidAndFixedNpcsAreTheSamePerson() {
        CharacterSheet sheet = sheet();
        WorldState state = new WorldState();
        EventDef pen = CATALOG.event("sb.lost_child");
        OpenEvent open = Events.open(pen, sheet, state, "stonebrook_valley", 1, 1, NAMES, new Rng(3));
        Events.apply(pen.choices().getFirst().success(), pen, open.roles, sheet, state, 1);
        Npc mother = Events.npc(state, open.roles.get("mother"));
        assertTrue(mother.facts.contains("owes_you"));
        assertEquals(3, sheet.karma);
        assertEquals("female", mother.gender);
        assertTrue(mother.name.matches("[A-Z][a-z]+ [A-Z][a-z]+"), mother.name);

        EventDef test = CATALOG.event("sb.hunters_test");
        int bai1 = Events.open(test, sheet, state, "stonebrook_valley", 2, 1, NAMES, new Rng(4)).roles.get("bai");
        EventDef again = CATALOG.event("sb.hunters_test.again");
        int bai2 = Events.open(again, sheet, state, "stonebrook_valley", 30, 1, NAMES, new Rng(5)).roles.get("bai");
        assertEquals(bai1, bai2);
        assertEquals("Hunter Bai", Events.npc(state, bai1).name);
    }

    @Test
    void followUpsComeBackLaterWithTheSameNpcs() {
        CharacterSheet sheet = sheet();
        WorldState state = new WorldState();
        EventDef ditch = CATALOG.event("sb.wounded_cultivator");
        OpenEvent open = Events.open(ditch, sheet, state, "stonebrook_valley", 100, 1, NAMES, new Rng(6));
        Events.apply(ditch.choices().getFirst().success(), ditch, open.roles, sheet, state, 100);
        assertEquals(1, sheet.followUps.size());
        CharacterSheet.FollowUp f = sheet.followUps.getFirst();
        assertTrue(f.day() >= 131 && f.day() <= 191, "30–90 days after the night it took: " + f.day());
        assertNull(Events.dueFollowUp(sheet, 120));
        assertEquals("sb.wounded_cultivator.repay", Events.dueFollowUp(sheet, 200).event());
        assertEquals(open.roles.get("rogue"), f.roles().get("rogue"));
    }

    @Test
    void outcomesChangeTheSheet() {
        CharacterSheet sheet = sheet();
        WorldState state = new WorldState();
        EventDef def = CATALOG.event("sb.cliff_herb");
        Events.apply(new EventDef.Outcome(null, 5.0, 2.0, Map.of("spirit_grass@MID", 1), "light", -2, 3,
                List.of("a.flag", "world:b.flag"), null, Map.of("n", 1), null, Map.of("green_reed_sect", 4), Map.of(Attribute.DAO_HEART, 1),
                "green_reed_sect", null, null, null, Map.of("fist", 1), Map.of(Attribute.PHYSIQUE, 3), "riverbend_town", null), def, Map.of(), sheet, state, 0);
        assertTrue(sheet.progressOf(Realms.QI) > 0);
        assertEquals(50 + Events.stones(sheet, 2.0), sheet.stones);
        assertEquals(1, sheet.itemCount("spirit_grass@MID"));
        assertEquals(Injury.LIGHT, sheet.injury);
        assertEquals(-2, sheet.karma);
        assertTrue(sheet.flags.contains("a.flag"));
        assertTrue(state.flags.get("b.flag"));
        assertEquals(4, sheet.standing.get("green_reed_sect"));
        assertEquals(1, sheet.bonusStats.get(Attribute.DAO_HEART));
        assertEquals("green_reed_sect", sheet.sect);
        assertEquals(1, sheet.manuals.get("fist"));
        assertEquals(Map.of(Attribute.PHYSIQUE, 3), sheet.focus);
        assertEquals("riverbend_town", sheet.region);
    }

    @Test
    void checksFollowTheShareFormula() {
        // v0.5: the share of every attribute but Vitality, with Dao Heart (Fortune and Vitality don't count)
        java.util.Map<Attribute, Integer> evenMap = new java.util.EnumMap<>(Attribute.class);
        for (Attribute a : Attribute.values()) evenMap.put(a, 10);
        Stats even = new Stats(evenMap);
        assertEquals(70, even.checkTotal(), 1e-9);
        assertEquals(44, Events.chance(even, new EventDef.Check(Attribute.DIVINE_SENSE, 0.20)));
        java.util.Map<Attribute, Integer> sharpMap = new java.util.EnumMap<>(Attribute.class);
        for (Attribute a : Attribute.values()) sharpMap.put(a, 5);
        sharpMap.put(Attribute.DIVINE_SENSE, 60);
        sharpMap.put(Attribute.VITALITY, 500);
        Stats sharp = new Stats(sharpMap);
        assertEquals(95, Events.chance(sharp, new EventDef.Check(Attribute.DIVINE_SENSE, 0.20)));
        assertEquals(5, Events.chance(sharp, new EventDef.Check(Attribute.PHYSIQUE, 0.60)));
    }
}
