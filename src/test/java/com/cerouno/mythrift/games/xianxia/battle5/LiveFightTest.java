package com.cerouno.mythrift.games.xianxia.battle5;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Live play on battle5 (30-engine-switch.md, stage 2): the turn API, replay, several arts, items, fleeing, monsters. */
class LiveFightTest {

    /** A live character: attributes like the simulation's build of {@code like}, its own arts and levels, real gear. */
    static Fighter live(String name, int side, int layer, Map<String, Integer> arts, List<String> loadout, String like,
                        Gear.Weapon weapon, Gear.Armour armour) {
        Fighter f = new Fighter();
        f.name = name;
        f.side = side;
        f.level = layer;
        List<Kit> kits = new ArrayList<>();
        for (String a : arts.keySet()) kits.add(Sim5.kit(a));
        f.kit = new MultiKit(kits, loadout);
        f.arts = new LinkedHashMap<>(arts);
        f.p = Gear.profile(Sim5.build(like, layer, 1).profile().attrs(), layer, weapon, armour);
        f.maxHp = f.hp = f.p.maxHp();
        f.maxPa = f.pa = f.p.maxPa();
        f.maxSa = f.sa = f.p.maxSa();
        return f;
    }

    static Fighter monster(String name, MonsterKit kit, int layer, String like) {
        Fighter f = Sim5.fighter(Sim5.build(like, layer, 1), 1, name);
        f.kit = kit;
        return f;
    }

    static final Map<String, FightItem> ITEMS = Map.of(
            "heal_pill", FightItem.pill("heal_pill", "Blood Recovery Pill", 0.3, 0),
            "fire_talisman", FightItem.talisman("fire_talisman", "Fireball Talisman", 50, DamageType.FIRE, false, "burn", 1.0));

    static LiveFight.Setup setup(long seed, boolean flee) {
        Fighter me = live("You", 0, 15, Map.of("thunder", 15, "fire", 3), List.of(), "thunder",
                new Gear.Weapon(Gear.WeaponType.FOCUS, 2, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.LIGHT, 2, Gear.Grade.MID));
        me.pack.put("heal_pill", 2);
        me.pack.put("fire_talisman", 1);
        Fighter wolf = monster("Wolf", MonsterKit.PACK, 15, "spear");
        Fighter wolf2 = monster("Wolf 2", MonsterKit.PACK, 13, "spear");
        return new LiveFight.Setup(List.of(me, wolf, wolf2), 0, seed, 3, flee, ITEMS);
    }

