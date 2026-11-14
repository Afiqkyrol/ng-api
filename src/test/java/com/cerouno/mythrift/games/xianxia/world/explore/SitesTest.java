package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.ShopCatalog;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SitesTest {

    static final ItemCatalog ITEMS = ItemCatalog.load();
    static final ShopCatalog SHOPS = ShopCatalog.load(ITEMS);

    @Test
    void everyKindTurnsUp() {
        Set<Sites.Kind> seen = EnumSet.noneOf(Sites.Kind.class);
        Rng rng = new Rng(3);
        for (int i = 0; i < 500; i++) seen.add(Sites.rollKind(rng));
        assertEquals(EnumSet.allOf(Sites.Kind.class), seen);
    }

    @Test
    void settlementsKeepAShopOfTheirTierAndSitesDont() {
        for (Sites.Kind kind : Sites.Kind.values()) {
            Sites.Site site = Sites.create("s1", "misty_pine_hills", 2, kind, 10, new Rng(1));
            assertNotNull(site.name);
            ShopCatalog.Shop shop = Sites.shop(site);
            assertEquals(kind.settlement(), shop != null, kind.name());
            if (shop == null) continue;
            ShopCatalog world = SHOPS.with(List.of(shop));
            assertFalse(world.stock(shop.id()).isEmpty(), kind + " sells something");
            for (ShopCatalog.Offer o : world.stock(shop.id())) assertEquals(2, o.item().tierOrOne());
            assertTrue(world.inRegion("misty_pine_hills").stream().anyMatch(s -> s.id().equals(shop.id())));
            assertTrue(SHOPS.inRegion("misty_pine_hills").stream().noneMatch(s -> s.id().equals(shop.id())), "the base shops are untouched");
        }
    }
}
