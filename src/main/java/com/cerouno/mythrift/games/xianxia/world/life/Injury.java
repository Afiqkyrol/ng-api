package com.cerouno.mythrift.games.xianxia.world.life;

/** Injury tiers (docs/games/xianxia/06-progression.md, Defeat and injuries). */
public enum Injury {
    // Days roughly tripled (user, 18 November 2026: was 3 / 10 / 30), so healing, and a Water root's quicker mending, matter
    LIGHT("Light", 0.10, 7), HEAVY("Heavy", 0.25, 30), CRIPPLING("Crippling", 0.40, 90);

    private final String label;
    private final double statPenalty;
    private final int days;

    Injury(String label, double statPenalty, int days) {
        this.label = label;
        this.statPenalty = statPenalty;
        this.days = days;
    }

    public String label() {
        return label;
    }

    /** All stats are lowered by this share while injured. */
    public double statPenalty() {
        return statPenalty;
    }

    public int days() {
        return days;
    }

    /** A new injury while injured goes up one tier. */
    public Injury worse() {
        return this == LIGHT ? HEAVY : CRIPPLING;
    }

    /** Heavy and Crippling injuries stop breakthrough attempts. */
    public boolean blocksBreakthrough() {
        return this != LIGHT;
    }
}
