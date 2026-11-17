package com.cerouno.mythrift.games.xianxia.battle5;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Battle5Test {

    private static Fight duel(String a, String b, int level) {
        List<Fighter> fs = new ArrayList<>();
        fs.add(Sim5.fighter(Sim5.build(a, level, 1), 0, "A"));
        fs.add(Sim5.fighter(Sim5.build(b, level, 1), 1, "B"));
        Fight f = new Fight(fs, 1, true);
        f.setup();
        return f;
    }

    private static Fight.HitOpts flat(double amount) {
        Fight.HitOpts o = Fight.HitOpts.effect();
        o.flat = amount;
        return o;
    }

    @Test
    void theProfileFollowsTheStatsFormulas() {
        Profile p = Sim5.build("thunder", 1, 1).profile();
        // 10 starting points + 1 for layer 1; the root bonus 1 split 2:1:1
        double vit = 11 * 25.0 / 100 + 0.5;
        assertEquals(20 + vit * 20, p.maxHp(), 1e-9);
        assertEquals(11 * 0.40 + 0.25 + 8, p.spellAtk(), 1e-9);
        assertEquals(0, p.pierce());
        assertEquals(0.75, Sim5.build("spear", 1, 1).profile().pierce());
    }

    @Test
    void armourSoaksItsOwnTypeAndPiercingGoesStraightToHp() {
        Fight f = duel("brute", "brute", 15);
        Fighter b = f.get(1);
        double hp = b.hp, pa = b.pa, sa = b.sa;
        Fight.HitOpts o = flat(100);
        o.pierce = 0.75;
        f.hit(f.get(0), b, 0, DamageType.PHYSICAL, o);
        assertEquals(hp - 75, b.hp, 1e-9);
        assertEquals(pa - 25, b.pa, 1e-9);
        assertEquals(sa, b.sa, 1e-9);
    }

    @Test
    void damagePastTheArmourSpillsIntoHp() {
        Fight f = duel("brute", "brute", 5);
        Fighter b = f.get(1);
        double hp = b.hp, sa = b.sa;
        f.hit(f.get(0), b, 0, DamageType.SPELL, flat(sa + 10));
        assertEquals(0, b.sa, 1e-9);
        assertEquals(hp - 10, b.hp, 1e-9);
    }

    @Test
    void elementResistanceLowersThatElementBeforeArmour() {
        Fight f = duel("brute", "thunder", 60);
        Fighter t = f.get(1);
        assertEquals(0.45, t.res(DamageType.LIGHTNING), 1e-9);
        assertEquals(0.40, t.paralyzeRes, 1e-9);
        assertEquals(-0.30, t.res(DamageType.EARTH), 1e-9);
        double sa = t.sa;
        f.hit(f.get(0), t, 0, DamageType.LIGHTNING, flat(100));
        assertEquals(sa - 55, t.sa, 1e-9);
    }

    @Test
    void guardLowersHitsButNotDamageOverTime() {
        Fight f = duel("brute", "brute", 15);
        Fighter me = f.get(0), b = f.get(1);
        f.execute(b, new Planner.Action(Fight.GUARD, b.id));
        assertTrue(b.guard);
        double before = b.sa + b.hp;
        f.hit(me, b, 0, DamageType.SPELL, flat(100));
        assertEquals(before - 75, b.sa + b.hp, 1e-9);
        double before2 = b.sa + b.hp;
        Fight.HitOpts tick = flat(100);
        tick.dot = true;
        f.hit(me, b, 0, DamageType.SPELL, tick);
        assertEquals(before2 - 100, b.sa + b.hp, 1e-9);
        assertTrue(new Planner(4).legal(f, me, Fight.AP).stream().anyMatch(a -> a.skill() == Fight.GUARD));
    }

    @Test
    void lightningBoltSpendsTheTargetsCharge() {
        Fight f = duel("thunder", "brute", 15).copyForPlanning();
        Fighter me = f.get(0), b = f.get(1);
        b.charge = 5;
        f.execute(me, new Planner.Action(ThunderKit.BOLT, b.id));
        assertEquals(0, b.charge);
        assertEquals(4, me.cd.get("bolt"));
    }

    @Test
    void spearMomentumBuildsOnTheMarkAndDropsToOneOnAnother() {
        Fight f = duel("spear", "brute", 5);
        Fighter me = f.get(0), b = f.get(1);
        SpearKit k = SpearKit.INSTANCE;
        k.gain(f, me, b, 1);
        assertEquals(b.id, me.mark);
        assertEquals(1, me.momentum);
        k.gain(f, me, b, 1);
        k.gain(f, me, b, 1);
        assertEquals(3, me.momentum);
        Fighter other = f.add(Sim5.fighter(Sim5.build("brute", 5, 1), 1, "C"));
        k.gain(f, me, other, 1);
        assertEquals(1, me.momentum);
        assertEquals(other.id, me.mark);
    }

    @Test
    void raisingAPuppetSpendsACorpseFromTheCoffin() {
        Fight f = duel("corpse", "brute", 15);
        Fighter me = f.get(0);
        assertEquals(2, me.coffin);
        f.execute(me, new Planner.Action(CorpseKit.RAISE, me.id));
        assertEquals(1, me.coffin);
        List<Fighter> pups = f.puppetsOf(me);
        assertEquals(1, pups.size());
        assertEquals(CorpseKit.PUPPET_HP * me.maxHp, pups.getFirst().maxHp, 1e-9);
        assertTrue(pups.getFirst().summon);
    }

    @Test
    void aFightEndsWithAWinnerAndThePlannerOnlyPicksLegalActions() {
        for (String a : Sim5.ARTS) {
            Fight f = duel(a, "mage", 35);
            Planner planner = new Planner(4);
            for (Planner.Action act : planner.legal(f, f.get(0), Fight.AP)) {
                assertTrue(f.get(0).learned(act.skill().level()));
                assertTrue(act.skill().ap() <= Fight.AP);
            }
            int w = new Fight(List.of(Sim5.fighter(Sim5.build(a, 35, 1), 0, "A"),
                    Sim5.fighter(Sim5.build("mage", 35, 1), 1, "B")), 7, false).run(planner);
            assertTrue(w >= -1 && w <= 1);
        }
    }

    @Test
    void ironBodyTempersFromHitsAndATauntLimitsTargets() {
        Fight f = duel("brute", "iron", 15);
        Fighter b = f.get(0), iron = f.get(1);
        f.hit(b, iron, 0, DamageType.PHYSICAL, flat(100));
        assertEquals(40, iron.tempering, 1e-9);
        Fight.HitOpts dot = flat(100);
        dot.dot = true;
        f.hit(b, iron, 0, DamageType.PHYSICAL, dot);
        assertEquals(40, iron.tempering, 1e-9);
        b.tauntBy = iron.id;
        assertEquals(List.of(iron), f.targetableEnemies(b));
    }

    @Test
    void ironSkinCapsASingleHit() {
        Fight f = duel("brute", "iron", 15);
        Fighter b = f.get(0), iron = f.get(1);
        iron.ironSkinTurns = 1;
        iron.ironSkinBy = iron.id;
        double before = iron.hp + iron.pa;
        f.hit(b, iron, 0, DamageType.PHYSICAL, flat(iron.maxHp));
        assertEquals(0.15 * iron.maxHp, before - iron.hp - iron.pa, 1e-6);
    }

    @Test
    void burnStacksToThreeAndSteamPutsNoBurn() {
        Fight f = duel("fire", "brute", 15);
        Fighter fire = f.get(0), b = f.get(1);
        f.burn(fire, b, 5, 3, 3, 1, false);
        assertEquals(3, f.burnStacks(b));
        Fighter c = f.get(1);
        c.dots.clear();
        c.wetTurns = 2;
        double before = c.hp + c.sa;
        f.hit(fire, c, 0, DamageType.FIRE, flat(100));
        assertEquals(0, c.wetTurns);
        assertTrue(c.steamBlock);
        f.burn(fire, c, 1, 3, 3, 1, false);
        assertEquals(0, f.burnStacks(c));
        assertTrue(before - c.hp - c.sa < 100);
    }

    @Test
    void fistComboGrowsFasterOnAVariedChainAndEndsWithTheTurn() {
        Fight f = duel("fist", "brute", 5);
        Fighter fist = f.get(0);
        FistKit k = FistKit.INSTANCE;
        k.chain(fist, FistKit.JAB, 0);
        assertEquals(1, fist.combo, 1e-9);
        fist.lastFist = "jab";
        k.chain(fist, FistKit.PALM, 0);
        assertEquals(3, fist.combo, 1e-9);
        assertEquals(1 + 3 * FistKit.PER, k.damageMult(f, fist, DamageType.PHYSICAL, false), 1e-9);
        k.turnEnd(f, fist);
        assertEquals(0, fist.combo, 1e-9);
    }

    @Test
    void fiveChillFreezesAndAPhysicalHitShattersForDouble() {
        Fight f = duel("ice", "brute", 5);
        Fighter ice = f.get(0), b = f.get(1);
        f.chill(ice, b, 5);
        assertEquals(1, b.frozenTurns);
        assertEquals(0, b.chill);
        // Thawed for a turn once it ends; while Frozen it gains no Chill
        f.chill(ice, b, 2);
        assertEquals(0, b.chill);
        double before = b.hp + b.pa;
        f.hit(ice, b, 0, DamageType.PHYSICAL, flat(10));
        assertEquals(20, before - b.hp - b.pa, 1e-9);
        assertEquals(0, b.frozenTurns);
    }

    @Test
    void sunderedArmourSoaksWorseAndUnspentApBecomesHeft() {
        Fight f = duel("brute", "saber", 15);
        Fighter b = f.get(0), saber = f.get(1);
        double pa = b.pa, hp = b.hp;
        b.sunderTurns = 2;
        b.sunder = 0.45;
        f.hit(saber, b, 0, DamageType.PHYSICAL, flat(100));
        assertEquals(pa - 145, b.pa, 1e-6);
        assertEquals(hp, b.hp, 1e-9);
        saber.apLeft = 2;
        f.endTurn(saber);
        assertEquals(2, saber.heft, 1e-9);
    }

    @Test
    void flyingSwordsGuardAloftAndWoundEmbedded() {
        Fight f = duel("sword", "brute", 15);
        Fighter sw = f.get(0), b = f.get(1);
        assertEquals(4, sw.swordsMax);
        assertEquals(4, sw.swordsAloft);
        // Aloft swords guard: −2.5% each
        assertEquals(0.9, sw.kit.damageTakenMult(f, sw, DamageType.PHYSICAL), 1e-9);
        // Planting a sword moves it from the guard into the host
        SwordKit.INSTANCE.embed(sw, b, 1);
        assertEquals(3, sw.swordsAloft);
        assertEquals(1, b.embedded);
        assertEquals(sw.id, b.embeddedBy);
        // Recall brings it back aloft
        SwordKit.INSTANCE.recall(f, sw, false);
        assertEquals(4, sw.swordsAloft);
        assertEquals(0, b.embedded);
    }

    @Test
    void aBondedCompanionHitsTenPercentHarderWhileItsLeaderIsBelowHalf() {
        List<Fighter> fs = new ArrayList<>();
        fs.add(Sim5.fighter(Sim5.build("brute", 15, 1), 0, "Leader"));
        fs.add(Sim5.fighter(Sim5.build("brute", 15, 1), 0, "Guardian"));
        fs.add(Sim5.fighter(Sim5.build("brute", 15, 1), 1, "Foe"));
        Fight f = new Fight(fs, 1, true);
        f.setup();
        Fighter lead = f.get(0), guard = f.get(1), foe = f.get(2);
        guard.leaderId = 0;
        guard.guardian = true;
        double before = foe.hp + foe.pa;
        f.hit(guard, foe, 0, DamageType.PHYSICAL, flat(100));
        double whole = before - foe.hp - foe.pa;
        lead.hp = 0.4 * lead.maxHp;
        before = foe.hp + foe.pa;
        f.hit(guard, foe, 0, DamageType.PHYSICAL, flat(100));
        assertEquals(whole * 1.1, before - foe.hp - foe.pa, 1e-6);
    }

    @Test
    void bloodPaysInHpDrinksBleedsAndClots() {
        Fight f = duel("blood", "brute", 25);
        Fighter bl = f.get(0), b = f.get(1);
        BloodKit k = BloodKit.INSTANCE;
        // The Blood Price: Crimson Rend costs 2.5% of max HP, paid before it strikes; it can't take you below 1 HP
        double hp = bl.hp;
        k.pay(f, bl, BloodKit.REND);
        assertEquals(hp - 0.025 * bl.maxHp, bl.hp, 1e-6);
        assertEquals(0.025, bl.bloodPaid, 1e-9);
        bl.hp = 1;
        assertFalse(k.usable(f, bl, BloodKit.REND, b));
        assertTrue(k.usable(f, bl, BloodKit.COAG, bl));
        // Drinking a Bleed: the rest of it lands at once, and heals what it dealt (x1.2 from Gorge, Lv 23)
        Fighter.Dot bleed = new Fighter.Dot();
        bleed.kind = "bleed";
        bleed.type = DamageType.PHYSICAL;
        bleed.sourceId = bl.id;
        bleed.turns = 3;
        bleed.amount = 10;
        bleed.straight = true;
        b.dots.add(bleed);
        double foe = b.hp;
        // Bloodlust and Blood Debt count on it, as on all of Blood's damage (at 1 HP, Bloodlust is at its cap)
        double m = k.damageMult(f, bl, DamageType.PHYSICAL, false);
        k.drink(f, bl, b, 1.2);
        assertEquals(foe - 30 * m, b.hp, 1e-6);
        assertEquals(1 + 30 * m * 1.2, bl.hp, 1e-6);
        assertFalse(b.has("bleed"));
        // Drained: healing received is halved
        b.drainedTurns = 2;
        b.hp = 100;
        f.heal(b, 40);
        assertEquals(120, b.hp, 1e-9);
        // Coagulate: a hit lands at −60% now; a quarter of what it held back (Scabbed, Lv 9) comes back as a Clot over 2 turns
        bl.hp = bl.maxHp;
        bl.coagTurns = 1;
        double before = bl.hp + bl.pa;
        f.hit(b, bl, 0, DamageType.PHYSICAL, flat(100));
        assertEquals(40, before - bl.hp - bl.pa, 1e-6);
        Fighter.Dot clot = bl.dots.stream().filter(d -> d.kind.equals("clot")).findFirst().orElseThrow();
        assertEquals(2, clot.turns);
        assertEquals(7.5, clot.amount, 1e-6);
    }
}
