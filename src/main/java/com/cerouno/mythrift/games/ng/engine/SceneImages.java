package com.cerouno.mythrift.games.ng.engine;

/** Draws a story scene from an image prompt. The placeholder draws a test card; a real image model comes later. */
public interface SceneImages {

    /** A drawn picture: its media type and bytes. */
    record Picture(String contentType, byte[] data) {
    }

    /** positive and negative are tag prompts in the style anime image models take. */
    Picture draw(String positive, String negative);

    /** The name of what draws the pictures, for the logs. */
    String name();
}
