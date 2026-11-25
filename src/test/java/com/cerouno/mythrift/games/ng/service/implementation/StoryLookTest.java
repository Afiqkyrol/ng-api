package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.entity.DtStoryLook;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.MenuPersonPlan;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.MenuPlan;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.MomentPlan;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.Prompts;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Picture tags in three kinds (the player, 2026-11-25): body in every picture, intimate only where that part is bare,
 * outfit changed by the story; one person per picture, picked from the reply's menu; portraits; no shark teeth.
 */
class StoryLookTest {

    private static final String BODY = "mature female, long black hair, brown eyes, mole under eye, thick lips, dark skin, "
            + "large breasts, wide hips, hourglass figure";
    private static final String INTIMATE = "female pubic hair, dark nipples";

    private static MomentPlan moment(boolean explicit, boolean undressed) {
        return new MomentPlan("she waits", false, explicit ? "nude" : "blue hanfu, white sash", undressed,
                explicit ? "sex, missionary, lying on back" : "standing, hands on hips, light smile", "bedroom, night", explicit);
    }

    @Test
    void theIntimateTagsGoOnlyIntoAPictureWhereThatPartIsBare() {
        Prompts bare = StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(true, true), true, "male");
        assertTrue(bare.positive().contains("female pubic hair"));
        assertTrue(bare.positive().contains("mole under eye"));
        Prompts dressed = StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(false, false), false, "male");
        assertFalse(dressed.positive().contains("pubic hair"));
        assertFalse(dressed.positive().contains("nipples"));
        assertTrue(dressed.positive().contains("blue hanfu"));
        assertTrue(dressed.positive().contains("dark skin"), "the body is in every picture");
        // Explicit but still covered there: no intimate tags either
        assertFalse(StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(true, false), true, "male")
                .positive().contains("pubic hair"));
    }

    @Test
    void noPictureGetsSharkTeethUnlessThePersonHasFangs() {
        Prompts p = StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, null, moment(false, false), false, "male");
        assertTrue(p.negative().contains("sharp teeth"));
        assertTrue(p.negative().contains("fangs"));
        Prompts fox = StoryPictureServiceImpl.composeFor("Hu Li", "female", true, BODY + ", fox ears, fangs", null, moment(false, false), false, "male");
        assertFalse(fox.negative().contains("sharp teeth"), "a fox spirit keeps her fangs");
        assertTrue(StoryPictureServiceImpl.compose(new StoryPictureServiceImpl.ScenePlan(List.of(), "mountain", false), Map.of())
                .negative().contains("shark teeth"));
    }

    @Test
    void aPortraitShowsTheFirstOutfitAndNeverTheIntimateTags() {
        DtStoryLook look = new DtStoryLook();
        look.setName("Lei Jing");
        look.setSex("female");
        look.setAdult(true);
        look.setBody(BODY);
        look.setIntimate(INTIMATE);
        look.setOutfit("nude");
        look.setFirstOutfit("deep indigo robe, jade hairpin");
        Prompts p = StoryPictureServiceImpl.portraitPrompts(look);
        assertTrue(p.positive().contains("deep indigo robe"));
        assertFalse(p.positive().contains("nude"));
        assertFalse(p.positive().contains("pubic hair"));
        assertTrue(p.positive().contains("upper body"));
        assertTrue(p.positive().contains("sfw"));
        assertFalse(p.mature());
        assertTrue(p.negative().contains("nsfw"));
        assertTrue(p.negative().contains("sharp teeth"));
        assertTrue(p.negative().contains("loli"));
    }

    @Test
    void theMenuDropsThePlayerAndKeepsItsLimits() {
        List<MomentPlan> six = new ArrayList<>();
        for (int i = 0; i < 6; i++) six.add(moment(false, false));
        MenuPlan raw = new MenuPlan(List.of(
                new MenuPersonPlan("Su Qing", "male", true, List.of(moment(false, false))),
                new MenuPersonPlan("Lei Jing", "female", true, six),
                new MenuPersonPlan("lei jing", "female", true, List.of(moment(false, false))),
                new MenuPersonPlan("Elder Han", "male", true, List.of())), "cave", "Lei Jing", 9);
        MenuPlan clean = StoryPictureServiceImpl.cleanMenu(raw, "Su Qing");
        assertEquals(1, clean.people().size(), "no player, no twice, nobody without a moment");
        assertEquals(4, clean.people().get(0).moments().size());
        assertSame(clean.people().get(0), StoryPictureServiceImpl.autoPerson(clean));
        assertEquals(1, StoryPictureServiceImpl.autoMoment(clean), "a moment past the list falls back to the first");
        assertNull(StoryPictureServiceImpl.autoPerson(new MenuPlan(List.of(), "cave", null, null)));
    }

    @Test
    void aCardsAgeKeepsAChildAChild() {
        assertTrue(StoryPictureServiceImpl.childAge("12"));
        assertTrue(StoryPictureServiceImpl.childAge("16 (looks older)"));
        assertTrue(StoryPictureServiceImpl.childAge("a child"));
        assertFalse(StoryPictureServiceImpl.childAge("35"));
        assertFalse(StoryPictureServiceImpl.childAge("looks mid-thirties, truly 300"));
        assertFalse(StoryPictureServiceImpl.childAge(null));
    }

    @Test
    void anOutfitKeepsItsTagsAndDropsNumbersAndPhrases() {
        assertEquals("blue hanfu, yellow diamond earrings, ponytail",
                StoryPictureServiceImpl.outfitTags("Blue hanfu, yellow diamond earrings, ponytail, robe stitched with silver cranes on the hem, 3 rings"));
    }
}
