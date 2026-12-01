package com.cerouno.mythrift.games.ng.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Phase 2's pieces: the narrator's change lines, the memory step's form, and the two compared. */
class WorldReadersTest {

    private static final String REPLY = """
            Elder Han set the jade token in his palm. "The Black Lotus Cave is yours to cultivate in, as a core candidate."

            Seven Qi Gathering Pills rolled from the bottle.

            ===CHANGES===
            join: Lin Feng | Azure Mist Sect | core candidate
            lend: Elder Han -> Lin Feng | Black Lotus Cave | the Azure Mist Sect's, while he is a member
            give: Elder Han -> Lin Feng | 7 Qi Gathering Pills
            pay: Lin Feng -> Bao Hu | 15 copper
            name: Lady = Mu Rong
            name: masked woman = Bai Lian (false)
            trait: Mu Rong | hair | purple
            tells: Mu Rong -> Lin Feng | the river is flooding (rumour)
            steal: Xiao Mei <- Lin Feng | Jade Pendant
            promise: Squire Zhao -> Lin Feng | 10 silver | if he guides him to the ruins
            use: Lin Feng | 1 Qi Gathering Pill
            nonsense without a colon
            """;

    @Test
    void theLinesAreCutFromTheReplyAndRead() {
        ChangeLines.Split s = ChangeLines.split(REPLY);
        assertThat(s.visible()).endsWith("rolled from the bottle.").doesNotContain("CHANGES");
        assertThat(s.raw()).hasSize(12);
        assertThat(s.changes()).hasSize(11);
        Change join = s.changes().get(0);
        assertThat(join.op()).isEqualTo("join");
        assertThat(join.group()).isEqualTo("Azure Mist Sect");
        assertThat(join.rank()).isEqualTo("core candidate");
        Change lend = s.changes().get(1);
        assertThat(lend.group()).isEqualTo("Azure Mist Sect");
        assertThat(lend.whileMember()).isEqualTo("Azure Mist Sect");
        Change pills = s.changes().get(2);
        assertThat(pills.thing()).isEqualTo("Qi Gathering Pill");
        assertThat(pills.count()).isEqualTo(7);
        assertThat(s.changes().get(3).copper()).isEqualTo(15L);
        assertThat(s.changes().get(5).claimed()).isTrue();
        assertThat(s.changes().get(7).kindNow()).isEqualTo(World.RUMOURED);
        Change steal = s.changes().get(8);
        assertThat(steal.to()).isEqualTo("Xiao Mei");
        assertThat(steal.from()).isEqualTo("Lin Feng");
        assertThat(s.changes().get(9).copper()).isEqualTo(1000L);
        assertThat(s.changes().get(10).to()).isEqualTo(World.NOBODY);
    }

    @Test
    void theLinesAppliedDoWhatTheySay() {
        World w = World.start("Lin Feng");
        WorldRules.Batch b = WorldRules.applyAll(w, ChangeLines.split(REPLY).changes(), WorldRules.Ctx.at(20, 600, "narrator").withHero(500L, null));
        World after = b.world();
        String cave = after.find("Black Lotus Cave").orElseThrow().id();
        assertThat(after.holding(World.HERO, cave, World.USES)).isPresent();
        assertThat(after.memberships(World.HERO)).hasSize(1);
        assertThat(after.find("Mu Rong").orElseThrow().trait("hair")).isEqualTo("purple");
        assertThat(b.refused()).isEmpty();
    }

    @Test
    void theStreamNeverShowsTheLines() {
        List<String> shown = new ArrayList<>();
        var hide = ChangeLines.hiding(shown::add);
        String[] pieces = {"Elder Han nodded.\n", "\nThe cave was cold.", "\n\n==", "=CHANGES", "===\njoin: Lin Feng | Azure", " Mist Sect | core"};
        for (String p : pieces) hide.accept(p);
        String all = String.join("", shown);
        assertThat(all).startsWith("Elder Han nodded.").contains("The cave was cold.").doesNotContain("=").doesNotContain("join");
        // a scene break of "===" is shown once its line is whole
        List<String> shown2 = new ArrayList<>();
        var hide2 = ChangeLines.hiding(shown2::add);
        for (String p : new String[]{"Night fell.\n", "===", "\nMorning came."}) hide2.accept(p);
        assertThat(String.join("", shown2)).isEqualTo("Night fell.\n===\nMorning came.");
    }

