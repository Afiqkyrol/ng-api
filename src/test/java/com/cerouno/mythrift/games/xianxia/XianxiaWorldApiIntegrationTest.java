package com.cerouno.mythrift.games.xianxia;

import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.security.JwtSecurity;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;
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

    @AfterAll
    void dropScratchDatabase() {
        jdbc.execute("DROP DATABASE IF EXISTS xianxia_it");
    }

    ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }

    JsonNode act(long worldId, String fields) throws Exception {
        return data(postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,%s}}".formatted(worldId, fields)).andExpect(status().isOk()));
    }

    long newWorld(String name) throws Exception {
        JsonNode world = data(postJson("/xianxia/worlds/create", "{\"body\":{\"name\":\"" + name + "\"}}").andExpect(status().isOk()));
        assertEquals("CHOOSING", world.get("status").asString());
        assertEquals(4, world.get("options").size());
        return world.get("id").asLong();
    }

    @Test
    void aLifeCultivatesToRealmTwo() throws Exception {
        long worldId = newWorld("Test World");
        JsonNode started = data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Su Qing\"}}".formatted(worldId)).andExpect(status().isOk()));
        assertEquals("ALIVE", started.get("status").asString());
        JsonNode character = started.get("character");
        assertEquals("Su Qing", character.get("name").asString());
        assertEquals(1, character.get("qi").get("level").asInt());
        assertEquals("green_reed_sect", character.get("sect").asString());

        // A focus, one layer, then the rest of realm 1.
        act(worldId, "\"type\":\"SET_FOCUS\",\"focus\":{\"ESSENCE\":3,\"DIVINE_SENSE\":1}");
        JsonNode layer = act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"LAYER\"");
        assertEquals(2, layer.get("world").get("character").get("qi").get("level").asInt());
        JsonNode peak = act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");
        JsonNode qi = peak.get("world").get("character").get("qi");
        assertEquals(10, qi.get("level").asInt());
        assertTrue(qi.get("breakthroughReady").asBoolean());
        assertTrue(peak.get("world").get("day").asInt() > 1000, "realm 1 takes years of calendar time");

        // Break through until it works; failures leave a Heavy injury that rest heals.
        for (int attempt = 0; attempt < 30; attempt++) {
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
        assertEquals("BREAKTHROUGH", scenes.get(0).get("kind").asString());

        JsonNode list = data(mvc.perform(get("/xianxia/worlds/list")).andExpect(status().isOk()));
        assertTrue(list.size() >= 1);
    }

    JsonNode world(long worldId) throws Exception {
        return data(mvc.perform(get("/xianxia/worlds/get").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
    }

    /** Plays an open fight: one move by hand (the first option that can be taken), then auto-battle to the end. */
    void playFight(long worldId, JsonNode fight) throws Exception {
        for (JsonNode option : fight.get("options")) {
            if (!option.get("whyNot").isNull()) continue;
            String type = option.get("type").asString();
            if (type.equals("FLEE") || type.equals("GUARD")) continue;
            String target = option.get("targets").isEmpty() ? "null" : option.get("targets").get(0).asString();
            String skill = option.get("skill").isNull() ? "null" : "\"" + option.get("skill").asString() + "\"";
            act(worldId, "\"type\":\"FIGHT\",\"move\":{\"type\":\"%s\",\"skill\":%s,\"target\":%s}".formatted(type, skill, target));
            break;
        }
        JsonNode after = world(worldId);
        if (!after.get("fight").isNull()) {
            if (after.get("fight").get("elite").asBoolean()) {
                // Elites can't be auto-battled: end turns until it's over.
                for (int i = 0; i < 60 && !world(worldId).get("fight").isNull(); i++) act(worldId, "\"type\":\"FIGHT\",\"move\":{\"type\":\"END\"}");
            } else {
                act(worldId, "\"type\":\"AUTO_FIGHT\"");
            }
        }
        assertTrue(world(worldId).get("fight").isNull(), "the fight is over");
    }

    @Test
    void exploringBringsFightsThatPlayThroughTheApiAndRoadsLeadOn() throws Exception {
        long worldId = newWorld("Explorer");
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"sect_way\",\"name\":\"Lin\"}}".formatted(worldId)).andExpect(status().isOk()));
        // Some cultivation first, so the fights are fair.
        act(worldId, "\"type\":\"MEDITATE\",\"root\":\"QI\",\"until\":\"BREAKTHROUGH\"");

        JsonNode map = data(mvc.perform(get("/xianxia/worlds/map")).andExpect(status().isOk()));
        assertEquals(7, map.get("regions").size());

        JsonNode start = world(worldId);
        assertEquals("riverbend_town", start.get("region").get("id").asString());
        assertTrue(start.get("region").get("roads").size() >= 2);

        int fights = 0;
        for (int i = 0; i < 40 && fights < 2; i++) {
            act(worldId, "\"type\":\"EXPLORE\",\"days\":10");
            JsonNode now = world(worldId);
            JsonNode fight = now.get("fight");
            if (fight.isNull()) continue;
            fights++;
            assertTrue(fight.get("fighters").size() >= 2);
            assertEquals("PLAYER", fight.get("fighters").get(0).get("side").asString());
            assertTrue(fight.get("options").size() >= 3);
            // While a fight is open, nothing else can be done.
            postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"REST\",\"days\":1}}".formatted(worldId))
                    .andExpect(status().isBadRequest());
            playFight(worldId, fight);
        }
        assertTrue(fights >= 1, "exploring found a fight");
        JsonNode scenes = data(mvc.perform(get("/xianxia/worlds/scenes").param("worldId", String.valueOf(worldId))).andExpect(status().isOk()));
        boolean foughtScene = false;
        for (JsonNode s : scenes) foughtScene |= s.get("kind").asString().equals("FIGHT");
        assertTrue(foughtScene);

        // The road to the Old Iron Mine: 2 days, maybe a fight on the way.
        JsonNode road = act(worldId, "\"type\":\"TRAVEL\",\"to\":\"old_iron_mine\"");
        if (!road.get("world").get("fight").isNull()) playFight(worldId, road.get("world").get("fight"));
        assertEquals("old_iron_mine", world(worldId).get("region").get("id").asString());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"TRAVEL\",\"to\":\"heavens_rift\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"AUTO_FIGHT\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void badActionsAreRefusedWithAReason() throws Exception {
        long worldId = newWorld("Refusals");
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"MEDITATE\",\"root\":\"QI\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        data(postJson("/xianxia/worlds/startLife",
                "{\"body\":{\"worldId\":%d,\"optionKey\":\"hard_road\",\"name\":\"Han\"}}".formatted(worldId)).andExpect(status().isOk()));
        // A Body start: Qi Refining is at 0, so a breakthrough isn't ready; spending on a branch needs its manual.
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"BREAKTHROUGH\",\"root\":\"BODY\"}}".formatted(worldId))
                .andExpect(status().isBadRequest());
        postJson("/xianxia/worlds/act", "{\"body\":{\"worldId\":%d,\"type\":\"SPEND_BRANCH_POINTS\",\"branch\":\"fist\",\"points\":1}}".formatted(worldId))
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
}
