package com.cerouno.mythrift.games.xianxia.world.item;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.event.EventCatalog;
import com.cerouno.mythrift.games.xianxia.world.event.EventDef;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog.Grade;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.cerouno.mythrift.games.xianxia.world.life.OriginCatalog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Items, prices, pills and gear (docs/games/xianxia/09-items-and-equipment.md, 17-economy.md, 24-item-catalog.md). */
class ItemsTest {

    private static final Content CONTENT = Content.load();
    private static final ItemCatalog CATALOG = ItemCatalog.load();
    private static final Items ITEMS = new Items(CATALOG, CONTENT);

    private static CharacterSheet sheet(int qi) {
        CharacterSheet sheet = new CharacterSheet();
        sheet.name = "Su";
        sheet.spiritRoots = new ArrayList<>(List.of(Element.WATER, Element.WOOD, Element.EARTH));
        sheet.levels.put(Realms.QI, qi);
        return sheet;
    }

    @Test
    void pricesFollowTheEconomy() {
        // 17-economy.md: a tier 2 High-grade sword costs 30 × D(15) × 2, about 1,560.
        long sword = ITEMS.price(CATALOG.item("cold_iron_sword"), Grade.HIGH, 1);
        assertEquals(Math.round(30 * Items.tierD(2) * 2), sword);
        assertTrue(sword > 1500 && sword < 1600, String.valueOf(sword));
        // A Mid Qi Gathering Pill: 5 cycles × D(5) × 1.5 = 31.
        assertEquals(Math.round(5 * Items.tierD(1) * 1.5), ITEMS.price(CATALOG.item("qi_gathering_pill"), Grade.MID, 1));
        // A Foundation Pill (Mid): 20 × D(5) = 83.
        assertEquals(Math.round(20 * Items.tierD(1)), ITEMS.price(CATALOG.item("foundation_pill"), Grade.MID, 1));
        assertEquals(Math.round(ITEMS.price(CATALOG.item("wolf_pelt"), Grade.MID, 1) * 0.4), ITEMS.sellPrice("wolf_pelt@MID"));
        assertEquals(0, ITEMS.sellPrice("hunters_map"));
        assertEquals(40, ITEMS.sellPrice("iron_collar"));
    }

    @Test
    void everyItemTheGameHandsOutIsInTheCatalog() {
        Set<String> handedOut = new HashSet<>();
        Bestiary bestiary = Bestiary.load(CONTENT);
        bestiary.templates().forEach(t -> {
            if (t.drop() != null) handedOut.add(t.drop());
        });
        RegionCatalog.load(bestiary).regions().forEach(r -> r.gather().forEach(g -> handedOut.add(g.item())));
        OriginCatalog.load().origins().forEach(o -> handedOut.addAll(o.items().keySet()));
        handedOut.addAll(List.of("1st_order_beast_core", "2nd_order_beast_core"));
        for (EventDef e : EventCatalog.load(bestiary).events()) {
            for (EventDef.Choice c : e.choices()) {
                if (c.requires() != null && c.requires().items() != null) handedOut.addAll(c.requires().items());
                for (EventDef.Outcome o : new EventDef.Outcome[]{c.success(), c.failure()}) collect(o, handedOut);
            }
        }
        List<String> missing = handedOut.stream().filter(id -> CATALOG.find(id) == null).sorted().toList();
        assertEquals(List.of(), missing);
    }

    private static void collect(EventDef.Outcome o, Set<String> out) {
        if (o == null) return;
        if (o.items() != null) out.addAll(o.items().keySet());
        if (o.fight() != null) {
            collect(o.fight().win(), out);
            collect(o.fight().lose(), out);
            collect(o.fight().flee(), out);
        }
    }

    @Test
    void everyShopSellsSomethingAndOnlyRealItems() {
        ShopCatalog shops = ShopCatalog.load(CATALOG);
        for (String region : List.of("stonebrook_valley", "riverbend_town", "misty_pine_hills", "cloudrest_city")) {
            assertFalse(shops.inRegion(region).isEmpty(), region);
            for (ShopCatalog.Shop shop : shops.inRegion(region)) assertFalse(shops.stock(shop.id()).isEmpty(), shop.id());
        }
        assertTrue(shops.stock("riverbend_market").stream().anyMatch(o -> o.key().equals("green_steel_sword@HIGH")));
        assertTrue(shops.stock("myriad_treasure_riverbend").stream().anyMatch(o -> o.key().equals("foundation_pill@MID")));
        assertTrue(shops.inRegion("old_iron_mine").isEmpty(), "the mine has no shop");
    }

