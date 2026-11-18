package com.cerouno.mythrift.games.xianxia;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.security.JwtSecurity;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.cerouno.mythrift.games.ng.service.AiService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Milestone 2 through the API (docs/games/xianxia/19-build-plan.md): make a world, pick a start, meditate to the peak of
 * realm 1 and break through to realm 2. Runs on its own scratch MySQL database, dropped afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestPropertySource(properties = {
        // A fixed world seed: the lives these tests play are the same every run (a random seed made some flaky)
        "xianxia.world-seed=20261117",
        "spring.datasource.url=jdbc:mysql://localhost:3306/xianxia_it?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC"
})
class XianxiaWorldApiIntegrationTest {

    @TestConfiguration
    static class Config {
        /** Every request is signed in as the owner (user 1), as the UI's are. */
        @Bean
        MockMvcBuilderCustomizer signedIn(JwtSecurity jwt) {
            String token = JwtSecurity.generateToken(1L, AppConstants.ROLE_ADMIN);
            return builder -> builder.defaultRequest(get("/").header("Authorization", "Bearer " + token));
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    /** The narrator's model, faked: no real AI calls in tests. */
    @MockitoBean
    AiService ai;

    @AfterAll
    void dropScratchDatabase() {
        jdbc.execute("DROP DATABASE IF EXISTS xianxia_it");
    }

    /** Each test starts with no worlds, so the limit of 3 per user never gets in the way. */
    @BeforeEach
    void clearWorlds() throws Exception {
        JsonNode list = data(mvc.perform(get("/xianxia/worlds/list")).andExpect(status().isOk()));
        for (JsonNode w : list) postJson("/xianxia/worlds/delete", "{\"body\":{\"worldId\":" + w.get("id").asLong() + "}}").andExpect(status().isOk());
    }

    ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }

