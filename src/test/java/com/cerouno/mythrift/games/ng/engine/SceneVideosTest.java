package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.SceneVideos.Clip;
import com.cerouno.mythrift.games.ng.engine.SceneVideos.Still;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SceneVideosTest {

    @Test
    @SuppressWarnings("unchecked")
    void civitaiAsksForWan22FromThePicture() {
        CivitaiSceneVideos civitai = new CivitaiSceneVideos("t", 480, 5, 20, 3.5, 5, false, 16, CivitaiSceneVideos.MATURE_LORAS);
        Map<String, Object> explicit = civitai.body("https://blob/pic.jpg", "her hips rock", "blurry", true);
        List<Map<String, Object>> steps = (List<Map<String, Object>>) explicit.get("steps");
        assertEquals(1, steps.size());
        assertEquals("videoGen", steps.get(0).get("$type"));
        Map<String, Object> input = (Map<String, Object>) steps.get(0).get("input");
        assertEquals("wan", input.get("engine"));
        assertEquals("v2.2", input.get("version"));
        assertEquals("comfy", input.get("provider"));
        assertEquals(List.of("https://blob/pic.jpg"), input.get("images"));
        assertEquals(5, input.get("duration"));
        assertEquals(480, input.get("width"));
        assertEquals(true, explicit.get("allowMatureContent"));
        assertEquals(List.of("yellow"), explicit.get("currencies"));
        assertEquals(16, input.get("fps"));
        // The goal clip's nine motion LoRAs, on explicit clips only
        List<Map<String, Object>> loras = (List<Map<String, Object>>) input.get("loras");
        assertEquals(9, loras.size());
        assertEquals(Map.of("air", "urn:air:wan:lora:civitai:1307155@2073605", "strength", 0.6), loras.get(0));

        Map<String, Object> safe = civitai.body("https://blob/pic.jpg", "she smiles", "blurry", false);
        assertEquals(false, safe.get("allowMatureContent"));
        assertEquals(List.of("blue", "green"), safe.get("currencies"));
        assertEquals(List.of(), ((Map<String, Object>) ((List<Map<String, Object>>) safe.get("steps")).get(0).get("input")).get("loras"));

        // The player picks 3 or 5 seconds when animating; anything else falls back to the set length
        assertEquals(3, ((Map<String, Object>) ((List<Map<String, Object>>) civitai.body("u", "p", "n", false, 3).get("steps")).get(0).get("input")).get("duration"));
        assertEquals(5, ((Map<String, Object>) ((List<Map<String, Object>>) civitai.body("u", "p", "n", false, 9).get("steps")).get(0).get("input")).get("duration"));

        CivitaiSceneVideos smooth = new CivitaiSceneVideos("t", 720, 3, 20, 3.5, 5, true, 16, "");
        List<Map<String, Object>> twoSteps = (List<Map<String, Object>>) smooth.body("u", "p", "n", false).get("steps");
        assertEquals("videoInterpolation", twoSteps.get(1).get("$type"));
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