    @Test
    void moneyAndCountsAreRead() {
        assertThat(ChangeLines.money("2 silver, 50 copper")).isEqualTo(250L);
        assertThat(ChangeLines.money("3 low-grade spirit stones")).isEqualTo(300_000L);
        assertThat(ChangeLines.money("ten silver")).isNull();
        assertThat(ChangeLines.money("Qi Gathering Pill")).isNull();
        // questions only for what moves the game (2 Dec)
        assertThat(Compare.settle(new Compare.Doubt(Change.of("note").who("Elder Mo").what("wary of him").build(), "memory", ""))).isEqualTo(Compare.Settle.TAKE);
        assertThat(Compare.settle(new Compare.Doubt(Change.of("move").who("Elder Mo").place("Sect Pavilion").build(), "memory", ""))).isEqualTo(Compare.Settle.TAKE);
        assertThat(Compare.settle(new Compare.Doubt(Change.of("tell").who("Elder Mo").to("Lin Feng").about("the trial").build(), "narrator", ""))).isEqualTo(Compare.Settle.TAKE);
        assertThat(Compare.settle(new Compare.Doubt(Change.of("tell").who("Elder Mo").to("Lin Feng").about("the trial").build(), "memory", ""))).isEqualTo(Compare.Settle.DROP);
        assertThat(Compare.settle(new Compare.Doubt(Change.of("give").from("Elder Mo").to("Lin Feng").copper(100L).build(), "memory", ""))).isEqualTo(Compare.Settle.ASK);
        assertThat(Compare.settle(new Compare.Doubt(Change.of("join").who("Lin Feng").group("Iron Sword Sect").build(), "narrator", ""))).isEqualTo(Compare.Settle.ASK);
        assertThat(ChangeLines.counted("Jade Pendant").thing()).isEqualTo("Jade Pendant");
        // story 76: the tier after a place's name isn't its name
        assertThat(ChangeLines.counted("Spirit-Gathering Cave (Third Peak), tier 3").thing())
                .isEqualTo(ChangeLines.counted("Spirit-Gathering Cave (Third Peak)").thing());
        assertThat(ChangeLines.counted("3 x Spirit Grass").count()).isEqualTo(3);
        assertThat(ChangeLines.counted("Spirit Grass x3").count()).isEqualTo(3);
    }

    @Test
    void theMemoryFormReadsIntoTheSameChanges() {
        List<Change> mem = ChangeForm.toChanges(List.of(
                new ChangeForm.Item("join", null, "Lin Feng", null, null, null, null, null, "Azure Mist Sect", "core candidate", null, null, null, null, null, null, null, null, null, null, null, null),
                new ChangeForm.Item("lend", null, null, "Elder Han", "Lin Feng", "Black Lotus Cave", null, null, "Azure Mist Sect", null, null, null, null, null, null, "while a member", null, null, null, null, null, null),
                new ChangeForm.Item("give", null, null, "Elder Han", "Lin Feng", "Qi Gathering Pills", 7, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null),
                new ChangeForm.Item("pay", null, null, "Lin Feng", "Bao Hu", null, null, "15 copper", null, null, null, null, null, null, null, null, null, null, null, null, null, null)));
        assertThat(mem.get(1).whileMember()).isEqualTo("Azure Mist Sect");
        World w = World.start("Lin Feng");
        Compare.Result r = Compare.compare(w, ChangeLines.split(REPLY).changes(), mem);
        assertThat(r.both()).hasSize(4);
        assertThat(r.doubts()).hasSize(7).allMatch(d -> d.by().equals("narrator"));
        assertThat(r.doubts().get(0).ask()).isEqualTo("Is the person the story called \"Lady\" named Mu Rong?");
    }

    @Test
    void aChangeOnlyOneReadNamesIsAskedAndAYesAppliesIt() {
        World w = World.start("Lin Feng");
        List<Change> narr = List.of(ChangeLines.parse("lend: Elder Han -> Lin Feng | Black Lotus Cave | the Azure Mist Sect's, while he is a member"));
        Compare.Result r = Compare.compare(w, narr, List.of());
        assertThat(r.doubts()).singleElement().satisfies(d ->
                assertThat(d.ask()).isEqualTo("Did Elder Han let Lin Feng use Black Lotus Cave while it stays the Azure Mist Sect's?"));
        List<Change> yes = Compare.confirmed(r.doubts(), new Compare.Answers(List.of(new Compare.Answer(1, true))));
        assertThat(yes).hasSize(1);
        assertThat(Compare.confirmed(r.doubts(), new Compare.Answers(List.of(new Compare.Answer(1, false))))).isEmpty();
        assertThat(Compare.askText("Elder Han ...", r.doubts())).contains("1. Did Elder Han");
    }

    @Test
    void theCheckReadsTheWholeRankFromTheRoleTheReplayWrote() {
        World w = World.start("Lin Feng");
        var qs = WorldCheck.roleQuestions(w, "Core Legacy Candidate of the Azure Mist Sect; under Elder Han; residing at Black Lotus Cave; awaiting formal induction.");
        assertThat(qs).singleElement().satisfies(q -> {
            assertThat(q.ifYes().rank()).isEqualTo("Core Legacy Candidate");
            assertThat(q.ifYes().group()).isEqualTo("Azure Mist Sect");
        });
    }

    @Test
    void aMemoryGiftWithNoReceiverIsHis() {
        Change c = ChangeForm.toChange(new ChangeForm.Item("give", null, null, "Elder Han", null, "Azure Mist Heart Sutra", 1, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, "manual"));
        assertThat(c.to()).isEqualTo(World.HERO);
        assertThat(c.sort()).isEqualTo("manual");
    }

    @Test
    void namesTheWorldKnowsMatchAcrossReads() {
        World w = WorldRules.apply(World.start("Lin Feng"), Change.of("name").who("Lady").name("Mu Rong").build(),
                WorldRules.Ctx.at(1, 0, "memory")).world();
        Change a = ChangeLines.parse("tells: Lady -> Lin Feng | the river is flooding");
        Change b = ChangeLines.parse("tells: Mu Rong -> he | the river is in flood");
        assertThat(Compare.same(w, a, b)).isTrue();
    }
}
