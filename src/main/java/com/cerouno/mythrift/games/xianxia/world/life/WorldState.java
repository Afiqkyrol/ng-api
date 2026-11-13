package com.cerouno.mythrift.games.xianxia.world.life;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A world's state column (docs/games/xianxia/16-save-and-data.md): what isn't a row. Grows with later milestones
 * (region controllers, schedules, legacy sites).
 */
public class WorldState {

    /** The starting options waiting to be picked; empty while a life is alive. */
    public List<StartingOption> pendingOptions = new ArrayList<>();
    /** How many rolls the world has made: each action's random source is seeded from the world seed and this count. */
    public long rolls;
    /** World flags that outlive a life (13-events-and-narrator.md). */
    public Map<String, Boolean> flags = new LinkedHashMap<>();
    /** The fight going on, or null. While it's open, only fight moves can be taken (18-ui-screens.md). */
    public com.cerouno.mythrift.games.xianxia.world.explore.OpenFight fight;
    /** The event waiting for a choice, or null. */
    public com.cerouno.mythrift.games.xianxia.world.event.OpenEvent event;
    /** Named NPCs (15-npcs.md). */
    public List<com.cerouno.mythrift.games.xianxia.world.event.Npc> npcs = new ArrayList<>();
    public int nextNpcId = 1;

    public WorldState() {
    }
}
