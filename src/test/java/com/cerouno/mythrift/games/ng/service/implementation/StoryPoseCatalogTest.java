package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.Prompts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The tested explicit positions (the player, 2026-11-26) replace the menu writer's own pose tags. */
class StoryPoseCatalogTest {

    private static final StoryPoseCatalog CATALOG = new StoryPoseCatalog();

    private static Prompts explicit(String action) {
        return new Prompts(StoryPictureServiceImpl.QUALITY + ", 1girl, 1boy, faceless male, hetero, penis, sex, adult, nsfw, mature, "
                + "mature male, adult male, broad shoulders, nude, " + action + ", young woman, pink hair, bedroom, night, close-up",
                "lowres", true, true);
    }

    @Test
    void theCatalogLoadsEveryTestedPositionButTheFailedVariants() {
        assertEquals(19, CATALOG.poses().size());
        assertNull(CATALOG.pose("prone").variants().get("pinned"), "wrists pinned failed in the test");
        assertNull(CATALOG.pose("after").variants().get("chest"), "lying on his chest failed in the test");
        assertTrue(CATALOG.pose("standF2F").variants().get("breasts").pov());
        assertTrue(CATALOG.menuList().contains("- doggy: Doggystyle, on all fours (holds: base, hips, hair"));
    }

    @Test
    void aPositionReplacesTheWritersPoseAndHidesTheFaceWhereThatWorked() {
        StoryPoseCatalog.Pose doggy = CATALOG.pose("doggy");
        Prompts p = StoryPictureServiceImpl.withCatalogPose(explicit("missionary, lying on back, legs up, blush"), doggy,
                doggy.variant("hair"), 0, CATALOG.positionWords());
        assertTrue(p.positive().contains("(doggystyle:1.2), sex from behind, (on all fours:1.3), on bed, hair pull"), p.positive());
        assertTrue(p.positive().contains("from side, full body") && p.positive().contains("(head out of frame:1.3)"));
        assertFalse(p.positive().contains("missionary") || p.positive().contains("lying on back") || p.positive().contains("close-up"));
        assertTrue(p.positive().contains("blush") && p.positive().contains("pink hair"), "her expression and look stay");
        assertTrue(p.negative().contains("male face") && p.negative().contains("first-person view"));
        assertTrue(StoryPictureServiceImpl.withCatalogPose(explicit("x"), doggy, doggy.variant("base"), 1, CATALOG.positionWords())
                .positive().contains("from above"), "the next picture takes the next view");
    }

    @Test
    void anUnknownHoldTakesTheBaseAndPovIsSeenThroughHisEyes() {
        StoryPoseCatalog.Pose stand = CATALOG.pose("standF2F");
        Prompts p = StoryPictureServiceImpl.withCatalogPose(explicit("standing sex, leg lift"), stand, stand.variant("breasts"), 0,
                CATALOG.positionWords());
        assertTrue(p.positive().contains("(pov:1.2), first-person view, pov hands"), p.positive());
        assertFalse(p.positive().contains("faceless male") || p.positive().contains("leg lift"));
        assertFalse(p.negative().contains("first-person view"));
        assertEquals("base", CATALOG.pose("doggy").variant("nonsense").id());
    }

    @Test
    void thePlayerIsAlwaysInACatalogPosition() {
        StoryPoseCatalog.Pose p = CATALOG.pose("paizuri");
        Prompts alone = new Prompts(StoryPictureServiceImpl.QUALITY + ", vlvt, 1girl, adult, nsfw, mature, nude, paizuri, pink hair", "x", true, true);
        String out = StoryPictureServiceImpl.withCatalogPose(alone, p, p.variant("lick"), 0, CATALOG.positionWords()).positive();
        assertTrue(out.contains("1girl, 1boy, faceless male, hetero, mature male"), out);
    }

    /** The player, 2026-11-27: explicit faces were too bland. */
    @Test
    void anExplicitFaceTakesItsHeatLevelInPlaceOfTheWritersCalmFace() {
        Prompts calm = new Prompts(StoryPictureServiceImpl.QUALITY + ", 1girl, nsfw, eyes closed, parted lips, light smile, pink hair", "x", true, true);
        Prompts moan = StoryPictureServiceImpl.withHeat(calm, "moaning", false);
        assertTrue(moan.positive().startsWith(StoryPictureServiceImpl.QUALITY + ", (moaning:1.3), open mouth"), moan.positive());
        assertFalse(moan.positive().contains("parted lips") || moan.positive().contains("light smile") || moan.positive().contains("eyes closed"));
        assertTrue(moan.negative().contains("spoken heart"), "hearts only at ecstasy on the anime base");
        assertFalse(StoryPictureServiceImpl.withHeat(calm, "ecstasy", false).negative().contains("spoken heart"));
        Prompts real = StoryPictureServiceImpl.withHeat(calm, "ecstasy", true);
        assertFalse(real.positive().contains("heart-shaped pupils"));
        assertTrue(real.negative().contains("motion lines"));
        assertEquals("aroused", StoryPictureServiceImpl.heatOf(null, CATALOG.pose("foreplay")));
        assertEquals("moaning", StoryPictureServiceImpl.heatOf("nonsense", CATALOG.pose("doggy")));
        assertEquals("ecstasy", StoryPictureServiceImpl.heatOf("Ecstasy", null));
    }

    @Test
    void oralPositionsDropTheWritersSexTags() {
        StoryPoseCatalog.Pose f = CATALOG.pose("fellatio");
        Prompts p = StoryPictureServiceImpl.withCatalogPose(explicit("cowgirl position, vaginal"), f, f.variant("kneel"), 0,
                CATALOG.positionWords());
        assertTrue(p.positive().contains("(fellatio:1.2), oral, kneeling") && p.positive().contains("penis"), p.positive());
        assertFalse(p.positive().contains("vaginal") || p.positive().contains("cowgirl"));
    }
}
