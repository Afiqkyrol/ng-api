package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.PlaceholderSceneImages;
import com.cerouno.mythrift.games.ng.engine.SceneImages.Picture;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.Person;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.Prompts;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.ScenePlan;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StoryPictureTest {

    @Test
    void aRiderWithHerBackStraightIsAnUprightStraddleAndNeverLeansForward() {
        ScenePlan plan = new ScenePlan(List.of(new Person("Chiyo", "female", true, "tall woman, large breasts", "nude",
                "sex, cowgirl position, straddling, upright posture, looking at viewer")), "bedroom, warm lighting", true);
        Prompts p = StoryPictureServiceImpl.compose(plan, Map.of(), "male");
        assertTrue(p.positive().contains("upright straddle"));
        assertTrue(p.positive().contains("upright straddle, from below, hands on own thighs"));
        assertEquals("sex, cowgirl position, upright straddle, from below, hands on another's chest",
                StoryPictureServiceImpl.riderPosture("sex, cowgirl position, back straight, hands on another's chest"));
        assertFalse(p.positive().contains("upright posture"));
        assertTrue(p.negative().contains("leaning forward"));
        assertEquals("sex, cowgirl position, leaning forward", StoryPictureServiceImpl.riderPosture("sex, cowgirl position, leaning forward"));
        assertEquals("sex, missionary, upright", StoryPictureServiceImpl.riderPosture("sex, missionary, upright"));
    }

    private static Person lian(boolean adult) {
        return new Person("Lian", "female", adult, "young woman, black hair, brown eyes, petite", "brown apron", "kneeling, worried");
    }

    @Test
    void aSavedLookWinsOverANewOne() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "snow, courtyard", false),
                Map.of("lian", "young woman, silver hair, red eyes"));
        assertTrue(p.positive().contains("silver hair"));
        assertFalse(p.positive().contains("black hair"));
        assertTrue(p.positive().contains("kneeling"));
        assertTrue(p.positive().startsWith(StoryPictureServiceImpl.QUALITY + ", 1girl"));
    }

    @Test
    void aChildsLookKeepsNoAdultBody() {
        // Story 9's look keeper drew its twelve-year-old servant this way on 2026-11-20
        String look = StoryPictureServiceImpl.childLook("young woman, dark brown hair, brown eyes, pale skin, slender, small breasts, freckles");
        assertEquals("child, dark brown hair, brown eyes, pale skin, slender, freckles", look);
        assertTrue(StoryPictureServiceImpl.isChildLook(look));
        assertFalse(StoryPictureServiceImpl.isChildLook("young woman, silver hair"));
    }

    @Test
    void someoneSavedAsAChildIsNeverExplicitOrMarkedAdult() {
        // The tag writer calls her an adult in an explicit plan; her saved look says child, and that wins
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "bedroom", true),
                Map.of("lian", "child, black hair, brown eyes"));
        assertFalse(p.mature());
        assertTrue(p.positive().contains("sfw"));
        assertFalse(p.positive().contains("nsfw"));
        assertFalse(p.positive().contains("adult"));
    }

    @Test
    void thePlayersCharacterIsNeverDrawn() {
        ScenePlan plan = new ScenePlan(List.of(
                new Person("Afiq", "male", true, "young man", "rags", "huddled"),
                new Person("you", "male", true, "young man", "rags", "standing"),
                lian(true)), "courtyard, pov", false);
        ScenePlan seen = StoryPictureServiceImpl.withoutPlayer(plan, " afiq ");
        assertEquals(List.of("Lian"), seen.people().stream().map(Person::name).toList());
        Prompts p = StoryPictureServiceImpl.compose(seen, Map.of());
        assertTrue(p.positive().contains("1girl"));
        assertFalse(p.positive().contains("1boy"));
    }

    @Test
    void missionaryWithThePlayerStaysMissionary() {
        // The plan behind the 17:16 picture on 2026-11-20, which came out doggystyle
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(new Person("Mei", "female", true,
                        "tall woman, large breasts", "nude, skin exposed",
                        "missionary position, lying on back, spreading legs, arching back")),
                "bedroom, from above, pov crotch, intimate", true), Map.of(), "male");
        assertTrue(p.positive().contains("1girl, 1boy, faceless male, hetero, penis, sex"), p.positive());
        assertTrue(p.positive().contains("missionary"));
        assertFalse(p.positive().contains("missionary position"));
        assertFalse(p.positive().contains("skin exposed"));
        assertTrue(p.positive().contains("mature male"));
        assertTrue(p.negative().contains("doggystyle"));
        assertTrue(p.negative().contains("all fours"));

        // A safe picture with the player in it adds nothing of theirs
        Prompts safe = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "courtyard", false), Map.of(), "male");
        assertFalse(safe.positive().contains("faceless male"));
        assertFalse(safe.positive().contains("1boy"));
    }

    @Test
    void picturesAreSeenFromOutsideWithThePlayerFaceless() {
        // The player, 2026-11-26: no longer through the player's character's eyes; the man in a sex scene stays faceless
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(
                new Person("Mei", "female", true, "tall woman", "nude", "missionary position, lying on back, pov crotch")),
                "bedroom, cowboy shot, invisible man, from side, pov", true), Map.of(), "male");
        assertFalse(p.positive().contains("pov") || p.positive().contains("first-person"), p.positive());
        assertTrue(p.positive().contains("faceless male"));
        assertFalse(p.positive().contains("invisible man"));
        assertTrue(p.positive().contains("from side") && p.positive().contains("cowboy shot"));
        assertFalse(StoryPictureServiceImpl.compose(new ScenePlan(null, "mountain", false), Map.of()).positive().contains("pov"));
    }

    /** Character LoRAs (2026-11-26): the trigger right after the quality tags; none for a person without one. */
    @Test
    void aFaceLorasTriggerFollowsTheQualityTags() {
        StoryLoraPool.Entry face = new StoryLoraPool.Entry("Mana", "urn:air:sdxl:lora:civitai:1@2", 1.0, "mnnk", "female", "young woman",
                "young woman, black hair", List.of(), false, false);
        Prompts p = StoryPictureServiceImpl.withFace(new Prompts(StoryPictureServiceImpl.QUALITY + ", 1girl, solo", "x", false, true), face);
        assertEquals(StoryPictureServiceImpl.QUALITY + ", mnnk, 1girl, solo", p.positive());
        Prompts none = new Prompts("1girl", "x", false, true);
        assertSame(none, StoryPictureServiceImpl.withFace(none, null));
    }

    @Test
    void anOldSavedLookLosesItsClothesAndNumbers() {
        // The look saved from the first live explicit picture, which kept drawing her clothed
        String saved = "young man, 25 years old, handsome, razor-sharp athletic frame, short dark hair, simple travel clothes, "
                + "tall woman, 6 foot 0, gazing up with absolute devotion, large breasts, white hanfu";
        String body = StoryPictureServiceImpl.bodyOnly(saved);
        assertEquals("young man, handsome, razor-sharp athletic frame, short dark hair, tall woman, large breasts", body);
    }

    @Test
    void anExplicitPictureLeadsWithWhatIsBare() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(
                new Person("Mei", "female", true, "tall woman, long brown hair", "topless, breasts out", "sitting, lactation")),
                "wagon", true), Map.of("mei", "tall woman, long brown hair, simple travel clothes"));
        assertTrue(p.positive().indexOf("topless") < p.positive().indexOf("long brown hair"));
        assertFalse(p.positive().contains("travel clothes"));
        assertTrue(p.mature());
    }

    @Test
    void aSafeSceneKeepsNudityOut() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "courtyard", false), Map.of());
        assertTrue(p.positive().endsWith("sfw"));
        assertTrue(p.negative().contains("nude"));
        assertTrue(p.negative().contains("see-through"));
        assertFalse(p.positive().contains("nsfw"));
    }

    /** Story 1's ambush: the knight's armour and sword ended up on Chiyo. Only the one the moment is about is drawn. */
    @Test
    void aSafePictureDrawsOnlyTheFocus() {
        Person knight = new Person("northern knight", "male", true, "middle-aged man, scarred face, cold dead eyes",
                "heavy plate armor", "holding greatsword on shoulder, mocking sneer, looking down at viewer");
        Person chiyo = new Person("Chiyo", "female", true, "tall woman, soft face, warm brown eyes",
                "simple travel clothes", "stumbling back, terrified expression");
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(chiyo, knight), "mire road, morning", false,
                "Northern Knight"), Map.of());
        assertTrue(p.positive().contains("1boy, male focus"));
        assertTrue(p.positive().contains("scarred face") && p.positive().contains("greatsword"));
        assertFalse(p.positive().contains("1girl") || p.positive().contains("soft face") || p.positive().contains("terrified"));

        // With no focus named, or one that isn't in the picture, the first person listed
        Prompts first = StoryPictureServiceImpl.compose(new ScenePlan(List.of(chiyo, knight), "road", false, "Kaede"), Map.of());
        assertTrue(first.positive().contains("1girl") && !first.positive().contains("1boy"));
    }

    /** Story 1, seq 181: three women in three positions came out a tangle, and its clip chaos. One partner only. */
    @Test
    void anExplicitPictureDrawsOnlyThePartnerInTheMoment() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(
                new Person("Chiyo", "female", true, "tall woman, warm brown eyes", "nude", "sex, missionary, spread legs"),
                new Person("Hina", "female", true, "petite woman, freckles, messy black bob", "nude",
                        "sex, cowgirl position, upright straddle"),
                new Person("Kaede", "female", true, "sharp grey eyes, pale scar on chin", "nude", "kneeling, kissing neck")),
                "camp, night", true, "Hina"), Map.of(), "");
        assertTrue(p.mature());
        assertTrue(p.positive().contains("1girl, 1boy, faceless male"));
        assertTrue(p.positive().contains("freckles") && p.positive().contains("cowgirl position"));
        assertFalse(p.positive().contains("3girls") || p.positive().contains("missionary")
                || p.positive().contains("grey eyes") || p.positive().contains("warm brown eyes"));
    }

    @Test
    void aChildAnywhereInTheMomentKeepsThePictureSafe() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(
                new Person("Mei", "female", true, "young woman", "nude", "bathing"),
                new Person("Tao", "female", false, "child", "dress", "standing")), "river", true, "Mei"), Map.of());
        assertFalse(p.mature());
        assertTrue(p.positive().endsWith("sfw"));
    }

    @Test
    void theFocusSurvivesDroppingThePlayer() {
        ScenePlan plan = StoryPictureServiceImpl.withoutPlayer(new ScenePlan(List.of(
                new Person("Afiq", "male", true, "young man", "tunic", "standing")), "road", false, "Kaede"), "Afiq");
        assertEquals("Kaede", plan.focus());
    }

    @Test
    void adultsLookAdultInSafeScenesToo() {
        // The player, a hurt man under a blanket, came out small and girlish without these
        Prompts men = StoryPictureServiceImpl.compose(new ScenePlan(List.of(
                new Person("Chen", "male", true, "young man, tall", "outer disciple robes", "arms crossed"),
                new Person("Afiq", "male", true, "young man", "grey rags", "huddled, blanket")), "courtyard", false), Map.of());
        assertTrue(men.positive().contains("1boy, male focus"));
        assertTrue(men.positive().contains(", adult,"));
        assertTrue(men.negative().contains("loli"));
        assertTrue(men.negative().contains("nude"));

        Prompts withMinor = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(false)), "courtyard", false), Map.of());
        assertFalse(withMinor.positive().contains("adult"));
        assertFalse(withMinor.positive().contains("male focus"));
    }

    @Test
    void skinIsTonedDownForPeopleOnly() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "courtyard", false), Map.of());
        assertTrue(p.positive().contains("matte skin"));
        assertTrue(p.negative().contains("shiny skin"));
        Prompts scenery = StoryPictureServiceImpl.compose(new ScenePlan(null, "mountain", false), Map.of());
        assertFalse(scenery.positive().contains("matte skin"));
    }

    @Test
    void anExplicitSceneIsAdultOnly() {
        Prompts adults = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true),
                new Person("Chen", "male", true, "young man, tall", "nude", "embrace")), "bedroom", true, "Chen"), Map.of());
        assertTrue(adults.positive().contains("adult, nsfw, mature"));
        assertTrue(adults.negative().contains("mosaic censoring"));
        // A man in an explicit picture must read as grown, never boyish
        assertTrue(adults.positive().contains("mature male"));
        assertTrue(adults.negative().contains("onee-shota"));
        assertTrue(adults.positive().contains("1boy") && !adults.positive().contains("1girl"));
        assertTrue(adults.negative().contains("loli"));
        assertFalse(adults.negative().contains("nude"));

        // Anyone under eighteen in the picture makes it safe, whatever the plan said
        Prompts withMinor = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true), lian(false)), "room", true), Map.of());
        assertFalse(withMinor.positive().contains("nsfw"));
        assertTrue(withMinor.negative().contains("nude"));
    }

    @Test
    void onlyAnExplicitPromptHasTheGalleryMark() {
        // DtStoryImageRepository.galleryRows tells explicit pictures apart by this text in the saved prompt
        String mark = ", nsfw, mature";
        Prompts explicit = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "bedroom", true), Map.of());
        Prompts safe = StoryPictureServiceImpl.compose(new ScenePlan(List.of(lian(true)), "courtyard", false), Map.of());
        assertTrue((explicit.positive() + "\n\nNegative: " + explicit.negative()).contains(mark));
        assertFalse((safe.positive() + "\n\nNegative: " + safe.negative()).contains(mark));
    }

    @Test
    void anEmptySceneIsScenery() {
        Prompts p = StoryPictureServiceImpl.compose(new ScenePlan(null, "mountain, mist", true), Map.of());
        assertTrue(p.positive().contains("no humans"));
        assertFalse(p.positive().contains("nsfw"));
    }

    @Test
    void tagsAreLowerCaseAndOnce() {
        assertEquals("snow, night sky", StoryPictureServiceImpl.tags(" Snow,  night   sky, snow ,, "));
    }

    @Test
    @SuppressWarnings("unchecked")
    void civitaiPaysForMatureContentOnlyWhenExplicit() {
        var civitai = new com.cerouno.mythrift.games.ng.engine.CivitaiSceneImages("t", "sdcpp", "sdxl",
                "urn:air:sdxl:checkpoint:civitai:1@2", "urn:air:sdxl:lora:civitai:3@4", 1.2, 30, 7, "euler_a", "simple", 2, 1024) {
            Map<String, Object> bodyOf(boolean mature) {
                return body("pos", "neg", mature);
            }
        };
        Map<String, Object> safe = civitai.bodyOf(false);
        assertEquals(false, safe.get("allowMatureContent"));
        assertEquals(List.of("blue", "green", "yellow"), safe.get("currencies"));
        assertEquals("manual", safe.get("upgradeMode"));
        Map<String, Object> input = (Map<String, Object>) ((Map<String, Object>) ((List<?>) safe.get("steps")).get(0)).get("input");
        assertEquals("urn:air:sdxl:checkpoint:civitai:1@2", input.get("model"));
        assertEquals(Map.of("urn:air:sdxl:lora:civitai:3@4", 1.2), input.get("loras"));
        assertEquals(2, input.get("clipSkip"));
        assertEquals("euler_a", input.get("sampleMethod"));

        Map<String, Object> explicit = civitai.bodyOf(true);
        assertEquals(true, explicit.get("allowMatureContent"));
        assertEquals(List.of("yellow"), explicit.get("currencies"));
    }

    @Test
    void aBlurredCivitaiPictureIsSpotted() {
        // The real redirect from a PG picture, and the same claims with ShouldBlur set
        String clear = "/v2/consumer/blobs/content/eyJCbG9iSWQiOiI3OWU0NGEyYy00NWFkLTRjMWUtYWQ4NC05NzZkODdhYjJiYmItMC5qcGciLCJTaG91bGRCbHVyIjpmYWxzZSwiUHJldmlld1dpZHRoIjpudWxsLCJGaWxlTmFtZSI6bnVsbCwiRG93bmxvYWQiOmZhbHNlLCJUaWVyIjoiTWFuYWdlZCJ9.WQZEUIPufu674cblClkY%2FLwrsUjAmxkcZud1C3GGRh8%3D";
        String blurred = "/v2/consumer/blobs/content/" + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"BlobId\":\"x.jpg\",\"ShouldBlur\":true}".getBytes(StandardCharsets.UTF_8)) + ".sig?exp=1";
        assertFalse(com.cerouno.mythrift.games.ng.engine.CivitaiSceneImages.isBlurred(clear));
        assertTrue(com.cerouno.mythrift.games.ng.engine.CivitaiSceneImages.isBlurred(blurred));
        assertFalse(com.cerouno.mythrift.games.ng.engine.CivitaiSceneImages.isBlurred(""));
    }

    @Test
    void thePlaceholderEscapesThePrompt() {
        Picture p = new PlaceholderSceneImages().draw("a <b> & \"c\"", "", false);
        String svg = new String(p.data(), StandardCharsets.UTF_8);
        assertEquals("image/svg+xml", p.contentType());
        assertTrue(svg.contains("a &lt;b&gt; &amp; &quot;c&quot;"));
    }

    /** The System's Last Offer (2026-11-26): the menu missed the arm pulled behind her back that the player asked for. */
    @Test
    void theMenuReadsWhatThePlayerAskedAndKeepsTheScenesDetails() {
        com.cerouno.mythrift.games.ng.entity.DtStory story = new com.cerouno.mythrift.games.ng.entity.DtStory();
        story.setAvatarName("Afiq");
        String brief = StoryPictureServiceImpl.brief(story, List.of(), "", "turn around, I pull one of your arms behind you",
                "She turns on all fours.", "a world");
        assertTrue(brief.contains("# What the player asked for"));
        assertTrue(brief.indexOf("pull one of your arms") < brief.indexOf("# The scene"));
        assertFalse(StoryPictureServiceImpl.brief(story, List.of(), "", null, "x", "w").contains("asked for"));
        String menu = com.cerouno.mythrift.games.ng.engine.StoryPrompts.PICTURE_MENU;
        assertTrue(menu.contains("is wrong"));
        assertTrue(menu.contains("10 to 25 words"));
        assertTrue(menu.contains("never through the player's character's eyes"));
    }


    /** Civitai tests (2026-11-26, same seed): the views the player picked, one after another, for doggystyle on a bed and standing. */
    @Test
    void doggystyleTakesThePickedViewsInTurn() {
        Prompts bed = new Prompts("1girl, 1boy, sex, doggystyle, arched back, from behind, close-up, looking at viewer", "x", true, true);
        Prompts first = StoryPictureServiceImpl.withPoseSense(bed, 0);
        assertTrue(first.positive().contains("(doggystyle:1.2), sex from behind, (on all fours:1.3), from side, full body"), first.positive());
        assertFalse(first.positive().contains("close-up") || first.positive().contains("looking at viewer")
                || List.of(first.positive().split(", ")).contains("from behind"));
        assertTrue(first.negative().contains("reverse cowgirl position"));
        assertTrue(StoryPictureServiceImpl.withPoseSense(bed, 1).positive().contains("from above"));
        assertTrue(StoryPictureServiceImpl.withPoseSense(bed, 2).positive().contains("from front, looking at viewer"));
        assertTrue(StoryPictureServiceImpl.withPoseSense(bed, 3).positive().contains("from side, full body"), "round again");
        Prompts standing = StoryPictureServiceImpl.withPoseSense(new Prompts("1girl, doggystyle, standing, bent over", "x", true, true), 1);
        assertTrue(standing.positive().contains("(standing sex:1.2), (doggystyle:1.1), standing, sex from behind, bent over, hands on table"),
                standing.positive());
        assertTrue(standing.negative().contains("on all fours"));
        assertEquals("1girl, kneeling", StoryPictureServiceImpl.withPoseSense(new Prompts("1girl, kneeling", "x", false, true), 0).positive());
    }
}
