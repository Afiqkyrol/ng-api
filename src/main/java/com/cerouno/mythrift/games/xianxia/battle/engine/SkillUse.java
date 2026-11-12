package com.cerouno.mythrift.games.xianxia.battle.engine;

/** What one fighter did with one skill (or basic strike, reaction, damage over time…) during a fight. */
public final class SkillUse {

    int uses;
    int ap;
    int qi;
    int hp;
    long damage;

    public int uses() {
        return uses;
    }

    public int ap() {
        return ap;
    }

    public int qi() {
        return qi;
    }

    public int hp() {
        return hp;
    }

    public long damage() {
        return damage;
    }
}
