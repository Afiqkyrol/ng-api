package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.SceneVideos.Act;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clip prompt the player picked, and which scenes get the POV missionary LoRA. */
class StoryClipPromptTest {

    @Test
    void povMissionaryUsesTheLoraAuthorsWordingAndTheBreastSize() {
        String p = StoryVideoServiceImpl.povMissionaryPrompt("1girl, nude, large breasts, spread legs");
        assertTrue(p.contains("A man is thrusting his penis back and forth inside her vagina at the bottom of the screen."));
        assertTrue(p.contains("Movement is fast with bouncing breasts."));
        assertTrue(p.endsWith("Her breasts are large."));
        assertEquals("medium sized", StoryVideoServiceImpl.breastSize("1girl, nude"));
        assertEquals("small", StoryVideoServiceImpl.breastSize("small breasts"));
    }

    @Test
    void onlyAnExplicitPovMissionaryGetsThatLora() {
        assertEquals(Act.POV_MISSIONARY, StoryVideoServiceImpl.actOf("pov missionary", true));
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("other sex", true));
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf(null, true));
        assertEquals(Act.NO_SEX, StoryVideoServiceImpl.actOf("pov missionary", false));
    }

    /** Story 1, seq 181: a picture of three women became a chaotic clip. Only one person besides the player. */
    @Test
    void aClipNeedsAPictureOfOnePersonBesidesThePlayer() {
        assertEquals(3, StoryVideoServiceImpl.othersIn("masterpiece, 3girls, 1boy, faceless male, penis, sex, pov"
                + "\n\nNegative: lowres, 2girls"));
        assertEquals(1, StoryVideoServiceImpl.othersIn("masterpiece, 1girl, 1boy, faceless male, penis, sex, pov"));
        assertEquals(1, StoryVideoServiceImpl.othersIn("masterpiece, 1boy, male focus, pov, first-person view"));
        assertEquals(2, StoryVideoServiceImpl.othersIn("masterpiece, 1girl, 1boy, pov, sfw"));
        assertEquals(0, StoryVideoServiceImpl.othersIn("masterpiece, no humans, scenery"));
        assertEquals(0, StoryVideoServiceImpl.othersIn(null));
    }
}
