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
        assertTrue(p.contains("Movement is steady with bouncing breasts."), "fast motion is where Wan breaks apart");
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

    /** Story 56, clip 7: the missionary LoRA forced onto a close-up turned the clip into a different picture halfway. */
    @Test
    void theMissionaryLoraGoesOnlyOnAPictureAlreadyInThatPose() {
        String missionary = "1girl, 1boy, nude, sex, missionary, vaginal, lying on back, spread legs, pov crotch\n\nNegative: cowgirl position";
        assertEquals(Act.POV_MISSIONARY, StoryVideoServiceImpl.actOf("pov missionary", true, missionary));
        String closeUp = "1girl, 1boy, nude, sex, leaning forward, hands on another's shoulders, close-up, pov crotch";
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("pov missionary", true, closeUp));
        String riding = "1girl, 1boy, sex, cowgirl position, missionary, spread legs";
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("pov missionary", true, riding));
        assertTrue(StoryVideoServiceImpl.NEGATIVE.contains("zoom in"));
        assertTrue(StoryVideoServiceImpl.STILL_CAMERA.contains("no zoom"));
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
