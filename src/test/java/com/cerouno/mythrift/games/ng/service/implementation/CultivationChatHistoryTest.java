package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The player, 2 Dec: every talk in every place is kept for good and can be read again, pictures and clips with it. */
class CultivationChatHistoryTest {

    private static long next = 1;

    private static DtStoryChat line(String thread, String speaker, Long card, String text, String place, Integer kept, int day) {
        DtStoryChat r = new DtStoryChat();
        r.setId(next++);
        r.setThread(thread);
        r.setSpeaker(speaker);
        r.setCardId(card);
        r.setContent(text);
        r.setPlace(place);
        r.setKeptSeq(kept);
        r.setDay(day);
        r.setMinute(600);
        r.setSeq(1);
        return r;
    }

    @Test
    void pastStaysAreGroupedByPlaceNewestFirstWithTheirPictures() {
        StoryCast.Card su = new StoryCast.Card();
        su.id = 7L;
        su.name = "Su Yin";
        su.nameKnown = true;
        DtStoryChat a = line(CultivationChat.GROUP, "Lin Feng", null, "Welcome.", "father's hunting hut", 5, 30);
        DtStoryChat b = line(CultivationChat.GROUP, "Su Yin", 7L, "Thank you.", "father's hunting hut", 5, 30);
        DtStoryChat note = line(CultivationChat.GROUP, CultivationChat.GAME, null, "Paid 10 copper", "father's hunting hut", 5, 30);
        DtStoryChat count = line(CultivationChat.GROUP, CultivationChat.COUNTED, null, "{}", "father's hunting hut", 5, 30);
        DtStoryChat c = line("p:7", "Lin Feng", null, "A word alone?", "Spirit-Gathering Cave", 9, 60);
        DtStoryChat old = line(CultivationChat.GROUP, "Lin Feng", null, "Long ago.", null, 2, 10);
        var h = CultivationChat.history(List.of(old, a, b, note, count, c), List.of(su), "Lin Feng", null, Map.of(b.getId(), 99L), Map.of());
        assertThat(h.places()).containsExactly(CultivationChat.EARLIER, "father's hunting hut", "Spirit-Gathering Cave");
        assertThat(h.stays()).extracting(s -> s.keptSeq()).containsExactly(9, 5, 2);
        var hut = h.stays().get(1);
        assertThat(hut.place()).isEqualTo("father's hunting hut");
        assertThat(hut.threads()).singleElement().satisfies(t -> {
            assertThat(t.lines()).hasSize(3);
            assertThat(t.lines().get(1).imageId()).isEqualTo(99L);
        });
        assertThat(h.stays().get(0).threads().get(0).title()).isEqualTo("🔒 Su Yin");
        var onlyCave = CultivationChat.history(List.of(old, a, b, c), List.of(su), "Lin Feng", "Spirit-Gathering Cave", Map.of(), Map.of());
        assertThat(onlyCave.stays()).singleElement().satisfies(s -> assertThat(s.place()).isEqualTo("Spirit-Gathering Cave"));
    }
}
