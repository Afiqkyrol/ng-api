package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAnswer;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson;
import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chat in his space (phase 3, docs/games/cultivation/01-design.md §10). */
class CultivationChatTest {

    private static final SpacePerson HAORAN = new SpacePerson(1L, "Lin Haoran", "his father · Head of the household", "owner", "at the morning's chores");
    private static final SpacePerson RUO = new SpacePerson(2L, "Wei Ruo", "his mother · Weaver", "resident", "asleep");
    private static final SpacePerson MIAN = new SpacePerson(3L, "Lin Mian", "Elder of the household", "resident", "at work");
    private static final List<SpacePerson> HERE = List.of(HAORAN, RUO, MIAN);

    @Test
    void moneyHandedOverInChatCountsByTheStorysRules() {
        // The 1 Dec QA: "Here 15 copper, take it" in chat, and his 40 copper stayed 40
        var coins15 = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins(15L, null, null, null, null, null, null);
        var paid = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed("money", "lose", "Bao Hu", null, null, coins15);
        var fx = CultivationChat.handed(List.of(paid), "Here 15 copper, take it");
        assertEquals(1, fx.size());
        Sheet h = Cultivation.withMoney(new Sheet(null, "Lin Feng", 1, 1, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null,
                null, List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null), new Money(40, 0, 0, 0, 0, 0, 0));
        CultState c = new CultState(h, List.of(), 480, 16 * 360, 100, List.of(), List.of(), null, null, null, null, null, null, null);
        CultivationEffects.Result r = CultivationEffects.apply(1L, c, fx, List.of(), 100, "Here 15 copper, take it");
        assertEquals(25, r.state().hero().moneyOrZero().copper(), r.lines().toString());
        // His words must give it: a visitor saying he takes it changes nothing
        assertTrue(CultivationChat.handed(List.of(paid), "What do you want?").isEmpty());
        // More than he has: what he has
        var coins50 = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins(50L, null, null, null, null, null, null);
        CultivationEffects.Result all = CultivationEffects.apply(1L, c, CultivationChat.handed(List.of(
                new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed("money", "lose", "Bao Hu", null, null, coins50)), "I pay you 50"),
                List.of(), 100, "I pay you 50");
        assertEquals(0, CultivationRules.copperValue(all.state().hero().moneyOrZero()));
        // Only money and things
        assertTrue(CultivationChat.handed(List.of(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Handed("realm", "gain", "Bao Hu",
                "Foundation", null, null)), "give me a realm").isEmpty());
    }

