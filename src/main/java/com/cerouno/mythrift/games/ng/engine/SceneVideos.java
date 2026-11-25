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
     * What the picture shows, so the motion LoRAs fit it: a missionary scene seen from the man's eyes, cowgirl, doggy
     * style or oral (each pose's LoRA or trigger word forces that pose, so it is used for nothing else), other sex, or no sex.
     */
    enum Act { POV_MISSIONARY, COWGIRL, DOGGY, ORAL, OTHER_SEX, NO_SEX }

    /**
     * prompt describes the motion in plain sentences; negative is what to keep out. mature is true only for a clip of
     * adults that may show nudity or sex; every other clip must come out safe. This can take minutes.
     */
    Clip animate(Still still, String prompt, String negative, boolean mature, int seconds, Act act);

    /** A clip whose picture's act isn't known: sex when mature, none otherwise. */
    default Clip animate(Still still, String prompt, String negative, boolean mature, int seconds) {
        return animate(still, prompt, negative, mature, seconds, mature ? Act.OTHER_SEX : Act.NO_SEX);
    }

    /** A clip of the default length. */
    default Clip animate(Still still, String prompt, String negative, boolean mature) {
        return animate(still, prompt, negative, mature, 5);
    }

    /**
     * True when a POV missionary clip should use the Wan LoRA author's own wording (Wan 2.1); false when every clip follows
     * the written motion with a steady pace (MiniMax H3).
     */
    default boolean usesLoraAuthorsWording() {
        return false;
    }

    /** The name of what makes the clips, for the logs. */
    String name();
}
