package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.world.Change;
import com.cerouno.mythrift.games.ng.world.ChangeLines;
import com.cerouno.mythrift.games.ng.world.World;
import com.cerouno.mythrift.games.ng.world.WorldRules;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** v2's bridge: the blocks' changes reach the sheet, home and sect through today's effects, and the cards stay in step. */
class CultivationWorldTest {

    private static final int DAY = 400;

    private static CultState state(long copper, List<Item> items) {
        Sheet h = new Sheet(null, "Lin Feng", 1, 1, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null, List.of(),
                items, 0.0, List.of(), new Money(copper, 0, 0, 0, 0, 0, 0), Map.of(), 0, null, false, null);
        return new CultState(h, List.of(), 600, 5760, DAY, List.of(), List.of(), null, null, null, null, null, null, null);
    }

    private static StoryCast.Card card(long id, String name, String label, String role) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.label = label;
        c.nameKnown = name != null;
        c.role = role;
        c.status = "alive";
        return c;
    }

    private static CultState applied(CultState c, World w, List<Change> changes, List<StoryCast.Card> cards) {
        var ctx = WorldRules.Ctx.at(DAY, 600, "memory").withHero(CultivationWorld.heroCopper(c), CultivationWorld.heroItems(c));
        WorldRules.Batch b = WorldRules.applyAll(w, changes, ctx);
        CultUpdate u = CultivationWorld.withBridged(null, CultivationWorld.bridge(b, w));
        return Cultivation.apply(1L, c, u, DAY, DAY, cards, null, "I bow to Elder Han", null).state();
    }

    @Test
    void theSectCaveAndTheJoinBecomeHisSectAndADwellersHome() {
        CultState c = state(0, List.of());
        World w = CultivationWorld.seed(c, "Lin Feng");
        List<StoryCast.Card> cards = List.of(card(9, "Elder Han", null, "outer elder of the Azure Mist Sect"));
        w = CultivationWorld.syncCards(w, cards);
        List<Change> lines = ChangeLines.split("""
                Story.
                ===CHANGES===
                lend: Elder Han -> Lin Feng | Black Lotus Cave | the Azure Mist Sect's, while he is a member
                join: Lin Feng | Azure Mist Sect | core candidate
                """).changes();
        List<Change> ordered = List.of(lines.get(1), lines.get(0));
        CultState after = applied(c, w, ordered, cards);
        assertThat(after.fxOrEmpty().sect()).isEqualTo("Azure Mist Sect");
        assertThat(after.fxOrEmpty().rank()).isEqualTo("core");
        assertThat(after.space()).isNotNull();
        assertThat(after.space().name()).isEqualTo("Black Lotus Cave");
        assertThat(after.space().holding()).isEqualTo("dweller");
        assertThat(after.space().owner()).isEqualTo("Azure Mist Sect");
    }

    @Test
    void giftsPaymentsAndUseReachTheSheet() {
        CultState c = state(500, List.of(new Item("Qi Gathering Pill", "pill:cultivation", 1, null, 2)));
        World w = CultivationWorld.seed(c, "Lin Feng");
        List<StoryCast.Card> cards = List.of(card(5, "Bao Hu", null, "tea seller"));
        w = CultivationWorld.syncCards(w, cards);
        CultState after = applied(c, w, List.of(
                Change.pay("Lin Feng", "Bao Hu", 15),
                Change.of("give").from("world").to("Lin Feng").thing("Spirit Grass").count(3).sort("material").grade("Mortal-low").build(),
                Change.of("give").from("Lin Feng").to("world").thing("Qi Gathering Pill").count(1).build()), cards);
        assertThat(after.hero().moneyOrZero().copper() + after.hero().moneyOrZero().silver() * 100).isEqualTo(485);
        assertThat(after.hero().itemsOrEmpty()).anySatisfy(i -> {
            assertThat(i.name()).isEqualTo("Spirit Grass");
            assertThat(i.countNow()).isEqualTo(3);
        });
        assertThat(after.hero().itemsOrEmpty()).anySatisfy(i -> {
            assertThat(i.name()).isEqualTo("Qi Gathering Pill");
            assertThat(i.countNow()).isEqualTo(1);
        });
    }

    @Test
    void aPaymentHeCantAffordIsRefusedAndTheNarratorIsToldNothingTagged() {
        CultState c = state(10, List.of());
        World w = CultivationWorld.seed(c, "Lin Feng");
        var ctx = WorldRules.Ctx.at(DAY, 600, "memory").withHero(CultivationWorld.heroCopper(c), CultivationWorld.heroItems(c));
        WorldRules.Batch b = WorldRules.applyAll(w, List.of(Change.pay("Lin Feng", "Bao Hu", 15)), ctx);
        assertThat(b.refused()).hasSize(1);
        assertThat(CultivationWorld.bridge(b, w).effects()).isEmpty();
    }

    @Test
    void theChatsPaymentAndTheLeavingReportCountOnce() {
        CultState c = state(500, List.of());
        World w = CultivationWorld.seed(c, "Lin Feng");
        // the chat records its payment (its own code moved the money)
        w = WorldRules.apply(w, Change.pay("Lin Feng", "Bao Hu", 15), WorldRules.Ctx.at(DAY, 620, "chat")).world();
        CultState paid = state(485, List.of());
        // /leave: the memory step reports the stay, payment included
        CultState after = applied(paid, w, List.of(Change.pay("Lin Feng", "Bao Hu", 15)), List.of());
        assertThat(after.hero().moneyOrZero().copper()).isEqualTo(485);
    }

    @Test
    void aMarketPurchaseReportedLaterCountsOnce() {
        CultState before = state(500, List.of());
        CultState bought = state(380, List.of(new Item("Spirit Grass", "material", 1, null, 2)));
        World w = CultivationWorld.recordTrade(CultivationWorld.seed(before, "Lin Feng"), before.hero(), bought.hero(), "the market", DAY, 600);
        // the story tells of it, and the memory step reports it under the seller's name
        CultState after = applied(bought, w, List.of(
                Change.of("give").from("an old herb seller").to("Lin Feng").thing("Spirit Grass").count(2).build(),
                Change.pay("Lin Feng", "an old herb seller", 120)), List.of());
        assertThat(after.hero().moneyOrZero().copper() + after.hero().moneyOrZero().silver() * 100).isEqualTo(380);
        assertThat(after.hero().itemsOrEmpty()).singleElement().satisfies(i -> assertThat(i.countNow()).isEqualTo(2));
    }

    @Test
    void cardsBecomeThePeopleOfTheWorldAndATitleStaysALabel() {
        World w = World.start("Lin Feng");
        StoryCast.Card lady = card(7, "Lady", "the purple-haired woman", "fugitive");
        lady.nameKnown = true;
        w = CultivationWorld.syncCards(w, List.of(lady));
        World.Thing her = w.find("the purple-haired woman").orElseThrow();
        assertThat(her.name()).isNull();
        assertThat(her.cardId()).isEqualTo(7L);
        lady.name = "Mu Rong";
        w = CultivationWorld.syncCards(w, List.of(lady));
        assertThat(w.find("Mu Rong").orElseThrow().id()).isEqualTo(her.id());
        assertThat(w.things().stream().filter(t -> Long.valueOf(7).equals(t.cardId()))).hasSize(1);
    }

    @Test
    void theNarratorIsToldWhatEachPersonHereKnows() {
        World w = World.start("Lin Feng");
        StoryCast.Card mu = card(7, "Mu Rong", "the purple-haired woman", "fugitive");
        w = CultivationWorld.syncCards(w, List.of(mu));
        WorldRules.Step ambush = WorldRules.apply(w, Change.of("happen").what("Lin Feng killed two disciples in the ambush").present("Lin Feng", "Brother Chen").build(),
                WorldRules.Ctx.at(DAY, 600, "memory"));
        w = ambush.world();
        String note = CultivationWorld.note(w, List.of(mu));
        assertThat(note).contains("Mu Rong knows nothing of what he has done").doesNotContain("killed two");
        w = WorldRules.apply(w, Change.of("tell").who("Lin Feng").to("Mu Rong").about(ambush.event()).build(), WorldRules.Ctx.at(DAY, 610, "memory")).world();
        assertThat(CultivationWorld.note(w, List.of(mu))).contains("killed two disciples");
    }

    @Test
    void anOverdueDebtCoolsTheLender() {
        CultState c = state(0, List.of());
        World w = CultivationWorld.syncCards(CultivationWorld.seed(c, "Lin Feng"), List.of(card(3, "Old Wei", null, "lender")));
        WorldRules.Batch b = WorldRules.applyAll(w, List.of(Change.of("promise").from("Lin Feng").to("Old Wei").copper(200L).due(DAY + 1).why("loan").build()),
                WorldRules.Ctx.at(DAY, 600, "memory"));
        CultivationWorld.After after = CultivationWorld.after(1L, b, DAY + 2, c, List.of());
        assertThat(after.state().fxOrEmpty().closenessOrEmpty()).containsEntry(3L, -1);
        assertThat(after.state().newsOrEmpty()).anyMatch(n -> n.contains("minds"));
        assertThat(after.world().mark()).isEqualTo(after.world().seq());
    }
}
