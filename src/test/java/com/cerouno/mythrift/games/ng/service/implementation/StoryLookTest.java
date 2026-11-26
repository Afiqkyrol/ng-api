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

    /** The player, 2026-11-26: pictures added piercings and tattoos nobody had. */
    @Test
    void noPictureGetsPiercingsOrTattoosThePersonDoesntHave() {
        Prompts plain = StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(true, true), true, "male");
        assertTrue(plain.negative().contains("navel piercing"));
        assertTrue(plain.negative().contains("womb tattoo"));
        assertFalse(plain.negative().contains("earrings"), "earrings are jewellery");
        Prompts pierced = StoryPictureServiceImpl.composeFor("Hong Yan", "female", true, BODY, "pink nipples, navel piercing",
                moment(true, true), true, "male");
        assertFalse(pierced.negative().contains("navel piercing"), "her own piercing stays");
        assertTrue(pierced.negative().contains("tattoo"));
        Prompts inked = StoryPictureServiceImpl.composeFor("Hu Li", "female", true, BODY + ", dragon tattoo", null, moment(false, false), false, "male");
        assertFalse(inked.negative().contains("tattoo"));
        assertTrue(inked.negative().contains("sharp teeth"));
    }

    /** The player's own negative tags for a person (2026-11-26): kept out, and never asked for in the same picture. */
    @Test
    void aPersonsOwnNeverTagsGoInTheNegativeAndOutOfThePositive() {
        Prompts p = StoryPictureServiceImpl.withNever(
                new Prompts("1girl, silver earrings, violet robe", "lowres", false, true), " Silver Earrings, freckles ");
        assertEquals("1girl, violet robe", p.positive());
        assertEquals("lowres, silver earrings, freckles", p.negative());
        assertTrue(p.allowMature());
        Prompts same = new Prompts("a", "b", true, true);
        assertSame(same, StoryPictureServiceImpl.withNever(same, " "));
        DtStoryLook look = new DtStoryLook();
        look.setSex("female");
        look.setAdult(true);
        look.setBody(BODY);
        look.setFirstOutfit("deep indigo robe, jade hairpin");
        look.setNeverTags("jade hairpin");
        Prompts portrait = StoryPictureServiceImpl.portraitPrompts(look);
        assertFalse(portrait.positive().contains("jade hairpin"));
        assertTrue(portrait.negative().contains("jade hairpin"));
    }

    /** The panel shows what is kept out of a person's pictures (the player, 2026-11-26). */
    @Test
    void thePanelShowsEachPersonsNegative() {
        DtStoryLook look = new DtStoryLook();
        look.setBody(BODY + ", fangs");
        look.setIntimate("pink nipples, navel piercing");
        String negative = StoryPictureServiceImpl.personNegative(look);
        assertFalse(negative.contains("fangs"));
        assertFalse(negative.contains("navel piercing"));
        assertTrue(negative.contains("womb tattoo"));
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
    void aSafePictureOfAdultsIsModestButNeverWithheldAndAChildsStaysStrict() {
        Prompts adult = StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, null, moment(false, false), false, "male");
        assertTrue(adult.positive().contains("modest clothing"));
        assertTrue(adult.negative().contains("cleavage"));
        assertFalse(adult.mature(), "still a safe picture");
        assertTrue(adult.allowMature(), "an R-rated slip comes back instead of being withheld");
        Prompts child = StoryPictureServiceImpl.composeFor("Zhuo Feng", "male", false, "child, black hair", null, moment(false, false), false, "male");
        assertFalse(child.allowMature(), "a picture with a child stays strict");
        assertTrue(StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(true, true), true, "male").allowMature());
        assertFalse(StoryPictureServiceImpl.composeFor("Lei Jing", "female", true, BODY, INTIMATE, moment(true, true), true, "male")
                .positive().contains("modest clothing"), "an explicit picture isn't made modest");
        DtStoryLook kid = new DtStoryLook();
        kid.setName("Zhuo Feng");
        kid.setSex("male");
        kid.setAdult(false);
        kid.setBody("child, black hair");
        assertFalse(StoryPictureServiceImpl.portraitPrompts(kid).allowMature());
    }

    @Test
    void theLivingAreDrawnAliveAndTheUnnaturalStaySo() {
        Prompts p = StoryPictureServiceImpl.composeFor("Lin Yue", "female", true,
                "young woman, black eyes, pale skin, curvy", null, new MomentPlan("she glares", true, "green robes", false,
                        "glaring, flushed face", "hall", false), false, "male");
        assertTrue(p.positive().contains("fair skin"));
        assertTrue(p.positive().contains("dark brown eyes"));
        assertTrue(p.positive().contains("blush"));
        assertTrue(p.positive().contains("detailed eyes"));
        assertFalse(p.positive().contains("pale skin"));
        assertFalse(p.positive().contains("black eyes"));
        assertEquals("child, pale skin, black eyes, monochromatic skin",
                StoryPictureServiceImpl.lifelike("child, pale skin, black eyes, monochromatic skin", "child, pale skin, black eyes, monochromatic skin"),
                "a reflection keeps its unnatural look");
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

    /** The gallery's character filter (2026-11-26): an older picture is matched to the person whose body tags it carries. */
    @Test
    void anOlderPictureIsMatchedToThePersonItShows() {
        DtStoryLook lei = new DtStoryLook();
        lei.setName("Lei Jing");
        lei.setBody("young woman, long black hair, brown eyes, pale skin, slender");
        DtStoryLook old = new DtStoryLook();
        old.setName("Elder Yan");
        old.setBody("middle-aged man, grey hair, goatee, yellow eyes");
        List<DtStoryLook> looks = List.of(lei, old);
        assertEquals("Lei Jing", StoryPictureServiceImpl.personIn(
                "masterpiece, 1girl, young woman, long black hair, brown eyes, fair skin, slender, blue hanfu\n\nNegative: grey hair", looks),
                "pale skin was drawn as fair skin; the negative doesn't count");
        assertNull(StoryPictureServiceImpl.personIn("masterpiece, no humans, mountain, grey hair", looks));
        assertNull(StoryPictureServiceImpl.personIn(null, looks));
    }
}
