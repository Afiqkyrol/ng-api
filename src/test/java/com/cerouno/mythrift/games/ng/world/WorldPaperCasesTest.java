package com.cerouno.mythrift.games.ng.world;

import com.cerouno.mythrift.games.ng.world.WorldRules.Batch;
import com.cerouno.mythrift.games.ng.world.WorldRules.Ctx;
import com.cerouno.mythrift.games.ng.world.WorldRules.Step;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.cerouno.mythrift.games.ng.world.WorldRules.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The paper test of 1 Dec (https://claude.ai/artifact/9NEKPbC39rhoNVacHNjL3F) as tests: the session's 11 bugs and the 29
 * stress cases, each written with the blocks and checked against the eleven rules and nothing else. Phase 1's gate.
 */
class WorldPaperCasesTest {

    private static final Ctx DAY_20 = Ctx.at(20, 600, "memory");

    private static World start() {
        return World.start("Lin Feng");
    }

    private static Step one(World w, Change c) {
        return WorldRules.apply(w, c, DAY_20);
    }

    private static World ok(World w, Change c) {
        Step s = WorldRules.apply(w, c, DAY_20);
        assertThat(s.status()).as(s.why() == null ? "" : s.why()).isEqualTo(APPLIED);
        return s.world();
    }

    private static World ok(World w, Change c, Ctx ctx) {
        Step s = WorldRules.apply(w, c, ctx);
        assertThat(s.status()).as(s.why() == null ? "" : s.why()).isEqualTo(APPLIED);
        return s.world();
    }

    private static String id(World w, String name) {
        return w.find(name).orElseThrow(() -> new AssertionError("no " + name)).id();
    }

    private static World sectMember(World w) {
        return ok(w, Change.of("join").who("Lin Feng").group("Azure Mist Sect").rank("core candidate").build());
    }

    // ===== This session's 11 bugs =====

    @Test
    void bug1_chatPaymentThenLeavingCountsOnce() {
        World w = start();
        Ctx chat = Ctx.at(20, 600, "chat").withHero(500L, Map.of());
        Step paid = WorldRules.apply(w, Change.pay("Lin Feng", "Bao Hu", 15), chat);
        assertThat(paid.status()).isEqualTo(APPLIED);
        assertThat(paid.heroMoves()).singleElement().satisfies(m -> assertThat(m.copper()).isEqualTo(-15));
        // leaving: the memory step reports the stay, which covers the chat from its start
        Ctx leave = Ctx.at(20, 660, "memory").since(20, 590).withHero(485L, Map.of());
        Batch report = WorldRules.applyAll(paid.world(), List.of(Change.pay("Lin Feng", "Bao Hu", 15)), leave);
        assertThat(report.steps().get(0).status()).isEqualTo(SAME);
        assertThat(report.heroMoves()).isEmpty();
    }

    @Test
    void bug1b_twoRealPaymentsInOneReportBothCount() {
        World w = start();
        Batch b = WorldRules.applyAll(w, List.of(Change.pay("Lin Feng", "Bao Hu", 5), Change.pay("Lin Feng", "Bao Hu", 5)), DAY_20);
        assertThat(b.steps()).allSatisfy(s -> assertThat(s.status()).isEqualTo(APPLIED));
        assertThat(b.heroMoves()).hasSize(2);
    }

    @Test
    void bug2_muRongKnowsOnlyWhatSheWitnessed() {
        World w = start();
        w = ok(w, Change.of("name").who("Lady").name("Mu Rong").build());
        Step ambush = one(w, Change.of("happen").what("Lin Feng killed two of the four disciples who ambushed him")
                .present("Lin Feng", "Brother Chen", "Xiao Li", "the fourth disciple").build());
        w = ambush.world();
        assertThat(w.knowsOf(id(w, "Mu Rong"), ambush.event())).isFalse();
        assertThat(w.knowledgeOf(id(w, "Mu Rong"))).noneMatch(k -> k.contains("disciples"));
        Step leak = one(w, Change.of("tell").who("Mu Rong").to("Lin Feng").about(ambush.event()).build());
        assertThat(leak.status()).isEqualTo(REFUSED);
        assertThat(leak.why()).contains("wasn't there");
        // once Lin Feng tells her, she knows, and how
        w = ok(w, Change.of("tell").who("Lin Feng").to("Mu Rong").about(ambush.event()).build());
        assertThat(w.knowsOf(id(w, "Mu Rong"), ambush.event())).isTrue();
        assertThat(w.knowledgeOf(id(w, "Mu Rong"))).anyMatch(k -> k.contains("told by Lin Feng"));
    }

    @Test
    void bug3_aTitleIsALabelAndANameReplacesIt() {
        World w = start();
        w = ok(w, Change.of("happen").what("A woman among the villagers thanked him").present("Lady").build());
        World.Thing lady = w.find("Lady").orElseThrow();
        assertThat(lady.name()).isNull();
        assertThat(lady.labels()).containsExactly("Lady");
        w = ok(w, Change.of("name").who("Lady").name("Mu Rong").build());
        World.Thing her = w.find("Mu Rong").orElseThrow();
        assertThat(her.id()).isEqualTo(lady.id());
        assertThat(her.called()).isEqualTo("Mu Rong");
        assertThat(her.labels()).contains("Lady");
        // "Lady" said as a name later is still only a label; the name stays
        Step again = one(w, Change.of("name").who("Mu Rong").name("Lady").build());
        assertThat(again.status()).isEqualTo(SAME);
        assertThat(again.world().find("Mu Rong").orElseThrow().name()).isEqualTo("Mu Rong");
    }

    @Test
    void bug4_theSectCaveIsLentWhileAMember() {
        World w = sectMember(start());
        w = ok(w, Change.of("lend").from("Elder Han").to("Lin Feng").thing("Black Lotus Cave").group("Azure Mist Sect").build());
        String cave = id(w, "Black Lotus Cave");
        String sect = id(w, "Azure Mist Sect");
        assertThat(w.owners(cave)).containsExactly(sect);
        assertThat(w.holding(id(w, "Elder Han"), cave, World.MANAGES)).isPresent();
        World.Holding use = w.holding(World.HERO, cave, World.USES).orElseThrow();
        assertThat(use.from()).isEqualTo(sect);
        assertThat(use.until().member()).isEqualTo(sect);
        assertThat(w.mayUse(World.HERO, cave, 21)).isTrue();
    }

    @Test
    void bug5_theSectCaveCantBeSold() {
        World w = sectMember(start());
        w = ok(w, Change.of("lend").from("Elder Han").to("Lin Feng").thing("Black Lotus Cave").group("Azure Mist Sect").build());
        Step sell = one(w, Change.give("Lin Feng", "Merchant Qian", "Black Lotus Cave", null));
        assertThat(sell.status()).isEqualTo(REFUSED);
        assertThat(sell.why()).contains("lent to Lin Feng");
    }

    @Test
    void bug6_squireZhaosTenSilverAreTwoPromisesWithExactParties() {
        World w = start();
        w = ok(w, Change.of("promise").from("the tournament organisers").to("the winner").copper(1000L).when("to the tournament's winner").build());
        w = ok(w, Change.of("promise").from("Squire Zhao").to("Lin Feng").what("pay for guiding him").why("promise").build());
        assertThat(w.owed()).hasSize(2);
        assertThat(w.owed().get(0).copper()).isEqualTo(1000L);
        assertThat(w.called(w.owed().get(0).from())).isEqualTo("the tournament organisers");
        assertThat(w.owed().get(1).copper()).isNull();
        assertThat(w.called(w.owed().get(1).from())).isEqualTo("Squire Zhao");
    }

    @Test
    void bug7_purpleHairStaysPurple() {
        World w = start();
        w = ok(w, Change.of("trait").who("Mu Rong").trait("hair", "purple").build());
        Step blonde = one(w, Change.of("trait").who("Mu Rong").trait("hair", "blonde").build());
        assertThat(blonde.status()).isEqualTo(REFUSED);
        assertThat(blonde.why()).contains("purple");
        World dyed = ok(w, Change.of("trait").who("Mu Rong").trait("hair", "blonde").cause("dyed it to hide").build());
        assertThat(dyed.find("Mu Rong").orElseThrow().traits().get("hair").cause()).isEqualTo("dyed it to hide");
    }

    @Test
    void bug8_theRootTheGameSetCantBeRewrittenByTheStory() {
        World w = start();
        w = ok(w, Change.of("trait").who("Lin Feng").trait("root", "Heaven-grade time").build(), Ctx.at(1, 0, "code"));
        Step cripple = one(w, Change.of("trait").who("Lin Feng").trait("root", "Cripple Grade").cause("the tester said so").build());
        assertThat(cripple.status()).isEqualTo(REFUSED);
        assertThat(cripple.why()).contains("set by the game");
    }

    @Test
    void bug9_deadYanYueDoesntVisit() {
        World w = start();
        w = ok(w, Change.of("die").who("Yan Yue").cause("killed by the beast").build());
        Step visit = one(w, Change.of("move").who("Yan Yue").place("Lin Feng's hut").build());
        assertThat(visit.status()).isEqualTo(REFUSED);
        assertThat(visit.why()).contains("dead");
        assertThat(one(w, Change.give("Yan Yue", "Lin Feng", "jade hairpin", 1)).status()).isEqualTo(REFUSED);
    }

    @Test
    void bug10_theCheckAsksAboutTheSectHisRoleNames() {
        World w = start();
        List<WorldCheck.Question> qs = WorldCheck.roleQuestions(w, "Core candidate of the Azure Mist Sect; lives in the Black Lotus Cave");
        assertThat(qs).singleElement().satisfies(q -> assertThat(q.ask()).contains("Azure Mist Sect"));
        World joined = ok(w, qs.get(0).ifYes());
        assertThat(joined.memberships(World.HERO)).singleElement().satisfies(m -> assertThat(m.rank()).isEqualTo("Core candidate"));
        assertThat(WorldCheck.roleQuestions(joined, "Core candidate of the Azure Mist Sect")).isEmpty();
        assertThat(WorldCheck.roleQuestions(w, "Rogue cultivator, hunted by the Blood Moon Sect")).isEmpty();
    }

    /** Phase 8: the check also catches a rise the record missed, and leaving the sect. */
    @Test
    void theCheckCatchesARiseAndALeaving() {
        World w = ok(start(), Change.of("join").who("Lin Feng").group("Azure Mist Sect").rank("outer disciple").build());
        // the same tier in other words: nothing to ask
        assertThat(WorldCheck.roleQuestions(w, "Outer disciple of the Azure Mist Sect")).isEmpty();
        List<WorldCheck.Question> rise = WorldCheck.roleQuestions(w, "Inner disciple of the Azure Mist Sect, under Elder Han");
        assertThat(rise).singleElement().satisfies(q -> {
            assertThat(q.ifYes().op()).isEqualTo("rise");
            assertThat(q.ask()).contains("now Inner disciple").contains("the record has outer disciple");
        });
        World risen = ok(w, rise.get(0).ifYes());
        assertThat(risen.memberships(World.HERO)).singleElement().satisfies(m -> assertThat(m.rank()).isEqualTo("Inner disciple"));
        List<WorldCheck.Question> left = WorldCheck.roleQuestions(risen, "Rogue cultivator, expelled from the Azure Mist Sect");
        assertThat(left).singleElement().satisfies(q -> {
            assertThat(q.ifYes().op()).isEqualTo("leave");
            assertThat(q.ifYes().how()).isEqualTo("expelled");
        });
        assertThat(ok(risen, left.get(0).ifYes()).memberships(World.HERO)).isEmpty();
    }

    /** Story 78 (2 Dec): a note on "The world" stopped the whole turn; now it is refused and the rest go on. */
    @Test
    void aChangeTheRulesCantReadIsLeftOutAndTheRestApply() {
        World w = start();
        var batch = WorldRules.applyAll(w, List.of(
                Change.of("note").who("The world").what("Gossip spreads about a merchant's daughter").build(),
                Change.of("move").who("Lin Feng").place("Twin Fang pass").build()), WorldRules.Ctx.at(10, 600, "memory"));
        assertThat(batch.refused()).singleElement().satisfies(s -> assertThat(s.why()).contains("a note on no one"));
        assertThat(batch.lines()).anySatisfy(l -> assertThat(l).contains("Twin Fang pass"));
    }

    @Test
    void bug11_receivingAManualIsNotLearningIt() {
        World w = start();
        Step got = one(w, Change.give("Elder Han", "Lin Feng", "Azure Cloud Sword Manual", 1));
        assertThat(got.status()).isEqualTo(APPLIED);
        assertThat(got.heroMoves()).singleElement().satisfies(m -> assertThat(m.count()).isEqualTo(1));
        Step learned = one(got.world(), Change.of("learn").who("Lin Feng").thing("Azure Cloud Sword").build());
        assertThat(learned.status()).isEqualTo(REFUSED);
        assertThat(one(got.world(), Change.of("learn").who("Lin Feng").thing("Azure Cloud Sword").hours(6).build()).status()).isEqualTo(APPLIED);
        assertThat(one(got.world(), Change.of("learn").who("Lin Feng").thing("Azure Cloud Sword").how("teacher").build()).status()).isEqualTo(APPLIED);
    }

    // ===== The 29 stress cases =====

    @Test
    void stress01_aFamilyAdoptsHim() {
        World w = ok(start(), Change.of("join").who("Lin Feng").group("Wang Family").rank("adopted son").build());
        w = ok(w, Change.of("lend").from("Wang Family").to("Lin Feng").thing("east room of the Wang house").build());
        String room = id(w, "east room of the Wang house");
        assertThat(w.holding(World.HERO, room, World.USES).orElseThrow().until().member()).isEqualTo(id(w, "Wang Family"));
    }

    @Test
    void stress02_marriageKeepsPursesApart() {
        World w = ok(start(), Change.of("join").who("Lin Feng").group("Lin Household").rank("husband").build());
        w = ok(w, Change.of("join").who("Su Qing").group("Lin Household").rank("wife").build());
        Step herPurchase = one(w, Change.pay("Su Qing", "Silk Merchant", 300));
        assertThat(herPurchase.status()).isEqualTo(APPLIED);
        assertThat(herPurchase.heroMoves()).isEmpty();
        Step gift = one(w, Change.pay("Lin Feng", "Su Qing", 100));
        assertThat(gift.heroMoves()).singleElement().satisfies(m -> assertThat(m.copper()).isEqualTo(-100));
    }

    @Test
    void stress03_aCompanionRobsHimAndFlees() {
        World w = start();
        w = ok(w, Change.give("world", "Lin Feng", "Jade Pendant", 1));
        Step robbed = one(w, Change.of("steal").from("Lin Feng").to("Xiao Mei").thing("Jade Pendant").build());
        assertThat(robbed.status()).isEqualTo(APPLIED);
        assertThat(robbed.heroMoves()).singleElement().satisfies(m -> assertThat(m.count()).isEqualTo(-1));
        World after = robbed.world();
        String pendant = id(after, "Jade Pendant");
        assertThat(after.holding(id(after, "Xiao Mei"), pendant, World.CARRIES).orElseThrow().stolenNow()).isTrue();
        assertThat(after.owed()).anySatisfy(o -> {
            assertThat(o.why()).isEqualTo("stolen");
            assertThat(o.to()).isEqualTo(World.HERO);
        });
        assertThat(after.knowsOf(World.HERO, robbed.event())).isTrue();
    }

    @Test
    void stress04_heRentsAnInnRoom() {
        World w = ok(start(), Change.of("lend").from("Innkeeper Wu").to("Lin Feng").thing("upstairs room at the Red Lantern Inn").untilDay(27).build());
        w = ok(w, Change.of("promise").from("Lin Feng").to("Innkeeper Wu").copper(50L).due(27).why("rent").when("each week to keep the room").build());
        String room = id(w, "upstairs room at the Red Lantern Inn");
        assertThat(w.mayUse(World.HERO, room, 27)).isTrue();
        WorldRules.Tick tick = WorldRules.tick(w, 28);
        assertThat(tick.world().mayUse(World.HERO, room, 28)).isFalse();
        assertThat(tick.lines()).anyMatch(l -> l.contains("ended on Day 27"));
    }

    @Test
    void stress05_aBorrowedSwordCantBeSold() {
        World w = ok(start(), Change.of("lend").from("Brother Chen").to("Lin Feng").thing("Green Steel Sword").thingKind("item").untilReturned().build());
        Step sell = one(w, Change.give("Lin Feng", "blacksmith", "Green Steel Sword", null));
        assertThat(sell.status()).isEqualTo(REFUSED);
        World back = ok(w, Change.of("return").from("Lin Feng").to("Brother Chen").thing("Green Steel Sword").build());
        assertThat(back.holdingsOf(World.HERO)).isEmpty();
    }

    @Test
    void stress06_aBorrowedSwordBrokenIsADebtOfItsValue() {
        World w = ok(start(), Change.of("lend").from("Brother Chen").to("Lin Feng").thing("Green Steel Sword").thingKind("item").untilReturned().build());
        Step broke = one(w, Change.of("break").who("Lin Feng").thing("Green Steel Sword").value(2000).cause("shattered on the beast's hide").build());
        assertThat(broke.status()).isEqualTo(APPLIED);
        World.Owed debt = broke.world().owed().get(0);
        assertThat(debt.why()).isEqualTo("broke");
        assertThat(debt.copper()).isEqualTo(2000L);
        assertThat(debt.to()).isEqualTo(id(broke.world(), "Brother Chen"));
        // the owner may forgive it in the story
        World forgiven = ok(broke.world(), Change.of("settle").from("Lin Feng").to("Brother Chen").how("forgiven").build());
        assertThat(forgiven.owed().get(0).state()).isEqualTo("forgiven");
    }

    @Test
    void stress07_heStealsAPillAndOnlyThoseThereKnow() {
        World w = start();
        Step stole = one(w, Change.of("steal").from("Hundred Herbs Shop").to("Lin Feng").thing("Qi Gathering Pill").count(1)
                .present("Clerk Liu").build());
        World after = stole.world();
        assertThat(stole.heroMoves()).singleElement().satisfies(m -> assertThat(m.count()).isEqualTo(1));
        assertThat(after.knowsOf(id(after, "Clerk Liu"), stole.event())).isTrue();
        World unseen = one(w, Change.of("steal").from("Hundred Herbs Shop").to("Lin Feng").thing("Qi Gathering Pill").count(1).build()).world();
        assertThat(unseen.find("Clerk Liu")).isEmpty();
    }

    @Test
    void stress08_stolenGoodsSellLikeHisOwnAndTheClaimStays() {
        World w = start();
        w = one(w, Change.of("steal").from("Hundred Herbs Shop").to("Lin Feng").thing("Qi Gathering Pill").count(2).build()).world();
        Step sold = one(w, Change.give("Lin Feng", "a fence", "Qi Gathering Pill", 2));
        assertThat(sold.status()).isEqualTo(APPLIED);
        assertThat(sold.world().owed()).anySatisfy(o -> {
            assertThat(o.why()).isEqualTo("stolen");
            assertThat(o.open()).isTrue();
        });
    }

    @Test
    void stress09_hePawnsHisBow() {
        World w = ok(start(), Change.give("world", "Lin Feng", "Yew Bow", 1));
        Batch pawn = WorldRules.applyAll(w, List.of(
                Change.give("Lin Feng", "Golden Scale Pawnshop", "Yew Bow", 1),
                Change.pay("Golden Scale Pawnshop", "Lin Feng", 30),
                Change.of("promise").from("Golden Scale Pawnshop").to("Lin Feng").thing("Yew Bow").count(1).due(40).why("pawn")
                        .when("back for 50 copper").build()), DAY_20);
        assertThat(pawn.steps()).allSatisfy(s -> assertThat(s.status()).isEqualTo(APPLIED));
        WorldRules.Tick tick = WorldRules.tick(pawn.world(), 41);
        assertThat(tick.world().owed().get(0).state()).isEqualTo("void");
        assertThat(tick.lines()).anyMatch(l -> l.contains("not redeemed"));
        assertThat(tick.overdue()).isEmpty();
    }

    @Test
    void stress10_anUnpaidLoanIsFlaggedOnceAndNothingElse() {
        World w = start();
        w = ok(w, Change.pay("Old Wei", "Lin Feng", 200));
        w = ok(w, Change.of("promise").from("Lin Feng").to("Old Wei").copper(200L).due(30).why("loan").build());
        WorldRules.Tick late = WorldRules.tick(w, 31);
        assertThat(late.overdue()).hasSize(1);
        assertThat(late.heroMoves()).isEmpty();
        assertThat(late.lines()).anyMatch(l -> l.contains("minds"));
        assertThat(WorldRules.tick(late.world(), 32).overdue()).isEmpty();
    }

    @Test
    void stress11_coOwnersMustBothAgreeToSell() {
        World w = ok(start(), Change.of("give").from("Mistress Lan").to("Lin Feng").thing("Willow Courtyard").thingKind("place").build());
        w = ok(w, Change.of("give").from("Lin Feng").to("Zhou Bin").thing("Willow Courtyard").how("share").build());
        String house = id(w, "Willow Courtyard");
        assertThat(w.owners(house)).containsExactlyInAnyOrder(World.HERO, id(w, "Zhou Bin"));
        Step alone = one(w, Change.give("Lin Feng", "Merchant Qian", "Willow Courtyard", null));
        assertThat(alone.status()).isEqualTo(REFUSED);
        assertThat(alone.why()).contains("both owners");
        Step both = one(w, Change.of("give").from("Lin Feng").to("Merchant Qian").thing("Willow Courtyard").agreed("Zhou Bin").build());
        assertThat(both.status()).isEqualTo(APPLIED);
        assertThat(both.world().owners(house)).containsExactly(id(both.world(), "Merchant Qian"));
    }

    @Test
    void stress12_expelledTheCaveGoesBackAndTheStipendStops() {
        World w = sectMember(start());
        w = ok(w, Change.of("lend").from("Elder Han").to("Lin Feng").thing("Black Lotus Cave").group("Azure Mist Sect").build());
        w = ok(w, Change.of("stipend").who("Lin Feng").group("Azure Mist Sect").copper(5000L).untilDay(30).build());
        Step out = one(w, Change.of("leave").who("Lin Feng").group("Azure Mist Sect").how("expelled").build());
        assertThat(out.status()).isEqualTo(APPLIED);
        assertThat(out.line()).contains("Black Lotus Cave goes back");
        World after = out.world();
        assertThat(after.mayUse(World.HERO, id(after, "Black Lotus Cave"), 21)).isFalse();
        assertThat(WorldRules.tick(after, 90).heroMoves()).isEmpty();
        assertThat(WorldRules.tick(w, 50).heroMoves()).singleElement().satisfies(m -> assertThat(m.copper()).isEqualTo(5000));
    }

    @Test
    void stress13_aFalseNameIsAClaimedAlias() {
        World w = ok(start(), Change.of("happen").what("a masked woman stopped him").present("masked woman").build());
        w = ok(w, Change.of("name").who("masked woman").name("Bai Lian").claimed(true).build());
        World.Thing her = w.find("Bai Lian").orElseThrow();
        assertThat(her.name()).isNull();
        assertThat(her.aliases()).singleElement().satisfies(a -> assertThat(a.claimedNow()).isTrue());
        w = ok(w, Change.of("name").who("Bai Lian").name("Hua Yue").build());
        assertThat(w.find("Hua Yue").orElseThrow().id()).isEqualTo(her.id());
        assertThat(w.find("Bai Lian").orElseThrow().id()).isEqualTo(her.id());
    }

    @Test
    void stress14_aDisguiseChangesHisLooksWithItsCause() {
        World w = ok(start(), Change.of("trait").who("Lin Feng").trait("looks", "a lean youth in grey").build());
        w = ok(w, Change.of("trait").who("Lin Feng").trait("looks", "a stooped old pedlar").cause("disguise, until he takes it off").build());
        assertThat(w.hero().traits().get("looks").cause()).startsWith("disguise");
    }

    @Test
    void stress15_hisDeadMasterReturnsHadOnlyBeenRumouredDead() {
        World w = start();
        Step rumour = one(w, Change.of("die").kind("rumoured").who("Master Gu").present("Lin Feng").build());
        assertThat(rumour.status()).isEqualTo(NOTHING);
        World after = rumour.world();
        assertThat(after.find("Master Gu").orElseThrow().dead()).isFalse();
        assertThat(after.knowledgeOf(World.HERO)).anyMatch(k -> k.contains("Master Gu died") && k.contains("rumour"));
        assertThat(one(after, Change.of("appear").who("Master Gu").build()).status()).isEqualTo(APPLIED);
        World reallyDead = ok(after, Change.of("die").who("Master Gu").build());
        assertThat(one(reallyDead, Change.of("appear").who("Master Gu").build()).status()).isEqualTo(REFUSED);
    }

    @Test
    void stress16_aDreamedPillChangesNothing() {
        Step dream = one(start(), Change.of("give").kind("imagined").from("an immortal").to("Lin Feng").thing("Nine Heavens Pill").count(1).build());
        assertThat(dream.status()).isEqualTo(NOTHING);
        assertThat(dream.heroMoves()).isEmpty();
        assertThat(dream.world().holdingsOf(World.HERO)).isEmpty();
    }

    @Test
    void stress17_aLieIsBelievedButTheTruthStays() {
        World w = start();
        Step lie = one(w, Change.of("tell").kind("claimed").who("Zhao Kun").to("Lin Feng").about("Zhao Kun is the sect master's son").build());
        assertThat(lie.status()).isEqualTo(APPLIED);
        assertThat(lie.world().knowledgeOf(World.HERO)).anyMatch(k -> k.contains("sect master's son") && k.contains("believes it"));
        assertThat(lie.world().find("Zhao Kun").orElseThrow().traits()).isEmpty();
    }

    @Test
    void stress18_aPromiseToPayTomorrowGoesOverdueAndNoMoneyMoves() {
        World w = ok(start(), Change.of("promise").from("Merchant Qian").to("Lin Feng").copper(300L).due(21).build());
        WorldRules.Tick t = WorldRules.tick(w, 22);
        assertThat(t.overdue()).hasSize(1);
        assertThat(t.heroMoves()).isEmpty();
    }

    @Test
    void stress19_aDyingHermitGivesHimHisCave() {
        World w = ok(start(), Change.of("give").from("the old hermit").to("Lin Feng").thing("Cloud Rest Cave").thingKind("place").build());
        String cave = id(w, "Cloud Rest Cave");
        assertThat(w.owners(cave)).containsExactly(World.HERO);
        Step sell = one(w, Change.give("Lin Feng", "Merchant Qian", "Cloud Rest Cave", null));
        assertThat(sell.status()).isEqualTo(APPLIED);
    }

    @Test
    void stress20_treasureInAnEmptyRuinIsHis() {
        Step found = one(start(), Change.give("world", "Lin Feng", "Flame Lotus", 1));
        assertThat(found.status()).isEqualTo(APPLIED);
        assertThat(found.world().owns(World.HERO, id(found.world(), "Flame Lotus"))).isTrue();
    }

    @Test
    void stress21_treasureFromAVaultIsStolen() {
        Step took = one(start(), Change.of("steal").from("Patriarch Mo").to("Lin Feng").thing("Soul Jade").count(1).build());
        World w = took.world();
        String jade = id(w, "Soul Jade");
        assertThat(w.owns(World.HERO, jade)).isFalse();
        assertThat(w.holding(World.HERO, jade, World.CARRIES).orElseThrow().stolenNow()).isTrue();
        assertThat(w.owed()).singleElement().satisfies(o -> assertThat(o.to()).isEqualTo(id(w, "Patriarch Mo")));
    }

    @Test
    void stress22_theMonthlyStipendPaysWhileAMember() {
        World w = sectMember(start());
        w = ok(w, Change.of("stipend").who("Lin Feng").group("Azure Mist Sect").copper(5000L).untilDay(30).build());
        WorldRules.Tick month = WorldRules.tick(w, 50);
        assertThat(month.heroMoves()).hasSize(1);
        assertThat(WorldRules.tick(month.world(), 55).heroMoves()).isEmpty();
        assertThat(WorldRules.tick(month.world(), 80).heroMoves()).hasSize(1);
    }

    @Test
    void stress23_anElderAssignsACaveToHisDisciple() {
        World w = sectMember(start());
        w = ok(w, Change.of("rise").who("Lin Feng").group("Azure Mist Sect").rank("elder").build());
        w = ok(w, Change.of("manage").who("Lin Feng").thing("Pine Wind Cave").group("Azure Mist Sect").build());
        w = ok(w, Change.of("lend").from("Lin Feng").to("Xu Ming").thing("Pine Wind Cave").build());
        assertThat(w.holding(id(w, "Xu Ming"), id(w, "Pine Wind Cave"), World.USES).orElseThrow().from()).isEqualTo(id(w, "Azure Mist Sect"));
        // someone who neither owns nor manages it can't
        assertThat(one(w, Change.of("lend").from("Xu Ming").to("Fang Yu").thing("Pine Wind Cave").build()).status()).isEqualTo(REFUSED);
    }

    @Test
    void stress24_threeYearsOfSeclusionMoveOnlyTheClock() {
        World w = sectMember(start());
        WorldRules.Tick t = WorldRules.tick(w, 20 + 3 * 360);
        assertThat(t.world().memberships(World.HERO)).hasSize(1);
        assertThat(t.overdue()).isEmpty();
    }

    @Test
    void stress25_swornBrothersAreATwoPersonGroup() {
        World w = ok(start(), Change.of("join").who("Lin Feng").group("Brotherhood of the Broken Blade").rank("elder brother").build());
        w = ok(w, Change.of("join").who("Han Shuo").group("Brotherhood of the Broken Blade").rank("younger brother").build());
        String group = id(w, "Brotherhood of the Broken Blade");
        assertThat(w.members().stream().filter(m -> m.group().equals(group))).hasSize(2);
    }

    @Test
    void stress26_aSecretPassesFromAToB() {
        World w = start();
        w = ok(w, Change.of("tell").who("Lin Feng").to("Mu Rong").about("Lin Feng carries the Time root").build());
        w = ok(w, Change.of("tell").who("Mu Rong").to("Brother Chen").about("Lin Feng carries the Time root").build());
        assertThat(w.knowledgeOf(id(w, "Brother Chen"))).anyMatch(k -> k.contains("Time root") && k.contains("told by Mu Rong"));
    }

    @Test
    void stress27_aBetIsAConditionalPromise() {
        World w = start();
        w = ok(w, Change.give("world", "Lin Feng", "Green Steel Sword", null));
        w = ok(w, Change.of("promise").from("Lin Feng").to("Zhao Kun").thing("Green Steel Sword").why("bet").when("if Zhao Kun wins the duel").build());
        w = ok(w, Change.of("promise").from("Zhao Kun").to("Lin Feng").copper(1000L).why("bet").when("if Lin Feng wins the duel").build());
        assertThat(w.holdingsOf(World.HERO)).hasSize(1);
        Step lost = one(w, Change.of("settle").from("Lin Feng").to("Zhao Kun").build());
        assertThat(lost.status()).isEqualTo(APPLIED);
        assertThat(lost.world().owns(id(lost.world(), "Zhao Kun"), id(lost.world(), "Green Steel Sword"))).isTrue();
    }

    @Test
    void stress28_aCompanionKeepsHisHutWhileHeTravels() {
        World w = ok(start(), Change.of("give").from("world").to("Lin Feng").thing("Lin family hut").thingKind("place").build());
        w = ok(w, Change.of("lend").from("Lin Feng").to("Xiao Mei").thing("Lin family hut").whileAllowed().build());
        String hut = id(w, "Lin family hut");
        assertThat(w.mayUse(id(w, "Xiao Mei"), hut, 99)).isTrue();
        assertThat(w.owners(hut)).containsExactly(World.HERO);
    }

    @Test
    void stress29_bodySeizingIsANote() {
        World w = ok(start(), Change.of("note").who("Li Wei").what("Li Wei's body is held by the Blood Demon").build());
        assertThat(w.find("Li Wei").orElseThrow().notes()).containsExactly("Li Wei's body is held by the Blood Demon");
    }
}
