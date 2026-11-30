package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** His places (the player, 30 Nov): a new place is another of his; each keeps its buildings, store and people. */
class CultivationPropertyTest {

    private static final int DAY = 500;

    private static Space place(String name, String holding, int tier, Map<String, Integer> facilities, List<Long> residents, int rooms) {
        return new Space(name, "house", holding.equals("owner") ? null : "the clan", null, holding, tier, facilities, rooms, List.of(), residents,
                List.of(), false, List.of(), null);
    }

    private static CultState state(Space home, Where at) {
        Sheet h = new Sheet(null, "Lin Feng", 2, 1, 0.0, "average", null, null, null, "righteous", 0, 0, List.of(), null, null, List.of(), List.of(),
                0.0, List.of(), Money.ZERO, Map.of(), 0, null, false, null);
        return new CultState(h, List.of(), 8 * 60, 0, DAY, List.of(), List.of(), null, home, null, at, null, List.of(), null);
    }

    private static StoryCast.Card card(long id, String name) {
        StoryCast.Card c = new StoryCast.Card();
        c.id = id;
        c.name = name;
        c.nameKnown = true;
        return c;
    }

    private static Item thing(String name) {
        return new Item(name, "material", 0, null, 1);
    }

    private static Sheet carrying(int n) {
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < n; i++) items.add(thing("Thing " + i));
        return Cultivation.withItems(state(null, null).hero(), items);
    }

    @Test
    void aPlaceHeClaimsIsHisOwn() {
        // The 1 Dec QA: a homeless hero settling in an abandoned cave was made a tenant of nobody
        var found = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("home", "found", null, "the abandoned cave", "cave",
                null, null, "gain", null, null, null, null, null, null, null, null, null);
        assertEquals("owner", CultivationEffects.placeOf(found, "found", List.of()).holding());
        var noOne = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("home", "event", null, "a ruined shrine", "shrine",
                null, null, "gain", null, null, null, null, null, null, null, null, null);
        assertEquals("owner", CultivationEffects.placeOf(noOne, "event", List.of()).holding());
        // Renting from someone stays a tenancy; living in someone's house stays a dweller's
        var rent = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("home", "event", "the innkeeper", "a room at the inn",
                "room", null, null, "gain", null, null, null, null, null, null, null, null, null);
        assertEquals("tenant", CultivationEffects.placeOf(rent, "event", List.of()).holding());
        var dorm = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("home", "event", null, "the outer dorm", "dorm",
                null, null, "gain", null, null, null, null, null, null, "dweller", null, null);
        assertEquals("dweller", CultivationEffects.placeOf(dorm, "event", List.of()).holding());
    }

    @Test
    void whatHeCannotCarryIsHiddenWhereHeIs() {
        // The 1 Dec QA: out in the world (homeless or not) what didn't fit was simply lost
        Sheet h = carrying(12);
        CultivationStanding.Moved m = CultivationStanding.overflow(h, Standing.EMPTY, null, false, "Willow Bridge");
        assertEquals(8, m.hero().itemsOrEmpty().size());
        Property cache = CultivationProperty.named(m.standing(), "Hidden cache at Willow Bridge");
        assertNotNull(cache);
        assertTrue(CultivationStanding.isCache(cache.space()));
        assertEquals(4, cache.storeOrEmpty().size());
        assertTrue(m.line().contains("hid"), m.line());
        // A second overflow there adds to the same cache, ten stacks at most; past that it's left behind
        CultivationStanding.Moved again = CultivationStanding.overflow(carrying(16), m.standing(), null, false, "Willow Bridge");
        Property after = CultivationProperty.named(again.standing(), "Hidden cache at Willow Bridge");
        assertEquals(10, after.storeOrEmpty().size());
        assertEquals(1, again.standing().propertiesOrEmpty().size());
        assertTrue(again.line().contains("left behind"), again.line());
        // Nowhere known: left behind, as before
        CultivationStanding.Moved nowhere = CultivationStanding.overflow(carrying(9), Standing.EMPTY, null, false, null);
        assertTrue(nowhere.standing().propertiesOrEmpty().isEmpty());
        assertTrue(nowhere.line().startsWith("No room in his pouch: left behind"), nowhere.line());
        // With no home, "at home" can't be (an auction's prize went to a home he didn't have)
        CultivationStanding.Moved prize = CultivationStanding.overflow(carrying(9), Standing.EMPTY, null, true, "the Azure Auction House");
        assertTrue(prize.standing().storeOrEmpty().isEmpty());
        assertNotNull(CultivationProperty.named(prize.standing(), "Hidden cache at the Azure Auction House"));
    }

    @Test
    void aCacheIsOnlyAStore() {
        Standing st = CultivationStanding.overflow(carrying(9), Standing.EMPTY, null, false, "Willow Bridge").standing();
        String name = "Hidden cache at Willow Bridge";
        CultState there = state(null, new Where("under Willow Bridge", null, null, DAY));
        assertNotNull(CultivationProperty.atCache(there, st, DAY));
        assertNull(CultivationProperty.atCache(state(null, new Where("the market", null, null, DAY)), st, DAY), "elsewhere");
        assertNull(CultivationProperty.atCache(there, st, DAY + 5), "an old report of where he is");
        // Never entered as a place (that would give it the space screen), never home, sold, lived in, or left while full
        assertNull(CultivationProperty.atOne(there, st, DAY));
        assertEquals("A hidden cache can't be his home.", CultivationProperty.madeHome(there, st, name).refused());
        assertEquals("A hidden cache can't be sold.", CultivationProperty.sold(there, st, name, true).refused());
        assertEquals("Take what's hidden there first.", CultivationProperty.sold(there, st, name, false).refused());
        assertEquals("No one can live in a hidden cache.", CultivationProperty.moved(there, st, List.of(1L), name, List.of()).refused());
        // The panel shows it, its things, and whether he can reach it now
        var views = CultivationProperty.views(there, st, DAY);
        assertEquals(1, views.size());
        assertTrue(views.get(0).cache());
        assertTrue(views.get(0).reachable());
        assertEquals(List.of("Thing 8"), views.get(0).items());
        assertNull(views.get(0).sellPrice());
        // Emptied, it is gone
        Property cache = CultivationProperty.named(st, name);
        assertTrue(CultivationProperty.withCacheStore(st, cache, List.of()).propertiesOrEmpty().isEmpty());
    }

    @Test
    void withNoHomeAPlacesStoreCannotComeHome() {
        Standing st = CultivationProperty.adopted(Standing.EMPTY, place("the hut", "owner", 0, Map.of(), List.of(), 1), new ArrayList<>());
        Property hut = CultivationProperty.named(st, "the hut");
        List<Property> list = new ArrayList<>(List.of(new Property(hut.space(), List.of(thing("Jade")))));
        st = new Standing(st.fame(), st.home(), st.here(), st.contribution(), st.auction(), st.fameDay(), st.events(), st.store(), list);
        assertEquals("He has no home for what's stored there: take it out first.",
                CultivationProperty.sold(state(null, null), st, "the hut", true).refused());
    }

    @Test
    void aNewPlaceIsAnotherOfHisAndHeCanMakeItHome() {
        Space old = place("the old courtyard", "owner", 1, Map.of("vault", 2), List.of(2L), 3);
        List<String> lines = new ArrayList<>();
        Standing st = CultivationStanding.withStore(Standing.EMPTY, List.of(new Item("Spirit Herb", "material", 4, null, 20)));
        st = CultivationProperty.adopted(st, place("Azure Peak cave abode", "owner", 2, Map.of(), List.of(), 2), lines);
        assertEquals(1, st.propertiesOrEmpty().size());
        assertTrue(lines.get(0).contains("his home is still where it was"));
        // Make the cave his home: the old courtyard stays his, with its vault, its store and the people living there
        CultivationProperty.Changed ch = CultivationProperty.madeHome(state(old, null), st, "Azure Peak cave abode");
        assertNull(ch.refused());
        assertEquals("Azure Peak cave abode", ch.state().space().name());
        Property kept = CultivationProperty.named(ch.standing(), "the old courtyard");
        assertNotNull(kept);
        assertEquals(2, kept.space().facility("vault"));
        assertEquals(List.of(2L), kept.space().residentsOrEmpty(), "nobody moved without being asked");
        assertEquals(20, kept.storeOrEmpty().get(0).countNow());
        assertTrue(ch.standing().storeOrEmpty().isEmpty(), "the cave's own store is empty");
    }

    @Test
    void heGoesToAPlaceOfHisAndUsesIt() {
        Standing st = CultivationProperty.adopted(Standing.EMPTY, place("the old courtyard", "owner", 1, Map.of(), List.of(2L), 3), new ArrayList<>());
        CultState c = state(place("Azure Peak cave abode", "owner", 2, Map.of(), List.of(), 2), new Where("The Old Courtyard", null, null, DAY));
        Property p = CultivationProperty.atOne(c, st, DAY);
        assertNotNull(p, "the story has him at it");
        CultState in = CultivationProperty.entered(c, p, DAY);
        assertEquals("the old courtyard", in.here().name());
        assertEquals("owner", in.here().holding(), "his, not a guest's");
        assertNotNull(CultivationProperty.inOne(in, st));
        // Something built there stays with it
        Space built = CultivationSpace.withFacilities(in.visiting(), Map.of("meditation chamber", 1));
        Standing synced = CultivationProperty.synced(in.withVisiting(built), st);
        assertEquals(1, CultivationProperty.named(synced, "the old courtyard").space().facility("meditation chamber"));
        assertFalse(CultivationProperty.named(synced, "the old courtyard").space().insideNow());
    }

    @Test
    void peopleWhoSayYesMoveAsRoomAllows() {
        // He is back at the old courtyard, asking Mother (2) and Lin Mei (3) to come to the cave abode (2 rooms, empty)
        Standing st = CultivationProperty.adopted(Standing.EMPTY, place("the old courtyard", "owner", 1, Map.of(), List.of(2L, 3L, 4L), 4), new ArrayList<>());
        CultState home = state(place("Azure Peak cave abode", "owner", 2, Map.of(), List.of(), 2), null);
        CultState there = CultivationProperty.entered(home, CultivationProperty.named(st, "the old courtyard"), DAY);
        List<StoryCast.Card> cards = List.of(card(2, "Song Meili"), card(3, "Lin Mei"), card(4, "Old Man Lin Bo"));
        CultivationProperty.Changed mv = CultivationProperty.moved(there, st, List.of(2L, 3L, 4L), "Azure Peak cave abode", cards);
        assertNull(mv.refused());
        assertEquals(List.of(2L, 3L), mv.state().space().residentsOrEmpty(), "two rooms");
        assertTrue(mv.line().contains("no room for Old Man Lin Bo"));
        assertEquals(List.of(4L), mv.state().here().residentsOrEmpty(), "who didn't fit stays where he lives");
        // A family home isn't his to offer
        Standing family = CultivationProperty.adopted(Standing.EMPTY, place("the Lin house", "dweller", 0, Map.of(), List.of(), 3), new ArrayList<>());
        assertNotNull(CultivationProperty.moved(home, family, List.of(2L), "the Lin house", cards).refused());
    }

    @Test
    void sellingAndLeaving() {
        Space home = place("Azure Peak cave abode", "owner", 2, Map.of(), List.of(), 2);
        Standing st = CultivationProperty.adopted(Standing.EMPTY, place("the old courtyard", "owner", 1, Map.of("vault", 1), List.of(2L), 3), new ArrayList<>());
        assertNotNull(CultivationProperty.sold(state(home, null), st, "the old courtyard", true).refused(), "people still live there");
        Standing empty = CultivationProperty.adopted(Standing.EMPTY, place("the old courtyard", "owner", 1, Map.of("vault", 1), List.of(), 3), new ArrayList<>());
        CultivationProperty.Changed sold = CultivationProperty.sold(state(home, null), empty, "the old courtyard", true);
        assertNull(sold.refused());
        assertEquals(900 + 25, CultivationProperty.price(place("x", "owner", 1, Map.of("vault", 1), List.of(), 1)), 1e-9, "300×3 + half a level-1 build");
        assertTrue(CultivationRules.copperValue(sold.state().hero().moneyOrZero()) > 0);
        assertTrue(sold.standing().propertiesOrEmpty().isEmpty());
        // A rented place can be left, not sold
        Standing rented = CultivationProperty.adopted(Standing.EMPTY, place("a rented room", "tenant", 0, Map.of(), List.of(), 1), new ArrayList<>());
        assertNotNull(CultivationProperty.sold(state(home, null), rented, "a rented room", true).refused());
        assertNull(CultivationProperty.sold(state(home, null), rented, "a rented room", false).refused());
    }
}
