package com.cerouno.mythrift.games.ng.engine;

/** Draws a story scene from an image prompt: the placeholder's test card, or Civitai's image model. */
public interface SceneImages {

    /**
     * A drawn picture: its media type and bytes, and sourceUrl, where the image model keeps it (null when it keeps
     * none), so a clip can start from it without uploading it again.
     */
    record Picture(String contentType, byte[] data, String sourceUrl) {

        public Picture(String contentType, byte[] data) {
            this(contentType, data, null);
        }
    }

    /**
     * positive and negative are tag prompts in the style anime image models take. mature is true only for a picture of
     * adults that may show nudity or sex; every other picture must come out safe.
     */
    Picture draw(String positive, String negative, boolean mature);

    /** The same, with a story's own LoRAs (AIR to strength), such as the xianxia stories' Tang hanfu. */
    default Picture draw(String positive, String negative, boolean mature, java.util.Map<String, Double> loras) {
        return draw(positive, negative, mature);
    }

    /** The name of what draws the pictures, for the logs. */
    String name();
}
