package com.cerouno.mythrift.games.xianxia.battle.model;

/** A character's six stats. Players never set these directly: they come from root and branch levels. */
public record Stats(int body, int strength, int essence, int agility, int sense, int comprehension) {

    /** Every character starts with 5 in each stat. */
    public static Stats base() {
        return new Stats(5, 5, 5, 5, 5, 5);
    }

    public int get(Stat stat) {
        return switch (stat) {
            case BODY -> body;
            case STRENGTH -> strength;
            case ESSENCE -> essence;
            case AGILITY -> agility;
            case SENSE -> sense;
            case COMPREHENSION -> comprehension;
        };
    }

    public Stats plus(Stat stat, int amount) {
        return switch (stat) {
            case BODY -> new Stats(body + amount, strength, essence, agility, sense, comprehension);
            case STRENGTH -> new Stats(body, strength + amount, essence, agility, sense, comprehension);
            case ESSENCE -> new Stats(body, strength, essence + amount, agility, sense, comprehension);
            case AGILITY -> new Stats(body, strength, essence, agility + amount, sense, comprehension);
            case SENSE -> new Stats(body, strength, essence, agility, sense + amount, comprehension);
            case COMPREHENSION -> new Stats(body, strength, essence, agility, sense, comprehension + amount);
        };
    }
}
