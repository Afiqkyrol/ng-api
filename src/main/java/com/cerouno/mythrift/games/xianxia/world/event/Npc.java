package com.cerouno.mythrift.games.xianxia.world.event;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A named NPC, kept in the world's state (docs/games/xianxia/15-npcs.md). Made when an event's role needs someone new,
 * or the first time a fixed NPC ({@link #key}) appears. Facts about the player come only from event outcomes
 * (13-events-and-narrator.md, NPC facts).
 */
public class Npc {

    public int id;
    /** A fixed NPC's key ({@code hunter_bai}), or null for a generated one. */
    public String key;
    public String name;
    public String gender;
    /** mortal, cultivator, monk, merchant, demonic, disciple. */
    public String kind;
    public String region;
    /** The life they were met in: facts are about that life's character. */
    public int life;
    public int metDay;
    public Set<String> facts = new LinkedHashSet<>();

    // ---- Growth off-screen (15-npcs.md) ----

    /** The world day they were born, their root level (0: a mortal) and whether they still live. */
    public int bornDay;
    public int level;
    /** The art it fights with as a companion (given when it first joins you). */
    public String art;
    /** Two traits and a goal (15-npcs.md, The NPC card). */
    public java.util.List<String> traits = new java.util.ArrayList<>();
    public String goal;
    /** What has happened between you lately (unpaid stipends, a generous table …): added to its affinity. */
    public int mood;
    /** Job XP (Alchemy, Craft), rolled once by {@code Jobs.npcLevel}. */
    public java.util.Map<String, Integer> jobs = new java.util.LinkedHashMap<>();
    /** Its personal quest, offered when it grows Close to you (29-abodes-founding-and-lords.md, section 3). */
    public com.cerouno.mythrift.games.xianxia.world.life.Bonds.Quest quest;
    /** The warnings it has given before a betrayal: 0 none, 1 cold, 2 a confrontation. */
    public int coldStage;
    public boolean alive = true;
    public int diedDay;

    public Npc() {
    }
}