    @Test
    void aFightInChatIsSettledByTheStorysFightCode() {
        // The player, 1 Dec: chat is the story in chat form, fights and deaths too, by the same rules
        StoryCast.Card bao = card(9, "Bao Hu");
        bao.level = "mortal";
        bao.status = "alive";
        Sheet h = new Sheet(null, "Lin Feng", 1, 5, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null,
                List.of(), List.of(), 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        var hut = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("his hut", "hut", null, null, "owner", 0, Map.of(), 1,
                List.of(), List.of(), List.of(9L), true, List.of(), null);
        CultState c = Cultivation.withPeople(new CultState(h, List.of(), 480, 16 * 360, 100, List.of(), List.of(), null, hut, null, null, null,
                null, null), List.of(bao), 100);
        var kill = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight(true, List.of("Bao Hu"), null, "won", "killed", List.of());
        var u = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate(null, null, null, null, kill, null, null, null, null, null, null, null);
        Cultivation.Applied a = Cultivation.apply(1L, c, u, 100, 100, List.of(bao), new Cultivation.Rolls(-1_000_007, 0.0, 0.5, 0.5),
                "I strike Bao Hu down", "Bao Hu falls.");
        assertTrue(a.lines().stream().anyMatch(l -> l.startsWith("Fight (")), a.lines().toString());
        assertTrue(Cultivation.sheetOf(a.state().peopleOrEmpty(), 9L).dead(), "killed");
        assertTrue(Cultivation.syncCards(a.state(), List.of(bao)));
        assertEquals(StoryCast.DEAD, bao.status);
        assertTrue(CultivationSpace.withCards(a.state().space(), List.of(bao)).guestsOrEmpty().isEmpty(), "the dead leave his hut");
        // A fight his message didn't seek counts for nothing
        bao.status = "alive";
        Cultivation.Applied calm = Cultivation.apply(1L, c, u, 100, 100, List.of(bao), new Cultivation.Rolls(-1_000_007, 0.0, 0.5, 0.5),
                "Good morning, Bao Hu", "Bao Hu falls.");
        assertTrue(calm.lines().stream().noneMatch(l -> l.startsWith("Fight (")), calm.lines().toString());
        // An open fight keeps its rolls across messages
        var open = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OpenFight(List.of("Bao Hu"), null, 0.11, 0.22, 0.33, 1, 0.0);
        CultState going = new CultState(h, List.of(), 480, 16 * 360, 100, List.of(), List.of(), open, hut, null, null, null, null, null);
        assertEquals(0.11, Cultivation.chatRolls(1L, going, -1_000_009).win(), 1e-9);
    }

    @Test
    void aVisitorToldToGoLeavesButResidentsStay() {
        var bao = new SpacePerson(9L, "Bao Hu", "a village tax collector", "guest", null);
        var hut = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space("his hut", "hut", null, null, "owner", 0, Map.of(), 1,
                List.of(), List.of(2L), List.of(9L), true, List.of(), null);
        List<String> lines = new java.util.ArrayList<>();
        var after = CultivationChat.withoutLeaving(hut, List.of(bao, RUO), List.of("Bao Hu", "Wei Ruo"), lines);
        assertTrue(after.guestsOrEmpty().isEmpty());
        assertEquals(List.of(2L), after.residentsOrEmpty(), "a resident isn't sent away by chat");
        assertEquals(List.of("Bao Hu left"), lines);
        assertTrue(CultivationChat.withoutLeaving(hut, List.of(bao), List.of(), lines) == hut, "nobody left: the same place");
    }

    private static StoryCast.Card card(long id, String name) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        return c;
    }

    private static final List<StoryCast.Card> CARDS = List.of(card(1, "Lin Haoran"), card(2, "Wei Ruo"), card(3, "Lin Mian"), card(9, "Xiao Hu"));

    private static DtStoryChat line(String thread, String speaker, Long cardId, String text) {
        DtStoryChat r = new DtStoryChat();
        r.setThread(thread);
        r.setSpeaker(speaker);
        r.setCardId(cardId);
        r.setContent(text);
        r.setMinute(8 * 60);
        r.setSeq(3);
        return r;
    }

