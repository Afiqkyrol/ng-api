package com.cerouno.mythrift.games.xianxia.world.life;

/**
 * A companion travelling with the character (11-sects-and-factions.md, Companions): an NPC by id, the stance it
 * fights with, until when it's hired (0: it came as a friend or a fellow disciple), until when it's injured, and the
 * bond built by fighting together.
 */
public class CompanionState {

    public enum Stance { FOLLOW, PROTECT, SUPPORT, FREE }

    /** Fights won together before a companion is sworn to you: it stays without pay. */
    public static final int SWORN_AT = 10;

    public int npcId;
    public Stance stance = Stance.FOLLOW;
    public int hiredUntil;
    public int injuredUntil;
    public int bond;
    /** Where it came from: FRIEND, HIRED, SECT. */
    public String source;
    /** The day it last counted a month on the road with you (+1 affinity a month). */
    public int monthDay;

    public CompanionState() {
    }

    public CompanionState(int npcId, String source, int hiredUntil) {
        this.npcId = npcId;
        this.source = source;
        this.hiredUntil = hiredUntil;
    }
}