    /** Plays the first non-End option each time, n moves. */
    static List<LiveFight.Move> greedy(LiveFight.Setup s, int n) {
        List<LiveFight.Move> moves = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            LiveFight.State st = LiveFight.play(s, moves);
            if (st.phase() != LiveFight.Phase.PLAYER_TURN) break;
            LiveFight.Option pick = st.options().stream().filter(o -> o.move().kind() == LiveFight.Move.Kind.SKILL).findFirst()
                    .orElse(st.options().getFirst());
            moves.add(pick.move());
        }
        return moves;
    }

    @Test
    void theSameSeedAndMovesGiveTheSameFight() {
        LiveFight.Setup s = setup(42, true);
        List<LiveFight.Move> moves = greedy(s, 12);
        LiveFight.State a = LiveFight.play(s, moves);
        LiveFight.State b = LiveFight.play(s, moves);
        assertEquals(a.log(), b.log());
        assertEquals(a.phase(), b.phase());
        for (int i = 0; i < a.fight().fs.size(); i++) assertEquals(a.fight().fs.get(i).hp, b.fight().fs.get(i).hp, 1e-9);
        // The setup's fighters are never touched by a replay
        assertEquals(s.fighters().getFirst().maxHp, s.fighters().getFirst().hp, 1e-9);
    }

    @Test
    void theFightStopsAtThePlayersTurnAndTakesOneMoveAtATime() {
        LiveFight.Setup s = setup(7, true);
        LiveFight.State st = LiveFight.play(s, List.of());
        assertEquals(LiveFight.Phase.PLAYER_TURN, st.phase());
        assertTrue(st.ap() > 0 && st.ap() <= Fight.AP);
        assertTrue(st.options().stream().anyMatch(o -> o.move().kind() == LiveFight.Move.Kind.GUARD));
        assertTrue(st.options().stream().anyMatch(o -> o.move().kind() == LiveFight.Move.Kind.END));
        // Guard spends the rest of the turn (the Guard rule, 18 November 2026): the next stop is the player's next turn,
        // with its armour brought back
        assertEquals(st.ap(), st.options().stream().filter(o -> o.move().kind() == LiveFight.Move.Kind.GUARD).findFirst().orElseThrow().ap());
        LiveFight.State after = LiveFight.play(s, List.of(LiveFight.Move.guard()));
        assertTrue(after.phase() != LiveFight.Phase.PLAYER_TURN || after.fight().round > st.fight().round, "the turn passed");
        assertTrue(after.player().guardedLastTurn || after.phase() != LiveFight.Phase.PLAYER_TURN);
        // A skill not learned isn't allowed
        assertThrows(IllegalArgumentException.class, () -> LiveFight.play(s, List.of(LiveFight.Move.skill("shroud", 0))));
    }

    @Test
    void endingTheTurnHandsItToTheOthers() {
        LiveFight.Setup s = setup(7, true);
        LiveFight.State st = LiveFight.play(s, List.of(LiveFight.Move.end()));
        assertEquals(LiveFight.Phase.PLAYER_TURN, st.phase());
        assertTrue(st.fight().round >= 2, "the next round");
    }

    @Test
    void severalArtsEachAtItsOwnLevel() {
        LiveFight.State st = LiveFight.play(setup(3, true), List.of());
        Fighter me = st.player();
        assertTrue(me.learned("thunder", 11));
        assertFalse(me.learned("fire", 8));
        assertTrue(me.hasArt("fire"));
        // Thunder's skills to Lv 15; Fire only Fire Palm and Fireball at Lv 3 (Ember Shroud is Lv 8)
        List<String> skills = st.options().stream().filter(o -> o.move().kind() == LiveFight.Move.Kind.SKILL).map(o -> o.move().skill()).distinct().toList();
        // A fighter with several arts names its skills art:skill (Fire and Corpse share "palm")
        assertTrue(skills.contains("fire:palm"));
        assertTrue(skills.contains("thunder:spark"));
        assertFalse(skills.contains("fire:shroud"));
        assertFalse(skills.contains("thunder:ride"), "Storm Ride is Thunder Lv 31");
        // Each art's resistances add up: Thunder's Lightning resistance at Lv 15 and Fire's at Lv 3
        assertTrue(me.res(DamageType.LIGHTNING) > 0);
        assertTrue(me.res(DamageType.FIRE) > 0);
    }

    @Test
    void aLoadoutLimitsTheSkills() {
        Fighter me = live("You", 0, 15, Map.of("thunder", 15, "fire", 3), List.of("spark", "palm"), "thunder", null, null);
        Fighter wolf = monster("Wolf", MonsterKit.PACK, 15, "spear");
        LiveFight.State st = LiveFight.play(new LiveFight.Setup(List.of(me, wolf), 0, 1, 2, true, ITEMS), List.of());
        List<String> skills = st.options().stream().filter(o -> o.move().kind() == LiveFight.Move.Kind.SKILL).map(o -> o.move().skill()).distinct().toList();
        // The loadout's two, beside the Strike everyone has (not one of the 8)
        assertEquals(List.of("strike", "thunder:spark", "fire:palm"), skills);
        List<String> nine = List.of("spark", "arc", "bolt", "step", "palm", "ball", "spark", "arc", "bolt");
        assertThrows(IllegalArgumentException.class, () -> new MultiKit(List.of(Sim5.kit("thunder"), Sim5.kit("fire")), nine));
    }

    @Test
    void aPillHealsForOneApAndIsUsedUp() {
        LiveFight.Setup s = setup(11, true);
        // Take a few hits first
        List<LiveFight.Move> moves = new ArrayList<>(List.of(LiveFight.Move.end(), LiveFight.Move.end()));
        LiveFight.State before = LiveFight.play(s, moves);
        assumeHurt(before);
        moves.add(LiveFight.Move.item("heal_pill", 0));
        LiveFight.State after = LiveFight.play(s, moves);
        assertEquals(before.ap() - 1, after.ap());
        assertTrue(after.player().hp > before.player().hp);
        assertEquals(1, after.player().pack.get("heal_pill"));
        // A talisman strikes an enemy and Burns it
        Fighter wolf = after.fight().get(1);
        moves.add(LiveFight.Move.item("fire_talisman", 1));
        LiveFight.State t = LiveFight.play(s, moves);
        Fighter w2 = t.fight().get(1);
        assertTrue(w2.hp + w2.pa + w2.sa < wolf.hp + wolf.pa + wolf.sa || !w2.alive);
        assertFalse(t.player().pack.containsKey("fire_talisman"));
        assertThrows(IllegalArgumentException.class, () -> {
            List<LiveFight.Move> m = new ArrayList<>(moves);
            m.add(LiveFight.Move.item("fire_talisman", 1));
            LiveFight.play(s, m);
        });
    }

    private static void assumeHurt(LiveFight.State st) {
        assertEquals(LiveFight.Phase.PLAYER_TURN, st.phase());
        assertTrue(st.player().hp < st.player().maxHp || st.player().pa < st.player().maxPa || st.player().sa < st.player().maxSa);
    }

    @Test
    void fleeingCostsTwoApAndIsNotAllowedInADeathFight() {
        LiveFight.Setup closed = setup(5, false);
        LiveFight.State st = LiveFight.play(closed, List.of());
        assertTrue(st.options().stream().noneMatch(o -> o.move().kind() == LiveFight.Move.Kind.FLEE));
        assertThrows(IllegalArgumentException.class, () -> LiveFight.play(closed, List.of(LiveFight.Move.flee())));
        // Open: some seed gets away
        boolean fled = false;
        for (long seed = 1; seed <= 20 && !fled; seed++) {
            LiveFight.Setup s = setup(seed, true);
            LiveFight.State r = LiveFight.play(s, List.of(LiveFight.Move.flee()));
            if (r.phase() == LiveFight.Phase.FLED) fled = true;
            else assertEquals(LiveFight.play(s, List.of()).ap() - 2, r.ap(), "a failed flight still costs 2 AP");
        }
        assertTrue(fled);
    }

    @Test
    void autoPlaysTheFightToTheEnd() {
        LiveFight.State st = LiveFight.play(setup(9, true), List.of(), true);
        assertNotEquals(LiveFight.Phase.PLAYER_TURN, st.phase());
        // Moves past the end of a fight are refused (30 rounds at most, so 100 End moves can't all be played)
        List<LiveFight.Move> ends = new ArrayList<>();
        for (int i = 0; i < 100; i++) ends.add(LiveFight.Move.end());
        assertThrows(IllegalArgumentException.class, () -> LiveFight.play(setup(9, true), ends));
    }

    @Test
    void everyMonsterFamilyFights() {
        for (MonsterKit.Family fam : MonsterKit.Family.values()) {
            Fighter beast = monster("Beast", MonsterKit.of(fam), 15, "brute");
            Fighter me = live("You", 0, 15, Map.of("spear", 15), List.of(), "spear",
                    new Gear.Weapon(Gear.WeaponType.SPEAR, 2, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.HEAVY, 2, Gear.Grade.MID));
            LiveFight.State st = LiveFight.play(new LiveFight.Setup(List.of(me, beast), 0, 3, 2, true, Map.of()), List.of(), true);
            assertNotEquals(LiveFight.Phase.PLAYER_TURN, st.phase(), fam.name());
            assertTrue(st.fight().usage.keySet().stream().anyMatch(k -> k.startsWith("monster_")), fam + " acted");
        }
    }

    @Test
    void gearFollowsTypeTierAndGrade() {
        Gear.Weapon spear = new Gear.Weapon(Gear.WeaponType.SPEAR, 2, Gear.Grade.HIGH);
        assertEquals(50, spear.attack(), 1e-9);
        Map<Attr, Double> attrs = Map.of(Attr.STRENGTH, 10.0, Attr.VITALITY, 10.0);
        Profile p = Gear.profile(attrs, 12, spear, new Gear.Armour(Gear.ArmourType.HEAVY, 2, Gear.Grade.LOW));
        assertEquals((10 + 50) * 0.9, p.physAtk(), 1e-9);
        assertEquals(0.75, p.pierce());
        assertEquals(150 * 0.75, p.maxPa(), 1e-9);
        assertEquals(20 + 10 * 20, p.maxHp(), 1e-9);
        // The same numbers as the simulation's build for the same attributes and its Mid gear
        Build b = Sim5.build("spear", 15, 1);
        Profile sim = b.profile();
        Profile live = Gear.profile(sim.attrs(), 15, new Gear.Weapon(Gear.WeaponType.SPEAR, 2, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.HEAVY, 2, Gear.Grade.MID));
        assertEquals(sim.maxHp(), live.maxHp(), 1e-9);
        assertEquals(sim.physAtk(), live.physAtk(), 1e-9);
        assertEquals(sim.maxPa(), live.maxPa(), 1e-9);
        assertEquals(sim.initiative(), live.initiative(), 1e-9);
    }

    @Test
    void theStatusViewShowsStatusesAndMechanics() {
        LiveFight.Setup s = setup(13, true);
        List<LiveFight.Move> moves = greedy(s, 8);
        LiveFight.State st = LiveFight.play(s, moves);
        List<StatusView> mine = st.statuses(st.player());
        assertTrue(mine.stream().anyMatch(v -> v.id().equals("heat")), "Fire's Heat is always shown");
        Fight f = st.fight();
        Fighter wolf = f.get(1);
        wolf.charge = 3;
        wolf.wetTurns = 2;
        List<StatusView> its = StatusView.of(f, wolf);
        assertTrue(its.stream().anyMatch(v -> v.id().equals("charge") && v.value() == 3));
        assertTrue(its.stream().anyMatch(v -> v.id().equals("wet") && v.turns() == 2));
    }

    @Test
    void aLongFightReplaysFastEnoughForARequest() {
        // A long fight: the player only guards, against two monsters
        Fighter me = live("You", 0, 25, Map.of("iron", 25), List.of(), "spear",
                new Gear.Weapon(Gear.WeaponType.FIST, 3, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.HEAVY, 3, Gear.Grade.HIGH));
        // Weak enemies: the fight runs to the round limit (30 rounds), the longest a fight can be
        Fighter a = monster("Bear", MonsterKit.BRUTE, 12, "brute");
        Fighter b = monster("Snake", MonsterKit.VENOMOUS, 12, "mage");
        LiveFight.Setup s = new LiveFight.Setup(List.of(me, a, b), 0, 99, 6, true, Map.of());
        List<LiveFight.Move> moves = new ArrayList<>();
        LiveFight.State st = LiveFight.play(s, moves);
        while (st.phase() == LiveFight.Phase.PLAYER_TURN && moves.size() < 70) {
            moves.add(st.player().guard ? LiveFight.Move.end() : LiveFight.Move.guard());
            st = LiveFight.play(s, moves);
        }
        int rounds = st.fight().round;
        assertTrue(rounds >= 25, "a long fight: " + rounds + " rounds");
        // Warm up, then time a full replay
        for (int i = 0; i < 3; i++) LiveFight.play(s, moves);
        long t0 = System.nanoTime();
        int n = 5;
        for (int i = 0; i < n; i++) LiveFight.play(s, moves);
        double ms = (System.nanoTime() - t0) / 1e6 / n;
        System.out.printf("Replay of %d moves, %d rounds, 3 fighters, beam 6: %.1f ms%n", moves.size(), rounds, ms);
        assertTrue(ms < 1000, "a replay took " + ms + " ms");
    }

    @Test
    void aFullPartyFightAtTheTopReplaysFastEnough() {
        // The worst case: three a side at Lv 55, every fighter on a full art (the planner plays them all)
        List<Fighter> fs = new ArrayList<>();
        String[][] party = {{"thunder", "thunder"}, {"spear", "spear"}, {"water", "water"}};
        String[][] foes = {{"corpse", "corpse"}, {"fire", "fire"}, {"saber", "saber"}};
        int id = 0;
        for (String[] p : party) {
            Fighter f = live("Ally " + id++, 0, 55, Map.of(p[0], 55), List.of(), p[1], null, null);
            fs.add(f);
        }
        for (String[] p : foes) {
            Fighter f = live("Foe " + id++, 1, 55, Map.of(p[0], 55), List.of(), p[1], null, null);
            fs.add(f);
        }
        LiveFight.Setup s = new LiveFight.Setup(fs, 0, 5, 6, true, Map.of());
        for (int i = 0; i < 2; i++) LiveFight.play(s, List.of(), true);
        long t0 = System.nanoTime();
        LiveFight.State st = LiveFight.play(s, List.of(), true);
        double ms = (System.nanoTime() - t0) / 1e6;
        System.out.printf("Full party fight, 6 fighters at Lv 55, %d rounds, beam 6: %.1f ms%n", st.fight().round, ms);
        assertTrue(ms < 1500, "a full replay took " + ms + " ms");
    }

    /** An artless fighter (a placeholder kit at level 0): it knows no technique, only Strike, Guard and items. */
    static Fighter artless(String name, int side, int layer, Gear.Weapon weapon) {
        // A Qi build with a focus, a Body build with anything else
        String like = weapon.type() == Gear.WeaponType.FOCUS ? "thunder" : "spear";
        return live(name, side, layer, Map.of("fist", 0), List.of(), like, weapon, new Gear.Armour(Gear.ArmourType.LIGHT, 1, Gear.Grade.LOW));
    }

    @Test
    void strikeIsAlwaysAnOptionForThePlayerAndArtlessFightersWinWithIt() {
        // The player with arts still sees Strike beside them
        LiveFight.State st = LiveFight.play(setup(3, true), List.of());
        assertTrue(st.options().stream().anyMatch(o -> "strike".equals(o.move().skill())), "the player can Strike");
        // An artless player: Strike is its attack, and it lands with its physical attack (a focus adds nothing to it)
        Fighter me = artless("You", 0, 8, new Gear.Weapon(Gear.WeaponType.BLADE, 1, Gear.Grade.MID));
        Fighter wolf = monster("Wolf", MonsterKit.PACK, 3, "spear");
        LiveFight.Setup s = new LiveFight.Setup(List.of(me, wolf), 0, 11, 3, true, ITEMS);
        LiveFight.State first = LiveFight.play(s, List.of());
        assertTrue(first.options().stream().anyMatch(o -> "strike".equals(o.move().skill())));
        assertTrue(first.options().stream().noneMatch(o -> o.move().kind() == LiveFight.Move.Kind.SKILL && !"strike".equals(o.move().skill())),
                "an artless fighter has no technique besides Strike");
        LiveFight.State end = LiveFight.play(s, List.of(), true);
        assertEquals(LiveFight.Phase.WON, end.phase(), "an artless Lv 8 player beats a Lv 3 wolf with Strike");
        assertTrue(end.log().stream().anyMatch(l -> l.contains("uses Strike")));
    }

    @Test
    void theAiStrikesOnlyWhenItKnowsNoTechnique() {
        Fight fight = new Fight(new ArrayList<>(List.of(
                artless("Artless", 0, 10, new Gear.Weapon(Gear.WeaponType.BLADE, 1, Gear.Grade.MID)),
                live("Adept", 1, 10, Map.of("thunder", 10), List.of(), "thunder",
                        new Gear.Weapon(Gear.WeaponType.FOCUS, 1, Gear.Grade.MID), new Gear.Armour(Gear.ArmourType.LIGHT, 1, Gear.Grade.MID)),
                monster("Wolf", MonsterKit.PACK, 10, "spear"))), 1, true);
        Planner p = new Planner(1);
        assertTrue(p.legal(fight, fight.fs.get(0), 4).stream().anyMatch(a -> a.skill() == Fight.STRIKE), "an artless fighter strikes");
        assertTrue(p.legal(fight, fight.fs.get(1), 4).stream().noneMatch(a -> a.skill() == Fight.STRIKE), "an art fighter's AI uses its art");
        assertTrue(p.legal(fight, fight.fs.get(2), 4).stream().noneMatch(a -> a.skill() == Fight.STRIKE), "a beast uses its own attacks");
        // An artless fighter's Strike is physical, even with a focus (the user's rule, 17 November 2026)
        Fighter mage = artless("Mage", 0, 10, new Gear.Weapon(Gear.WeaponType.FOCUS, 1, Gear.Grade.MID));
        assertEquals(DamageType.PHYSICAL, Planner.mainType(mage));
        assertEquals(DamageType.PHYSICAL, Planner.mainType(fight.fs.get(0)));
    }
}