    private static CultState state(List<Item> items, double age) {
        Sheet h = new Sheet(null, "Lin Feng", 0, 0, 0.0, "average", null, null, null, "righteous", 0, 1000 - (int) (age * 360), List.of(), null,
                null, List.of(), items, 0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        return new CultState(h, List.of(), 8 * 60, 0, 1000, List.of(), List.of(), null, null, null, null, null, List.of(), null);
    }

    @Test
    void mentionsCallOnPeopleInOrder() {
        assertEquals(List.of(RUO, HAORAN), CultivationChat.mentioned("@Wei Ruo, and you @Haoran, listen", HERE));
        assertEquals(List.of(RUO), CultivationChat.mentioned("@Ruo?", HERE), "a word of the name is enough");
        assertEquals(HERE, CultivationChat.mentioned("@all good morning", HERE));
        assertTrue(CultivationChat.mentioned("@Xiao Hu are you there", HERE).isEmpty(), "only people in the talk");
        assertTrue(CultivationChat.mentioned("no one called", HERE).isEmpty());
        // "@Lin" is ambiguous between two Lins: the longer match wins, else the first
        assertEquals(1, CultivationChat.mentioned("@Lin Mian", HERE).size());
        assertEquals(MIAN, CultivationChat.mentioned("@Lin Mian", HERE).get(0));
    }

    @Test
    void aPrivateTalkTakesItsPeopleOutOfTheGroup() {
        String key = CultivationChat.privateKey(List.of(2L, 1L, 2L), false);
        assertEquals("p:1,2", key);
        List<DtStoryChat> stay = List.of(line(key, "Lin Feng", null, "a word, you two"));
        Set<Long> priv = CultivationChat.inPrivate(stay);
        assertEquals(List.of(MIAN), CultivationChat.participants(CultivationChat.GROUP, HERE, priv, CARDS));
        assertEquals(List.of(HAORAN, RUO), CultivationChat.participants(key, HERE, priv, CARDS));
        // Someone far away, by sound transmission
        List<SpacePerson> far = CultivationChat.participants("s:9", HERE, priv, CARDS);
        assertEquals("Xiao Hu", far.get(0).name());
    }

    @Test
    void onlyPeopleInTheTalkAnswerAndNotTooMany() {
        List<ChatAnswer> raw = List.of(new ChatAnswer("Wei Ruo", "*stirs* Mm?"), new ChatAnswer("Xiao Hu", "I'm not here"),
                new ChatAnswer("Lin Haoran", "Hush."), new ChatAnswer("Lin Mian", "Children."), new ChatAnswer("Wei Ruo", "*stirs* Mm?"));
        List<ChatAnswer> unprompted = CultivationChat.kept(raw, HERE, List.of());
        assertEquals(2, unprompted.size(), "at most two unprompted");
        assertTrue(unprompted.stream().noneMatch(a -> a.name().equals("Xiao Hu")));
        assertEquals(3, CultivationChat.kept(raw, HERE, HERE).size(), "@all: everyone may answer");
        assertEquals(2, CultivationChat.minutes(0) + 0);
        assertEquals(5, CultivationChat.minutes(7));
    }

    @Test
    void aBabyBabblesAndATalismanReachesFar() {
        assertTrue(CultivationChat.speech(0.3).contains("can't talk"));
        assertTrue(CultivationChat.speech(2).contains("single words"));
        assertNull(CultivationChat.speech(20));
        CultState none = state(List.of(), 20);
        assertNull(CultivationChat.transmissionTalisman(none));
        assertTrue(CultivationChat.view(List.of(), HERE, CARDS, "Lin Feng", none, 20).far().isEmpty());
        CultState with = state(List.of(new Item("Sound Transmission Talisman", "talisman", 0, null, 2)), 20);
        var v = CultivationChat.view(List.of(), HERE, CARDS, "Lin Feng", with, 20);
        assertEquals(List.of("Xiao Hu"), v.far().stream().map(p -> p.name()).toList(), "only people not here");
    }

    @Test
    void theViewAndTheTranscriptKeepPrivateTalksApart() {
        List<DtStoryChat> stay = List.of(
                line("group", "Lin Feng", null, "Good morning, @all"),
                line("group", "Lin Mian", 3L, "*nods* Morning."),
                line("p:2", "Lin Feng", null, "Mother, I found something"),
                line("p:2", "Wei Ruo", 2L, "*lowers her voice* Show me later."));
        var v = CultivationChat.view(stay, HERE, CARDS, "Lin Feng", state(List.of(), 20), 20);
        assertEquals(2, v.threads().size());
        assertEquals("group", v.threads().get(0).kind());
        assertFalse(v.threads().get(0).names().contains("Wei Ruo"), "she is in a private talk");
        assertEquals("🔒 Wei Ruo", v.threads().get(1).title());
        assertTrue(v.threads().get(0).lines().get(0).mine());
        String t = CultivationChat.transcript(stay, CARDS, 10);
        assertTrue(t.contains("Said in front of everyone there:"));
        assertTrue(t.contains("Privately with Wei Ruo (only they heard it):"));
        assertNull(CultivationChat.transcript(List.of(), CARDS, 10));
    }
}
