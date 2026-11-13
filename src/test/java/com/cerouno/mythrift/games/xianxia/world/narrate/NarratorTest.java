package com.cerouno.mythrift.games.xianxia.world.narrate;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The narrator's prompts (docs/games/xianxia/13-events-and-narrator.md). */
class NarratorTest {

    private static CharacterSheet sheet() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Han Li";
        sheet.levels.put(Realms.BODY, 6);
        sheet.levels.put("fist", 3);
        sheet.sect = "green_reed_sect";
        return sheet;
    }

    @Test
    void onlyScenesThatMatterAreNarrated() {
        assertTrue(Narrator.narratable("CHOICE", false));
        assertTrue(Narrator.narratable("BREAKTHROUGH", false));
        assertTrue(Narrator.narratable("DEATH", false));
        assertTrue(Narrator.narratable("FIGHT", true));
        assertFalse(Narrator.narratable("FIGHT", false), "normal fights keep their log");
        assertFalse(Narrator.narratable("MEDITATE", false));
        assertFalse(Narrator.narratable("EXPLORE", false));
    }

    @Test
    void uiHintsAndCheckNumbersStayOutOfThePrompt() {
        assertEquals("Climb (it worked). You get Spirit Grass (Mid).", Narrator.clean("Climb (Agility check, 45%: success). You get Spirit Grass (Mid)."));
        assertEquals("Bury him. You dig until dark. Karma +1.",
                Narrator.clean("Bury him. You dig until dark. Spend branch points on Fist Arts from your character panel. Karma +1."));
        assertEquals("Talk (it didn't work).", Narrator.clean("Talk (Dao Heart check, 30%: failure)."));
    }

    @Test
    void theCardsAndTheResultGoIn() {
        Npc mother = new Npc();
        mother.name = "Fang Wan";
        mother.kind = "mortal";
        mother.gender = "female";
        mother.facts.add("owes_you");
        String p = Narrator.prompt(sheet(), 400, "Stonebrook Valley", "Mortal farmland.", List.of(mother),
                List.of("You meditate."), "CHOICE", "A boy is lost on the ridge.", "Search (Divine Sense check, 60%: success). Karma +3.");
        assertTrue(p.contains("Han Li"));
        assertTrue(p.contains("Skin Tempering"));
        assertTrue(p.contains("Fist"));
        assertTrue(p.contains("Green Reed Sect"));
        assertTrue(p.contains("Fang Wan (mortal, female): owes you"));
        assertTrue(p.contains("A boy is lost on the ridge."));
        assertTrue(p.contains("Search (it worked)."));
        assertFalse(p.contains("60%"));
    }

    @Test
    void aChoiceThatStartsAFightStopsBeforeItAndAnAftermathDoesntReplayIt() {
        String before = Narrator.prompt(sheet(), 0, null, null, List.of(), List.of(), "CHOICE", "Wolves at the pen.", "Drive the wolves off.", true, null);
        assertTrue(before.contains("hasn't been fought yet"));
        assertFalse(before.contains("WHAT CAME OF IT"));
        String after = Narrator.prompt(sheet(), 0, null, null, List.of(), List.of(), "CHOICE", null, "The wolves take two sheep.", false, "ENEMY_WIN");
        assertTrue(after.contains("the player lost"));
        assertTrue(after.contains("Don't replay the fight"));
    }
}
