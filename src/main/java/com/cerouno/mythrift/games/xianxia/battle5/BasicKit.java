package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.List;

/**
 * A baseline fighter with no art's mechanic: three attacks right on the damage budget (100% for 1 AP, 220% for 2,
 * 350% for 3). A Brute strikes physical, a Mage casts plain spells. The arts are measured against it: an art that
 * can't beat a peer Brute or Mage is too weak.
 */
public final class BasicKit implements Kit {

    public static final BasicKit BRUTE = new BasicKit("brute", DamageType.PHYSICAL);
    public static final BasicKit MAGE = new BasicKit("mage", DamageType.SPELL);

    private final String id;
    private final DamageType type;
    private final List<Skill> skills;

    private BasicKit(String id, DamageType type) {
        this.id = id;
        this.type = type;
        this.skills = List.of(
                new Skill("strike", "Strike", "damage", 1, 0, 1, true),
                new Skill("heavy", "Heavy Blow", "damage", 2, 1, 1, true),
                new Skill("crush", "Crushing Blow", "damage", 3, 3, 1, true));
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public DamageType mainType() {
        return type;
    }

    @Override
    public List<Skill> skills() {
        return skills;
    }

    @Override
    public void use(Fight fight, Fighter self, Skill skill, Fighter target) {
        double pct = switch (skill.id()) {
            case "heavy" -> 2.2;
            case "crush" -> 3.5;
            default -> 1.0;
        };
        fight.hit(self, target, pct, type, Fight.HitOpts.single());
        self.lastTarget = target.id;
    }
}