    @Test
    void pillsGiveCyclesWithImpuritiesAndToleranceHalvesRepeats() {
        // Lv 15: a layer costs far more than 5 cycles, so both pills land on the same layer.
        CharacterSheet sheet = sheet(15);
        sheet.addItem("qi_gathering_pill@MID", 2);
        ITEMS.use(sheet, "qi_gathering_pill@MID", 0, new Rng(1));
        double first = sheet.progressOf(Realms.QI);
        assertEquals(3, sheet.impurities);
        ITEMS.use(sheet, "qi_gathering_pill@MID", 0, new Rng(1));
        double second = sheet.progressOf(Realms.QI) - first;
        assertEquals(15, sheet.qi());
        assertEquals(first / 2 * 0.97, second, 1e-6, "the same pill on the same layer gives half (and impurities slow it 3%)");
        assertEquals(6, sheet.impurities);
        assertEquals(0, sheet.itemCount("qi_gathering_pill@MID"));
        assertThrows(IllegalStateException.class, () -> ITEMS.use(sheet, "qi_gathering_pill@MID", 0, new Rng(1)));

        sheet.addItem("blood_essence_pill@LOW", 1);
        assertThrows(IllegalStateException.class, () -> ITEMS.use(sheet, "blood_essence_pill@LOW", 0, new Rng(1)),
                "Body Refining hasn't begun");
    }

    @Test
    void impuritiesSlowMeditationAndMeditationPurgesThem() {
        CharacterSheet clean = sheet(3);
        CharacterSheet dirty = sheet(3);
        dirty.impurities = 20;
        assertEquals(Cultivation.speed(clean, Realms.QI) * 0.8, Cultivation.speed(dirty, Realms.QI), 1e-9);
        Cultivation.meditate(dirty, Realms.QI, Cultivation.Until.CYCLES, 1, 0, 1);
        assertEquals(0, dirty.impurities, "one cycle at realm 1 is 20 days: 20 points purged");
    }

    /** A new life holds its origin's weapon (the hunter's bow), and a basic attack strikes with it. */
    @Test
    void aNewLifeStartsWithItsWeaponInHand() {
        CharacterSheet hunter = sheet(1);
        hunter.addItem("pine_bow@MID", 1);
        hunter.addItem("escape_talisman@LOW", 1);
        assertEquals("pine_bow@MID", ITEMS.equipStartingWeapon(hunter));
        assertEquals("pine_bow@MID", hunter.equipped.get(Items.WEAPON));
        assertEquals(0, hunter.itemCount("pine_bow@MID"), "out of the pack");
        assertEquals(new Items.Weapon("Bow", AttackType.PHYSICAL), ITEMS.weapon(hunter.equipped));
        CharacterSheet orphan = sheet(1);
        orphan.addItem("escape_talisman@LOW", 1);
        assertNull(ITEMS.equipStartingWeapon(orphan), "no weapon, bare hands");
        assertNull(ITEMS.weapon(orphan.equipped));
    }

    @Test
    void cleansingAndHealingPills() {
        CharacterSheet sheet = sheet(3);
        sheet.impurities = 10;
        sheet.levels.put(Realms.QI, 3);
        sheet.addItem("cleansing_pill@MID", 1);
        ITEMS.use(sheet, "cleansing_pill@MID", 0, new Rng(1));
        assertEquals(2, sheet.impurities);

        Cultivation.injure(sheet, Injury.HEAVY, 0);
        sheet.addItem("blood_recovery_pill@PEAK", 1);
        ITEMS.use(sheet, "blood_recovery_pill@PEAK", 0, new Rng(1));
        assertEquals(7, sheet.injuryUntil, "10 days, 30% off");
        sheet.addItem("blood_recovery_pill@LOW", 1);
        sheet.injury = null;
        assertThrows(IllegalStateException.class, () -> ITEMS.use(sheet, "blood_recovery_pill@LOW", 20, new Rng(1)));
    }

