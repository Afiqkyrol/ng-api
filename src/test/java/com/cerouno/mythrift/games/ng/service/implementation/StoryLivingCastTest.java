package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.AwayBeat;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.PersonLife;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StoryCastPerson;
import com.cerouno.mythrift.games.ng.entity.DtStory;
import com.cerouno.mythrift.games.ng.entity.DtStoryLook;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.Prompts;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OOC v2 people (the player, 2026-11-27): her face in a picture follows her manner and mood; who someone is changes only
 * with the event behind it; close people live on while away from the scene.
 */
class StoryLivingCastTest {

    // ----- Faces from manner and mood -----

    @Test
    void herFaceStyleComesAfterTheHeatLevel() {
        Prompts calm = new Prompts(StoryPictureServiceImpl.QUALITY + ", 1girl, nsfw, light smile, pink hair", "x", true, true);
        String shy = StoryPictureServiceImpl.withHeat(calm, "moaning", "shy", false).positive();
        assertTrue(shy.indexOf("(moaning:1.3)") < shy.indexOf("(embarrassed:1.1)"), shy);
        assertTrue(shy.contains("looking away"), shy);
        String bold = StoryPictureServiceImpl.withHeat(calm, "aroused", "bold", false).positive();
        assertTrue(bold.contains("(seductive:1.1)") && !bold.contains("embarrassed"), bold);
        assertEquals(StoryPictureServiceImpl.withHeat(calm, "moaning", false).positive(),
                StoryPictureServiceImpl.withHeat(calm, "moaning", null, false).positive(), "no style, no change");
        assertEquals("dominant", StoryPictureServiceImpl.faceOf(" Dominant "));
        assertNull(StoryPictureServiceImpl.faceOf("angry"));
    }

    @Test
    void theMenuWriterReadsHerMannerAndMood() {
        DtStory story = new DtStory();
        story.setAvatarName("Ren");
        DtStoryLook look = new DtStoryLook();
        look.setName("Aoi");
        look.setAdult(true);
        look.setBody("long black hair");
        assertEquals("manner quiet and bookish; mood now nervous", StoryPictureServiceImpl.nature("quiet and bookish", "nervous"));
        assertNull(StoryPictureServiceImpl.nature(" ", null));
        String brief = StoryPictureServiceImpl.brief(story, List.of(look), "", null, "x", "w",
                Map.of("Aoi", StoryPictureServiceImpl.nature("quiet and bookish", "nervous")));
        assertTrue(brief.contains("- Aoi: body long black hair; outfit now (not set); manner quiet and bookish; mood now nervous"), brief);
    }

    // ----- Changes with a cause -----

    private static StoryCast.Card mei() {
        StoryCast.Card c = new StoryCast.Card();
        c.id = 7L;
        c.name = "Mei";
        c.nameKnown = true;
        c.personality = "guarded, sharp-tongued";
        c.likes = new ArrayList<>(List.of("tea"));
        c.dislikes = new ArrayList<>(List.of("Ren"));
        c.status = "alive";
        return c;
    }

    private static StoryCastPerson seen(String card, String feeling, PersonLife life, String nature, String why) {
        return new StoryCastPerson(card, null, null, false, null, null, null, null, null, null, feeling, null, null, null,
                List.of(), List.of(), null, life, null, null, nature, why);
    }

    @Test
    void aTurnedLikeNeedsTheEventBehindIt() {
        StoryCast.Card c = mei();
        StoryCast.applyLife(c, new PersonLife(null, null, null, null, null, null, List.of("Ren", "rain"), null, null), false, 10);
        assertEquals(List.of("tea", "rain"), c.likes, "rain is newly shown, Ren would turn a dislike around with no cause");
        assertEquals(List.of("Ren"), c.dislikes);
        assertTrue(c.changes.isEmpty());
        StoryCast.applyLife(c, new PersonLife(null, null, null, null, null, null, List.of("Ren"), null, "he carried her home in the storm"), false, 12);
        assertTrue(c.likes.contains("Ren") && c.dislikes.isEmpty());
        assertEquals(1, c.changes.size());
        assertEquals("now likes Ren (disliked before)", c.changes.get(0).what);
        assertEquals("he carried her home in the storm", c.changes.get(0).why);
        assertEquals(12, c.changes.get(0).seq);
        assertTrue(StoryCast.hereCard(c, List.of(c), "Ren").contains("lately changed: now likes Ren (disliked before), because he carried her home in the storm"));
    }

