package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player, 1 Dec: 15 copper paid to Bao Hu in chat was paid again when he left (25 → 10). */
class CultivationCountedOnceTest {

    private static DtStoryChat row(String speaker, String text) {
        DtStoryChat r = new DtStoryChat();
        r.setThread("g");
        r.setSpeaker(speaker);
        r.setContent(text);
        r.setMinute(8 * 60);
        r.setSeq(3);
        return r;
    }

    private static DtStoryChat counted(long copper, List<String> items, List<String> foes) {
        return row(CultivationChat.COUNTED, GameDefs.write(new CultivationChat.Counted(copper, items, foes)));
    }

    private static Coins copper(long n) {
        return new Coins(n, null, null, null, null, null, null);
    }

    private static CultUpdate leave(Coins money, List<Thing> gained, List<Thing> lost, Fight fight) {
        return new CultUpdate("14:00", null, null, null, fight, null, gained, null, lost, money, null, null, null, null, null);
    }

    @Test
    void aChatPaymentIsNotPaidAgainOnLeaving() {
        List<DtStoryChat> stay = List.of(row("Lin Feng", "Here, 15 copper."), row("Bao Hu", "Thanks."), row(CultivationChat.GAME, "Paid 15 copper"),
                counted(-15, List.of(), List.of()));
        CultUpdate u = CultivationChat.notCountedTwice(71L, leave(copper(-15), null, List.of(new Thing("copper", "money", null, 15, null, null, null)), null), stay);
        assertNull(u.money());
        assertTrue(u.lost().isEmpty());
        assertEquals("14:00", u.clock(), "the rest of the report stands");
    }

    @Test
    void twoChatPaymentsReportedAsOneTotalAreNotPaidAgain() {
        List<DtStoryChat> stay = List.of(counted(-15, List.of(), List.of()), counted(-200, List.of(), List.of()));
        assertNull(CultivationChat.notCountedTwice(71L, leave(new Coins(-15L, -2L, null, null, null, null, null), null, null, null), stay).money());
    }

    @Test
    void aDifferentPaymentOnLeavingStillCounts() {
        List<DtStoryChat> stay = List.of(counted(-15, List.of(), List.of()));
        CultUpdate u = CultivationChat.notCountedTwice(71L, leave(copper(-5), null, List.of(new Thing("copper", "money", null, 5, null, null, null)), null), stay);
        assertNotNull(u.money());
        assertEquals(-5L, u.money().copper());
        assertEquals(1, u.lost().size());
    }

    @Test
    void aThingHandedInChatIsNotHandedAgain() {
        List<DtStoryChat> stay = List.of(counted(0, List.of("Qi Gathering Pill"), List.of()));
        CultUpdate u = CultivationChat.notCountedTwice(71L, leave(null, null, List.of(new Thing("qi gathering pill", "pill", null, 1, null, null, null),
                new Thing("Old Sword", "weapon", null, 1, null, null, null)), null), stay);
        assertEquals(List.of("Old Sword"), u.lost().stream().map(Thing::name).toList());
    }

    @Test
    void aChatFightIsNotFoughtAgainButANewOneIs() {
        List<DtStoryChat> stay = List.of(counted(0, List.of(), List.of("Bao Hu")));
        assertNull(CultivationChat.notCountedTwice(71L, leave(null, null, null, new Fight(true, List.of("Bao Hu"), null, "won", null, null)), stay).fight());
        assertNotNull(CultivationChat.notCountedTwice(71L, leave(null, null, null, new Fight(true, List.of("a bandit"), null, "won", null, null)), stay).fight());
    }

    @Test
    void withNothingCountedTheReportIsUntouched() {
        CultUpdate u = leave(copper(-15), null, null, null);
        assertEquals(u, CultivationChat.notCountedTwice(71L, u, List.of(row("Lin Feng", "Hello."))));
    }

    @Test
    void gameRowsStayOutOfTheTranscript() {
        List<DtStoryChat> stay = List.of(row("Lin Feng", "Here, 15 copper."), row(CultivationChat.GAME, "Paid 15 copper"), counted(-15, List.of(), List.of()));
        String t = CultivationChat.transcript(stay, List.of(), 10);
        assertTrue(t.contains("Here, 15 copper."));
        assertFalse(t.contains("Paid 15 copper"));
        assertFalse(t.contains("⚙"));
    }
}