    JsonNode act(long worldId, String fields) throws Exception {
        var result = postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,%s}}".formatted(worldId, fields)).andReturn();
        // On a refusal, say why: the server's message, not only the status
        assertEquals(200, result.getResponse().getStatus(), fields + ": " + result.getResponse().getContentAsString());
        return json.readTree(result.getResponse().getContentAsString()).get("data");
    }

    long newWorld(String name) throws Exception {
        JsonNode world = data(postJson("/xianxia/worlds/create", "{\"body\":{\"name\":\"" + name + "\"}}").andExpect(status().isOk()));
        assertEquals("CHOOSING", world.get("status").asString());
        assertEquals(4, world.get("options").size());
        return world.get("id").asLong();
    }

    @Test
    void aWorldFromBeforeTheEngineSwitchIsRefusedAndCanBeDeleted() throws Exception {
        long worldId = newWorld("Old World");
        jdbc.update("UPDATE dt_xx_world SET content_ver = ? WHERE id = ?", "0.8", worldId);
        JsonNode list = data(mvc.perform(get("/xianxia/worlds/list")).andExpect(status().isOk()));
        JsonNode old = null;
        for (JsonNode w : list) if (w.get("id").asLong() == worldId) old = w;
        assertEquals("OUTDATED", old.get("status").asString());
        mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isGone());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"REST\",\"days\":1}}".formatted(worldId)).andExpect(status().isGone());
        postJson("/xianxia/worlds/delete", "{\"body\":{\"worldId\":" + worldId + "}}").andExpect(status().isOk());
    }

    @Test
    void aLifeCultivatesToRealmTwo() throws Exception {
        long worldId = newWorld("Test World");
        JsonNode started = data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Su Qing\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        assertEquals("ALIVE", started.get("status").asString());
        JsonNode character = started.get("character");
        assertEquals("Su Qing", character.get("name").asString());
        assertEquals(1, character.get("qi").get("level").asInt());
        assertEquals("green_reed_sect", character.get("sect").asString());

        // The starting free points placed by hand (the only way now), one layer, then the rest of realm 1.
        act(worldId, "\"type\":\"PLACE_STATS\",\"focus\":{\"ESSENCE\":6,\"VITALITY\":4}");
        JsonNode layer = act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"LAYER\"");
        assertEquals(2, layer.get("world").get("character").get("qi").get("level").asInt());

        // The first fight, on the new engine (30-engine-switch.md): explore until one opens, play it move by move.
        boolean fought = false;
        for (int i = 0; i < 40 && !fought; i++) {
            act(worldId, "\"type\":\"EXPLORE\",\"days\":5");
            JsonNode now = world(worldId);
            if (now.get("fight").isNull()) {
                settle(worldId);
                continue;
            }
            fought = true;
            playFight(worldId, now.get("fight"));
            settle(worldId);
        }
        assertTrue(fought, "exploring brought a fight");
        assertEquals("ALIVE", world(worldId).get("status").asString(), "the first fight isn't the end");
        // A lost fight leaves an injury: rest it off before cultivating
        for (int i = 0; i < 40; i++) {
            JsonNode c = world(worldId).get("character");
            if (c.path("injury").isNull() || c.path("injury").isMissingNode()) break;
            act(worldId, "\"type\":\"REST\",\"days\":10");
        }
        // Back to the sect to cultivate
        JsonNode here = world(worldId);
        if (!"riverbend_town".equals(here.get("region").get("id").asString())) {
            act(worldId, "\"type\":\"TRAVEL\",\"to\":\"riverbend_town\"");
            settle(worldId);
        }
        JsonNode peak = act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");
        JsonNode qi = peak.get("world").get("character").get("qi");
        assertEquals(10, qi.get("level").asInt());
        assertTrue(qi.get("breakthroughReady").asBoolean());
        assertTrue(peak.get("world").get("day").asInt() > 900, "realm 1 takes years of calendar time, even in the sect cave (×1.5)");

        // Break through until it works; failures leave a Heavy injury that rest heals.
        for (int attempt = 0; attempt < 150; attempt++) {
            JsonNode world = data(mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
            JsonNode q = world.get("character").get("qi");
            if (q.get("level").asInt() >= 11) break;
            if (!world.get("character").path("injury").isNull() && !world.get("character").path("injury").isMissingNode()) {
                act(worldId, "\"type\":\"REST\",\"days\":10");
                continue;
            }
            if (!q.get("breakthroughReady").asBoolean()) {
                act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");
                continue;
            }
            act(worldId, "\"type\":\"BREAKTHROUGH\",\"root\":\"QI\"");
        }
        JsonNode done = data(mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        assertEquals(11, done.get("character").get("qi").get("level").asInt());
        assertEquals(2, done.get("character").get("qi").get("realm").asInt());
        assertEquals("Foundation Establishment", done.get("character").get("qi").get("realmName").asString());
        assertEquals(150, done.get("character").get("lifespan").asInt());

        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        assertTrue(scenes.size() >= 4);
        // The world's first breakthrough that holds ends on the first Thread dream; the life's first one had its heart demon
        assertEquals("DREAM", scenes.get(0).get("kind").asString());
        assertEquals("BREAKTHROUGH", scenes.get(1).get("kind").asString());
        boolean demon = false;
        // Every page of the life's scenes (20 a page): the first fight and its aftermath come before
        for (int page = 0; page < 20 && !demon; page++) {
            JsonNode p = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId)).param("page", String.valueOf(page)))
                    .andExpect(status().isOk()));
            if (p.isEmpty()) break;
            for (JsonNode sc : p) demon |= sc.get("kind").asString().equals("HEART_DEMON");
        }
        assertTrue(demon, "the first breakthrough met its heart demon");

        JsonNode list = data(mvc.perform(get("/xianxia/worlds/list")).andExpect(status().isOk()));
        assertTrue(list.size() >= 1);
    }

    JsonNode world(long worldId) throws Exception {
        return data(mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
    }

    /** Plays an open fight: one move by hand (the first option that can be taken), then auto-battle to the end. */
    void playFight(long worldId, JsonNode fight) throws Exception {
        for (JsonNode option : fight.get("options")) {
            String type = option.get("type").asString();
            if (!type.equals("SKILL")) continue;
            String target = option.get("targets").isEmpty() ? "-1" : option.get("targets").get(0).asString();
            String skill = option.get("skill").isNull() ? "null" : "\"" + option.get("skill").asString() + "\"";
            act(worldId, "\"type\":\"FIGHT\",\"move\":{\"type\":\"%s\",\"skill\":%s,\"target\":%s}".formatted(type, skill, target));
            break;
        }
        JsonNode after = world(worldId);
        if (!after.get("fight").isNull()) {
            if (!after.get("fight").get("canAuto").asBoolean()) {
                // Elites, death fights and killers can't be auto-battled: end turns until it's over.
                for (int i = 0; i < 60 && !world(worldId).get("fight").isNull(); i++) act(worldId, "\"type\":\"FIGHT\",\"move\":{\"type\":\"END\"}");
            } else {
                act(worldId, "\"type\":\"AUTO_FIGHT\"");
            }
        }
        JsonNode end = world(worldId);
        assertTrue(end.get("fight").isNull() || !"ALIVE".equals(end.get("status").asString()), "the fight is over");
    }

    /** Answers any open event with its first choice and plays any fight, until nothing is open. Returns how many events. */
    int settle(long worldId) throws Exception {
        int events = 0;
        for (int i = 0; i < 20; i++) {
            JsonNode now = world(worldId);
            if (!now.get("fight").isNull()) {
                playFight(worldId, now.get("fight"));
            } else if (!now.get("event").isNull()) {
                events++;
                String choice = now.get("event").get("choices").get(0).get("id").asString();
                act(worldId, "\"type\":\"CHOOSE\",\"choice\":\"" + choice + "\"");
            } else {
                return events;
            }
        }
        fail("still something open after 20 rounds");
        return events;
    }

    @Test
    void aFirstLifeStartLetsThePlayerChooseItsRootElements() throws Exception {
        long worldId = newWorld("Roots");
        // A rare root can't be chosen, nor more roots than the start has
        postJson("/xianxia/worlds/startLife", "{\"body\":{\"worldId\":%d,\"optionKey\":\"hunters_eye\",\"roots\":[\"LIGHTNING\",\"FIRE\",\"WATER\"]}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/startLife", "{\"body\":{\"worldId\":%d,\"optionKey\":\"hunters_eye\",\"roots\":[\"FIRE\",\"WATER\",\"EARTH\",\"WOOD\"]}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        JsonNode started = data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"hunters_eye\",\"roots\":[\"FIRE\",\"WATER\",\"EARTH\"]}}".formatted(worldId)).andExpect(status().isOk()));
        JsonNode roots = started.get("character").get("spiritRoots");
        assertEquals(3, roots.size());
        assertEquals("FIRE", roots.get(0).asString());
    }

    @Test
    void anExpeditionGoesDeeperAndComesHome() throws Exception {
        long worldId = newWorld("Expedition");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mo\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        act(worldId, "\"type\":\"EXPEDITION_START\",\"choice\":\"FORAGE\"");
        settle(worldId);
        JsonNode exp = world(worldId).get("character").get("expedition");
        // A lost fight on the first leg ends it at once (carried home); otherwise it's out, deeper, and the wilds' rules hold
        if (!exp.isNull()) {
            assertEquals("FORAGE", exp.get("focus").asString());
            assertTrue(exp.get("depth").asInt() >= 1);
            postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"LAYER\"}}".formatted(worldId))
                    .andExpect(status().isBadRequest());
            for (int i = 0; i < 2 && !world(worldId).get("character").get("expedition").isNull(); i++) {
                act(worldId, "\"type\":\"EXPEDITION_PRESS\"");
                settle(worldId);
            }
            for (int i = 0; i < 5 && !world(worldId).get("character").get("expedition").isNull(); i++) {
                act(worldId, "\"type\":\"EXPEDITION_RETURN\"");
                settle(worldId);
            }
        }
        assertTrue(world(worldId).get("character").get("expedition").isNull(), "home again");
        // Home: meditation works again
        act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"DAYS\",\"days\":1");
    }

    @Test
    void travellingIntoTheUnchartedFindsANewRegion() throws Exception {
        long worldId = newWorld("Frontier");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mo\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "misty_pine_hills");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        JsonNode roads = world(worldId).get("region").get("roads");
        JsonNode exit = null;
        for (JsonNode r : roads) if (r.get("uncharted").asBoolean()) exit = r;
        assertNotNull(exit, "Misty Pine Hills has an uncharted exit");
        assertEquals("frontier_1", exit.get("to").asString());

        act(worldId, "\"type\":\"TRAVEL\",\"to\":\"frontier_1\"");
        settle(worldId);
        JsonNode now = world(worldId);
        if (!"ALIVE".equals(now.get("status").asString())) return;
        String region = now.get("region").get("id").asString();
        JsonNode map = data(mvc.perform(get("/xianxia/worlds/map").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        if (region.equals("misty_pine_hills")) {
            // A dead end: the exit is gone from the roads
            for (JsonNode r : now.get("region").get("roads")) assertNotEquals("frontier_1", r.get("to").asString());
            assertEquals(14, map.get("regions").size());
            return;
        }
        assertEquals("gen_1", region);
        assertEquals(15, map.get("regions").size(), "the new region is on this world's map");
        assertTrue(map.get("uncharted").size() >= 5, "it opened exits beyond");
        // The base map, for no world, doesn't have it
        assertEquals(14, data(mvc.perform(get("/xianxia/worlds/map")).andExpect(status().isOk())).get("regions").size());
        act(worldId, "\"type\":\"EXPLORE\",\"days\":3");
        settle(worldId);
    }

    /** v0.5 arts have no forks; the loadout is up to 8 learned skills as art:skill (30-engine-switch.md). */
    @Test
    void theLoadoutIsUpToEightLearnedSkillsAndThereAreNoForks() throws Exception {
        long worldId = newWorld("Loadout");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Han\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 22).put("fire", 22);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("manuals")).put("fire", 3);
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        JsonNode book = world(worldId).get("character").get("skillbook");
        assertTrue(book.get("auto").asBoolean());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"CHOOSE_FORK\",\"branch\":\"fire\",\"choice\":\"A\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());

        act(worldId, "\"type\":\"SET_LOADOUT\",\"skills\":[\"fire:ball\",\"fire:palm\"]");
        book = world(worldId).get("character").get("skillbook");
        assertFalse(book.get("auto").asBoolean());
        assertEquals(2, book.get("loadout").size());
        assertEquals("fire:ball", book.get("loadout").get(0).asString());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SET_LOADOUT\",\"skills\":[\"fire:nova\"]}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        // A skill can sit in slot 6 with slots 3 to 5 left empty; trailing empty slots are dropped
        act(worldId, "\"type\":\"SET_LOADOUT\",\"skills\":[\"fire:ball\",\"fire:palm\",\"\",\"\",null,\"fire:nova\",\"\",\"\"]".replace("fire:nova", firstOther(book)));
        book = world(worldId).get("character").get("skillbook");
        assertEquals(6, book.get("loadout").size());
        assertEquals("", book.get("loadout").get(2).asString());
        assertEquals(firstOther(book), book.get("loadout").get(5).asString());
        act(worldId, "\"type\":\"SET_LOADOUT\",\"skills\":[\"\",\"\"]");
        assertTrue(world(worldId).get("character").get("skillbook").get("auto").asBoolean());
        act(worldId, "\"type\":\"SET_LOADOUT\",\"skills\":[]");
        assertTrue(world(worldId).get("character").get("skillbook").get("auto").asBoolean());
    }

    /** A learned Fire skill other than ball and palm. */
    private static String firstOther(JsonNode book) {
        for (JsonNode art : book.get("arts")) {
            if (!"fire".equals(art.get("art").asString())) continue;
            for (JsonNode s : art.get("skills")) {
                String id = s.get("id").asString();
                if (s.get("unlocked").asBoolean() && !id.equals("fire:ball") && !id.equals("fire:palm")) return id;
            }
        }
        throw new AssertionError("Fire 22 should know a third skill");
    }

    @Test
    void aTownsCommissionPaysForTheGoods() throws Exception {
        long worldId = newWorld("Orders");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Fu\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "riverbend_town");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        JsonNode orders = world(worldId).get("region").get("commissions");
        assertEquals(3, orders.size());
        JsonNode order = orders.get(0);
        assertEquals(order.get("id").asString(), world(worldId).get("region").get("commissions").get(0).get("id").asString(), "stable between looks");
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"FULFIL_COMMISSION\",\"choice\":\"%s\"}}".formatted(worldId, order.get("id").asString()))
                .andExpect(status().isBadRequest());

        character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'", String.class, worldId);
        sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        long before = sheet.get("stones").asLong();
        String key = order.get("item").asString().replace("@MID", "@HIGH");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("items")).put(key, order.get("count").asInt());
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);
        act(worldId, "\"type\":\"FULFIL_COMMISSION\",\"choice\":\"" + order.get("id").asString() + "\"");
        JsonNode after = world(worldId);
        assertEquals(before + order.get("stones").asLong(), after.get("character").get("stones").asLong());
        assertEquals(2, after.get("region").get("commissions").size());
    }

    @Test
    void twoRivalsAppearAndStayNearYourLevel() throws Exception {
        long worldId = newWorld("Rivals");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Yu\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 8);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);
        act(worldId, "\"type\":\"REST\",\"days\":1");
        JsonNode people = data(mvc.perform(get("/xianxia/worlds/people").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        int rivals = 0;
        for (JsonNode n : people) {
            boolean rival = false;
            for (JsonNode f : n.get("facts")) rival |= f.asString().equals("rival");
            if (rival) rivals++;
        }
        assertEquals(2, rivals);
    }

    @Test
    void aHiredGuardFightsBesideYou() throws Exception {
        long worldId = newWorld("Party");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Bo\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        // Enough for the guards it re-hires when one is hurt (enemies start whole since 17 November 2026: hurt more often)
        sheet.put("region", "riverbend_town").put("stones", 5000);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 6);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        JsonNode party = world(worldId).get("character").get("party");
        assertTrue(party.get("hireCost").asLong() > 0, "Riverbend has guards for hire");
        act(worldId, "\"type\":\"HIRE_GUARD\"");
        party = world(worldId).get("character").get("party");
        assertEquals(1, party.get("companions").size());
        int guard = party.get("companions").get(0).get("npcId").asInt();
        act(worldId, "\"type\":\"SET_STANCE\",\"choice\":\"" + guard + "\",\"slot\":\"PROTECT\"");
        assertEquals("PROTECT", world(worldId).get("character").get("party").get("companions").get(0).get("stance").asString());

        boolean together = false;
        for (int i = 0; i < 40 && !together; i++) {
            // A guard's hire runs out, or it's hurt: take another
            JsonNode now = world(worldId).get("character").get("party");
            if (now.get("companions").isEmpty() || !now.get("companions").get(0).get("injuredUntil").isNull()) {
                if (!now.get("companions").isEmpty()) act(worldId, "\"type\":\"DISMISS_COMPANION\",\"choice\":\"" + now.get("companions").get(0).get("npcId").asInt() + "\"");
                act(worldId, "\"type\":\"HIRE_GUARD\"");
                guard = world(worldId).get("character").get("party").get("companions").get(0).get("npcId").asInt();
            }
            act(worldId, "\"type\":\"EXPLORE\",\"days\":3");
            JsonNode fight = world(worldId).get("fight");
            if (!fight.isNull()) {
                int allies = 0;
                for (JsonNode f : fight.get("fighters")) if (f.get("side").asString().equals("PLAYER")) allies++;
                together = allies >= 2;
            }
            settle(worldId);
            if (!"ALIVE".equals(world(worldId).get("status").asString())) return;
        }
        assertTrue(together, "the guard joins a fight");
        act(worldId, "\"type\":\"DISMISS_COMPANION\",\"choice\":\"" + guard + "\"");
    }

    @Test
    void soulBoundGearCantBeSoldUntilUnbound() throws Exception {
        long worldId = newWorld("Bound");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Qiu\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "riverbend_town").put("stones", 500);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("items")).put("green_steel_sword@MID", 1);
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        act(worldId, "\"type\":\"BIND\",\"item\":\"green_steel_sword@MID\"");
        JsonNode sword = null;
        for (JsonNode i : world(worldId).get("character").get("inventory")) if (i.get("key").asString().equals("green_steel_sword@MID")) sword = i;
        assertNotNull(sword);
        assertTrue(sword.get("bound").asBoolean());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SELL\",\"item\":\"green_steel_sword@MID\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        act(worldId, "\"type\":\"UNBIND\",\"item\":\"green_steel_sword@MID\"");
        act(worldId, "\"type\":\"SELL\",\"item\":\"green_steel_sword@MID\"");
    }

    @Test
    void aCoastLeadsToANewContinent() throws Exception {
        long worldId = newWorld("Voyage");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Lu\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // A coast from Misty Pine Hills, as a full continent would have
        String stateJson = jdbc.queryForObject("SELECT state_json FROM dt_xx_world WHERE id = ?", String.class, worldId);
        tools.jackson.databind.node.ObjectNode st = (tools.jackson.databind.node.ObjectNode) json.readTree(stateJson);
        tools.jackson.databind.node.ArrayNode frontier = st.putArray("frontier");
        frontier.addObject().put("id", "coast_1").put("from", "misty_pine_hills").put("lo", 1).put("hi", 2).put("days", 12)
                .put("x", -10).put("y", 90).put("coast", true);
        jdbc.update("UPDATE dt_xx_world SET state_json = ? WHERE id = ?", json.writeValueAsString(st), worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "misty_pine_hills");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        act(worldId, "\"type\":\"TRAVEL\",\"to\":\"coast_1\"");
        settle(worldId);
        JsonNode now = world(worldId);
        if (!"ALIVE".equals(now.get("status").asString())) return;
        JsonNode map = data(mvc.perform(get("/xianxia/worlds/map").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        assertEquals(2, map.get("continents").size());
        boolean landed = false;
        for (JsonNode r : map.get("regions")) landed |= "continent_1".equals(r.get("continent").asString());
        assertTrue(landed, "a region on the new continent");
        assertEquals("gen_1", now.get("region").get("id").asString());
    }

    @Test
    void theSunkenPalaceCanBeRunToTheEnd() throws Exception {
        long worldId = newWorld("Palace");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Wen\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // Set the scene: the palace is open, and a Core Formation cultivator with a token stands at the lake.
        int openDay = 21 * 360 + 1;
        jdbc.update("UPDATE dt_xx_world SET day = ? WHERE id = ?", openDay, worldId);
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "sunken_palace_lake");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 25);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("items")).put("palace_token", 1);
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);

        JsonNode before = world(worldId).get("secretRealm");
        assertEquals("sunken_palace", before.get("id").asString());
        assertTrue(before.get("open").asBoolean());
        assertTrue(before.get("enterBlocked").isNull(), "the gate lets them in: " + before.get("enterBlocked"));

        act(worldId, "\"type\":\"ENTER_REALM\"");
        JsonNode inside = world(worldId).get("secretRealm");
        assertTrue(inside.get("inside").asBoolean());
        assertTrue(inside.get("rivals").size() >= 3);
        // Nothing but the realm while inside
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"LAYER\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());

        int nodes = 0;
        for (int i = 0; i < 40; i++) {
            JsonNode now = world(worldId);
            if (!"ALIVE".equals(now.get("status").asString())) break;
            JsonNode realm = now.get("secretRealm");
            if (realm == null || realm.isNull() || !realm.get("inside").asBoolean()) break;
            int pick = 0;
            for (JsonNode n : realm.get("nodes")) {
                if (!n.get("type").asString().equals("EXIT")) {
                    pick = n.get("index").asInt();
                    break;
                }
            }
            act(worldId, "\"type\":\"REALM_NODE\",\"choice\":\"" + pick + "\"");
            nodes++;
            settle(worldId);
        }
        assertTrue(nodes >= 1);
        JsonNode after = world(worldId);
        if ("ALIVE".equals(after.get("status").asString())) {
            assertFalse(after.get("secretRealm").get("inside").asBoolean(), "the run ended within 40 nodes");
            assertNotNull(after.get("secretRealm").get("enterBlocked").asString(), "once per opening");
        }
        boolean realmScene = false;
        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        for (JsonNode s : scenes) realmScene |= s.get("kind").asString().equals("REALM");
        assertTrue(realmScene);
    }

    @Test
    void exploringOpensEventsWhoseChoicesAndNpcsCarryThrough() throws Exception {
        long worldId = newWorld("Events");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Yun\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");
        JsonNode event = null;
        for (int i = 0; i < 30 && event == null; i++) {
            act(worldId, "\"type\":\"EXPLORE\",\"days\":5");
            JsonNode now = world(worldId);
            if (!now.get("event").isNull()) event = now.get("event");
            else if (!now.get("fight").isNull()) playFight(worldId, now.get("fight"));
        }
        assertNotNull(event, "Riverbend has events");
        assertFalse(event.get("text").asString().contains("{"));
        assertTrue(event.get("choices").size() >= 1);
        // While an event waits, nothing else can be done.
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"EXPLORE\"}}".formatted(worldId)).andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"CHOOSE\",\"choice\":\"nope\"}}".formatted(worldId)).andExpect(status().isBadRequest());
        settle(worldId);
        for (int i = 0; i < 10; i++) {
            act(worldId, "\"type\":\"EXPLORE\",\"days\":5");
            settle(worldId);
        }
        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        boolean chose = false;
        for (JsonNode s : scenes) chose |= s.get("kind").asString().equals("CHOICE");
        assertTrue(chose);
        JsonNode people = data(mvc.perform(get("/xianxia/worlds/people").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        assertTrue(people.isArray());
    }

    @Test
    void exploringBringsFightsThatPlayThroughTheApiAndRoadsLeadOn() throws Exception {
        long worldId = newWorld("Explorer");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Lin\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // Some cultivation first, so the fights are fair.
        act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");

        JsonNode map = data(mvc.perform(get("/xianxia/worlds/map")).andExpect(status().isOk()));
        assertEquals(14, map.get("regions").size());

        JsonNode start = world(worldId);
        assertEquals("riverbend_town", start.get("region").get("id").asString());
        assertTrue(start.get("region").get("roads").size() >= 2);

        int fights = 0;
        for (int i = 0; i < 40 && fights < 2; i++) {
            act(worldId, "\"type\":\"EXPLORE\",\"days\":10");
            JsonNode now = world(worldId);
            JsonNode fight = now.get("fight");
            if (fight.isNull()) {
                settle(worldId);
                continue;
            }
            fights++;
            assertTrue(fight.get("fighters").size() >= 2);
            assertEquals("PLAYER", fight.get("fighters").get(0).get("side").asString());
            assertTrue(fight.get("options").size() >= 3);
            // While a fight is open, nothing else can be done.
            postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"REST\",\"days\":1}}".formatted(worldId))
                    .andExpect(status().isBadRequest());
            playFight(worldId, fight);
            settle(worldId);
        }
        assertTrue(fights >= 1, "exploring found a fight");
        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        boolean foughtScene = false;
        for (JsonNode s : scenes) foughtScene |= s.get("kind").asString().equals("FIGHT");
        assertTrue(foughtScene);

        // The road to the Old Iron Mine: 2 days, maybe a fight on the way.
        JsonNode road = act(worldId, "\"type\":\"TRAVEL\",\"to\":\"old_iron_mine\"");
        settle(worldId);
        assertEquals("old_iron_mine", world(worldId).get("region").get("id").asString());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"TRAVEL\",\"to\":\"heavens_rift\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"AUTO_FIGHT\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    /** A manual shows its art before it's learned: what it does, its 8 techniques by level, and every level's reward. */
    @Test
    void anArtsManualShowsWhatItTeaches() throws Exception {
        long worldId = newWorld("Library");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Lin\"}}".formatted(worldId)).andExpect(status().isOk()));
        JsonNode spear = data(mvc.perform(get("/xianxia/worlds/art").param("worldId", String.valueOf(worldId)).param("id", "spear"))
                .andExpect(status().isOk()));
        assertEquals("Spear Arts", spear.get("name").asString());
        assertEquals("Body", spear.get("side").asString());
        assertEquals(0, spear.get("level").asInt(), "not learned yet");
        assertEquals(8, spear.get("skills").size(), "its eight battle skills");
        assertFalse(spear.get("skills").get(0).get("unlocked").asBoolean());
        assertEquals(60, spear.get("levels").size(), "a reward at every level");
        mvc.perform(get("/xianxia/worlds/art").param("worldId", String.valueOf(worldId)).param("id", "monster"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void lootSellsAndStonesBuyAtTheShopsOfTheRegion() throws Exception {
        long worldId = newWorld("Market");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mei\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");
        JsonNode region = world(worldId).get("region");
        assertTrue(region.get("shops").size() >= 2, "Riverbend has its market and the guild");

        // Gather and loot until something can be sold.
        for (int i = 0; i < 20; i++) {
            boolean sellable = false;
            for (JsonNode item : world(worldId).get("character").get("inventory")) sellable |= item.get("sell").asLong() > 0;
            if (sellable) break;
            act(worldId, "\"type\":\"EXPLORE\",\"days\":5");
            settle(worldId);
        }
        assertEquals("riverbend_town", world(worldId).get("region").get("id").asString());
        long before = world(worldId).get("character").get("stones").asLong();
        for (JsonNode item : world(worldId).get("character").get("inventory")) {
            if (item.get("sell").asLong() <= 0) continue;
            act(worldId, "\"type\":\"SELL\",\"item\":\"%s\",\"count\":%d".formatted(item.get("key").asString(), item.get("count").asInt()));
        }
        JsonNode character = world(worldId).get("character");
        assertTrue(character.get("stones").asLong() > before, "selling paid");
        for (JsonNode item : character.get("inventory")) assertEquals(0, item.get("sell").asLong(), "everything sellable was sold");

        // The cheapest thing in the market, when it can be paid for; then refusals.
        JsonNode cheapest = null;
        for (JsonNode shop : world(worldId).get("region").get("shops")) {
            if (!shop.get("id").asString().equals("riverbend_market")) continue;
            for (JsonNode offer : shop.get("offers")) if (cheapest == null || offer.get("price").asLong() < cheapest.get("price").asLong()) cheapest = offer;
        }
        assertNotNull(cheapest);
        if (cheapest.get("price").asLong() <= world(worldId).get("character").get("stones").asLong()) {
            act(worldId, "\"type\":\"BUY\",\"shop\":\"riverbend_market\",\"item\":\"%s\"".formatted(cheapest.get("key").asString()));
        }
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BUY\",\"shop\":\"cloudrest_market\",\"item\":\"cold_iron_sword@HIGH\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BUY\",\"shop\":\"riverbend_market\",\"item\":\"cold_iron_sword@HIGH\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aSectDiscipleTakesMissionsAndSpendsContribution() throws Exception {
        long worldId = newWorld("Sect");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Tao\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        JsonNode sect = world(worldId).get("character").get("sectView");
        assertEquals("green_reed_sect", sect.get("id").asString());
        assertEquals("Outer disciple", sect.get("rank").asString());
        assertTrue(sect.get("here").asBoolean());
        assertTrue(sect.get("board").size() >= 5);
        assertEquals(1.5, sect.get("cave").asDouble());

        act(worldId, "\"type\":\"TAKE_MISSION\",\"mission\":\"gr.night_watch\"");
        assertEquals(1, world(worldId).get("character").get("sectView").get("active").size());
        int dayBefore = world(worldId).get("day").asInt();
        act(worldId, "\"type\":\"GUARD_DUTY\",\"mission\":\"gr.night_watch\"");
        JsonNode after = world(worldId);
        assertEquals(dayBefore + 30, after.get("day").asInt());
        assertEquals(10, after.get("character").get("sectView").get("contribution").asInt());

        act(worldId, "\"type\":\"TREASURY_BUY\",\"item\":\"manual:fist:1\"");
        assertEquals(1, world(worldId).get("character").get("manuals").get("fist").asInt());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"PROMOTE\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"TREASURY_BUY\",\"item\":\"manual:fist:2\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theMissionBoardFollowsYourRealm() throws Exception {
        long worldId = newWorld("Board");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Hua\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        JsonNode early = world(worldId).get("character").get("sectView").get("board");
        boolean wolves = false;
        for (JsonNode m : early) wolves |= m.get("id").asString().equals("gr.wolves");
        assertTrue(wolves, "a new disciple gets the wolf hunt");

        // Core Formation: the hall's tier 2-3 work, and no wolves
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 25);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);
        JsonNode board = world(worldId).get("character").get("sectView").get("board");
        String hallHunt = null;
        for (JsonNode m : board) {
            String id = m.get("id").asString();
            assertNotEquals("gr.wolves", id, "the wolves are left for the juniors");
            assertFalse(id.contains(".hall.") && !id.contains(".hall.3.") && !id.contains(".hall.2."), "only the hall's tier 2-3 work: " + id);
            if (id.contains(".hall.3.hunt")) hallHunt = id;
        }
        assertNotNull(hallHunt, "a tier 3 hall hunt is on the board");
        act(worldId, "\"type\":\"TAKE_MISSION\",\"mission\":\"" + hallHunt + "\"");
        assertEquals(hallHunt, world(worldId).get("character").get("sectView").get("active").get(0).get("id").asString());
    }

    @Test
    void seclusionIsGrantedAtTheSectForOneToFiveYears() throws Exception {
        long worldId = newWorld("Recluse");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Jin\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SECLUSION\",\"points\":6}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        int day = world(worldId).get("day").asInt();
        act(worldId, "\"type\":\"SECLUSION\",\"points\":3");
        assertEquals(day, world(worldId).get("day").asInt(), "seclusion is leave from duty, not time passing");
        assertTrue(world(worldId).get("character").get("sectView").get("duty").asString().toLowerCase().contains("seclusion"),
                "the sect view says you're in seclusion");

        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        tools.jackson.databind.node.ObjectNode sheet = (tools.jackson.databind.node.ObjectNode) json.readTree(character);
        sheet.put("region", "misty_pine_hills");
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SECLUSION\",\"points\":1}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theSectContestIsADuelOnceAContest() throws Exception {
        long worldId = newWorld("Contest");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Bai\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // The starting free points, placed by hand
        act(worldId, "\"type\":\"PLACE_STATS\",\"focus\":{\"ESSENCE\":5,\"VITALITY\":3,\"DIVINE_SENSE\":2}");
        // The contest runs the first 10 days of every third year: set the world on day 2 of year 3
        jdbc.update("UPDATE dt_xx_world SET day = ? WHERE id = ?", 3 * 360 + 1, worldId);
        assertTrue(world(worldId).get("character").get("sectView").get("contest").asString().contains("is on"),
                "the sect view says the contest is on");
        act(worldId, "\"type\":\"ENTER_CONTEST\"");
        JsonNode fight = world(worldId).get("fight");
        assertFalse(fight.isNull(), "the first duel opens");
        assertTrue(fight.get("label").asString().contains("round 1"), fight.get("label").asString());
        // Win and the next round opens at once: up to three duels
        int duels = 0;
        while (!world(worldId).get("fight").isNull() && duels < 3) {
            act(worldId, "\"type\":\"AUTO_FIGHT\"");
            duels++;
        }
        assertTrue(world(worldId).get("fight").isNull(), "the contest ends within three duels");
        settle(worldId);
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"ENTER_CONTEST\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theNarratorWritesChosenScenesOnceAndThePlainTextStaysWhenItFails() throws Exception {
        long worldId = newWorld("Narrated");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Wen\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        JsonNode choice = null;
        JsonNode birth = null;
        for (JsonNode sc : scenes) {
            if (sc.get("kind").asString().equals("CHOICE") && choice == null) choice = sc;
            if (sc.get("kind").asString().equals("BIRTH")) birth = sc;
        }
        assertNotNull(choice);
        assertTrue(choice.get("narratable").asBoolean());
        assertFalse(choice.get("narrated").asBoolean());
        assertFalse(birth.get("narratable").asBoolean());

        // The model fails: the plain text stays, and the scene can be asked for again.
        when(ai.write(anyString(), anyString(), anyString())).thenThrow(new RuntimeException("quota"));
        JsonNode failed = data(postJson("/xianxia/worlds/narrate", "{\"body\":{\"worldId\":%d,\"sceneId\":%d}}".formatted(worldId, choice.get("id").asLong()))
                .andExpect(status().isOk()));
        assertFalse(failed.get("narrated").asBoolean());
        assertEquals(choice.get("text").asString(), failed.get("text").asString());

        reset(ai);
        when(ai.write(anyString(), anyString(), anyString())).thenReturn("The broom was older than you. You swept anyway.");
        JsonNode narrated = data(postJson("/xianxia/worlds/narrate", "{\"body\":{\"worldId\":%d,\"sceneId\":%d}}".formatted(worldId, choice.get("id").asLong()))
                .andExpect(status().isOk()));
        assertTrue(narrated.get("narrated").asBoolean());
        assertEquals("The broom was older than you. You swept anyway.", narrated.get("text").asString());
        // Asked again: the kept narration, no second call.
        data(postJson("/xianxia/worlds/narrate", "{\"body\":{\"worldId\":%d,\"sceneId\":%d}}".formatted(worldId, choice.get("id").asLong())).andExpect(status().isOk()));
        verify(ai, times(1)).write(anyString(), anyString(), anyString());
        // The prompt carries the rules and the result.
        org.mockito.ArgumentCaptor<String> prompt = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(ai).write(eq("xianxia.narrator"), contains("Narrate exactly the engine result"), prompt.capture());
        assertTrue(prompt.getValue().contains("Wen"));
        assertTrue(prompt.getValue().contains("WHAT THE PLAYER CHOSE"));

        postJson("/xianxia/worlds/narrate", "{\"body\":{\"worldId\":%d,\"sceneId\":%d}}".formatted(worldId, birth.get("id").asLong()))
                .andExpect(status().isBadRequest());
        JsonNode usage = data(mvc.perform(get("/xianxia/worlds/usage").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        assertEquals(1, usage.get("scenesNarrated").asInt());
        String otherToken = JwtSecurity.generateToken(999L, AppConstants.ROLE_ADMIN);
        mvc.perform(post("/xianxia/worlds/narrate").contentType(MediaType.APPLICATION_JSON).header("Authorization", "Bearer " + otherToken)
                .content("{\"body\":{\"worldId\":%d,\"sceneId\":%d}}".formatted(worldId, choice.get("id").asLong())))
                .andExpect(status().isNotFound());
    }

    @Test
    void aLifeEndsInOldAgeAndTheNextBeginsSixteenYearsOnWithWhatItLeft() throws Exception {
        long worldId = newWorld("Wheel");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"hard_road\",\"name\":\"Old Han\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        boolean warned = false;
        for (int i = 0; i < 40 && "ALIVE".equals(world(worldId).get("status").asString()); i++) {
            JsonNode rest = act(worldId, "\"type\":\"REST\",\"days\":3600");
            for (JsonNode sc : rest.get("scenes")) warned |= sc.get("text").asString().contains("hair has gone white");
        }
        assertTrue(warned, "a warning at 90% of the lifespan");
        JsonNode dead = world(worldId);
        assertEquals("CHOOSING", dead.get("status").asString());
        JsonNode past = dead.get("pastLife");
        assertEquals("Old Han", past.get("name").asString());
        assertEquals("OLD_AGE", past.get("cause").asString());
        assertEquals(100, past.get("age").asInt(), "a realm 1 lifespan");
        assertEquals(3, dead.get("options").size());
        int diedOn = dead.get("day").asInt();
        // Nothing can be done until the next life is chosen.
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"REST\",\"days\":1}}".formatted(worldId)).andExpect(status().isBadRequest());

        JsonNode next = data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"option_1\",\"name\":\"Young Li\"}}".formatted(worldId)).andExpect(status().isOk()));
        assertEquals("ALIVE", next.get("status").asString());
        assertEquals(2, next.get("lifeNumber").asInt());
        assertEquals(diedOn + 16 * 360, next.get("day").asInt());
        assertEquals(16, next.get("character").get("age").asInt());
        postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"option_2\",\"name\":\"Again\"}}".formatted(worldId)).andExpect(status().isBadRequest());
    }

    @Test
    void badActionsAreRefusedWithAReason() throws Exception {
        long worldId = newWorld("Refusals");
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"MEDITATE\",\"root\":\"QI\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"hard_road\",\"name\":\"Han\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // A Body start: Qi Refining is at 0, so a breakthrough isn't ready; spending on a branch needs its manual.
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BREAKTHROUGH\",\"root\":\"BODY\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SPEND_BRANCH_POINTS\",\"branch\":\"sword\",\"points\":1}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"FLY\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"hard_road\",\"name\":\"Again\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherUserCantSeeTheWorldAndDeleteRemovesIt() throws Exception {
        long worldId = newWorld("Private");
        String otherToken = JwtSecurity.generateToken(999L, AppConstants.ROLE_ADMIN);
        mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId)).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        postJson("/xianxia/worlds/delete", "{\"body\":{\"worldId\":%d}}".formatted(worldId)).andExpect(status().isOk());
        mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isNotFound());
    }

    @Test
    void anAbodeIsClaimedOnAVeinAndSpeedsMeditation() throws Exception {
        long worldId = newWorld("Abode");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mo\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        sheet.put("region", "misty_pine_hills");
        // Not a Region Lords test: this life has beaten the region's lord (29-abodes-founding-and-lords.md, section 5)
        sheet.putArray("lordsDown").add("misty_pine_hills");
        sheet.put("stones", 100000);
        sheet.putNull("sect");
        saveSheet(worldId, sheet);

        JsonNode vein = world(worldId).get("region").get("veins").get(0);
        assertEquals("CLAIM_ABODE", vein.get("action").asString());
        assertTrue(vein.get("whyNot").asString().contains("Foundation"), "a Qi Condensation cultivator can't claim yet");
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"CLAIM_ABODE\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());

        sheet = aliveSheet(worldId);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 12);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        saveSheet(worldId, sheet);
        int slow = world(worldId).get("character").get("qi").get("previews").get(0).get("days").asInt();

        act(worldId, "\"type\":\"CLAIM_ABODE\"");
        JsonNode after = world(worldId);
        assertEquals("Minor vein", after.get("abode").get("grade").asString());
        assertTrue(after.get("abode").get("here").asBoolean());
        assertEquals("You", after.get("region").get("veins").get(0).get("holder").asString());
        int fast = after.get("character").get("qi").get("previews").get(0).get("days").asInt();
        assertTrue(fast < slow, "meditating at the abode is faster: " + fast + " vs " + slow);

        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"COLLECT_ABODE\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        act(worldId, "\"type\":\"BUILD_ABODE\",\"item\":\"GATHERING_ARRAY\"");
        act(worldId, "\"type\":\"REST\",\"days\":40");
        settle(worldId);
        JsonNode later = world(worldId);
        assertTrue(later.get("abode").get("banked").asLong() > 0, "a month on, the vein has given stones");
        long stones = later.get("character").get("stones").asLong();
        act(worldId, "\"type\":\"COLLECT_ABODE\"");
        assertTrue(world(worldId).get("character").get("stones").asLong() > stones);
    }

    @Test
    void aSectIsFoundedOnAMiddleVeinAndRunsItsMonths() throws Exception {
        long worldId = newWorld("Founding");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Han\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        // The Jade Spring stands empty for this test, and the character is a Nascent Soul cultivator with an art at Lv 30
        String stateJson = jdbc.queryForObject("SELECT state_json FROM dt_xx_world WHERE id = ?", String.class, worldId);
        tools.jackson.databind.node.ObjectNode st = (tools.jackson.databind.node.ObjectNode) json.readTree(stateJson);
        st.putObject("veinHolders").put("region:jade_spring_valley", "empty");
        jdbc.update("UPDATE dt_xx_world SET state_json = ? WHERE id = ?", json.writeValueAsString(st), worldId);
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        sheet.put("region", "jade_spring_valley");
        // Not a Region Lords test: this life has beaten the region's lord (29-abodes-founding-and-lords.md, section 5)
        sheet.putArray("lordsDown").add("jade_spring_valley");
        sheet.put("stones", 50_000_000);
        sheet.putNull("sect");
        sheet.putNull("sectRank");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 35).put("water", 30);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        saveSheet(worldId, sheet);

        JsonNode before = world(worldId);
        assertTrue(before.get("founding").get("whyNot").asString().contains("seat"), "no abode, no seat");
        act(worldId, "\"type\":\"CLAIM_ABODE\"");
        JsonNode founding = world(worldId).get("founding");
        assertTrue(founding.get("whyNot").isNull(), "eligible: " + founding);
        assertEquals("water", founding.get("arts").get(0).asString());

        act(worldId, "\"type\":\"FOUND_SECT\",\"choice\":\"Clear Spring Sect\"");
        JsonNode own = world(worldId).get("ownSect");
        assertEquals("Clear Spring Sect", own.get("name").asString());
        assertEquals("Minor sect", own.get("grade").asString());
        assertEquals(40, own.get("tithePct").asInt(), "the vein split starts 40/40/20");
        act(worldId, "\"type\":\"SECT_SPLIT\",\"choice\":\"30/50/20\"");
        assertEquals(50, world(worldId).get("ownSect").get("treasuryPct").asInt());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SECT_SPLIT\",\"choice\":\"50/50/50\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        act(worldId, "\"type\":\"SECT_TREASURY\",\"choice\":\"GIVE\",\"count\":100000");
        act(worldId, "\"type\":\"SECT_BUILD\",\"item\":\"VEIN_ARRAY\"");
        act(worldId, "\"type\":\"SECT_BUILD\",\"item\":\"TRAINING_HALL\"");
        JsonNode vb = null;
        for (JsonNode b : world(worldId).get("ownSect").get("buildings")) if (b.get("id").asString().equals("VEIN_ARRAY")) vb = b;
        assertEquals(1, vb.get("level").asInt());
        assertEquals(2, vb.get("cost").asLong() > 0 ? 2 : 0, "the next level has a price");
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BUILD_ABODE\",\"item\":\"HERB_GARDEN\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"FOUND_SECT\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());

        act(worldId, "\"type\":\"RECRUIT\"");
        JsonNode candidates = world(worldId).get("ownSect").get("candidates");
        assertTrue(candidates.size() >= 2, "a rite brings 2-4 candidates");
        String first = candidates.get(0).get("id").asString();
        act(worldId, "\"type\":\"TAKE_DISCIPLE\",\"choice\":\"" + first + "\"");
        assertEquals(1, world(worldId).get("ownSect").get("disciples").size());
        act(worldId, "\"type\":\"POST_MISSION\",\"choice\":\"HUNT\",\"item\":\"NORMAL\",\"mission\":\"" + first + "\",\"count\":1");
        assertEquals(1, world(worldId).get("ownSect").get("missions").size());

        act(worldId, "\"type\":\"REST\",\"days\":70");
        settle(worldId);
        own = world(worldId).get("ownSect");
        assertEquals(0, own.get("missions").size(), "the mission was settled at its deadline");
        assertTrue(own.get("ledger").get("vein").asLong() > 0, "a month on, the vein has fed the sect");
        assertTrue(own.get("ledger").get("tithe").asLong() > 0, "and the founder's tithe");
        assertFalse(own.get("recent").isEmpty(), "and the year's log tells of it");
        long treasury = own.get("treasury").asLong();
        long stones = world(worldId).get("character").get("stones").asLong();
        act(worldId, "\"type\":\"SECT_TREASURY\",\"choice\":\"TAKE\"");
        assertEquals(stones + Math.max(0, treasury), world(worldId).get("character").get("stones").asLong());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"ABANDON_ABODE\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aLotIsWonByBiddingAndAConsignedItemSellsNextSeason() throws Exception {
        long worldId = newWorld("Auction");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Bai\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        sheet.put("region", "cloudrest_city");
        // Not a Region Lords test: this life has beaten the region's lord (29-abodes-founding-and-lords.md, section 5)
        sheet.putArray("lordsDown").add("cloudrest_city");
        sheet.put("stones", 50_000_000);
        sheet.putNull("sect");
        saveSheet(worldId, sheet);
        jdbc.update("UPDATE dt_xx_world SET day = ? WHERE id = ?", 270, worldId);

        JsonNode house = null;
        for (JsonNode s : world(worldId).get("region").get("shops")) if (s.get("id").asString().startsWith("auction_")) house = s;
        assertNotNull(house, "Cloudrest has its auction house");
        String shop = house.get("id").asString();
        String lot = house.get("offers").get(0).get("key").asString();
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BUY\",\"shop\":\"%s\",\"item\":\"%s\"}}"
                .formatted(worldId, shop, lot)).andExpect(status().isBadRequest());

        act(worldId, "\"type\":\"BID\",\"choice\":\"OPEN\",\"shop\":\"" + shop + "\",\"item\":\"" + lot + "\"");
        JsonNode auction = world(worldId).get("auction");
        assertNotNull(auction);
        int rivals = auction.get("rivals").size();
        assertTrue(rivals >= 2 && rivals <= 4, "2–4 rivals: " + rivals);
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"REST\",\"days\":1}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        for (int i = 0; i < 40 && !world(worldId).get("auction").isNull(); i++) act(worldId, "\"type\":\"BID\",\"choice\":\"RAISE_HARD\"");
        JsonNode after = world(worldId);
        assertTrue(after.get("auction").isNull(), "the bidding ended");
        if (!after.get("fight").isNull()) act(worldId, "\"type\":\"AUTO_FIGHT\"");
        tools.jackson.databind.node.ObjectNode won = aliveSheet(worldId);
        boolean have = won.get("items").has(lot);
        long stones = won.get("stones").asLong();
        assertTrue(stones < 50_000_000, "the winning bid was paid");
        for (JsonNode s : world(worldId).get("region").get("shops")) {
            if (!s.get("id").asString().equals(shop)) continue;
            for (JsonNode o : s.get("offers")) assertNotEquals(lot, o.get("key").asString(), "a sold lot leaves the list");
        }
        if (!have) return; // robbed on the way out: the rest needs the lot

        act(worldId, "\"type\":\"CONSIGN\",\"shop\":\"" + shop + "\",\"item\":\"" + lot + "\"");
        tools.jackson.databind.node.ObjectNode left = aliveSheet(worldId);
        assertEquals(1, left.get("consigned").size());
        long feePaid = stones - left.get("stones").asLong();
        assertTrue(feePaid > 0, "the fee is paid up front");
        jdbc.update("UPDATE dt_xx_world SET day = ? WHERE id = ?", 380, worldId);
        act(worldId, "\"type\":\"REST\",\"days\":1");
        tools.jackson.databind.node.ObjectNode paid = aliveSheet(worldId);
        assertEquals(0, paid.get("consigned").size());
        long sale = paid.get("stones").asLong() - left.get("stones").asLong();
        assertTrue(sale >= feePaid * 9 && sale <= feePaid * 15 + 15, "90–150% of the price (the fee is 10%): " + sale + " vs fee " + feePaid);
    }

    /** Sets a world NPC's fields through the saved state (mood, traits, goal, gender, quest …). */
    void editNpc(long worldId, int npcId, java.util.function.Consumer<tools.jackson.databind.node.ObjectNode> edit) throws Exception {
        String stateJson = jdbc.queryForObject("SELECT state_json FROM dt_xx_world WHERE id = ?", String.class, worldId);
        tools.jackson.databind.node.ObjectNode st = (tools.jackson.databind.node.ObjectNode) json.readTree(stateJson);
        for (JsonNode n : st.get("npcs")) if (n.get("id").asInt() == npcId) edit.accept((tools.jackson.databind.node.ObjectNode) n);
        jdbc.update("UPDATE dt_xx_world SET state_json = ? WHERE id = ?", json.writeValueAsString(st), worldId);
    }

    static String sceneText(JsonNode result) {
        StringBuilder s = new StringBuilder();
        for (JsonNode sc : result.get("scenes")) s.append(sc.get("text").asString()).append(' ');
        return s.toString();
    }

    @Test
    void aCompanionsBondUnlocksItsMarksItsQuestAndAVowAndColdOnesWarnBeforeTheyBetray() throws Exception {
        long worldId = newWorld("Bonds");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mei\",\"gender\":\"female\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        assertEquals("female", sheet.get("gender").asString());
        sheet.put("region", "riverbend_town").put("stones", 500);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 6);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        saveSheet(worldId, sheet);
        act(worldId, "\"type\":\"HIRE_GUARD\"");
        JsonNode comp = world(worldId).get("character").get("party").get("companions").get(0);
        int guard = comp.get("npcId").asInt();

        // Close: a Kind, Curious man who means to see the capital (a journey quest)
        editNpc(worldId, guard, n -> {
            n.put("gender", "male");
            n.putArray("traits").add("kind").add("curious");
            n.put("goal", "see the capital once");
            n.put("mood", 0);
        });
        int start = world(worldId).get("character").get("party").get("companions").get(0).get("affinity").asInt();
        editNpc(worldId, guard, n -> n.put("mood", 55 - start));
        JsonNode r = act(worldId, "\"type\":\"SET_STANCE\",\"choice\":\"" + guard + "\",\"slot\":\"FOLLOW\"");
        comp = world(worldId).get("character").get("party").get("companions").get(0);
        assertEquals("Close", comp.get("title").asString(), sceneText(r));
        assertEquals(2, comp.get("perks").size());
        assertTrue(comp.get("quest").asString().startsWith("travel together to"), comp.get("quest").asString());
        assertTrue(sceneText(r).contains("I mean to see the capital once"), sceneText(r));

        // A gift raises it
        sheet = aliveSheet(worldId);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("items")).put("spirit_grass", 3);
        saveSheet(worldId, sheet);
        int before = comp.get("affinity").asInt();
        act(worldId, "\"type\":\"GIFT\",\"choice\":\"" + guard + "\",\"item\":\"spirit_grass\"");
        assertTrue(world(worldId).get("character").get("party").get("companions").get(0).get("affinity").asInt() > before);

        // The quest done where it leads: +20
        JsonNode st = json.readTree(jdbc.queryForObject("SELECT state_json FROM dt_xx_world WHERE id = ?", String.class, worldId));
        String where = null;
        for (JsonNode n : st.get("npcs")) if (n.get("id").asInt() == guard) where = n.get("quest").get("region").asString();
        sheet = aliveSheet(worldId);
        sheet.put("region", where);
        saveSheet(worldId, sheet);
        assertTrue(world(worldId).get("character").get("party").get("companions").get(0).get("questReady").asBoolean());
        r = act(worldId, "\"type\":\"COMPANION_QUEST\",\"choice\":\"" + guard + "\"");
        assertTrue(sceneText(r).contains("I won't forget this"), sceneText(r));
        comp = world(worldId).get("character").get("party").get("companions").get(0);
        assertTrue(comp.get("quest").isNull());

        // Sworn: of the opposite sex and willing, a Dao companion
        editNpc(worldId, guard, n -> n.put("mood", n.get("mood").asInt() + 100));
        r = act(worldId, "\"type\":\"SET_STANCE\",\"choice\":\"" + guard + "\",\"slot\":\"PROTECT\"");
        comp = world(worldId).get("character").get("party").get("companions").get(0);
        assertEquals("DAO_COMPANION", comp.get("status").asString(), sceneText(r));
        assertEquals("Sworn", comp.get("title").asString());

        // Cold: below −25 it warns first (a cold year, then a confrontation), it doesn't betray at once
        editNpc(worldId, guard, n -> n.put("mood", n.get("mood").asInt() - 300));
        for (int i = 0; i < 2; i++) {
            sheet = aliveSheet(worldId);
            sheet.put("bondYear", world(worldId).get("day").asInt() / 360 - 1);
            saveSheet(worldId, sheet);
            r = act(worldId, "\"type\":\"SET_STANCE\",\"choice\":\"" + guard + "\",\"slot\":\"FOLLOW\"");
            assertTrue(sceneText(r).contains(i == 0 ? "single words" : "I've followed you long enough"), sceneText(r));
            assertEquals(1, world(worldId).get("character").get("party").get("companions").size(), "still with you after a warning");
        }
        assertNotNull(world(worldId).get("character").get("party").get("companions").get(0).get("warning").asString());
    }

    @Test
    void aDaoCompanionWhoOutlivesYouMeetsTheNextLifeAtFifty() throws Exception {
        long worldId = newWorld("Vows");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Mei\",\"gender\":\"female\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        sheet.put("region", "riverbend_town").put("stones", 500);
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 6);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        saveSheet(worldId, sheet);
        act(worldId, "\"type\":\"HIRE_GUARD\"");
        int guard = world(worldId).get("character").get("party").get("companions").get(0).get("npcId").asInt();
        int today = world0(worldId);
        editNpc(worldId, guard, n -> {
            n.put("gender", "male");
            n.putArray("traits").add("kind").add("curious");
            n.put("bornDay", today - 20 * 360);
            n.put("mood", 200);
        });
        act(worldId, "\"type\":\"SET_STANCE\",\"choice\":\"" + guard + "\",\"slot\":\"FOLLOW\"");
        assertEquals("DAO_COMPANION", world(worldId).get("character").get("party").get("companions").get(0).get("status").asString());

        // Old age comes quickly
        sheet = aliveSheet(worldId);
        sheet.put("bornDay", world0(worldId) - 99 * 360);
        saveSheet(worldId, sheet);
        for (int i = 0; i < 10 && "ALIVE".equals(world(worldId).get("status").asString()); i++) act(worldId, "\"type\":\"REST\",\"days\":360");
        assertEquals("CHOOSING", world(worldId).get("status").asString());
        JsonNode people = data(mvc.perform(get("/xianxia/worlds/people").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        JsonNode him = null;
        for (JsonNode p : people) if (p.get("id").asInt() == guard) him = p;
        assertNotNull(him);
        assertTrue(him.get("alive").asBoolean());
        assertEquals(50, him.get("affinity").asInt(), "a past-life connection meets the next life at 50");
        boolean bond = false;
        for (JsonNode fact : him.get("facts")) bond |= fact.asString().equals("past_bond");
        assertTrue(bond);
    }

    int world0(long worldId) throws Exception {
        return world(worldId).get("day").asInt();
    }

    tools.jackson.databind.node.ObjectNode aliveSheet(long worldId) throws Exception {
        String character = jdbc.queryForObject("SELECT character_json FROM dt_xx_life WHERE world_id = ? AND status = 'ALIVE'",
                String.class, worldId);
        return (tools.jackson.databind.node.ObjectNode) json.readTree(character);
    }

    @Test
    void aRegionLordKeepsItsRegionContestedUntilThisLifeBeatsIt() throws Exception {
        long worldId = newWorld("Lords");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Lu\"}}".formatted(worldId)).andExpect(status().isOk()));
        settle(worldId);
        JsonNode lords = world(worldId).get("lords");
        assertEquals(13, lords.size(), "every region but Stonebrook has a lord");
        assertEquals("FREE", byRegion(lords, "riverbend_town").get("status").asString(), "the life's origin region is free");

        // A Core Formation cultivator in Cloudrest, which its lord hasn't accepted
        tools.jackson.databind.node.ObjectNode sheet = aliveSheet(worldId);
        sheet.put("region", "cloudrest_city");
        sheet.put("stones", 1_000_000);
        sheet.putNull("sect");
        sheet.putNull("sectRank");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("levels")).put("qi_refining", 30).put("thunder", 30);
        // A save edited by hand: its free points are placed as an old save's were (the focus split)
        sheet.putNull("placed");
        sheet.putNull("placeLog");
        ((tools.jackson.databind.node.ObjectNode) sheet.get("manuals")).put("thunder", 3);
        saveSheet(worldId, sheet);
        JsonNode region = world(worldId).get("region");
        assertEquals("CONTESTED", region.get("lord").get("status").asString());
        for (JsonNode shop : region.get("shops")) assertFalse(shop.get("closed").isNull(), "its shops won't deal with you");
        JsonNode offer = region.get("shops").get(0).get("offers").get(0);
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BUY\",\"shop\":\"%s\",\"item\":\"%s\"}}"
                .formatted(worldId, region.get("shops").get(0).get("id").asString(), offer.get("key").asString())).andExpect(status().isBadRequest());
        boolean higher = false;
        for (JsonNode road : region.get("roads")) {
            if (road.get("tier").asInt() > 2) {
                higher = true;
                assertFalse(road.get("closed").isNull(), "the passes to a higher tier are held");
                postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"TRAVEL\",\"to\":\"%s\"}}"
                        .formatted(worldId, road.get("to").asString())).andExpect(status().isBadRequest());
            } else {
                assertTrue(road.get("closed").isNull(), "roads to the same tier stay open");
            }
        }
        assertTrue(higher, "Cloudrest has a road to Thousand Sword Peak");

        // Two months there: the lord's men stop you (the toll is paid)
        long before = world(worldId).get("character").get("stones").asLong();
        JsonNode rest = act(worldId, "\"type\":\"REST\",\"days\":60");
        boolean stopped = false;
        for (JsonNode s : rest.get("scenes")) stopped |= "LORD".equals(s.get("kind").asString());
        settle(worldId);
        if (stopped) assertTrue(world(worldId).get("character").get("stones").asLong() < before, "the toll was paid");

        // The challenge: the lord and 2 followers; won, the region is this life's
        act(worldId, "\"type\":\"CHALLENGE_LORD\"");
        JsonNode fight = world(worldId).get("fight");
        assertFalse(fight.isNull());
        for (int i = 0; i < 200 && !world(worldId).get("fight").isNull(); i++) {
            JsonNode f = world(worldId).get("fight");
            String move = "{\"type\":\"END\"}";
            // An art's skill first; the Basic Attack (physical, weak for a Thunder cultivator) only when nothing else is ready
            for (JsonNode option : f.get("options")) {
                if (!"SKILL".equals(option.get("type").asString()) || option.get("targets").isEmpty()) continue;
                if ("strike".equals(option.get("skill").asString()) && move.contains("SKILL")) continue;
                move = "{\"type\":\"SKILL\",\"skill\":\"%s\",\"target\":%s}".formatted(option.get("skill").asString(),
                        option.get("targets").get(0).asString());
                if (!"strike".equals(option.get("skill").asString())) break;
            }
            act(worldId, "\"type\":\"FIGHT\",\"move\":" + move);
        }
        JsonNode after = world(worldId);
        assertEquals("BEATEN", after.get("region").get("lord").get("status").asString(), "a Core Formation cultivator beats a Lv 16 warden");
        for (JsonNode shop : after.get("region").get("shops")) assertTrue(shop.get("closed").isNull(), "the town deals with you now");
        for (JsonNode road : after.get("region").get("roads")) assertTrue(road.get("closed").isNull());
        assertFalse(after.get("spirits").isEmpty(), "the lord's treasure carries a dormant spirit");
        JsonNode cheaper = after.get("region").get("shops").get(0).get("offers").get(0);
        assertTrue(cheaper.get("price").asLong() < offer.get("price").asLong(), "10% off where the lord fell");
        assertEquals(10, aliveSheet(worldId).get("standing").get("azure_cloud_sect").asInt(), "a sanctioned duel: the sect honours it");

        // A region where a sect of this soul has its seat is free
        String stateJson = jdbc.queryForObject("SELECT state_json FROM dt_xx_world WHERE id = ?", String.class, worldId);
        tools.jackson.databind.node.ObjectNode st = (tools.jackson.databind.node.ObjectNode) json.readTree(stateJson);
        tools.jackson.databind.node.ObjectNode own = st.putArray("ownSects").addObject();
        own.put("id", "own_test").put("name", "Test Sect").put("region", "thousand_sword_peak").put("founderLife", 1);
        jdbc.update("UPDATE dt_xx_world SET state_json = ? WHERE id = ?", json.writeValueAsString(st), worldId);
        JsonNode peak = byRegion(world(worldId).get("lords"), "thousand_sword_peak");
        assertEquals("FREE", peak.get("status").asString());
        assertTrue(peak.get("reason").asString().contains("seat"), peak.get("reason").asString());
    }

    JsonNode byRegion(JsonNode lords, String region) {
        for (JsonNode l : lords) if (region.equals(l.get("region").asString())) return l;
        fail("no lord for " + region);
        return null;
    }

    void saveSheet(long worldId, tools.jackson.databind.node.ObjectNode sheet) throws Exception {
        jdbc.update("UPDATE dt_xx_life SET character_json = ? WHERE world_id = ? AND status = 'ALIVE'", json.writeValueAsString(sheet), worldId);
    }
}