    @Test
    void herMannerChangesOnlyForSomethingBig() {
        List<StoryCast.Card> cards = new ArrayList<>(List.of(mei()));
        StoryCast.applyPeople(1L, cards, List.of(seen("7", "warmer", null, "soft and open", null)), 20, true);
        assertEquals("guarded, sharp-tongued", cards.get(0).personality, "no event, no change");
        StoryCast.applyPeople(1L, cards, List.of(seen("7", "trusts him", null, "soft and open with Ren, still sharp with others",
                "Ren kept her secret from the whole class")), 22, true);
        StoryCast.Card c = cards.get(0);
        assertEquals("soft and open with Ren, still sharp with others", c.personality);
        assertEquals("manner was: guarded, sharp-tongued", c.changes.get(0).what);
        assertEquals("Ren kept her secret from the whole class", c.changes.get(0).why);
    }

    // ----- Off-screen life -----

    private static StoryCast.Card close(long id, String name, int lastSeq, int scenes) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        c.status = "alive";
        c.feeling = "fond of Ren since the festival";
        c.lastSeq = lastSeq;
        c.scenes = scenes;
        return c;
    }

    @Test
    void onlyClosePeopleAwayAWhileAreOffered() {
        StoryCast.Card aoi = close(1, "Aoi", 10, 5);
        StoryCast.Card yui = close(2, "Yui", 28, 3);
        StoryCast.Card stranger = close(3, "Clerk", 4, 1);
        stranger.feeling = null;
        StoryCast.Card gone = close(4, "Old Ito", 2, 9);
        gone.status = StoryCast.DEAD;
        List<StoryCast.Card> cards = List.of(aoi, yui, stranger, gone);
        assertEquals(List.of(aoi), StoryCast.awayCandidates(cards, 30), "Yui was here two messages ago; no feeling, no beat; the dead stay");
        String list = StoryCast.awayList(cards, 30);
        assertTrue(list.contains("- 1: Aoi") && list.contains("feels fond of Ren") && list.contains("last with him 10 exchanges ago"), list);
        assertNull(StoryCast.awayList(List.of(yui), 30));
    }

    @Test
    void aBeatIsTakenOnlyForSomeoneOfferedAndReachesTheNarratorUntilShesBack() {
        StoryCast.Card aoi = close(1, "Aoi", 10, 5);
        StoryCast.Card yui = close(2, "Yui", 28, 3);
        List<StoryCast.Card> cards = new ArrayList<>(List.of(aoi, yui));
        StoryCast.applyAway(1L, cards, List.of(new AwayBeat("1", "texted him a photo of the cat outside her dorm"),
                new AwayBeat("2", "left cookies at his door")), 30);
        assertEquals("texted him a photo of the cat outside her dorm", aoi.offscreen);
        assertNull(yui.offscreen, "Yui wasn't offered");
        String note = StoryCast.awayNote(cards, 31);
        assertTrue(note.startsWith("Away from the scene, Aoi: texted him a photo") && note.contains("never into an intimate"), note);
        assertNull(StoryCast.awayNote(cards, 30 + StoryCast.AWAY_LASTS_SEQ + 1), "an old beat lapses");
        assertTrue(StoryCast.awayCandidates(cards, 32).isEmpty(), "one beat at a time");
        // She comes into the scene: the beat has reached it
        StoryCast.applyPeople(1L, cards, List.of(seen("1", "fond of Ren", null, null, null)), 34, true);
        assertNull(aoi.offscreen);
        assertNull(StoryCast.awayNote(cards, 35));
    }
}
