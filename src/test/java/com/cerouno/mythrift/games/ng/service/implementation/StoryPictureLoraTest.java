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
}
