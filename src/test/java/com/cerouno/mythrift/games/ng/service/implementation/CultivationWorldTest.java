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

    // ----- The sweep: his places follow what he holds -----

    private static World sectCave(CultState c, String rank) {
        World w = CultivationWorld.seed(c, "Lin Feng");
        return WorldRules.applyAll(w, List.of(
                Change.of("join").who("Lin Feng").group("Iron Sword Sect").rank(rank).build(),
                Change.of("lend").from("Iron Sword Sect").to("Lin Feng").thing("Spirit-Gathering Cave").thingKind("place").build()),
                WorldRules.Ctx.at(DAY, 600, "memory")).world();
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space hut() {
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("his father's hunting hut", "hut", null, null, "owner", 0,
                Map.of(), 2, List.of(), List.of(), List.of(), false, List.of(), null);
    }

    @Test
    void aSectCaveHeUsesIsAddedToHisPlacesAtHisRanksTier() {
        CultState c = state(0, List.of()).withSpace(hut());
        World w = sectCave(c, "Core Disciple");
        var sync = CultivationWorld.places(w, c, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing.EMPTY, DAY);
        assertThat(sync.add()).singleElement().satisfies(e -> {
            assertThat(e.what()).isEqualTo("Spirit-Gathering Cave");
            assertThat(e.holding()).isEqualTo("dweller");
            assertThat(e.tier()).isEqualTo(3);
            assertThat(e.from()).isEqualTo("Iron Sword Sect");
        });
        assertThat(sync.gone()).isEmpty();
        assertThat(CultivationWorld.places(sectCave(c, "outer disciple"), c, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing.EMPTY, DAY)
                .add().get(0).tier()).isEqualTo(1);
    }

    @Test
    void aTierTheStorySetsWinsAndAShownPlaceIsRetiered() {
        CultState c = state(0, List.of()).withSpace(hut());
        List<Change> lines = ChangeLines.split("""
                Story.
                ===CHANGES===
                lend: Iron Sword Sect -> Lin Feng | Spirit-Gathering Cave (dweller, tier 4) | the Iron Sword Sect's, while he is a member
                """).changes();
        assertThat(lines).hasSize(2);
        World w = sectCave(c, "core disciple");
        w = WorldRules.applyAll(w, lines.subList(1, 2), WorldRules.Ctx.at(DAY, 610, "memory")).world();
        assertThat(CultivationWorld.tierFor(w, w.find("Spirit-Gathering Cave").orElseThrow().id())).isEqualTo(4);
        // already shown at tier 0: the sync sets it to 4
        var shown = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("Spirit-Gathering Cave", "cave", "Iron Sword Sect", null,
                "dweller", 0, Map.of(), 0, List.of(), List.of(), List.of(), false, List.of(), null);
        var st = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(null, null, null, null, null, null, null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(shown, List.of())));
        var sync = CultivationWorld.places(w, c, st, DAY);
        assertThat(sync.add()).isEmpty();
        assertThat(sync.tiers()).containsEntry("Spirit-Gathering Cave", 4);
        // the memory step's form carries a tier too
        var form = com.cerouno.mythrift.games.ng.world.ChangeForm.toChanges(List.of(new com.cerouno.mythrift.games.ng.world.ChangeForm.Item("lend", null, null,
                "Iron Sword Sect", "Lin Feng", "Spirit-Gathering Cave", null, null, "Iron Sword Sect", null, null, null, null, null, null,
                "while a member", null, null, null, null, null, "place", 2)));
        assertThat(form).hasSize(2);
        assertThat(form.get(1).val()).isEqualTo("2");
    }

    /** Story 76: the narrator wrote "Spirit-Gathering Cave (Third Peak), tier 3" and the cave was kept twice. */
    @Test
    void aCaveKeptTwiceUnderItsTierIsKeptOnce() {
        CultState c = state(0, List.of()).withSpace(hut());
        World w = CultivationWorld.seed(c, "Lin Feng");
        var ctx = WorldRules.Ctx.at(DAY, 600, "memory");
        w = WorldRules.apply(w, Change.of("lend").from("Iron Sword Sect").to("Lin Feng").thing("Spirit-Gathering Cave (Third Peak)")
                .thingKind("place").build(), ctx).world();
        // the old save's copy, as the parser made it before the fix
        w = WorldRules.apply(w, Change.of("lend").from("Iron Sword Sect").to("Lin Feng").thing("Spirit-Gathering Cave (Third Peak), tier 3")
                .thingKind("place").build(), ctx).world();
        assertThat(w.things().stream().filter(t -> World.PLACE.equals(t.kind()) && t.called().startsWith("Spirit"))).hasSize(2);
        World tidy = WorldRules.tidyPlaces(w);
        assertThat(tidy.things().stream().filter(t -> World.PLACE.equals(t.kind()) && t.called().startsWith("Spirit")))
                .singleElement().satisfies(t -> assertThat(t.name()).isEqualTo("Spirit-Gathering Cave (Third Peak)"));
        assertThat(tidy.holdingsOf(World.HERO).stream().filter(h -> World.USES.equals(h.how()))).hasSize(1);
        // and a new line now finds the cave by its name with or without its brackets and tier
        assertThat(ChangeLines.split("""
                Story.
                ===CHANGES===
                lend: Iron Sword Sect -> Lin Feng | Spirit-Gathering Cave (Third Peak), tier 3 | the Iron Sword Sect's, while he is a member
                """).changes().stream().map(Change::thing).map(n -> tidy.find(n).map(World.Thing::name).orElse(null)))
                .contains("Spirit-Gathering Cave (Third Peak)");
        // his places: the copy goes, the cave stays
        var cave = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("Spirit-Gathering Cave (Third Peak)", "cave", "Iron Sword Sect", null,
                "dweller", 3, Map.of(), 0, List.of(), List.of(), List.of(), false, List.of(), null);
        var copy = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("Spirit-Gathering Cave (Third Peak), tier 3", "cave", "Iron Sword Sect", null,
                "dweller", 3, Map.of(), 0, List.of(), List.of(), List.of(), false, List.of(), null);
        var st = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(null, null, null, null, null, null, null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(cave, List.of()),
                        new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(copy, List.of())));
        var said = new java.util.ArrayList<String>();
        assertThat(CultivationWorld.tidyPlaces(st, c.space(), said).propertiesOrEmpty()).singleElement()
                .satisfies(p -> assertThat(p.space().name()).isEqualTo("Spirit-Gathering Cave (Third Peak)"));
        assertThat(said).containsExactly("Kept once: Spirit-Gathering Cave (Third Peak)");
    }

    @Test
    void aPlaceHeNoLongerHoldsLeavesHisPlaces() {
        CultState c = state(0, List.of()).withSpace(hut());
        World w = CultivationWorld.seed(c, "Lin Feng");
        w = WorldRules.apply(w, Change.of("lend").from("Innkeeper Wu").to("Lin Feng").thing("upstairs room at the Red Lantern Inn")
                .thingKind("place").untilDay(DAY + 2).build(), WorldRules.Ctx.at(DAY, 600, "memory")).world();
        var room = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("upstairs room at the Red Lantern Inn", "room", "Innkeeper Wu", null,
                "tenant", 1, Map.of(), 1, List.of(), List.of(), List.of(), false, List.of(), null);
        var st = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(null, null, null, null, null, null, null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(room, List.of())));
        assertThat(CultivationWorld.places(w, c, st, DAY + 1).gone()).isEmpty();
        World later = WorldRules.tick(w, DAY + 3).world();
        assertThat(CultivationWorld.places(later, c, st, DAY + 3).gone()).containsExactly("upstairs room at the Red Lantern Inn");
        // a place the world never heard of is left alone
        var unknown = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("old shrine", "shrine", null, null, "owner", 0, Map.of(), 0,
                List.of(), List.of(), List.of(), false, List.of(), null);
        var st2 = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(null, null, null, null, null, null, null, null,
                List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(unknown, List.of())));
        assertThat(CultivationWorld.places(later, c, st2, DAY + 3).gone()).isEmpty();
    }

    @Test
    void sellingOrLeavingAPlaceGoesByTheRules() {
        CultState c = state(0, List.of()).withSpace(hut());
        World w = sectCave(c, "core disciple");
        var sell = CultivationWorld.part(w, "Spirit-Gathering Cave", true, DAY, 600);
        assertThat(sell.refused()).contains("lent to Lin Feng");
        var leave = CultivationWorld.part(w, "Spirit-Gathering Cave", false, DAY, 600);
        assertThat(leave.refused()).isNull();
        assertThat(leave.world().holding(World.HERO, leave.world().find("Spirit-Gathering Cave").orElseThrow().id(), World.USES)).isEmpty();
        var sellHut = CultivationWorld.part(w, "his father's hunting hut", true, DAY, 600);
        assertThat(sellHut.refused()).isNull();
        assertThat(CultivationWorld.part(w, "some place nobody knows", true, DAY, 600).refused()).isNull();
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

    /** Phase 6: looks are fixed for the narrator, and the dead are named as dead (the Yan Yue visit). */
    @Test
    void theNarratorKeepsLooksAndTheDead() {
        World w = World.start("Lin Feng");
        StoryCast.Card mu = card(7, "Mu Rong", null, "fugitive");
        mu.looks = "long purple hair, violet eyes";
        StoryCast.Card yan = card(9, "Yan Yue", null, "his late friend");
        yan.status = StoryCast.DEAD;
        w = CultivationWorld.syncCards(w, List.of(mu, yan));
        assertThat(CultivationWorld.note(w, List.of(mu)))
                .contains("Mu Rong's fixed traits (unchanged unless the story gives a cause): looks: long purple hair, violet eyes")
                .contains("Dead (they never appear, speak or act; others may remember or mourn them): Yan Yue.");
    }

    /** Phase 7: what he tries is settled by the rules before the narrator writes. */
    @Test
    void whatHeTriesIsSettledBeforeTheReply() {
        CultState c = state(50, List.of(new Item("Standard-issue sect blade", "gear:weapon", 1, null, 1), new Item("Qi Gathering Pill", "pill:cultivation", 1, null, 2)));
        World w = sectCave(c, "core disciple");
        w = WorldRules.apply(w, Change.of("lend").from("Iron Sword Sect").to("Lin Feng").thing("Standard-issue sect blade").build(),
                WorldRules.Ctx.at(DAY, 610, "memory")).world();
        assertThat(CultivationIntent.worthReading("I pay Bao Hu 15 copper")).isTrue();
        assertThat(CultivationIntent.worthReading("I sit and think")).isFalse();
        assertThat(CultivationIntent.worthReading("/home")).isFalse();
        var tried = new CultivationIntent.Intents(List.of(
                new CultivationIntent.Intent("pay", null, null, "2 silver", "Bao Hu"),
                new CultivationIntent.Intent("pay", null, null, "15 copper", "Bao Hu"),
                new CultivationIntent.Intent("sell", "the sect blade", null, null, "the smith"),
                new CultivationIntent.Intent("sell", "Spirit-Gathering Cave", null, null, null),
                new CultivationIntent.Intent("give", "Qi Gathering Pill", 5, null, "Xiao Li"),
                new CultivationIntent.Intent("give", "a wild flower", null, null, "Xiao Li"),
                new CultivationIntent.Intent("sell", "jade pendant", null, null, null)));
        List<String> lines = CultivationIntent.settle(tried, c, w, DAY);
        assertThat(lines).hasSize(6);
        assertThat(lines.get(0)).startsWith("He can't pay 2 silver to Bao Hu: he has only 50 copper");
        assertThat(lines.get(1)).startsWith("He has the 15 copper to pay to Bao Hu");
        assertThat(lines.get(2)).startsWith("He can't sell Standard-issue sect blade: it is Iron Sword Sect's");
        assertThat(lines.get(3)).startsWith("He can't sell Spirit-Gathering Cave: it is Iron Sword Sect's");
        assertThat(lines.get(4)).isEqualTo("He has only 2 × Qi Gathering Pill, not 5.");
        assertThat(lines.get(5)).startsWith("He has no jade pendant");
        assertThat(CultivationIntent.note(lines)).startsWith("SETTLED BEFORE THIS REPLY");
        // a room rented to a day past is no longer his to use; while the rent runs, it is
        World inn = WorldRules.apply(w, Change.of("lend").from("Innkeeper Wu").to("Lin Feng").thing("upstairs room at the Red Lantern Inn")
                .thingKind("place").untilDay(DAY + 2).build(), WorldRules.Ctx.at(DAY, 620, "memory")).world();
        var goIn = new CultivationIntent.Intents(List.of(new CultivationIntent.Intent("use", "upstairs room at the Red Lantern Inn", null, null, null)));
        assertThat(CultivationIntent.settle(goIn, c, inn, DAY + 1)).isEmpty();
        assertThat(CultivationIntent.settle(goIn, c, inn, DAY + 3)).singleElement()
                .satisfies(l -> assertThat(l).startsWith("His use of upstairs room at the Red Lantern Inn has ended"));
    }

    /** Phase 5, the Mu Rong turn: she wasn't at the ambush, so the question asks whether she spoke of it; a yes is news, never knowledge. */
    @Test
    void someoneHereIsAskedAboutWhatTheyCouldntKnow() {
        World w = World.start("Lin Feng");
        StoryCast.Card mu = card(7, "Mu Rong", "the purple-haired woman", "fugitive");
        StoryCast.Card chen = card(8, "Brother Chen", null, "disciple");
        w = CultivationWorld.syncCards(w, List.of(mu, chen));
        WorldRules.Step ambush = WorldRules.apply(w, Change.of("happen").what("Lin Feng killed two disciples in the ambush").present("Lin Feng", "Brother Chen").build(),
                WorldRules.Ctx.at(DAY, 600, "memory"));
        w = ambush.world();
        var doubts = com.cerouno.mythrift.games.ng.world.Compare.leakDoubts(w, List.of(7L, 8L), 3);
        assertThat(doubts).singleElement().satisfies(d -> {
            assertThat(d.by()).isEqualTo("leak");
            assertThat(d.ask()).startsWith("Does Mu Rong say or show").contains("killed two disciples");
            assertThat(com.cerouno.mythrift.games.ng.world.Compare.leakNews(d)).startsWith("Mu Rong spoke as if they knew that Lin Feng killed two disciples")
                    .contains("they don't know it");
        });
        // told of it, she may speak of it
        w = WorldRules.apply(w, Change.of("tell").who("Lin Feng").to("Mu Rong").about(ambush.event()).build(), WorldRules.Ctx.at(DAY, 610, "memory")).world();
        assertThat(com.cerouno.mythrift.games.ng.world.Compare.leakDoubts(w, List.of(7L, 8L), 3)).isEmpty();
        // names and moves aren't asked about
        w = WorldRules.apply(w, Change.of("move").who("Lin Feng").place("North Creek").build(), WorldRules.Ctx.at(DAY, 620, "memory")).world();
        assertThat(w.unknownTo(w.find("Mu Rong").orElseThrow().id(), 5)).isEmpty();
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
