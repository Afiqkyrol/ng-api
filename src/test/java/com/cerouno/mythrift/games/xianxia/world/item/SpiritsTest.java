package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle5.Attr;
import com.cerouno.mythrift.games.xianxia.battle5.Gear;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SpiritsTest {

    private static void win(List<Spirits.Spirit> spirits, List<String> worn, Set<String> bound, Set<String> owned, int times) {
        for (int i = 0; i < times; i++) Spirits.onWin(spirits, worn, bound, owned);
    }

    @Test
    void aSpiritWakesAfterThirtyFightsWonWornOrFifteenSoulBound() {
        List<Spirits.Spirit> s = new ArrayList<>(List.of(Spirits.create("a", new Rng(1)), Spirits.create("b", new Rng(2))));
        win(s, List.of("a"), Set.of(), Set.of("a", "b"), 29);
        assertEquals(Spirits.Stage.DORMANT, s.get(0).stage);
        assertEquals(0, s.get(1).wins, "a treasure that isn't worn counts nothing");
        List<String> lines = Spirits.onWin(s, List.of("a"), Set.of(), Set.of("a", "b"));
        assertEquals(Spirits.Stage.AWAKENED, s.get(0).stage);
        assertEquals(1, lines.size());

        Spirits.Spirit bound = Spirits.create("c", new Rng(3));
        List<Spirits.Spirit> one = new ArrayList<>(List.of(bound));
        win(one, List.of("c"), Set.of("c"), Set.of("c"), 15);
        assertEquals(Spirits.Stage.AWAKENED, bound.stage);
    }

    @Test
    void onlyOneSpiritIsAwakeAtATime() {
        Spirits.Spirit a = Spirits.create("a", new Rng(1));
        a.stage = Spirits.Stage.AWAKENED;
        Spirits.Spirit b = Spirits.create("b", new Rng(2));
        List<Spirits.Spirit> s = new ArrayList<>(List.of(a, b));
        win(s, List.of("b"), Set.of(), Set.of("a", "b"), 40);
        assertEquals(Spirits.Stage.DORMANT, b.stage, "the other spirit is awake");
        win(s, List.of("b"), Set.of(), Set.of("b"), 1);
        assertEquals(Spirits.Stage.AWAKENED, b.stage, "once the awake one's treasure is gone, it can wake");
    }

    @Test
    void awareAtAHundredAndKindredNeedsABreakthrough() {
        Spirits.Spirit a = Spirits.create("a", new Rng(1));
        List<Spirits.Spirit> s = new ArrayList<>(List.of(a));
        win(s, List.of("a"), Set.of(), Set.of("a"), 100);
        assertEquals(Spirits.Stage.AWARE, a.stage);
        win(s, List.of("a"), Set.of(), Set.of("a"), 150);
        assertEquals(Spirits.Stage.AWARE, a.stage, "250 fights, but no breakthrough yet");
        assertEquals(1, Spirits.onBreakthrough(s, List.of("a")).size());
        assertEquals(Spirits.Stage.KINDRED, a.stage);
    }

    @Test
    void anAwakeSpiritFightsAGradeHigherAndAwareGrowsTheAttributes() {
        Spirits.Spirit s = Spirits.create("a", new Rng(1));
        Gear.Weapon w = new Gear.Weapon(Gear.WeaponType.SWORD, 4, Gear.Grade.MID);
        assertEquals(Gear.Grade.MID, Spirits.weapon(w, s).grade(), "dormant: nothing");
        s.stage = Spirits.Stage.AWAKENED;
        assertEquals(Gear.Grade.HIGH, Spirits.weapon(w, s).grade());
        assertEquals(Gear.Grade.PEAK, Spirits.weapon(new Gear.Weapon(Gear.WeaponType.SWORD, 4, Gear.Grade.PEAK), s).grade());
        Map<Attr, Double> base = new EnumMap<>(Attr.class);
        for (Attr a : Attr.values()) base.put(a, 100.0);
        assertEquals(100.0, Spirits.attrs(base, s, null).get(Attr.STRENGTH), 1e-9);
        s.stage = Spirits.Stage.AWARE;
        Map<Attr, Double> grown = Spirits.attrs(base, s, null);
        assertEquals(105.0, grown.get(Attr.STRENGTH), 1e-9);
        assertEquals(105.0, grown.get(Attr.ESSENCE), 1e-9);
        assertEquals(100.0, grown.get(Attr.VITALITY), 1e-9);
        s.stage = Spirits.Stage.KINDRED;
        assertEquals(105.0, Spirits.attrs(base, null, s).get(Attr.PHYSIQUE), 1e-9);
        assertEquals(110.25, Spirits.attrs(base, null, s).get(Attr.VITALITY), 1e-9);
    }

    @Test
    void onDeathASoulBoundSpiritRemembersAndAnyOtherFallsDormant() {
        Spirits.Spirit s = Spirits.create("a", new Rng(1));
        s.stage = Spirits.Stage.AWARE;
        s.wins = 120;
        Spirits.Spirit kept = Spirits.remembered(s, true);
        assertEquals(Spirits.Stage.AWARE, kept.stage);
        assertEquals(120, kept.wins);
        Spirits.Spirit lost = Spirits.remembered(s, false);
        assertEquals(Spirits.Stage.DORMANT, lost.stage);
        assertEquals(0, lost.wins);
        assertEquals(s.name, lost.name);
    }
}
