package com.cerouno.mythrift.games.xianxia.world.event;

import java.util.LinkedHashMap;
import java.util.Map;

/** An event waiting for the player's choice, kept in the world's state. While it's open only a choice can be made. */
public class OpenEvent {

    public String id;
    /** The NPC filling each role, by id. */
    public Map<String, Integer> roles = new LinkedHashMap<>();
    public int day;

    public OpenEvent() {
    }
}
