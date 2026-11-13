package com.cerouno.mythrift.games.xianxia.world.life;

/** Body constitution: Body Refining's speed (docs/games/xianxia/08-origins-and-roots.md). */
public enum Constitution {
    ORDINARY(1.0), STRONG(1.2), RARE(1.5);

    /** The small perks a Rare constitution can have. */
    public static final String[] RARE_PERKS = {"Vajra Bone", "Nine Yang Body", "Myriad Poison Body", "Heavenly Blood Body", "Wind Spirit Body"};

    private final double speed;

    Constitution(double speed) {
        this.speed = speed;
    }

    public double speed() {
        return speed;
    }
}
