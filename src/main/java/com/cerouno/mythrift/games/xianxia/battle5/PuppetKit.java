package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/** A corpse puppet: no skills of its own; it strikes at the end of its owner's turn (CorpseKit). */
public final class PuppetKit implements Kit {

    public static final PuppetKit INSTANCE = new PuppetKit();

    @Override
    public String id() {
        return "puppet";
    }

    @Override
    public DamageType mainType() {
        return DamageType.PHYSICAL;
    }

    @Override
    public List<Skill> skills() {
        return List.of();
    }

    @Override
    public double perTurnPct(Fighter self) {
        return 0;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter target) {
    }
}
