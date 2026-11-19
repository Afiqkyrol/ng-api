package com.cerouno.mythrift.games.ng.engine;

/** Draws a story scene from an image prompt: the placeholder's test card, or Civitai's image model. */
public interface SceneImages {

    /** A drawn picture: its media type and bytes. */
    record Picture(String contentType, byte[] data) {
    }

    /**
     * positive and negative are tag prompts in the style anime image models take. mature is true only for a picture of
     * adults that may show nudity or sex; every other picture must come out safe.
     */
    Picture draw(String positive, String negative, boolean mature);

    /** The name of what draws the pictures, for the logs. */
    String name();
}
