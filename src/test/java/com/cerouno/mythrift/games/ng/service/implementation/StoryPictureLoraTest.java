package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.entity.DtStoryLook;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPictureServiceImpl.MomentPlan;
import com.cerouno.mythrift.games.ng.service.implementation.StoryPresetStore.PictureLora;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A story's own LoRAs (the player, 2026-11-25: Tang Dynasty Hanfu for every picture of the xianxia stories). */
class StoryPictureLoraTest {

    private static final PictureLora TANG = new PictureLora("urn:air:sdxl:lora:civitai:1754907@1986072", 0.7,
            "hanfu, chinese clothes, wide sleeves");

    @Test
    void aPresetListsItsPictureLorasAndBadOnesAreDropped() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf("{\"pictureLoras\": [" +
                "{\"air\": \"urn:air:sdxl:lora:civitai:1754907@1986072\", \"weight\": 0.7, \"trigger\": \"hanfu\"}," +
                "{\"air\": \"not-an-air\", \"weight\": 0.7}," +
                "{\"air\": \"urn:air:sdxl:lora:civitai:1@2\", \"weight\": 9}]}");
        assertEquals(1, x.pictureLoras().size());
        assertEquals(0.7, x.pictureLoras().get(0).weight());
        assertTrue(StoryPresetStore.extrasOf("{}").pictureLoras().isEmpty());
        assertTrue(StoryPresetStore.Extras.NONE.pictureLoras().isEmpty());
    }

    @Test
    void theClothesWordsGoOnlyWhereSomeoneIsDressed() {
        MomentPlan robed = new MomentPlan("she bows", false, "emerald green silk robes", false, "bowing", "hall", false);
        assertTrue(StoryPictureServiceImpl.dressedFor(robed, List.of(TANG)).clothing().contains("hanfu"));
        MomentPlan bared = new MomentPlan("robe open", true, "open robe, breasts out", true, "kneeling", "bed", true);
        assertTrue(StoryPictureServiceImpl.dressedFor(bared, List.of(TANG)).clothing().contains("hanfu"), "a robe still on is still hanfu");
        MomentPlan nude = new MomentPlan("nude", true, "nude", true, "lying", "bed", true);
        assertSame(nude, StoryPictureServiceImpl.dressedFor(nude, List.of(TANG)));
        assertSame(robed, StoryPictureServiceImpl.dressedFor(robed, List.of()), "a story without LoRAs is untouched");
        assertEquals(Map.of(TANG.air(), 0.7), StoryPictureServiceImpl.loraWeights(List.of(TANG)));
    }

    /** Elder Yan's portrait (2026-11-26): the women's Tang Hanfu LoRA put him in a chest-high skirt, earrings and a hairpin. */
    @Test
    void aWomensLoraIsLeftOffMenAndTheyGetPlainWords() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf("{\"pictureLoras\": [{\"air\": \"urn:air:sdxl:lora:civitai:1754907@1986072\","
                + " \"weight\": 0.7, \"trigger\": \"hanfu, wide sleeves\", \"sex\": \"female\", \"otherTrigger\": \"chinese clothes, male clothes\"}]}");
        List<PictureLora> loras = x.pictureLoras();
        assertEquals("female", loras.get(0).sex());
        assertEquals(Map.of(TANG.air(), 0.7), StoryPictureServiceImpl.loraWeights(StoryPictureServiceImpl.lorasFor(loras, "female")));
        assertTrue(StoryPictureServiceImpl.lorasFor(loras, "male").isEmpty());
        assertTrue(StoryPictureServiceImpl.lorasFor(loras, null).isEmpty(), "a picture of a place has nobody to dress");
        assertEquals("hanfu, wide sleeves", StoryPictureServiceImpl.clothesWords(loras, "Female"));
        assertEquals("chinese clothes, male clothes", StoryPictureServiceImpl.clothesWords(loras, "male"));
        MomentPlan robed = new MomentPlan("he bows", false, "crimson robes", false, "bowing", "hall", false);
        assertTrue(StoryPictureServiceImpl.dressedFor(robed, loras, "male").clothing().endsWith("male clothes"));
        assertTrue(StoryPictureServiceImpl.lorasFor(List.of(TANG), "male").size() == 1, "a LoRA for anyone stays on everyone");
    }

    @Test
    void aPortraitWearsTheStorysClothes() {
        DtStoryLook look = new DtStoryLook();
        look.setName("Lin Yue");
        look.setSex("female");
        look.setAdult(true);
        look.setBody("young woman, long dark hair");
        look.setFirstOutfit("white inner robes, silver sash");
        assertTrue(StoryPictureServiceImpl.portraitPrompts(look, StoryPictureServiceImpl.triggers(List.of(TANG))).positive().contains("wide sleeves"));
    }

    /** Campus Days (2026-11-26): a story with its own fixed hero is played as him, never as the player's avatar. */
    @Test
    void aPresetCanFixItsHero() {
        StoryPresetStore.Extras x = StoryPresetStore.extrasOf("{\"hero\": {\"name\": \"Afiq\", \"sex\": \"Male\"}}");
        assertEquals("Afiq", x.hero().name());
        assertEquals("male", x.hero().sex());
        assertEquals(null, StoryPresetStore.extrasOf("{}").hero());
        assertEquals("", StoryPresetStore.extrasOf("{\"hero\": {\"name\": \"Sam\", \"sex\": \"robot\"}}").hero().sex());
    }
}