    @Test
    void gearAddsAboutTwelvePercentAtHighGradeAndNeedsTheRealm() {
        // A Qi Refiner focused on Essence at the tier's middle layer: what the reference is measured on.
        Build typical = new Build("t", null, Map.of(Realms.QI, 5), Map.of(), Map.of(com.cerouno.mythrift.games.xianxia.battle.model.Stat.ESSENCE, 1), List.of());
        int spell = ProfileCalculator.compute(typical, CONTENT).attack(AttackType.SPELL);
        int orb = ITEMS.gear(Map.of(Items.WEAPON, "river_jade_orb@HIGH")).attack().get(AttackType.SPELL);
        assertTrue(orb > spell * 0.08 && orb < spell * 0.2, "about 12%: " + orb + " on " + spell);
        assertEquals(Math.round(orb * 0.6 / 1.0), ITEMS.gear(Map.of(Items.WEAPON, "river_jade_orb@LOW")).attack().get(AttackType.SPELL), 1);
        Items.GearBonus plate = ITEMS.gear(Map.of(Items.ARMOUR, "green_steel_plate@HIGH"));
        assertTrue(plate.physDef() > plate.spellDef());
        assertTrue(plate.attack().get(AttackType.IMPACT) > 0);

        CharacterSheet sheet = sheet(5);
        sheet.addItem("river_jade_orb@MID", 1);
        sheet.addItem("mist_jade_orb@MID", 1);
        assertNull(ITEMS.equip(sheet, "river_jade_orb@MID"));
        assertEquals("river_jade_orb@MID", sheet.equipped.get(Items.WEAPON));
        assertEquals(0, sheet.itemCount("river_jade_orb@MID"));
        assertThrows(IllegalStateException.class, () -> ITEMS.equip(sheet, "mist_jade_orb@MID"), "tier 2 needs realm 2");
        ITEMS.unequip(sheet, Items.WEAPON);
        assertEquals(1, sheet.itemCount("river_jade_orb@MID"));
        assertTrue(sheet.equipped.isEmpty());
    }

    @Test
    void formationFlagsHideYouOrThickenTheQi() {
        CharacterSheet sheet = new CharacterSheet();
        sheet.addItem("concealment_flags@MID", 1);
        sheet.addItem("spirit_gathering_flags@LOW", 1);
        ITEMS.use(sheet, "concealment_flags@MID", 100, new Rng(1));
        assertEquals(112, sheet.concealUntil);
        ITEMS.use(sheet, "spirit_gathering_flags@LOW", 100, new Rng(1));
        assertEquals(130, sheet.gatherUntil);
        assertEquals(0, sheet.itemCount("concealment_flags@MID"));
    }

    @Test
    void gearCarriesABonusByItsTypeAndPeakASecond() {
        assertEquals(1, ITEMS.bonuses("cold_iron_sword@LOW").size());
        assertEquals("+3% Sword damage", ITEMS.bonuses("cold_iron_sword@LOW").getFirst().text());
        assertEquals(2, ITEMS.bonuses("cold_iron_sword@PEAK").size());
        assertTrue(ITEMS.bonuses("spirit_silk_robe@HIGH").getFirst().text().contains("spell armour"));
        assertEquals("spell_armour", ITEMS.bonuses("spirit_silk_robe@HIGH").getFirst().id());
        assertTrue(ITEMS.bonuses("wolf_pelt@MID").isEmpty());
        assertEquals(2, ITEMS.gearPassives(java.util.Map.of(Items.WEAPON, "cold_iron_sword@MID", Items.ARMOUR, "spirit_silk_robe@MID")).size());
    }

