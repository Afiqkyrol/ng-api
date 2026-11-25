package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.SceneVideos.Act;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    /** H3's pose trigger words (2026-11-26): only when Gemini names the pose and the picture's tags show it alone. */
    @Test
    void aPoseNeedsGeminiAndThePicturesOwnTagsToAgree() {
        String cowgirl = "1girl, 1boy, nude, sex, cowgirl position, straddling, pov, hands on own thighs";
        assertEquals(Act.COWGIRL, StoryVideoServiceImpl.actOf("cowgirl", true, cowgirl));
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("doggy style", true, cowgirl));
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("cowgirl", true, "1girl, 1boy, sex, reverse cowgirl position"));
        assertEquals(Act.DOGGY, StoryVideoServiceImpl.actOf("doggy style", true, "1girl, 1boy, sex, doggystyle, all fours"));
        assertEquals(Act.ORAL, StoryVideoServiceImpl.actOf("oral", true, "1girl, 1boy, fellatio, pov, kneeling"));
        assertEquals(Act.OTHER_SEX, StoryVideoServiceImpl.actOf("oral", true, "1girl, 1boy, fellatio, cowgirl position"),
                "two poses in the tags: no trigger");
        assertEquals(Act.NO_SEX, StoryVideoServiceImpl.actOf("cowgirl", false, cowgirl));
    }

    @Test
    void h3ClipsKeepTheTestedPaceAndWanKeepsTheLoraAuthorsWording() {
        String h3 = StoryVideoServiceImpl.promptOf("She rides him.", Act.COWGIRL, "1girl, cowgirl position", false);
        assertEquals("She rides him." + StoryVideoServiceImpl.STEADY_PACE + StoryVideoServiceImpl.GENTLE_SWAY
                + StoryVideoServiceImpl.STILL_CAMERA, h3);
        assertTrue(h3.contains("never speeding up"));
        assertFalse(StoryVideoServiceImpl.promptOf("She sucks.", Act.ORAL, "", false).contains("breasts"));
        assertEquals("She smiles." + StoryVideoServiceImpl.STILL_CAMERA,
                StoryVideoServiceImpl.promptOf("She smiles.", Act.NO_SEX, "", false));
        assertTrue(StoryVideoServiceImpl.promptOf("x", Act.POV_MISSIONARY, "large breasts", true).startsWith("A woman lies on her back"));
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
