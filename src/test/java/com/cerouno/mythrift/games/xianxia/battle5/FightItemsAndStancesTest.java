package com.cerouno.mythrift.games.xianxia.battle5;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stage 4 part 2 (30-engine-switch.md): the three fight items that had no v0.5 counterpart (Berserk Pill, Antidote, Divine
 * Wind Talisman), a companion's stance leaning the planner, and the undead's and Heavenly Lightning's families.
 */
class FightItemsAndStancesTest {

    static final Map<String, FightItem> ITEMS = Map.of(
            "berserk", FightItem.rage("berserk", "Berserk Pill", 3, 0.25, 0.15),
            "antidote", FightItem.antidote("antidote", "Antidote Pill"),
            "wind", FightItem.flight("wind", "Divine Wind Talisman", 0.5));

    static Fighter me(int side) {
        return LiveFightTest.live("You", side, 15, Map.of("thunder", 15), List.of(), "thunder",
                new Gear.Weapon(Gear.WeaponType.FOCUS, 2, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.LIGHT, 2, Gear.Grade.MID));
    }

    static Fight fight(Fighter a, Fighter b) {
        Fight f = new Fight(List.of(a, b), 7, false);
        f.items = ITEMS;
        return f;
    }

    private static double flatHit(Fight f, Fighter from, Fighter to) {
        Fight.HitOpts o = Fight.HitOpts.effect();
        o.flat = 100;
        return f.hit(from, to, 0, DamageType.SPELL, o).dealt();
    }

    @Test
    void theBerserkPillDealsMoreAndTakesMore() {
        Fighter a = me(0);
        Fighter b = LiveFightTest.monster("Wolf", MonsterKit.PACK, 15, "spear");
        Fight plain = fight(a, b);
        double before = flatHit(plain, plain.get(a.id), plain.get(b.id));

        Fighter a2 = me(0);
        a2.pack.put("berserk", 1);
        Fighter b2 = LiveFightTest.monster("Wolf", MonsterKit.PACK, 15, "spear");
        Fight raged = fight(a2, b2);
        raged.useItem(raged.get(a2.id), "berserk", null);
        Fighter user = raged.get(a2.id);
        assertEquals(3, user.berserkRounds);
        assertEquals(before * 1.25, flatHit(raged, user, raged.get(b2.id)), 1e-6);
        double taken = flatHit(raged, raged.get(b2.id), user);
        double takenPlain = flatHit(plain, plain.get(b.id), plain.get(a.id));
        assertEquals(takenPlain * 1.15, taken, 1e-6);
    }

    @Test
    void theAntidoteWashesPoisonOut() {
        Fighter a = me(0);
        a.pack.put("antidote", 1);
        Fighter b = LiveFightTest.monster("Snake", MonsterKit.VENOMOUS, 15, "spear");
        Fight f = fight(a, b);
        Fighter user = f.get(a.id);
        f.corpsePoison(f.get(b.id), user, 1, 2, false);
        assertTrue(user.has("corpse_poison"));
        f.useItem(user, "antidote", null);
        assertFalse(user.has("corpse_poison"));
    }

    @Test
    void theDivineWindTalismanHelpsTheNextFleeOnly() {
        Fighter a = me(0);
        a.pack.put("wind", 1);
        // A peer, so the chance isn't at its floor or ceiling before the charm
        Fighter b = LiveFightTest.monster("Wolf", MonsterKit.PACK, 15, "thunder");
        Fight f = fight(a, b);
        Fighter user = f.get(a.id);
        double before = f.fleeChance(user);
        assertTrue(before > 0.1, "a peer's chance is above the floor: " + before);
        f.useItem(user, "wind", null);
        assertEquals(Math.min(0.95, before + 0.5), f.fleeChance(user), 1e-9);
        f.flee(user);
        assertEquals(0, user.fleeBonus, 1e-9);
    }

    @Test
    void aCompanionsStanceLeansWhatItValues() {
        Fighter lead = me(0);
        Fighter comp = me(0);
        comp.name = "Companion";
        Fighter wolf = LiveFightTest.monster("Wolf", MonsterKit.PACK, 15, "spear");
        Fighter wolf2 = LiveFightTest.monster("Wolf 2", MonsterKit.PACK, 15, "spear");
        Fight f = new Fight(List.of(lead, comp, wolf, wolf2), 3, false);
        Fighter l = f.get(lead.id), c = f.get(comp.id), w = f.get(wolf.id), w2 = f.get(wolf2.id);
        l.lastTarget = w.id;
        c.leaderId = l.id;

        // The valuer reads the stance as it weighs, so each is read while it holds
        c.stance = "FREE";
        Planner.Valuer free = new Planner.Valuer(f, 0, c);
        double freeW = free.weight(w), freeW2 = free.weight(w2), freeL = free.weight(l), freeC = free.weight(c);
        c.stance = "FOLLOW";
        Planner.Valuer follow = new Planner.Valuer(f, 0, c);
        assertTrue(follow.weight(w) > freeW, "FOLLOW favours the leader's target");
        assertEquals(freeW2, follow.weight(w2), 1e-9);

        c.stance = "PROTECT";
        Planner.Valuer protect = new Planner.Valuer(f, 0, c);
        assertEquals(2 * freeL, protect.weight(l), 1e-9);

        c.stance = "SUPPORT";
        Planner.Valuer support = new Planner.Valuer(f, 0, c);
        assertTrue(support.weight(c) > freeC);
        assertTrue(support.weight(w) < freeW);
    }

    @Test
    void heavenlyLightningNeverParalyzes() {
        Fighter a = me(0);
        Fighter bolt = LiveFightTest.monster("Bolt", MonsterKit.LIGHTNING, 15, "thunder");
        for (Skill s : MonsterKit.LIGHTNING.skills()) assertNotEquals("m_spark", s.id());
        LiveFight.State st = LiveFight.play(new LiveFight.Setup(List.of(a, bolt), 0, 11, 2, false, Map.of()), List.of(), true);
        assertFalse(st.log().stream().anyMatch(l -> l.contains("You is Paralyzed")), "no Paralyze from heaven's lightning");
        assertEquals(DamageType.LIGHTNING, MonsterKit.LIGHTNING.mainType());
    }
}
