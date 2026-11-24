package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Her Only Disciple (2026-11-24): a story's choices and world brief are read from its content, as data. */
class StoryGeneratedWorldTest {

    private static final String CONTENT = """
            {"title": "Her Only Disciple", "aiOnly": true, "model": "gemini-3-flash-preview",
             "generate": "Build the sect and its people.",
             "choices": [{"title": "Time Stop", "description": "Stop time.", "text": "He has a Time root."},
                         {"title": "", "description": "skipped"},
                         {"title": "Devourer", "description": "Take what you defeat.", "text": "He has a Void root."}]}""";

    @Test
    void extrasComeFromTheContent() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf(CONTENT);
        assertTrue(x.aiOnly());
        assertEquals("gemini-3-flash-preview", x.model());
        assertTrue(x.generates());
        assertEquals(2, x.choices().size());
        assertEquals("Devourer", x.choices().get(1).title());
        assertEquals("He has a Void root.", x.choices().get(1).text());
    }

    @Test
    void aStoryWithoutThemHasNone() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf("{\"title\": \"Old\"}");
        assertFalse(x.aiOnly());
        assertNull(x.model());
        assertFalse(x.generates());
        assertTrue(x.choices().isEmpty());
        assertFalse(StoryPresetStore.extrasOf("not json").generates());
    }

    @Test
    void aChoiceIsRequiredOnlyWhereOffered() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf(CONTENT);
        assertEquals("Time Stop", StoryServiceImpl.chosenOf(x, 0).title());
        assertThrows(BusinessException.class, () -> StoryServiceImpl.chosenOf(x, null));
        assertThrows(BusinessException.class, () -> StoryServiceImpl.chosenOf(x, 2));
        assertNull(StoryServiceImpl.chosenOf(StoryPresetStore.Extras.NONE, 3));
    }

    @Test
    void editingInTheWriterKeepsTheExtras() {
        String kept = StoryWriterServiceImpl.keepExtras(CONTENT, "{\"title\": \"Her Only Disciple, edited\"}");
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf(kept);
        assertTrue(x.generates());
        assertEquals(2, x.choices().size());
        assertTrue(kept.contains("edited"));
        assertEquals("{\"title\": \"New\"}", StoryWriterServiceImpl.keepExtras(null, "{\"title\": \"New\"}"));
    }

    @Test
    void aThirdPersonStorySwapsTheNarratorsVoice() {
        String third = com.cerouno.mythrift.games.ng.engine.StoryPrompts.narrator(true);
        assertTrue(third.contains("third person and the past tense"), "the second-person rule wasn't found to replace");
        assertFalse(third.contains("in second person"));
        assertEquals(com.cerouno.mythrift.games.ng.engine.StoryPrompts.NARRATOR, com.cerouno.mythrift.games.ng.engine.StoryPrompts.narrator(false));
        assertTrue(StoryPresetStore.extrasOf("{\"narration\": \"third\"}").thirdPerson());
        assertFalse(StoryPresetStore.extrasOf(CONTENT).thirdPerson());
    }

    @Test
    void theChosenTextKeepsThePresetsOwnHeading() {
        assertEquals("THE HERO'S GIFT", StoryPresetStore.extrasOf(CONTENT).choiceHeading());
        assertEquals("THE SUMMONERS", StoryPresetStore.extrasOf("{\"choiceHeading\": \"THE SUMMONERS\"}").choiceHeading());
        assertEquals("THE HERO'S GIFT", StoryPresetStore.Extras.NONE.choiceHeading());
    }

    @Test
    void eachWorldGetsDifferentInspirationWords() {
        java.util.List<String> a = StoryServiceImpl.inspiration(new java.util.Random(1), 6);
        java.util.List<String> b = StoryServiceImpl.inspiration(new java.util.Random(2), 6);
        assertEquals(6, a.size());
        assertEquals(6, new java.util.HashSet<>(a).size());
        assertFalse(a.equals(b));
        assertTrue(StoryServiceImpl.INSPIRATION.containsAll(a));
    }

    @Test
    void aCutReplyEndsAtItsLastWholeParagraph() {
        String cut = "First paragraph, long enough to matter here.\n\nSecond paragraph, also complete.\n\nThird one stops mid-sen";
        assertEquals("First paragraph, long enough to matter here.\n\nSecond paragraph, also complete.", StoryServiceImpl.toLastParagraph(cut));
        String early = "Short.\n\nA very long paragraph that goes on and on and on and on and on and on and is cut mid-sen";
        assertEquals(early, StoryServiceImpl.toLastParagraph(early));
        assertTrue(StoryServiceImpl.lengthNote("Su Qing", "1x").contains("250 to 450 words"));
        assertTrue(StoryServiceImpl.lengthNote("Su Qing", "1.5x").contains("375 to 675 words"));
    }
}
