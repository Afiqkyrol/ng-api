package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** What each person has (the player, 2 Dec): ranges by position and realm, carried and at home, regrowth, gifts and taking. */
class CultivationWealthTest {

    private static final int DAY = 400;

    private static StoryCast.Card card(long id, String name, String role) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        c.role = role;
        return c;
    }

    private static Sheet person(long id, String name, int realm) {
        return Cultivation.withMoney(Cultivation.typical(card(id, name, null), realm, realm == 0 ? 0 : 3, DAY), Money.ZERO);
    }

    private static Sheet hero() {
        return new Sheet(null, "Lin Feng", 1, 5, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null, List.of(),
                List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
    }

    private static CultState state(List<Sheet> people, Map<Long, Integer> close) {
        CultState c = new CultState(hero(), people, 600, 5760, DAY, List.of(), List.of(), null, null, null, null, null, null, null);
        Fx fx = c.fxOrEmpty();
        return c.withFx(new Fx(close, fx.welcome(), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    @Test
    void everyTierLandsInItsRangeAndEqualsDiffer() {
        for (String t : CultivationWealth.MORTAL) {
            long[] r = CultivationWealth.range(t, 0);
            for (double p : new double[]{0, 0.3, 1}) assertThat(CultivationWealth.target(t, 0, p)).isBetween(Math.max(1, r[0]), r[1]);
        }
        assertThat(CultivationWealth.range("outer", 1)).containsExactly(2 * CultivationWealth.LOW, 10 * CultivationWealth.LOW);
        assertThat(CultivationWealth.range("elder", 2)).containsExactly(200 * CultivationWealth.LOW, 1000 * CultivationWealth.LOW);
        // two 3rd-layer outer disciples
        List<StoryCast.Card> cards = List.of(card(1, "Zhou Tai", "outer disciple"), card(2, "Wu Lei", "outer disciple"));
        CultState c = state(List.of(person(1, "Zhou Tai", 1), person(2, "Wu Lei", 1)), Map.of());
        c = CultivationWealth.settle(79, c, cards, DAY, Map.of(1L, "outer", 2L, "outer"), new boolean[1]);
        long a = CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), cards.get(0));
        long b = CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 2L), cards.get(1));
        assertThat(a).isNotEqualTo(b);
        long[] r = CultivationWealth.range("outer", 1);
        assertThat(a).isBetween(r[0] - 20 * CultivationWealth.GOLD, r[1] + CultivationWealth.LOW);
        // stones mostly at home, a cultivator's gold mostly on them
        assertThat(CultivationWealth.stones(cards.get(0).home)).isGreaterThan(0);
    }

    @Test
    void anUnclearRoleIsTheMiddleAndMortalsHoldCoinsOnly() {
        assertThat(CultivationWealth.fit("unsure", true)).isEqualTo("common");
        assertThat(CultivationWealth.fit("unsure", false)).isEqualTo("outer");
        assertThat(CultivationWealth.fit("elder", true)).isEqualTo("common");
        List<StoryCast.Card> cards = new ArrayList<>(List.of(card(3, "Old Wei", "a wanderer"), card(4, "Lady Qin", "head of the Qin house")));
        CultState c = state(List.of(person(3, "Old Wei", 0), person(4, "Lady Qin", 0)), Map.of());
        c = CultivationWealth.settle(79, c, cards, DAY, Map.of(3L, "unsure", 4L, "great"), new boolean[1]);
        assertThat(cards.get(0).wealthTier).isEqualTo("common");
        Sheet wei = Cultivation.sheetOf(c.peopleOrEmpty(), 3L);
        assertThat(CultivationWealth.stones(wei.moneyOrZero()) + CultivationWealth.stones(cards.get(0).home)).isZero();
        // only a great house keeps a few stones, as heirlooms at home
        assertThat(CultivationWealth.stones(cards.get(1).home)).isBetween(1L, 5L);
        assertThat(CultivationWealth.word(CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 4L), cards.get(1)))).isIn("rich", "very rich", "well-off");
    }

    @Test
    void whatIsLostComesBackOverASeasonAndAPromotionGrowsIt() {
        List<StoryCast.Card> cards = List.of(card(1, "Zhou Tai", "outer disciple"));
        CultState c = CultivationWealth.settle(79, state(List.of(person(1, "Zhou Tai", 1)), Map.of()), cards, DAY, Map.of(1L, "outer"), new boolean[1]);
        long full = CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), cards.get(0));
        // robbed of everything
        List<Sheet> robbed = new ArrayList<>(List.of(Cultivation.withMoney(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), Money.ZERO)));
        cards.get(0).home = Money.ZERO;
        c = state(robbed, Map.of());
        c = CultivationWealth.settle(79, c, cards, DAY + 45, Map.of(), new boolean[1]);
        long half = CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), cards.get(0));
        assertThat(half).isBetween(full / 3, full * 2 / 3 + CultivationWealth.LOW);
        c = CultivationWealth.settle(79, c, cards, DAY + 200, Map.of(), new boolean[1]);
        assertThat(CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), cards.get(0))).isBetween(full - CultivationWealth.LOW, full + CultivationWealth.LOW);
        // made an elder: grows toward the elder's range
        c = CultivationWealth.settle(79, c, cards, DAY + 200, Map.of(1L, "elder"), new boolean[1]);
        c = CultivationWealth.settle(79, c, cards, DAY + 400, Map.of(), new boolean[1]);
        assertThat(CultivationWealth.total(Cultivation.sheetOf(c.peopleOrEmpty(), 1L), cards.get(0))).isGreaterThan(full * 5);
    }

    /** Story 79: hostile Zhou Tai "gave" 3 low-grade stones; it became 50 silver. */
    @Test
    void zhouTaisThreeStonesAsAGiftAndAsExtortion() {
        List<StoryCast.Card> cards = new ArrayList<>(List.of(card(1, "Zhou Tai", "outer disciple")));
        CultState c = CultivationWealth.settle(79, state(List.of(person(1, "Zhou Tai", 1)), Map.of(1L, -2)), cards, DAY, Map.of(1L, "outer"), new boolean[1]);
        Coins three = new Coins(0L, 0L, 0L, 3L, 0L, 0L, 0L);
        // as a gift: someone hostile parts with 1% of all they have, in stones or not at all, never silver
        var gift = CultivationEffects.apply(79, c, List.of(new Effect("money", "gift", "Zhou Tai", "money", null, null, null, "gain", null, three,
                null, null, null, "chat", null, null)), cards, DAY, null);
        Money hero = gift.state().hero().moneyOrZero();
        assertThat(hero.silver() + hero.gold() + hero.copper()).isZero();
        assertThat(gift.reconcile()).anySatisfy(l -> assertThat(l).contains("Zhou Tai"));
        // taken by threat: what he carries of stones, whatever he feels; he thinks less of him and keeps away
        Sheet zt = Cultivation.sheetOf(c.peopleOrEmpty(), 1L);
        long hadStones = CultivationWealth.stones(zt.moneyOrZero());
        var taken = CultivationEffects.apply(79, c, List.of(new Effect("money", "loot", "Zhou Tai", "money", null, null, null, "gain", null, three,
                null, null, null, "chat", null, null)), cards, DAY, null);
        assertThat(CultivationWealth.stones(taken.state().hero().moneyOrZero())).isEqualTo(Math.min(3, hadStones));
        assertThat(CultivationWealth.stones(Cultivation.sheetOf(taken.state().peopleOrEmpty(), 1L).moneyOrZero())).isEqualTo(hadStones - Math.min(3, hadStones));
        assertThat(cards.get(0).extorted).isEqualTo(1);
        assertThat(CultivationSpace.visitChance(taken.state(), cards.get(0), true)).isZero();
        // the narrator hears what he has
        assertThat(CultivationWealth.meansLine(c, cards)).startsWith("WHAT THE PEOPLE HERE HAVE").contains("Zhou Tai carries");
    }

    @Test
    void aCutKeepsItsMoney() {
        Money stones = new Money(0, 0, 0, 3, 0, 0, 0);
        assertThat(CultivationEffects.shrunk(stones, 0.5)).isEqualTo(new Money(0, 0, 0, 1, 0, 0, 0));
        assertThat(CultivationEffects.shrunk(stones, 0.01)).isEqualTo(Money.ZERO);
        assertThat(CultivationEffects.shrunk(new Money(0, 0, 2, 0, 0, 0, 0), 0.25)).isEqualTo(new Money(0, 50, 0, 0, 0, 0, 0));
        assertThat(CultivationEffects.limitKinds(stones, new Money(0, 0, 12, 1, 0, 0, 0))).isEqualTo(new Money(0, 0, 0, 1, 0, 0, 0));
    }
}
