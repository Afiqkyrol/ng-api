package com.cerouno.mythrift.games.xianxia.grid.legacy.model;

/** A character's six stats, from free stat points, branch levels and breakthroughs (02-stats.md). */
public record Stats(int physique, int essence, int divineSense, int agility, int comprehension, int daoHeart) {

    /** Every character starts with 5 in each stat. */
    public static Stats base() {
        return new Stats(5, 5, 5, 5, 5, 5);
    }

    public int get(Stat stat) {
        return switch (stat) {
            case PHYSIQUE -> physique;
            case ESSENCE -> essence;
            case DIVINE_SENSE -> divineSense;
            case AGILITY -> agility;
            case COMPREHENSION -> comprehension;
            case DAO_HEART -> daoHeart;
        };
    }

    public Stats plus(Stat stat, int amount) {
        return switch (stat) {
            case PHYSIQUE -> new Stats(physique + amount, essence, divineSense, agility, comprehension, daoHeart);
            case ESSENCE -> new Stats(physique, essence + amount, divineSense, agility, comprehension, daoHeart);
            case DIVINE_SENSE -> new Stats(physique, essence, divineSense + amount, agility, comprehension, daoHeart);
            case AGILITY -> new Stats(physique, essence, divineSense, agility + amount, comprehension, daoHeart);
            case COMPREHENSION -> new Stats(physique, essence, divineSense, agility, comprehension + amount, daoHeart);
            case DAO_HEART -> new Stats(physique, essence, divineSense, agility, comprehension, daoHeart + amount);
        };
    }
}