    @Test
    void rolledBonusesComeFirstAndGearIsOneWeaponAndOneArmour() {
        assertTrue(ITEMS.bonuses("cold_iron_sword@MID~crit").getFirst().text().contains("crit"));
        assertEquals(Grade.MID, ItemCatalog.gradeOf("cold_iron_sword@MID~crit"));
        assertEquals("crit", ItemCatalog.bonusOf("cold_iron_sword@MID~crit"));
        // v0.5 (09-items-and-equipment.md v0.2): no accessories; every weapon, focus and armour has its battle5 type
        for (ItemCatalog.ItemDef d : ITEMS.catalog().items()) {
            if (d.kind() == ItemCatalog.Kind.WEAPON || d.kind() == ItemCatalog.Kind.FOCUS) assertNotNull(d.weapon(), d.id());
            if (d.kind() == ItemCatalog.Kind.ARMOUR) assertNotNull(d.armour(), d.id());
        }
        CharacterSheet sheet = new CharacterSheet();
        sheet.levels.put(com.cerouno.mythrift.games.xianxia.battle.model.Realms.BODY, 15);
        sheet.addItem("cold_iron_saber@HIGH", 1);
        sheet.addItem("cold_iron_plate@MID", 1);
        ITEMS.equip(sheet, "cold_iron_saber@HIGH");
        ITEMS.equip(sheet, "cold_iron_plate@MID");
        var w = ITEMS.weaponOf(sheet);
        assertEquals(com.cerouno.mythrift.games.xianxia.battle5.Gear.WeaponType.SABER, w.type());
        assertEquals(com.cerouno.mythrift.games.xianxia.battle5.Gear.Grade.HIGH, w.grade());
        assertEquals(2, w.tier());
        assertEquals(com.cerouno.mythrift.games.xianxia.battle5.Gear.ArmourType.HEAVY, ITEMS.armourOf(sheet).type());
        var bare = com.cerouno.mythrift.games.xianxia.world.life.Cultivation.profile(sheet, false, null, null);
        var armed = ITEMS.profile(sheet, false);
        assertTrue(armed.physAtk() > bare.physAtk());
        assertTrue(armed.maxPa() > bare.maxPa() && armed.maxSa() > bare.maxSa());
        assertEquals(bare.maxHp(), armed.maxHp(), 1e-9);
    }

    @Test
    void ownCreationIsTheBestSelfMadeThingCarried() {
        CharacterSheet sheet = new CharacterSheet();
        assertEquals(0, ITEMS.ownCreation(sheet));
        sheet.addItem("cold_iron_sword@HIGH", 1);
        assertEquals(0, ITEMS.ownCreation(sheet), "bought, not made");
        sheet.made.put("cold_iron_sword@HIGH", 1);
        int sword = ITEMS.gear(java.util.Map.of(Items.WEAPON, "cold_iron_sword@HIGH")).attack().values().iterator().next();
        assertEquals(sword, ITEMS.ownCreation(sheet));
        sheet.addItem("cold_iron_sword@HIGH", -1);
        assertEquals(0, ITEMS.ownCreation(sheet), "only what you carry counts");
    }

    @Test
    void aSelfMadePillLeavesOneImpurityLess() {
        CharacterSheet bought = new CharacterSheet();
        bought.levels.put(Realms.QI, 3);
        bought.spiritRoots.add(Element.FIRE);
        bought.addItem("qi_gathering_pill@LOW", 1);
        ITEMS.use(bought, "qi_gathering_pill@LOW", 0, new Rng(1));
        CharacterSheet made = new CharacterSheet();
        made.levels.put(Realms.QI, 3);
        made.spiritRoots.add(Element.FIRE);
        made.addItem("qi_gathering_pill@LOW", 1);
        made.made.put("qi_gathering_pill@LOW", 1);
        ITEMS.use(made, "qi_gathering_pill@LOW", 0, new Rng(1));
        assertEquals(Math.max(0, bought.impurities - 1), made.impurities);
    }

    @Test
    void thePackHoldsTwentyStacksUntilAStorageRing() {
        CharacterSheet sheet = new CharacterSheet();
        for (int i = 0; i < CharacterSheet.POUCH; i++) sheet.addItem("material_" + i + "@LOW", 1);
        assertEquals(CharacterSheet.POUCH, sheet.stacksCarried());
        sheet.addItem("wolf_pelt@MID", 2);
        assertEquals(0, sheet.itemCount("wolf_pelt@MID"));
        assertEquals(2, sheet.leftBehind.get("wolf_pelt@MID"));
        sheet.addItem("material_0@LOW", 3);
        assertEquals(4, sheet.itemCount("material_0@LOW"), "a stack you have always takes more");
        sheet.addItem("palace_token", 1);
        assertEquals(1, sheet.itemCount("palace_token"), "key items take no room");
        sheet.addItem("plain_storage_ring", 1);
        assertEquals(30, sheet.carryLimit());
        sheet.addItem("wolf_pelt@MID", 2);
        assertEquals(2, sheet.itemCount("wolf_pelt@MID"));
    }
}
