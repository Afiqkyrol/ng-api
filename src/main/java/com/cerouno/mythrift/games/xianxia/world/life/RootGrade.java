package com.cerouno.mythrift.games.xianxia.world.life;

/** Spirit root grade by number of roots: Qi Refining's speed (docs/games/xianxia/08-origins-and-roots.md). */
public enum RootGrade {
    NONE("No spirit root", 0), HEAVENLY("Heavenly root", 1.5), EARTH("Earth root", 1.2), HUMAN("Human root", 1.0),
    MIXED("Mixed root", 0.7);

    private final String label;
    private final double speed;

    RootGrade(String label, double speed) {
        this.label = label;
        this.speed = speed;
    }

    public static RootGrade of(int roots) {
        return switch (roots) {
            case 0 -> NONE;
            case 1 -> HEAVENLY;
            case 2 -> EARTH;
            case 3 -> HUMAN;
            default -> MIXED;
        };
    }

    public String label() {
        return label;
    }

    public double speed() {
        return speed;
    }
}
