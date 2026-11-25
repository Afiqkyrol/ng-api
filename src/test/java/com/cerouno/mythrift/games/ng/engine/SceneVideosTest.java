package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.SceneVideos.Act;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Still;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SceneVideosTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> input(Map<String, Object> body) {
        return (Map<String, Object>) ((List<Map<String, Object>>) body.get("steps")).get(0).get("input");
    }

    @Test
    @SuppressWarnings("unchecked")
    void civitaiAsksForThePickedSetup() {
        CivitaiSceneVideos civitai = new CivitaiSceneVideos("t", 720, 25, 5, true);
        Map<String, Object> explicit = civitai.body("https://blob/pic.jpg", "a man is thrusting", "blurry", true, 5, Act.POV_MISSIONARY);
        List<Map<String, Object>> steps = (List<Map<String, Object>>) explicit.get("steps");
        assertEquals(1, steps.size());
        assertEquals("videoGen", steps.get(0).get("$type"));
        assertEquals("high", steps.get(0).get("priority"));
        Map<String, Object> in = input(explicit);
        assertEquals("v2.1", in.get("version"));
        assertEquals("civitai", in.get("provider"));
        assertEquals("urn:air:wanvideo14b_i2v_720p:checkpoint:civitai:1329096@1501344", in.get("diffusionModel"));
        assertEquals(720, in.get("width"));
        assertEquals(25, in.get("steps"));
        assertEquals(5.0, in.get("cfgScale"));
        assertEquals(16, in.get("fps"));
        assertEquals(5, in.get("duration"));
        assertEquals("nsfwsks. a man is thrusting", in.get("prompt"));
        assertEquals(List.of(Map.of("air", CivitaiSceneVideos.POV_MISSIONARY, "strength", 1.0),
                Map.of("air", CivitaiSceneVideos.GENERAL_NSFW, "strength", 0.6)), in.get("loras"));
        assertEquals(true, explicit.get("allowMatureContent"));
        assertEquals(List.of("yellow"), explicit.get("currencies"));
    }

    @Test
    void thePovLoraIsOnlyForPovMissionary() {
        assertEquals(List.of(Map.of("air", CivitaiSceneVideos.GENERAL_NSFW, "strength", 0.8)), CivitaiSceneVideos.loras(true, Act.OTHER_SEX));
        assertEquals(List.of(), CivitaiSceneVideos.loras(false, Act.POV_MISSIONARY));
    }

    @Test
    void aSafeClipHasNoLorasNoTriggerAndSafeBuzz() {
        CivitaiSceneVideos civitai = new CivitaiSceneVideos("t", 720, 25, 5, true);
        Map<String, Object> safe = civitai.body("u", "she smiles", "n", false, 3, Act.NO_SEX);
        assertEquals(false, safe.get("allowMatureContent"));
        assertEquals(List.of("blue", "green", "yellow"), safe.get("currencies"));
        assertEquals("she smiles", input(safe).get("prompt"));
        assertEquals(List.of(), input(safe).get("loras"));
        assertEquals(3, input(safe).get("duration"));
        assertEquals(5, input(civitai.body("u", "p", "n", false, 9, Act.NO_SEX)).get("duration"));
    }

    @Test
    void smoothingIsItsOwnJobToFortyEightFps() {
        Map<String, Object> s = new CivitaiSceneVideos("t", 720, 25, 5, true).smoothing("https://clip.mp4", true);
        assertEquals("videoEnhancement", ((List<Map<String, Object>>) s.get("steps")).get(0).get("$type"));
        assertEquals(Map.of("sourceUrl", "https://clip.mp4", "interpolation", Map.of("multiplier", 3)), input(s));
        assertEquals(List.of("yellow"), s.get("currencies"));
    }

    @Test
    void aCutOffDownloadIsNotAClip() {
        byte[] whole = ("\0\0\0 ftypisom" + "x".repeat(2000) + "moov").getBytes(StandardCharsets.ISO_8859_1);
        byte[] cut = ("\0\0\0 ftypisom" + "x".repeat(2000)).getBytes(StandardCharsets.ISO_8859_1);
        assertTrue(CivitaiSceneVideos.complete(whole));
        assertFalse(CivitaiSceneVideos.complete(cut));
    }

    @Test
    void thePlaceholderMovesThePictureAndEscapesThePrompt() {
        Clip clip = new PlaceholderSceneVideos().animate(new Still("image/png", new byte[]{1, 2, 3}, null), "a <b> & c", "", false);
        String svg = new String(clip.data(), StandardCharsets.UTF_8);
        assertEquals("image/svg+xml", clip.contentType());
        assertTrue(svg.contains("data:image/png;base64,AQID"));
        assertTrue(svg.contains("animateTransform"));
        assertTrue(svg.contains("a &lt;b&gt; &amp; c"));
    }
}
