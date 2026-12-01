package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatAsk;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.ChatPersonNow;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson;
import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** B (the player, 2 Dec): chat updates the cards as it goes; what is asked of him waits on his answer, or is ignored. */
class CultivationChatAsksTest {

    private static long ids = 1;

    private static DtStoryChat row(String speaker, String content) {
        DtStoryChat r = new DtStoryChat();
        r.setId(ids++);
        r.setThread(CultivationChat.GROUP);
        r.setSpeaker(speaker);
        r.setContent(content);
        return r;
    }

    private static SpacePerson person(long card, String name) {
        return new SpacePerson(card, name, null, null, null);
    }

    @Test
    void anAskWaitsUntilAnsweredOrIgnored() {
        List<DtStoryChat> stay = new ArrayList<>(List.of(
                row("Su Yan", "The month's rent is due, Lin Feng."),
                row(CultivationChat.ASK, "Su Yan|the month's rent, 30 copper"),
                row(CultivationChat.ASK, "Old Wei|help mending his roof")));
        assertThat(CultivationChat.openAsks(stay)).extracting(ChatAsk::name).containsExactly("Su Yan", "Old Wei");
        assertThat(StoryServiceImpl.waitingWarning(CultivationChat.openAsks(stay)))
                .startsWith("Su Yan is waiting for his answer: the month's rent, 30 copper.");
        stay.add(row(CultivationChat.ANSWERED, "Su Yan|the month's rent, 30 copper"));
        stay.add(row(CultivationChat.IGNORED, "Old Wei|help mending his roof"));
        assertThat(CultivationChat.openAsks(stay)).isEmpty();
        // the records never show in the talk, and the memory step hears what he ignored
        assertThat(CultivationChat.recordRow(stay.get(1))).isTrue();
        assertThat(CultivationChat.recordRow(row(CultivationChat.GAME, "Paid 30 copper"))).isFalse();
        assertThat(CultivationChat.transcript(stay, List.of(), 50))
                .contains("Su Yan: The month's rent is due").doesNotContain("⚙ask")
                .contains("He left these unanswered: Old Wei asked: help mending his roof");
    }

    @Test
    void whatTheTalkChangedReachesTheCardsOfThoseInIt() {
        List<SpacePerson> in = List.of(person(7, "Su Yan"));
        var updates = CultivationChat.castUpdates(List.of(
                new ChatPersonNow("Su Yan", "flustered and warmer since he flirted with her", "shy", List.of("he has a Heaven-grade root"),
                        null, "sweetheart", "he courted her over tea", "to see him again", null, null, null),
                new ChatPersonNow("Someone Not Here", "angry", null, null, null, null, null, null, null, null, null)), in);
        assertThat(updates).singleElement().satisfies(u -> {
            assertThat(u.card()).isEqualTo("7");
            assertThat(u.feeling()).isEqualTo("flustered and warmer since he flirted with her");
            assertThat(u.learned()).singleElement().satisfies(k -> assertThat(k.fact()).isEqualTo("he has a Heaven-grade root"));
            assertThat(u.bonds()).singleElement().satisfies(b -> {
                assertThat(b.with()).isEqualTo("him");
                assertThat(b.bond()).isEqualTo("sweetheart");
            });
            assertThat(u.want()).isEqualTo("to see him again");
        });
        // the memory step's own card code takes it
        StoryCast.Card su = new StoryCast.Card();
        su.id = 7L;
        su.name = "Su Yan";
        su.nameKnown = true;
        List<StoryCast.Card> cards = new ArrayList<>(List.of(su));
        StoryCast.applyPeople(1L, cards, updates, 10, true);
        assertThat(su.feeling).isEqualTo("flustered and warmer since he flirted with her");
        assertThat(su.mood).isEqualTo("shy");
        assertThat(cards).hasSize(1);
    }
}
