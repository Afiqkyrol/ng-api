package com.cerouno.mythrift.games.ng.engine;

/** Animates a scene picture into a short clip: the placeholder's moving test card, or Civitai's video model. */
public interface SceneVideos {

    /** The picture a clip starts from: its media type and bytes, and where the image model keeps it (may be null). */
    record Still(String contentType, byte[] data, String sourceUrl) {
    }

    /** A finished clip: its media type and bytes. */
    record Clip(String contentType, byte[] data) {
    }

    /**
     * prompt describes the motion in plain sentences; negative is what to keep out. mature is true only for a clip of
     * adults that may show nudity or sex; every other clip must come out safe. This can take minutes.
     */
    Clip animate(Still still, String prompt, String negative, boolean mature, int seconds);

    /** A clip of the default length. */
    default Clip animate(Still still, String prompt, String negative, boolean mature) {
        return animate(still, prompt, negative, mature, 5);
    }

    /** The name of what makes the clips, for the logs. */
    String name();
}
