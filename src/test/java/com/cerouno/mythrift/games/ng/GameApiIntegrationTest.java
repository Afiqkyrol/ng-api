package com.cerouno.mythrift.games.ng;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.*;
import com.cerouno.mythrift.games.ng.engine.DiceHelper;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.MonsterKinds;
import com.cerouno.mythrift.games.ng.engine.GameContextBuilder;
import com.cerouno.mythrift.games.ng.engine.SceneEditor;
import com.cerouno.mythrift.core.constant.AppConstants;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.security.JwtSecurity;
import com.cerouno.mythrift.games.ng.service.AiService;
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
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The full API over a real MySQL schema, with the AI stubbed and the dice scripted. Uses its own scratch database, which is
 * created by the connection and dropped afterwards, so the dev database is never touched.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/novel_game_it?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC"
})
class GameApiIntegrationTest {

    /** Dice that return scripted rolls first, then a middling 50. */
    static class ScriptedDice extends DiceHelper {
        final Deque<Integer> rolls = new ArrayDeque<>();

        ScriptedDice() {
            super(new Random(1));
        }

        @Override
        public int d100() {
            return rolls.isEmpty() ? 50 : rolls.poll();
        }
    }

    static class StubAi implements AiService {
        Supplier<IntentResult> intent = () -> new IntentResult(List.of());
        Supplier<ExtractionResult> extraction = () -> emptyExtraction(0, "", 0, "");
        RuntimeException narrateFailure;
        int narrations;
        String lastIntentInput;
        String lastNarrateInput;
        String lastNarrateContext;

        com.cerouno.mythrift.games.ng.engine.AiUsageTracker usageTracker;

        @Override
        public IntentResult parseIntent(String context, String playerInput) {
            lastIntentInput = playerInput;
            // A real call is billed even if the turn later fails.
            if (usageTracker != null) usageTracker.record("intent", "claude-haiku-5-5", 10_000, 1_000, 0, 0);
            return intent.get();
        }

        @Override
        public String narrate(String context, String engineResults, String playerInput, boolean bigMoment) {
            if (narrateFailure != null) throw narrateFailure;
            narrations++;
            lastNarrateInput = playerInput;
            lastNarrateContext = context;
            lastNarrateResults = engineResults;
            if (!queuedNarrations.isEmpty()) return queuedNarrations.poll();
            if (nextNarration != null) return nextNarration;
            return "SCENE: " + engineResults;
        }

        List<SceneEdit> sceneEdits = List.of();
        final java.util.ArrayDeque<String> queuedNarrations = new java.util.ArrayDeque<>();
        String lastNarrateResults;
        List<MonsterSpec> describedEnemies = List.of();
        int describeCalls;

        @Override
        public MonsterAdditions describeCreature(String context, String name, boolean joining) {
            describeCalls++;
            return new MonsterAdditions(describedEnemies);
        }

        String nextNarration;
        RuntimeException editorFailure;
        String lastExtractedScene;

        @Override
        public SceneEdits editScene(String previousScene, String engineResults, String playerInput, String scene) {
            if (editorFailure != null) throw editorFailure;
            return new SceneEdits(sceneEdits);
        }

        @Override
        public ExtractionResult extractState(String context, String engineResults, String narration) {
            lastExtractedScene = narration;
            return extraction.get();
        }

        PeopleUpdates people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        NpcCard nextCard;
        List<String> cardsWritten = new java.util.ArrayList<>();
        String lastPrologueDescription;
        int prologueCalls;
        int shortPrologues;
        StoryPlanResult plan;

        @Override
        public PeopleUpdates extractPeople(String context, String narration) {
            return people;
        }

        @Override
        public NpcCard writeCard(String context, String npcName, String tier) {
            cardsWritten.add(npcName + ":" + tier);
            return nextCard != null ? nextCard : new NpcCard(npcName, "plain", List.of("A line."), "a want", "a fear", "a limit", "goes quiet", "runs", "hurt", "flee", "", "steady", "calm", "", List.of());
        }

        @Override
        public PrologueResult buildPrologue(String avatarDescription) {
            lastPrologueDescription = avatarDescription;
            prologueCalls++;
            if (shortPrologues > 0) {
                shortPrologues--;
                return new PrologueResult(new LocationSpec("Ashfen Marsh", "region", "", 8, 14, "A foggy marsh.", false), List.of());
            }
            AttrsSpec attrs = new AttrsSpec(20, 20, 20, 10, 15, 10);
            return new PrologueResult(new LocationSpec("Ashfen Marsh", "region", "", 8, 14, "A foggy marsh.", false), List.of(
                    new NpcSpec("Seline", "female", 24, false, "tall", "swords", "cowardice", "proud", "jealous", "swordswoman", 12, "normal", attrs, 0, "fire"),
                    new NpcSpec("Mirelle", "female", 22, false, "small", "books", "noise", "shy", "supportive", "mage", 10, "normal", attrs, 0, "water,wind"),
                    new NpcSpec("Rin", "female", 19, false, "foxlike", "fish", "dogs", "warm", "indifferent", "scout", 9, "normal", attrs, 0, "wind"),
                    new NpcSpec("Aelith", "female", 120, false, "elven", "tea", "lies", "neutral", "supportive", "healer", 14, "normal", attrs, 0, "light")));
        }

        @Override
        public StoryPlanResult planStory(String context) {
            if (plan != null) return plan;
            return new StoryPlanResult(List.of(new ThreadSpec("SECRET-THREAD", "SECRET-PLAN", "seeded")), "SECRET-NOTE");
        }

        @Override
        public String summarize(String previousSummary, String recentTurns) {
            return "summary";
        }

        @Override
        public String write(String role, String system, String user) {
            return "written";
        }

        String lastPlayerView;
        String lastConversation;
        String lastQuestion;
        String lastOptionsView;
        int optionCalls;
        RuntimeException optionsFailure;
        final java.util.ArrayDeque<List<String>> queuedOptions = new java.util.ArrayDeque<>();
        List<String> proposedOptions = List.of("*I swing at the orc*", "Hold on, let us talk.", "*I step back* Careful!");

        @Override
        public List<String> suggestOptions(String playerView) {
            optionCalls++;
            lastOptionsView = playerView;
            if (!queuedOptions.isEmpty()) return queuedOptions.poll();
            if (optionsFailure != null) throw optionsFailure;
            return proposedOptions;
        }

        @Override
        public String answerQuestion(String playerView, String conversation, String question) {
            lastPlayerView = playerView;
            lastConversation = conversation;
            lastQuestion = question;
            return "ANSWER";
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        StubAi stubAi() {
            return new StubAi();
        }

        @Bean
        @Primary
        ScriptedDice scriptedDice() {
            return new ScriptedDice();
        }

        /** Every request is signed in, as the UI's are. Taking JwtSecurity makes sure its secret is set first. */
        @Bean
        MockMvcBuilderCustomizer signedIn(JwtSecurity jwt) {
            String token = JwtSecurity.generateToken(1L, AppConstants.ROLE_ADMIN);
            return builder -> builder.defaultRequest(get("/").header("Authorization", "Bearer " + token));
        }
    }

    static ExtractionResult emptyExtraction(long money, String moneySource, int xp, String xpSource) {
        return extraction(money, moneySource, xp, xpSource, List.of(), List.of());
    }

    static ExtractionResult extraction(long money, String moneySource, int xp, String xpSource,
                                       List<RelationshipChange> relationships, List<NpcSpec> npcs) {
        return new ExtractionResult(relationships, List.of(), List.of(), List.of(), List.of(), money, moneySource, xp, xpSource, 0, List.of(),
                "", 10, npcs, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
    }

    static IntentAction action(String type, String power, String target) {
        return new IntentAction(type, power, target, "", false, false, "", "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 0);
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    StubAi ai;
    @Autowired
    ScriptedDice dice;
    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        ai.nextCard = null;
        ai.cardsWritten.clear();
        ai.plan = null;
        ai.intent = () -> new IntentResult(List.of());
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        ai.narrateFailure = null;
        ai.optionsFailure = null;
        ai.proposedOptions = List.of("*I swing at the orc*", "Hold on, let us talk.", "*I step back* Careful!");
        dice.rolls.clear();
    }

    @AfterAll
    void dropScratchDatabase() {
        jdbc.execute("DROP DATABASE IF EXISTS novel_game_it");
    }

    // ----- Helpers -----

    ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }

    String detail(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("detailMessage").asString();
    }

    /** A game with no soul weapon, like one created before weapons existed, so these tests see the plain rules. */
    long createGame(String skill, String sex) throws Exception {
        long gameId = createGameWith(skill, sex, "katana");
        jdbc.update("UPDATE dt_character SET soul_weapon = NULL WHERE game_id = ? AND is_player = 1", gameId);
        return gameId;
    }

    long createGameWith(String skill, String sex, String weapon) throws Exception {
        long gameId = createRealGame(skill, sex, weapon);
        // These tests see the plain rules; the morale tests pick their own templates.
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'relentless_dead' WHERE game_id = ?", gameId);
        // Plain numbers keep these tests short; the naming test sees the real names.
        List<Long> enemies = jdbc.queryForList("SELECT id FROM dt_encounter_enemy WHERE game_id = ? ORDER BY id", Long.class, gameId);
        for (int i = 0; i < enemies.size(); i++) {
            jdbc.update("UPDATE dt_encounter_enemy SET label = ? WHERE id = ?", "High Orc " + (i + 1), enemies.get(i));
        }
        return gameId;
    }

    long createRealGame(String skill, String sex, String weapon) throws Exception {
        String body = """
                {"body":{"name":"Kai","sex":"%s","details":"Lanky, black hair","statPoints":{"str":10,"dex":5,"vit":5,"int":5,"agi":3,"luk":2},"startingSkillId":"%s","startingWeaponId":"%s"}}
                """.formatted(sex, skill, weapon);
        ResultActions result = postJson("/games/create", body).andExpect(status().isOk());
        return data(result).get("gameId").asLong();
    }

    /** Puts the avatar at this level, with the enemies close enough that the overwhelming power rule stays out of the way. */
    private void setLevel(long gameId, int level) {
        jdbc.update("UPDATE dt_character SET level = ? WHERE game_id = ? AND is_player = 1", level, gameId);
        jdbc.update("UPDATE dt_monster SET level = ? WHERE game_id = ?", Math.max(1, level - 10), gameId);
    }

    private String attackAndGetCalc(long gameId, int turn, IntentAction action) throws Exception {
        ai.intent = () -> new IntentResult(List.of(action));
        submit(gameId, "I attack", turn);
        return calcOf(gameId, turn + 1);
    }

    private static IntentAction ultimate() {
        return new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", true, false, 0);
    }

    private JsonNode submitAttack(long gameId, int turn) throws Exception {
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        return submit(gameId, "I attack", turn);
    }

    /** Submits the text as an action, in asterisks. */
    JsonNode submit(long gameId, String input, int expected) throws Exception {
        return submitRaw(gameId, "*" + input + "*", expected);
    }

    JsonNode submitRaw(long gameId, String input, int expected) throws Exception {
        ResultActions result = postJson("/turns/submit", """
                {"body":{"gameId":%d,"input":"%s","expectedTurnNumber":%d}}""".formatted(gameId, input, expected)).andExpect(status().isOk());
        return data(result);
    }

    JsonNode getData(String path) throws Exception {
        return data(mvc.perform(get(path)).andExpect(status().isOk()));
    }

    JsonNode statusOf(long gameId) throws Exception {
        return getData("/state/status?gameId=" + gameId);
    }

    // ----- Tests -----

    @Test
    void catalogListsEightSkills() throws Exception {
        JsonNode skills = getData("/catalog/startingSkills");
        assertEquals(8, skills.size());
        assertEquals("time_stop", skills.get(0).get("skillId").asString());
        assertEquals(5, skills.get(0).get("levels").size());
    }

    @Test
    void createValidatesWithReadableMessages() throws Exception {
        String tooFew = """
                {"body":{"name":"Kai","sex":"male","details":"x","statPoints":{"str":1,"dex":0,"vit":0,"int":0,"agi":0,"luk":0},"startingSkillId":"devour","startingWeaponId":"katana"}}""";
        ResultActions result = postJson("/games/create", tooFew).andExpect(status().isBadRequest());
        assertTrue(detail(result).contains("exactly 30"), detail(result));

        String overCap = """
                {"body":{"name":"Kai","sex":"male","details":"x","statPoints":{"str":16,"dex":14,"vit":0,"int":0,"agi":0,"luk":0},"startingSkillId":"devour","startingWeaponId":"katana"}}""";
        assertTrue(detail(postJson("/games/create", overCap).andExpect(status().isBadRequest())).contains("at most 20"));

        String badSkill = """
                {"body":{"name":"Kai","sex":"male","details":"x","statPoints":{"str":15,"dex":15,"vit":0,"int":0,"agi":0,"luk":0},"startingSkillId":"nope"}}""";
        assertTrue(detail(postJson("/games/create", badSkill).andExpect(status().isBadRequest())).contains("starting skills"));
    }

    @Test
    void createSetsUpTheAvatarAndPrologue() throws Exception {
        long gameId = createGame("time_stop", "male");
        JsonNode status = statusOf(gameId);
        assertEquals("Kai", status.get("name").asString());
        assertEquals(15, status.get("attributes").get("str").asInt());
        assertEquals(10, status.get("attributes").get("int").asInt());
        // 100 + 15×5 + 10×10
        assertEquals(275, status.get("maxHp").asInt());
        assertEquals(275, status.get("hp").asInt());
        assertEquals(100, status.get("maxMp").asInt());
        assertEquals(0, status.get("moneyCp").asInt());
        assertEquals("Ashfen Marsh", status.get("locationName").asString());

        // Rift affinities plus Time Stop's Time 30.
        boolean hasTime = false;
        for (JsonNode a : status.get("affinities")) {
            if (a.get("element").asString().equals("time") && a.get("value").asInt() >= 30) hasTime = true;
        }
        assertTrue(hasTime);

        JsonNode powers = getData("/state/powers?gameId=" + gameId);
        assertEquals(2, powers.size());
        assertEquals("Time Stop", powers.get(0).get("name").asString());
        assertEquals("Appraisal Eye", powers.get(1).get("name").asString());
        assertEquals(40, powers.get(0).get("cost").get("mp").asInt());
        assertTrue(powers.get(0).get("usesLeftToday").isNull(), "Time Stop has no daily limit");

        JsonNode relationships = getData("/state/relationships?gameId=" + gameId);
        assertEquals(4, relationships.size());
        for (JsonNode r : relationships) {
            assertNotNull(r.get("friendshipTier").asString());
            assertEquals("Neutral", r.get("affectionTier").asString());
            assertTrue(r.get("friendship").isNull(), "numbers stay hidden without Appraisal Eye 5");
            assertTrue(r.get("affection").isNull());
        }

        JsonNode list = getData("/games/list");
        assertTrue(list.size() >= 1);
        assertEquals("Kai", list.get(0).get("avatarName").asString());
        assertFalse(list.get(0).has("name"));
    }

    @Test
    void femaleAvatarGetsNoAffectionMeterWithTheFemaleParty() throws Exception {
        long gameId = createGame("devour", "female");
        for (JsonNode r : getData("/state/relationships?gameId=" + gameId)) {
            assertTrue(r.get("affectionTier").isNull());
        }
    }

    @Test
    void blockedActionIsNormalGameplayAndSpendsNothing() throws Exception {
        long gameId = createGame("devour", "male");
        JsonNode before = statusOf(gameId);
        int narrationsBefore = ai.narrations;
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Fireball", "High Orc 1")));

        JsonNode result = submit(gameId, "I cast Fireball", 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertEquals(0, result.get("turnNumber").asInt());
        assertTrue(result.get("blockedReason").asString().contains("never learned"));
        assertEquals(before, statusOf(gameId));
        assertEquals(narrationsBefore, ai.narrations, "no narration on a blocked action");

        // The same turn number is still valid afterwards.
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        assertEquals("RESOLVED", submit(gameId, "I look around", 0).get("status").asString());
    }

    @Test
    void notEnoughMpIsBlockedWithTheNumbers() throws Exception {
        long gameId = createGame("time_stop", "male");
        jdbc.update("UPDATE dt_character SET mp = 70 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("use_power", "Time Stop", "")));
        JsonNode first = submit(gameId, "Time stop twice", 0);
        assertEquals("BLOCKED", first.get("status").asString());
        assertTrue(first.get("blockedReason").asString().contains("costs 40 MP and you have 30 MP"), first.get("blockedReason").asString());
        assertEquals(70, statusOf(gameId).get("mp").asInt());
    }

    static IntentAction itemAction(String type, String item, String target) {
        return new IntentAction(type, "", target, "", false, false, item, "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 0);
    }

    static IntentAction ifThen(String condition, String type, String power, String target) {
        return new IntentAction(type, power, target, "", false, false, "", "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 0, condition);
    }

    /** The calculation with every number showing, as the engine wrote it. What the player sees is checked in its own test. */
    private String calcOf(long gameId, int turn) throws Exception {
        return com.cerouno.mythrift.games.ng.engine.Hidden.plain(jdbc.queryForObject("SELECT calculation FROM dt_turn WHERE game_id = ? AND turn_number = ?", String.class, gameId, turn));
    }

    private String shownCalcOf(long gameId, int turn) throws Exception {
        return getData("/turns/calculation?gameId=" + gameId + "&turnNumber=" + turn).get("text").asString();
    }

    @Test
    void theCalculationHidesWhatOnlyAppraisalShows() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'weapon_first_strike_used', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        dice.rolls.addAll(List.of(1, 100));
        submit(gameId, "*I cut the orc*", 0);
        String shown = shownCalcOf(gameId, 1);
        assertTrue(shown.contains("High Orc 1 HP ? → ?"), shown);
        assertTrue(shown.contains("armor blocks ?%"), shown);
        assertTrue(shown.contains("Level 1 against ?: ?"), shown);
        assertTrue(shown.contains("Damage to you: "), "the avatar's own numbers show: " + shown);
        assertFalse(shown.contains("⟦"), shown);

        long enemyId = jdbc.queryForObject("SELECT id FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Long.class, gameId);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, ?, '1', NOW())", gameId, "appraised:enemy:" + enemyId + ":hp_level");
        String appraised = shownCalcOf(gameId, 1);
        assertTrue(appraised.matches("(?s).*High Orc 1 HP 900 → \\d+.*"), "appraising later uncovers the past turn: " + appraised);
        assertTrue(appraised.contains("armor blocks ?%"), "but only the section read: " + appraised);
    }

    private String resultsOf(long gameId, int turn) {
        return jdbc.queryForObject("SELECT engine_result FROM dt_turn WHERE game_id = ? AND turn_number = ?", String.class, gameId, turn);
    }

    @Test
    void aFollowUpAttackOnlyHappensIfTheTargetReallyDied() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        // The first strike can't kill a High Orc, so neither follow-up may happen.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1"),
                ifThen("target_died", "attack", "", "High Orc 2"), ifThen("target_died", "attack", "", "High Orc 3")));
        assertEquals("RESOLVED", submit(gameId, "*I cut the orc. If it dies, the next, and repeat*", 0).get("status").asString());

        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Katana attack → High Orc 1"), calc);
        assertFalse(calc.contains("Katana attack → High Orc 2"), calc);
        assertTrue(calc.contains("Skipped: attack High Orc 2 (High Orc 1 is still alive)"), calc);
        assertTrue(calc.contains("Skipped: attack High Orc 3"), calc);
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("the avatar does not do it: attack High Orc 2"), results);
        assertFalse(results.contains("does not do it: attack High Orc 3"), "a stopped chain is reported once: " + results);
    }

    @Test
    void aFollowUpAttackHappensWhenTheTargetDies() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1"), ifThen("target_died", "attack", "", "High Orc 2")));
        submit(gameId, "*I cut the orc. If it dies, the next*", 0);

        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Katana attack → High Orc 2"), calc);
        assertFalse(calc.contains("Skipped"), calc);
    }

    @Test
    void attackHitAndMissedFollowTheRealRoll() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        // The Katana's first strike can't miss, so use it up first.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        // A roll of 100 misses, so "if I miss" runs and "if I hit" doesn't.
        dice.rolls.add(100);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1"),
                ifThen("attack_hit", "check", "", "the wall"), ifThen("attack_missed", "other", "", "back")));
        submit(gameId, "*I cut the orc. If I hit, I climb the wall. If I miss, I jump back*", 1);
        String calc = calcOf(gameId, 2);
        assertTrue(calc.contains("Skipped: check the wall (the attack missed)"), calc);
        assertFalse(calc.contains("Skipped: other back"), calc);
    }

    @Test
    void aConditionalPowerNeverBlocksTheTurnAndIsSkippedIfUnaffordable() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        // 70 MP pays for one Time Stop at 40, so the second can't be afforded, and that must not stop the first.
        jdbc.update("UPDATE dt_character SET mp = 70 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1"),
                ifThen("can_afford", "use_power", "Time Stop", "")));
        JsonNode result = submit(gameId, "*I stop time and cut the orc. If I have the MP, I stop time again*", 0);
        assertEquals("RESOLVED", result.get("status").asString(), result.toString());
        assertEquals(30, result.get("state").get("mp").asInt());
        assertTrue(calcOf(gameId, 1).contains("Skipped: use power Time Stop"), calcOf(gameId, 1));

        // With enough MP it goes ahead.
        jdbc.update("UPDATE dt_character SET mp = 150 WHERE game_id = ? AND is_player = 1", gameId);
        submit(gameId, "*I stop time and cut the orc. If I have the MP, I stop time again*", 1);
        String calc = calcOf(gameId, 2);
        assertEquals(2, calc.split("Time Stop costs 40 MP", -1).length - 1, calc);
    }

    // ----- Plain text that reads like an action -----

    @Test
    void anActionWithoutAsterisksAsksInsteadOfInventingAScene() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(), true);
        int narrations = ai.narrations;

        JsonNode result = submitRaw(gameId, "i attack the orc", 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertTrue(result.get("blockedReason").asString().contains("*i attack the orc*"), result.toString());
        assertEquals(narrations, ai.narrations, "nothing is narrated");
        assertEquals(0, jdbc.queryForObject("SELECT turn_number FROM dt_game WHERE id = ?", Integer.class, gameId));

        // The flag means nothing once the input has an action in it.
        assertEquals("RESOLVED", submitRaw(gameId, "*i attack the orc*", 0).get("status").asString());
    }

    // ----- The end of a fight -----

    private void cardsAlreadyWritten(long gameId) {
        jdbc.update("UPDATE dt_character SET card_written = 1 WHERE game_id = ?", gameId);
    }

    private void turnKeepingExtraction(long gameId, int expected) throws Exception {
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I catch my breath", expected);
    }

    private void leaveOneWeakOrc(long gameId) {
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
    }

    @Test
    void savingThePartyIsAwardedByTheGameAndOrdersTheAftermath() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        leaveOneWeakOrc(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM dt_relationship_log WHERE game_id = ? AND meter = 'friendship' AND delta = 15", Integer.class, gameId), "everyone saved counts");
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("saved the lives"), results);
        assertTrue(results.contains("Someone may ask the avatar once"), results);
    }

    @Test
    void anOrdinaryWinTogetherIsWorthLess() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("DELETE FROM dt_flag WHERE game_id = ? AND flag_key = 'rescue_fight'", gameId);
        leaveOneWeakOrc(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM dt_relationship_log WHERE game_id = ? AND meter = 'friendship' AND delta = 5", Integer.class, gameId));
        assertFalse(resultsOf(gameId, 1).contains("saved the lives"));
    }

    @Test
    void aThroatAndANeckAreTheSameWeakPoint() {
        assertTrue(com.cerouno.mythrift.games.ng.engine.ActionResolver.sameBodyPart("throat", "neck"));
        assertTrue(com.cerouno.mythrift.games.ng.engine.ActionResolver.sameBodyPart("neck", "throat"));
        assertTrue(com.cerouno.mythrift.games.ng.engine.ActionResolver.sameBodyPart("left eye", "eyes"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.ActionResolver.sameBodyPart("foot", "neck"));
    }

    @Test
    void witnessesAreCountedSoReactionsCanBuild() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        submit(gameId, "*I stop time*", 0);
        assertTrue(resultsOf(gameId, 1).contains("Seline 1 time"), resultsOf(gameId, 1));
        jdbc.update("UPDATE dt_character SET mp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        submit(gameId, "*I stop time*", 1);
        assertTrue(resultsOf(gameId, 2).contains("Seline 2 times"), resultsOf(gameId, 2));
    }

    // ----- Enemy templates and morale -----

    private void pastFirstExchange(long gameId) {
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'fight_rounds', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
    }

    @Test
    void nobodyBreaksInTheFirstExchange() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        setTemplate(gameId, "High Orc 2", "hungry_conscript");
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);
        assertEquals("fighting", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 3")));
        submit(gameId, "*I cut the next one*", 1);
        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));
    }

    @Test
    void attackingSomeoneWhoGotAwayOrDiedIsRefused() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'fled' WHERE game_id = ? AND label = 'High Orc 2'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND label = 'High Orc 3'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 2")));
        assertTrue(submit(gameId, "*I chase him*", 0).get("blockedReason").asString().contains("High Orc 2 got away"));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 3")));
        assertTrue(submit(gameId, "*I cut him*", 0).get("blockedReason").asString().contains("High Orc 3 is already dead"));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        assertEquals("RESOLVED", submit(gameId, "*I cut him*", 0).get("status").asString());
    }

    private void setTemplate(long gameId, String label, String code) {
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = ? WHERE game_id = ? AND label = ?", code, gameId, label);
    }

    @Test
    void aRealGameGivesItsNamelessEnemiesTemplatesFromTheFixedSet() throws Exception {
        long gameId = createRealGame("devour", "male", "katana");
        List<String> codes = jdbc.queryForList("SELECT template_code FROM dt_encounter_enemy WHERE game_id = ?", String.class, gameId);
        assertEquals(3, codes.size());
        for (String code : codes) {
            assertEquals("people", com.cerouno.mythrift.games.ng.engine.EnemyTemplates.find(code).orElseThrow().kind(), "orcs think and talk");
        }
    }

    @Test
    void groupsMixTemplatesOfTheRightKind() {
        var dice = new com.cerouno.mythrift.games.ng.engine.DiceHelper(new Random(7));
        var group = com.cerouno.mythrift.games.ng.engine.EnemyTemplates.forGroup(dice, "beast", 5);
        assertEquals(5, group.size());
        assertTrue(group.stream().allMatch(t -> "beast".equals(t.kind())));
        assertTrue(group.stream().map(t -> t.code()).distinct().count() >= 2, "a group is mixed");
        assertEquals("beast", com.cerouno.mythrift.games.ng.engine.EnemyTemplates.normalizeKind("nonsense", false));
        assertEquals("people", com.cerouno.mythrift.games.ng.engine.EnemyTemplates.normalizeKind(null, true));
        assertEquals("mindless", com.cerouno.mythrift.games.ng.engine.EnemyTemplates.normalizeKind("Mindless", true));
    }

    @Test
    void aConscriptSurrendersWhenTheFirstEnemyDiesAndCanBeExecuted() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        setTemplate(gameId, "High Orc 2", "hungry_conscript");
        pastFirstExchange(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));
        assertTrue(resultsOf(gameId, 1).contains("High Orc 2 breaks and surrenders"), resultsOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("they stay right here in the scene"), resultsOf(gameId, 1));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2' AND corpse_location_id IS NOT NULL", Integer.class, gameId), "alive, so no corpse");

        submitHarmlessTurn(gameId, 1);
        assertTrue(ai.lastNarrateContext.contains("They don't leave unless the results say so\n- High Orc 2"), ai.lastNarrateContext);

        // Executing them needs no roll, and pays no second reward.
        int xpBefore = statusOf(gameId).get("xp").asInt();
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 2")));
        dice.rolls.add(100);
        submit(gameId, "*I kill the prisoner*", 2);
        assertTrue(resultsOf(gameId, 3).contains("already surrendered"), resultsOf(gameId, 3));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2' AND hp = 0 AND corpse_location_id IS NOT NULL", Integer.class, gameId));
        assertEquals(xpBefore, statusOf(gameId).get("xp").asInt());
    }

    @Test
    void aFleeingEnemyEscapesAliveForHalfTheXp() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        setTemplate(gameId, "High Orc 2", "back_liner");
        pastFirstExchange(gameId);
        // The first strike kills this one, which is the trouble that sends a back-liner running.
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 150 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT active + 0 FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", Integer.class, gameId));
        assertTrue(resultsOf(gameId, 1).contains("High Orc 2 breaks and flees"), resultsOf(gameId, 1));
        assertTrue(calcOf(gameId, 1).contains("runs away: +"), calcOf(gameId, 1));
    }

    @Test
    void aFanaticNeverBreaksEvenWhenAfraid() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        setTemplate(gameId, "High Orc 2", "fanatic");
        setTemplate(gameId, "High Orc 3", "veteran");
        pastFirstExchange(gameId);
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), true);
        submitHarmlessTurn(gameId, 0);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 1);

        assertEquals("fighting", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));
        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 3'", String.class, gameId), "a frightening name makes others break sooner");
    }

    @Test
    void aNamedBadGuyGetsACardFightsByItAndCanEscapeAlive() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        NpcSpec dorrick = new NpcSpec("Dorrick Vane", "male", 35, false, "a stolen coat", "coin", "work", "cowardly", "indifferent", "bandit leader", 5, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "", "recurring");
        ai.nextCard = new NpcCard("Dorrick Vane", "calls everyone friend", List.of("Friend, friend."), "to leave this road", "dying", "nothing", "talks faster", "offers money, then betrays his men", "trouble", "flee", "ignored secret", "confident", "proud", "", List.of());
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(), "", 10, List.of(dorrick), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new EncounterSpawn("High Orc", 1, "Dorrick Vane")), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        cardsAlreadyWritten(gameId);
        turnKeepingExtraction(gameId, 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        ai.nextCard = null;

        assertTrue(ai.cardsWritten.contains("Dorrick Vane:recurring"), ai.cardsWritten.toString());
        assertEquals("flee", jdbc.queryForObject("SELECT losing_action FROM dt_character WHERE game_id = ? AND name = 'Dorrick Vane'", String.class, gameId));
        assertNull(jdbc.queryForObject("SELECT secret FROM dt_character WHERE game_id = ? AND name = 'Dorrick Vane'", String.class, gameId), "secrets are for major characters");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy e JOIN dt_character c ON c.id = e.npc_id WHERE e.game_id = ? AND e.label = 'Dorrick Vane'", Integer.class, gameId));

        // He has the sense to leave once things go wrong, and he's still alive to come back.
        pastFirstExchange(gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 1);
        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'Dorrick Vane'", String.class, gameId));
        assertEquals("alive", jdbc.queryForObject("SELECT status FROM dt_character WHERE game_id = ? AND name = 'Dorrick Vane'", String.class, gameId));
    }

    @Test
    void killingANamedBadGuyMakesTheDeathReal() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("INSERT INTO dt_character (game_id, is_player, name, sex, age, blood_related_to_avatar, status, is_companion, scene_ally, level, xp, str_stat, dex_stat, vit_stat, int_stat, agi_stat, luk_stat, unspent_points, hp, mp, stamina, money_cp, created_at) "
                + "VALUES (?, 0, 'Hesk', 'female', 30, 0, 'alive', 0, 0, 5, 0, 5, 5, 5, 5, 5, 5, 0, 50, 0, 50, 0, NOW())", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1, label = 'Hesk', npc_id = (SELECT id FROM dt_character WHERE game_id = ? AND name = 'Hesk') WHERE game_id = ? AND label = 'High Orc 1'", gameId, gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Hesk")));
        submit(gameId, "*I cut her down*", 0);
        assertEquals("dead", jdbc.queryForObject("SELECT status FROM dt_character WHERE game_id = ? AND name = 'Hesk'", String.class, gameId));
    }

    // ----- Character cards and who's in the scene -----

    @Test
    void theOpeningPartyIsBuiltFromRolledIngredientsAndAvoidsOldNames() throws Exception {
        createRealGame("devour", "male", "katana");
        String first = ai.lastPrologueDescription;
        assertTrue(first.contains("Member 1: a ") && first.contains("Member 4: a "), first);
        assertTrue(first.contains("Why they're together:") && first.contains("The tension between them:"), first);

        createRealGame("devour", "male", "katana");
        assertTrue(ai.lastPrologueDescription.contains("Don't use these names") && ai.lastPrologueDescription.contains("Seline"), ai.lastPrologueDescription);
    }

    @Test
    void cardsAreWrittenForTheOpeningPartyAndKeptFromTheHelper() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.nextCard = new NpcCard("x", "clipped sentences", List.of("Move.", "I've carried worse."), "to get them home", "failing them", "abandon anyone breathing", "gets colder", "holds the line", "never", "stay", "SECRET-LOSS", "shaken and owing a stranger", "shaken", "Stranger",
                List.of(new Bond("Mirelle", "trusts completely", 20)));
        submitHarmlessTurn(gameId, 0);
        ai.nextCard = null;
        assertEquals(2, ai.cardsWritten.size(), "at most two cards a turn");
        assertTrue(ai.cardsWritten.get(0).endsWith(":major"), ai.cardsWritten.toString());
        submitHarmlessTurn(gameId, 1);
        assertEquals(4, ai.cardsWritten.size(), "the rest follow on the next turn");
        submitHarmlessTurn(gameId, 2);
        assertEquals(4, ai.cardsWritten.size(), "a written card isn't written again");

        String context = ai.lastNarrateContext;
        assertTrue(context.contains("voice: clipped sentences Sample lines, for tone only: Move. / I've carried worse."), context);
        assertTrue(context.contains("wants: to get them home"), context);
        assertTrue(context.contains("secret, hidden from everyone: SECRET-LOSS"), context);
        assertTrue(context.contains("looks: tall"), "her look reaches the narrator: " + context);
        assertTrue(context.contains("bonds: Mirelle: trusts completely"), context);

        ask(gameId, "Who is Seline?");
        assertFalse(ai.lastPlayerView.contains("SECRET-LOSS"), "the helper can't spoil a secret");
        assertFalse(ai.lastPlayerView.contains("to get them home"), "nor what she wants");
    }

    @Test
    void peopleLeftBehindAreNotInTheNextPlacesScenes() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        cardsAlreadyWritten(gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 0);
        assertTrue(jdbc.queryForObject("SELECT in_scene FROM dt_character WHERE game_id = ? AND name = 'Seline'", Boolean.class, gameId));

        // Game 71: the avatar walks off alone, and the next scenes list nobody, as on a long journey.
        jdbc.update("INSERT INTO dt_location (game_id, name, type, level_min, level_max, description, has_teleport, created_at) VALUES (?, 'Veyrand', 'city', 1, 5, 'A city.', 0, NOW())", gameId);
        ExtractionResult walk = extractionWith("locationChange", "Veyrand");
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> walk;
        submit(gameId, "*I walk to Veyrand alone*", 1);
        assertFalse(jdbc.queryForObject("SELECT in_scene FROM dt_character WHERE game_id = ? AND name = 'Seline'", Boolean.class, gameId), "left behind");

        ExtractionResult stay = extractionWith("questUpdates", List.of());
        ai.extraction = () -> stay;
        // Even named by the player, she's three days away.
        submit(gameId, "*I wonder what Seline is doing*", 2);
        String context = ai.lastNarrateContext;
        int here = context.indexOf("## People in this scene");
        assertTrue(here < 0 || !context.substring(here, context.indexOf("## Registered characters who aren't here")).contains("- Seline"), context);
        assertTrue(context.contains("- Seline (") && context.contains("last known at"), context);

        // Game 71 again: the story slipped and kept her in the scene. Being listed present doesn't bring her three days' walk.
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        submit(gameId, "*I look around*", 3);
        assertNotEquals("Veyrand", jdbc.queryForObject("SELECT l.name FROM dt_character c JOIN dt_location l ON l.id = c.location_id WHERE c.game_id = ? AND c.name = 'Seline'", String.class, gameId));
        assertFalse(jdbc.queryForObject("SELECT in_scene FROM dt_character WHERE game_id = ? AND name = 'Seline'", Boolean.class, gameId));

        // If a scene does show her arriving, she's here from then on.
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of("Seline"));
        submit(gameId, "*I greet Seline at the gate*", 4);
        assertEquals("Veyrand", jdbc.queryForObject("SELECT l.name FROM dt_character c JOIN dt_location l ON l.id = c.location_id WHERE c.game_id = ? AND c.name = 'Seline'", String.class, gameId));
    }

    @Test
    void onlyPeopleInTheSceneGetFullCards() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        cardsAlreadyWritten(gameId);
        jdbc.update("UPDATE dt_character SET scene_ally = 0, voice = 'a distinct voice' WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "frightened of him", "afraid", "The Blinker")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 0);
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 1);

        String context = ai.lastNarrateContext;
        int here = context.indexOf("## People in this scene");
        int away = context.indexOf("## Registered characters who aren't here");
        assertTrue(here >= 0 && away > here, context);
        String inScene = context.substring(here, away);
        assertTrue(inScene.contains("- Seline") && inScene.contains("right now: frightened of him") && inScene.contains("calls the avatar: The Blinker"), inScene);
        assertTrue(context.substring(away).contains("- Mirelle"), context);
        assertEquals("afraid", jdbc.queryForObject("SELECT mood_tag FROM dt_character WHERE game_id = ? AND name = 'Seline'", String.class, gameId));

        // Naming someone away brings their card in.
        ai.lastNarrateContext = "";
        submit(gameId, "Mirelle, are you there?", 2);
        assertTrue(ai.lastNarrateContext.indexOf("- Mirelle") < ai.lastNarrateContext.indexOf("## Registered characters who aren't here"), ai.lastNarrateContext);
    }

    @Test
    void someoneSeenInEnoughScenesBecomesRecurring() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET card_tier = 'background', card_written = 1, scene_count = 3 WHERE game_id = ? AND name = 'Rin'", gameId);
        ai.people = new PeopleUpdates(List.of("Rin"), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 0);
        assertEquals("recurring", jdbc.queryForObject("SELECT card_tier FROM dt_character WHERE game_id = ? AND name = 'Rin'", String.class, gameId));
    }

    @Test
    void majorCharactersAwayDoSmallThingsOffScreen() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0, in_scene = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        ai.plan = new StoryPlanResult(List.of(), "", List.of(new OffscreenAction("Seline", "asked around about the stranger"), new OffscreenAction("Nobody", "ignored")));
        submitHarmlessTurn(gameId, 0);
        ai.plan = null;
        assertEquals("asked around about the stranger", jdbc.queryForObject("SELECT offscreen_note FROM dt_character WHERE game_id = ? AND name = 'Seline'", String.class, gameId));

        submitHarmlessTurn(gameId, 1);
        assertTrue(ai.lastNarrateContext.contains("since the avatar last saw them: asked around about the stranger"), ai.lastNarrateContext);

        // Once they're back, it's been dealt with.
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 2);
        assertNull(jdbc.queryForObject("SELECT offscreen_note FROM dt_character WHERE game_id = ? AND name = 'Seline'", String.class, gameId));
    }

    // ----- Traveling with the avatar -----

    private PeopleUpdates joining(String... names) {
        return new PeopleUpdates(List.of(), List.of(), List.of(), List.of(names), List.of(), List.of(), false);
    }

    @Test
    void aTravelerJoinsEasilyFightsAlongAndCanLeave() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0, card_tier = 'background', card_written = 1 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        ai.people = joining("Rin");
        submitHarmlessTurn(gameId, 0);
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);

        assertEquals(1, jdbc.queryForObject("SELECT is_traveling + 0 FROM dt_character WHERE game_id = ? AND name = 'Rin'", Integer.class, gameId));
        assertEquals("recurring", jdbc.queryForObject("SELECT card_tier FROM dt_character WHERE game_id = ? AND name = 'Rin'", String.class, gameId), "traveling earns a fuller card");

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 1);
        assertTrue(calcOf(gameId, 2).contains("Ally Rin"), calcOf(gameId, 2));
        assertFalse(calcOf(gameId, 2).contains("Ally Seline"), calcOf(gameId, 2));

        ai.intent = () -> new IntentResult(List.of());
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of("Rin"), List.of(), false);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        submitHarmlessTurn(gameId, 2);
        assertEquals(0, jdbc.queryForObject("SELECT is_traveling + 0 FROM dt_character WHERE game_id = ? AND name = 'Rin'", Integer.class, gameId));
    }

    @Test
    void travelersCountTowardThePartyLimitOfFour() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        NpcSpec extra = new NpcSpec("Odo", "male", 40, false, "broad", "", "", "calm", "indifferent", "guard", 3, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "");
        ai.extraction = () -> extraction(0, "", 0, "", List.of(), List.of(extra));
        ai.people = joining("Seline", "Mirelle", "Rin", "Aelith");
        turnKeepingExtraction(gameId, 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        ai.people = joining("Odo");
        turnKeepingExtraction(gameId, 1);
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND is_traveling = 1", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT is_traveling + 0 FROM dt_character WHERE game_id = ? AND name = 'Odo'", Integer.class, gameId));
    }

    @Test
    void becomingACompanionEarnsAFullCardAndATravelerNeedsNoNewPlace() throws Exception {
        long gameId = createGameWith("devour", "female", "katana");
        NpcSpec bren = new NpcSpec("Bren", "male", 24, false, "gangly", "", "", "cheerful", "indifferent", "adventurer", 3, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "");
        cardsAlreadyWritten(gameId);
        ai.extraction = () -> extraction(0, "", 0, "", List.of(), List.of(bren));
        ai.people = joining("Bren");
        // The orcs are kept from acting, so only what this test is about can hurt anyone.
        jdbc.update("UPDATE dt_encounter_enemy SET statuses = 'stun:30' WHERE game_id = ?", gameId);
        turnKeepingExtraction(gameId, 0);
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        jdbc.update("UPDATE dt_character SET voice = 'exaggerates everything', card_written = 1 WHERE game_id = ? AND name = 'Bren'", gameId);

        // Not yet: real loyalty still has to be earned.
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(), "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false,
                List.of(), List.of(), List.of("Bren"), List.of(), List.of(), List.of());
        turnKeepingExtraction(gameId, 1);
        assertEquals(0, jdbc.queryForObject("SELECT is_companion + 0 FROM dt_character WHERE game_id = ? AND name = 'Bren'", Integer.class, gameId));

        jdbc.update("UPDATE dt_relationship SET friendship = 50 WHERE npc_id = (SELECT id FROM dt_character WHERE game_id = ? AND name = 'Bren')", gameId);
        ai.cardsWritten.clear();
        turnKeepingExtraction(gameId, 2);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        assertEquals(1, jdbc.queryForObject("SELECT is_companion + 0 FROM dt_character WHERE game_id = ? AND name = 'Bren'", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT is_traveling + 0 FROM dt_character WHERE game_id = ? AND name = 'Bren'", Integer.class, gameId));
        assertEquals("major", jdbc.queryForObject("SELECT card_tier FROM dt_character WHERE game_id = ? AND name = 'Bren'", String.class, gameId));
        assertTrue(ai.cardsWritten.contains("Bren:major"), ai.cardsWritten.toString());
    }

    // ----- Titles -----

    private PeopleUpdates heard(TitleHeard... titles) {
        return new PeopleUpdates(List.of(), List.of(), List.of(titles), List.of(), List.of(), List.of(), false);
    }

    @Test
    void aTitleRegistersOnlyWhenHeardAndOnlyOnce() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        assertEquals(0, getData("/state/titles?gameId=" + gameId).size(), "no list exists in advance");

        ai.people = heard(new TitleHeard("The Blinking Man", "Seline", false), new TitleHeard("Kai", "Rin", false), new TitleHeard(" ", "Rin", false));
        submitHarmlessTurn(gameId, 0);
        JsonNode titles = getData("/state/titles?gameId=" + gameId);
        assertEquals(1, titles.size(), "his real name and a blank aren't titles: " + titles);
        assertEquals("The Blinking Man", titles.get(0).get("name").asString());
        assertEquals("Seline", titles.get(0).get("firstHeardFrom").asString());
        assertEquals("Ashfen Marsh", titles.get(0).get("place").asString());
        assertEquals(1, titles.get(0).get("turnNumber").asInt());
        assertEquals(1, titles.get(0).get("gameDay").asInt());

        ai.people = heard(new TitleHeard("the blinking man", "Rin", false), new TitleHeard("The Hell Demon", "a bandit", true));
        submitHarmlessTurn(gameId, 1);
        titles = getData("/state/titles?gameId=" + gameId);
        assertEquals(2, titles.size(), "a name already heard isn't added again");
        assertEquals("Seline", titles.get(0).get("firstHeardFrom").asString());

        ai.people = heard();
        submitHarmlessTurn(gameId, 2);
        assertTrue(ai.lastNarrateContext.contains("Names people have called them, as heard so far: The Blinking Man, The Hell Demon"), ai.lastNarrateContext);
        ask(gameId, "What do they call me?");
        assertTrue(ai.lastPlayerView.contains("The Hell Demon"), "the player has heard these");
    }

    @Test
    void titlesSurviveSaveAndLoad() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.people = heard(new TitleHeard("The Blinking Man", "Seline", false));
        submitHarmlessTurn(gameId, 0);
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        ai.people = heard(new TitleHeard("Later Name", "Rin", false));
        submitHarmlessTurn(gameId, 1);
        assertEquals(2, getData("/state/titles?gameId=" + gameId).size());
        postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        JsonNode titles = getData("/state/titles?gameId=" + gameId);
        assertEquals(1, titles.size());
        assertEquals("The Blinking Man", titles.get(0).get("name").asString());
    }

    // ----- Orders to allies -----

    private IntentAction order(String target, String kind) {
        return new IntentAction("order_allies", "", target, "", false, false, "", "normal", "STR", 0, "decent", false, "foot", kind, "safe", false, false, 0);
    }

    @Test
    void anOrderIsAWordOnlyActionThatAlliesCanObeyOrRefuse() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(order("", "hold_back")));
        // Seline, Mirelle and Rin obey, and Aelith refuses.
        dice.rolls.addAll(List.of(1, 1, 1, 100));
        assertEquals("RESOLVED", submitRaw(gameId, "Fall back!", 0).get("status").asString());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Order to Seline (hold back)") && calc.contains("rolled 100, needed") && calc.contains("→ refuses"), calc);
        assertTrue(resultsOf(gameId, 1).contains("Aelith refuses"), resultsOf(gameId, 1));

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 1);
        calc = calcOf(gameId, 2);
        assertFalse(calc.contains("Ally Seline"), "she fell back: " + calc);
        assertTrue(calc.contains("Ally Aelith"), "she refused: " + calc);

        // One order can bring one person back.
        ai.intent = () -> new IntentResult(List.of(order("Seline", "attack")));
        dice.rolls.add(1);
        submitRaw(gameId, "Seline, get back in there!", 2);
        assertEquals(1, calcOf(gameId, 3).split("Order to", -1).length - 1, calcOf(gameId, 3));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 3);
        assertTrue(calcOf(gameId, 4).contains("Ally Seline"), calcOf(gameId, 4));
    }

    @Test
    void obedienceDependsOnTheBondTheSituationAndTheMood() {
        int stranger = com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "calm", true, 0);
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(60, false, false, 100, "calm", true, 0) > stranger, "a bond helps");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, true, false, 100, "calm", true, 0) > stranger, "so does being a companion");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 20, "calm", true, 0) > stranger, "falling back is easy when badly hurt");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 20, "calm", false, 0) < com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "calm", false, 0), "charging isn't");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "afraid", true, 0) > com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "afraid", false, 0), "fear helps one order and hurts the other");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "proud", true, 0) < stranger, "pride resists");
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(0, false, false, 100, "calm", true, 3) > stranger, "so does having seen what he can do");
        assertEquals(95, com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(100, true, false, 10, "grateful", true, 5), "never certain");
        assertEquals(5, com.cerouno.mythrift.games.ng.engine.RulesHelper.obedienceChance(-100, false, false, 100, "proud", true, 0), "never impossible");
    }

    @Test
    void timeStopLeftIsCheckedAgainstTheRealFreeze() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        // Use up the Katana's first strike, which doesn't spend the freeze.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);

        // 60 MP pays for stopping time and one blow, so the second doesn't happen.
        jdbc.update("UPDATE dt_character SET mp = 60 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1"),
                ifThen("time_stop_left", "attack", "", "High Orc 2")));
        submit(gameId, "*I stop time and cut the orc. If I still have time, I cut the next*", 1);
        String calc = calcOf(gameId, 2);
        assertTrue(calc.contains("time is stopped"), calc);
        assertTrue(calc.contains("Skipped: attack High Orc 2 (time is no longer stopped)"), calc);
    }

    @Test
    void aConditionOnlyTheStoryCanShowStopsThePlanThere() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1"), ifThen("unknown", "attack", "", "High Orc 2"), action("attack", "", "High Orc 3")));
        assertEquals("RESOLVED", submit(gameId, "*I cut the orc. If the others look scared, I go on*", 0).get("status").asString());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Stopped before: attack High Orc 2"), calc);
        assertFalse(calc.contains("Katana attack → High Orc 3"), "nothing after it runs: " + calc);
    }

    @Test
    void aFollowUpAttackWithNoEnemiesLeftIsSkippedAndAWholeFightStillRuns() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1"), ifThen("target_died", "attack", "", "High Orc 2")));
        submit(gameId, "*I cut the orc. If it dies, the next*", 0);
        assertTrue(calcOf(gameId, 1).contains("no enemies are left"), calcOf(gameId, 1));

        // A plain whole-fight attack is unchanged: it keeps swinging with no condition involved.
        long second = createGameWith("devour", "male", "katana");
        IntentAction whole = new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "decent", true, "foot", "short", "safe", false, false, 0);
        ai.intent = () -> new IntentResult(List.of(whole));
        submit(second, "*I fight until they're all dead*", 0);
        String calc = calcOf(second, 1);
        assertTrue(calc.indexOf("Katana attack") != calc.lastIndexOf("Katana attack"), calc);
    }

    @Test
    void drawingTheSoulWeaponNeverBlocksATurn() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        // The player's own words: stop time, draw the katana, cut the orc.
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), itemAction("equip", "Katana", ""), action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "*I activate time stop, draw my katana and slice the nearest orc*", 0);
        assertEquals("RESOLVED", result.get("status").asString(), result.toString());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Time Stop costs 40 MP") && calc.contains("Katana attack"), calc);

        // Sheathing it is free too, even mid-fight.
        ai.intent = () -> new IntentResult(List.of(itemAction("unequip", "my katana", "")));
        assertEquals("RESOLVED", submit(gameId, "*I sheathe my katana*", 1).get("status").asString());
    }

    @Test
    void namingTheSoulWeaponAsAnItemOrPowerStrikesWithIt() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 50000, max_hp = 50000 WHERE game_id = ?", gameId);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(itemAction("use_item", "Katana", "High Orc 1")));
        assertEquals("RESOLVED", submit(gameId, "*I use my katana on the orc*", 0).get("status").asString());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Katana attack → High Orc 1"), calc);

        ai.intent = () -> new IntentResult(List.of(action("use_power", "Katana", "High Orc 1")));
        assertEquals("RESOLVED", submit(gameId, "*I use my katana on the orc*", 1).get("status").asString());
        calc = calcOf(gameId, 2);
        assertTrue(calc.contains("Katana attack → High Orc 1"), calc);

        // Named alongside a real attack, it's still one strike.
        ai.intent = () -> new IntentResult(List.of(itemAction("use_item", "Katana", "High Orc 1"), action("attack", "", "High Orc 1")));
        submit(gameId, "*I use my katana and cut the orc*", 2);
        calc = calcOf(gameId, 3);
        assertEquals(calc.indexOf("Katana attack"), calc.lastIndexOf("Katana attack"), calc);
    }

    @Test
    void onlyTheAvatarsOwnSoulWeaponGetsAPass() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(itemAction("equip", "Greatsword", "")));
        assertTrue(submit(gameId, "*I draw a greatsword*", 0).get("blockedReason").asString().contains("you don't have one"));
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Fireball", "")));
        assertTrue(submit(gameId, "*I cast Fireball*", 0).get("blockedReason").asString().contains("never learned"));
    }

    @Test
    void thePartyRemembersSeeingTheAvatarFallFromTheRift() throws Exception {
        long gameId = createGame("time_stop", "male");
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM dt_npc_knowledge WHERE game_id = ?", Integer.class, gameId));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(DISTINCT fact_id) FROM dt_npc_knowledge WHERE game_id = ?", Integer.class, gameId), "one event, shared");

        submitHarmlessTurn(gameId);
        assertTrue(ai.lastNarrateContext.contains("knows: They saw a stranger fall out of a tear of light"), ai.lastNarrateContext);
    }

    @Test
    void whatAnNpcWitnessesIsRememberedOnceAndReachesTheNarrator() throws Exception {
        long gameId = createGame("time_stop", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ExtractionResult empty = emptyExtraction(0, "", 0, "");
        ai.extraction = () -> new ExtractionResult(empty.relationshipChanges(), empty.npcRelationshipChanges(),
                List.of(new NpcLearns("Seline", "Seline saw Kai vanish and reappear in an instant, and can't explain it"),
                        new NpcLearns("Seline", "seline saw kai vanish and reappear in an instant, and can't explain it"),
                        new NpcLearns("Nobody", "ignored")),
                empty.itemsGained(), empty.itemsLost(), 0, "", 0, "", 0, List.of(), "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        submit(gameId, "*I stand still*", 0);
        submit(gameId, "*I stand still*", 1);

        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM dt_npc_knowledge k JOIN dt_story_fact f ON f.id = k.fact_id
                WHERE k.game_id = ? AND f.fact LIKE 'Seline saw%'""", Integer.class, gameId));
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        submit(gameId, "*I stand still*", 2);
        assertTrue(ai.lastNarrateContext.contains("Seline saw Kai vanish"), ai.lastNarrateContext);
    }

    @Test
    void theNarratorSeesTastesAndHowTimeStopLooksFromOutside() throws Exception {
        long gameId = createGame("time_stop", "male");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        submit(gameId, "*I stop time*", 0);

        assertTrue(ai.lastNarrateContext.contains("likes: swords; dislikes: cowardice; no skills; attitude to romance: "), ai.lastNarrateContext);
        String results = jdbc.queryForObject("SELECT engine_result FROM dt_turn WHERE game_id = ? AND turn_number = 1", String.class, gameId);
        assertTrue(results.contains("No one else experiences it or knows that time stopped"), results);
        assertTrue(results.contains("never by explaining what it looks like to them"), results);
        assertTrue(results.contains("Time starts again here"), results);
    }

    @Test
    void timeStopIsOnlyLimitedByMpAndMakesActionsAutomatic() throws Exception {
        long gameId = createGame("time_stop", "male");
        // A roll of 100 would miss, but a blow during Time Stop can't fail.
        dice.rolls.add(100);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "I stop time and hit the orc", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(40, result.get("state").get("mp").asInt());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("automatic success"), calc);

        // With too little MP left, the only thing stopping it is MP.
        jdbc.update("UPDATE dt_character SET mp = 30 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        assertTrue(submit(gameId, "Again", 1).get("blockedReason").asString().contains("costs 40 MP and you have 30 MP"));

        // With enough MP it works again and again on the same day.
        jdbc.update("UPDATE dt_character SET mp = 120 WHERE game_id = ? AND is_player = 1", gameId);
        assertEquals("RESOLVED", submit(gameId, "Again", 1).get("status").asString());
        assertEquals("RESOLVED", submit(gameId, "Again", 2).get("status").asString());
        assertEquals("RESOLVED", submit(gameId, "Again", 3).get("status").asString());
        assertEquals(0, statusOf(gameId).get("mp").asInt());
    }

    @Test
    void failedRollGoesToCalculationNotTheScene() throws Exception {
        long gameId = createGame("devour", "male");
        // Hit roll 100 misses; severity roll 1 is a minor failure, so no counterattack.
        dice.rolls.add(100);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "I punch the orc", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(1, result.get("turnNumber").asInt());
        assertTrue(result.get("narration").asString().contains("minor failure"));

        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("rolled 100"), calc);

        JsonNode history = getData("/turns/history?gameId=" + gameId);
        assertEquals(2, history.size());
        assertEquals(1, history.get(0).get("turnNumber").asInt());
        assertEquals("*I punch the orc*", history.get(0).get("playerInput").asString(), "history keeps what the player typed");
    }

    @Test
    void aimingAtAWeakPointNoLongerGivesACritOrAPenalty() throws Exception {
        long gameId = createGame("devour", "male");
        // It hits, and the crit roll of 50 fails.
        dice.rolls.addAll(List.of(10, 50));
        ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc 1", "neck", true, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0)));
        submit(gameId, "I go for the neck", 0);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("no crit"), calc);
        assertFalse(calc.contains("Crit damage"), calc);
        assertTrue(calc.contains("needed 57 or less"), "no penalty for aiming, only the 9-level gap: " + calc);
        assertTrue(resultsOf(gameId, 1).contains("The avatar aimed for the neck, but this blow doesn't land there"), resultsOf(gameId, 1));
    }

    @Test
    void aCritAlwaysLandsOnAWeakPointAndPrefersTheOneAimedFor() throws Exception {
        long gameId = createGame("devour", "male");
        // It hits, and the crit roll of 1 succeeds.
        dice.rolls.addAll(List.of(10, 1));
        // The neck: an eye is now taken like a limb, which has its own test.
        ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc 1", "neck", true, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0)));
        submit(gameId, "*I stab at the neck*", 0);
        assertTrue(calcOf(gameId, 1).contains("Lands on a weak point: the neck"), calcOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("a perfect blow that lands on the neck"), resultsOf(gameId, 1));

        // Without aiming, it still lands on one of the orc's weak points.
        long second = createGame("devour", "male");
        dice.rolls.addAll(List.of(10, 1));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(second, "*I swing*", 0);
        assertTrue(calcOf(second, 1).matches("(?s).*Lands on a weak point: the (neck|eyes).*"), calcOf(second, 1));
    }

    @Test
    void aBossWeakPointStaysUnnamedUntilDiscovered() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_monster SET rank_code = 'boss' WHERE game_id = ?", gameId);
        dice.rolls.addAll(List.of(10, 1));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I swing*", 0);
        assertTrue(calcOf(gameId, 1).contains("Lands on a weak point: a vital spot"), calcOf(gameId, 1));
    }

    // ----- Action and talk -----

    @Test
    void wordsAloneCannotAttackOrCast() throws Exception {
        long gameId = createGame("devour", "male");
        JsonNode before = statusOf(gameId);
        // Even if the AI misreads the words as deeds, nothing happens: no block, no cost, no roll.
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Fireball", "High Orc 1"), action("attack", "", "High Orc 1")));
        JsonNode result = submitRaw(gameId, "I cast Fireball and cut you down!", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals("<speech>I cast Fireball and cut you down!</speech>", ai.lastNarrateInput);
        String calc = calcOf(gameId, 1);
        assertFalse(calc.contains("Fireball") || calc.contains("Attack →"), "the avatar did nothing: " + calc);
        assertTrue(calc.contains("The fight goes on"), "but the fight doesn't wait for them: " + calc);
    }

    @Test
    void wordsAloneCanStillPersuade() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("persuade", "", "Seline")));
        submitRaw(gameId, "Please, trust me.", 0);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Persuade Seline"), calc);
    }

    @Test
    void actionsInAsterisksWorkAndTheAiSeesBothParts() throws Exception {
        long gameId = createGame("devour", "male");
        dice.rolls.addAll(List.of(100, 1));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submitRaw(gameId, "Die! **swing at the orc**", 0);
        assertEquals("<speech>Die!</speech>\n<action>swing at the orc</action>", ai.lastIntentInput);
        assertEquals(ai.lastIntentInput, ai.lastNarrateInput);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("rolled 100"), calc);
        assertEquals("Die! **swing at the orc**", getData("/turns/history?gameId=" + gameId).get(0).get("playerInput").asString());
    }

    @Test
    void bareAsterisksAreNotAnInput() throws Exception {
        long gameId = createGame("devour", "male");
        postJson("/turns/submit", """
                {"body":{"gameId":%d,"input":"** *","expectedTurnNumber":0}}""".formatted(gameId)).andExpect(status().isBadRequest());
    }

    // ----- Money and owned items -----

    private static IntentAction sell(String item, int quantity, boolean buyer) {
        return new IntentAction("sell", "", "", "", false, false, item, "", "", 0, "", false, "", "", "", false, buyer, quantity);
    }

    private static IntentAction harvest(String item, int quantity) {
        return new IntentAction("harvest", "", "", "", false, false, item, "", "", 0, "", false, "", "", "", false, false, quantity);
    }

    private static ExtractionResult gains(List<ItemSpec> items, List<NameQuantity> lost, long money, String source) {
        return new ExtractionResult(List.of(), List.of(), List.of(), items, lost, money, source, 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    private static IntentAction claim(String item, int quantity, boolean contested) {
        return new IntentAction("claim", "", "Seline", "", false, false, item, "", "", 0, "decent", false, "", "", "", false, contested, quantity);
    }

    /** Ends the fight with n unclaimed High Orc corpses at Ashfen Marsh, still at turn 0. */
    private long gameWithUnclaimedCorpses(int n) throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_encounter_enemy e SET hp = 0, corpse_location_id = (SELECT location_id FROM dt_character WHERE game_id = ? AND is_player = 1) WHERE game_id = ? ORDER BY id LIMIT " + n, gameId, gameId);
        return gameId;
    }

    /** Leaves the game at turn 1, with 1 corpse the avatar has claimed and owns at Ashfen Marsh. */
    private long gameWithOneCorpse() throws Exception {
        long gameId = gameWithUnclaimedCorpses(1);
        JsonNode claimed = submitAction(gameId, claim("High Orc Corpse", 1, false), 0);
        assertEquals("RESOLVED", claimed.get("status").asString(), claimed.toString());
        return gameId;
    }

    private void moveToAshford(long gameId) {
        jdbc.update("INSERT INTO dt_location (game_id, name, type, level_min, level_max, description, has_teleport, created_at) VALUES (?, 'Ashford', 'city', 1, 5, 'A city.', 0, NOW())", gameId);
        jdbc.update("UPDATE dt_character SET location_id = (SELECT id FROM dt_location WHERE game_id = ? AND name = 'Ashford') WHERE game_id = ? AND is_player = 1", gameId, gameId);
    }

    private JsonNode inventoryEntry(long gameId, String name) throws Exception {
        for (JsonNode entry : getData("/state/inventory?gameId=" + gameId)) {
            if (entry.get("name").asString().equals(name)) return entry;
        }
        return null;
    }

    private JsonNode submitAction(long gameId, IntentAction action, int turn) throws Exception {
        ai.intent = () -> new IntentResult(List.of(action));
        return submit(gameId, "I do it", turn);
    }

    @Test
    void aKillLeavesAnUnclaimedCorpseThatNobodyOwns() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(10);
        JsonNode state = submitAttack(gameId, 0).get("state");
        JsonNode unclaimed = state.get("unclaimedCorpsesHere");
        assertEquals(1, unclaimed.size());
        assertEquals("High Orc Corpse", unclaimed.get(0).get("name").asString());
        assertEquals(1, unclaimed.get(0).get("quantity").asInt());
        assertEquals(400, unclaimed.get(0).get("sellValueCp").asInt());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"), "not yours yet");

        // Not during the fight; two orcs are still standing.
        assertTrue(submitAction(gameId, claim("High Orc Corpse", 1, false), 1).get("blockedReason").asString().contains("during a fight"));
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);

        // The narrator knows it's there and unowned.
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I look at the body", 1);
        assertTrue(ai.lastNarrateContext.contains("Unclaimed corpses here, owned by no one: High Orc Corpse ×1"), ai.lastNarrateContext);
    }

    @Test
    void anUnclaimedCorpseCannotBeSoldOrGiven() throws Exception {
        // Harvesting one claims it instead: see cuttingTheTusksFromAnUnclaimedCorpseClaimsItFirst.
        long gameId = gameWithUnclaimedCorpses(1);
        assertTrue(submitAction(gameId, sell("High Orc Corpse", 1, true), 0).get("blockedReason").asString().contains("until you claim it"));
        assertTrue(submitAction(gameId, give("High Orc Corpse", "Seline", 1, true), 0).get("blockedReason").asString().contains("until you claim it"));
    }

    @Test
    void claimingWithNoOneToObjectNeedsNoRoll() throws Exception {
        long gameId = gameWithUnclaimedCorpses(3);
        dice.rolls.add(100);
        JsonNode state = submitAction(gameId, claim("orc corpse", 2, false), 0).get("state");
        assertEquals(1, state.get("unclaimedCorpsesHere").get(0).get("quantity").asInt());
        assertEquals(2, inventoryEntry(gameId, "High Orc Corpse").get("quantity").asInt());
        assertFalse(calcOf(gameId, 1).contains("rolled"));
    }

    @Test
    void aContestedClaimCanBeRefusedAndLeavesItUnclaimed() throws Exception {
        long gameId = gameWithUnclaimedCorpses(1);
        // Roll 100 fails; severity 1 is minor.
        dice.rolls.addAll(List.of(100, 1));
        JsonNode state = submitAction(gameId, claim("High Orc Corpse", 1, true), 0).get("state");
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
        assertEquals(1, state.get("unclaimedCorpsesHere").size());

        // They can keep trying, and a good roll wins it.
        dice.rolls.add(10);
        submitAction(gameId, claim("High Orc Corpse", 1, true), 1);
        assertEquals(1, inventoryEntry(gameId, "High Orc Corpse").get("quantity").asInt());
    }

    @Test
    void anNpcCanTakeAnUnclaimedCorpseButNotAnOwnedOne() throws Exception {
        long gameId = gameWithUnclaimedCorpses(2);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new NpcCorpseClaim("Seline", "High Orc Corpse", 5)));
        JsonNode state = submit(gameId, "We split the kills", 0).get("state");
        assertEquals(0, state.get("unclaimedCorpsesHere").size(), "she took both, since only 2 were there");
        assertEquals(2, jdbc.queryForObject("SELECT i.quantity FROM dt_inventory i JOIN dt_character c ON c.id = i.character_id WHERE i.game_id = ? AND c.name = 'Seline'", Integer.class, gameId));
        assertTrue(submitAction(gameId, claim("High Orc Corpse", 1, false), 1).get("blockedReason").asString().contains("no unclaimed corpse"));
    }

    @Test
    void unclaimedCorpsesAreLostWhenTheAvatarLeaves() throws Exception {
        long gameId = gameWithUnclaimedCorpses(1);
        jdbc.update("INSERT INTO dt_location (game_id, name, type, level_min, level_max, description, has_teleport, created_at) VALUES (?, 'Ashford', 'city', 1, 5, 'A city.', 0, NOW())", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "Ashford", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        JsonNode state = submit(gameId, "I walk to the city", 0).get("state");
        assertEquals("Ashford", state.get("locationName").asString());
        assertEquals(0, state.get("unclaimedCorpsesHere").size());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND corpse_location_id IS NOT NULL", Integer.class, gameId));
    }

    @Test
    void wordsAloneCannotClaim() throws Exception {
        long gameId = gameWithUnclaimedCorpses(1);
        ai.intent = () -> new IntentResult(List.of(claim("High Orc Corpse", 1, false)));
        submitRaw(gameId, "That corpse is mine", 0);
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
    }

    @Test
    void aClaimedCorpseIsYoursWhereItFell() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode corpse = inventoryEntry(gameId, "High Orc Corpse");
        assertNotNull(corpse);
        assertEquals("corpse", corpse.get("type").asString());
        assertEquals(1, corpse.get("quantity").asInt());
        assertEquals("Ashfen Marsh", corpse.get("storedAtLocationName").asString());
        // Level 10 elite: 10 × 20 × 2.
        assertEquals(400, corpse.get("sellValueCp").asInt());
    }

    private static IntentAction give(String item, String target, int quantity, boolean present) {
        return new IntentAction("give", "", target, "", false, false, item, "", "", 0, "", false, "", "", "", false, present, quantity);
    }

    private static IntentAction drop(String item, int quantity) {
        return new IntentAction("drop", "", "", "", false, false, item, "", "", 0, "", false, "", "", "", false, false, quantity);
    }

    @Test
    void aGivenCorpseMovesToTheReceiverAndCanNoLongerBeSold() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode result = submitAction(gameId, give("High Orc Corpse", "Seline", 1, true), 1);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(0, result.get("state").get("moneyCp").asInt());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));

        Integer theirs = jdbc.queryForObject("SELECT i.quantity FROM dt_inventory i JOIN dt_character c ON c.id = i.character_id WHERE i.game_id = ? AND c.name = 'Seline'", Integer.class, gameId);
        assertEquals(1, theirs);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_story_fact WHERE game_id = ? AND fact LIKE '%gave 1 × High Orc Corpse to Seline%'", Integer.class, gameId));

        // The loophole is closed: it can't be sold afterwards.
        assertTrue(submitAction(gameId, sell("High Orc Corpse", 1, true), 2).get("blockedReason").asString().contains("you don't own one"));

        // And the narrator knows who owns it now.
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I look at her", 2);
        assertTrue(ai.lastNarrateContext.contains("owns: High Orc Corpse ×1"), ai.lastNarrateContext);
    }

    @Test
    void givingPartOfAStackLeavesTheRest() throws Exception {
        long gameId = createGame("devour", "male");
        ItemSpec potion = new ItemSpec("Red Vial", "potion", "common", 100, 3, "loot", "", 0, "", false, 0, "", "minor", "hp");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> gains(List.of(potion), List.of(), 0, "");
        submit(gameId, "I find vials", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        submitAction(gameId, give("Red Vial", "Seline", 1, true), 1);
        assertEquals(2, inventoryEntry(gameId, "Red Vial").get("quantity").asInt());
    }

    @Test
    void givingNeedsOwnershipAPresentLivingReceiverAndTheRightPlace() throws Exception {
        long gameId = gameWithOneCorpse();
        assertTrue(submitAction(gameId, give("Crown", "Seline", 1, true), 1).get("blockedReason").asString().contains("you don't own one"));
        assertTrue(submitAction(gameId, give("High Orc Corpse", "Seline", 1, false), 1).get("blockedReason").asString().contains("they aren't here"));
        assertTrue(submitAction(gameId, give("High Orc Corpse", "", 1, true), 1).get("blockedReason").asString().contains("no one to give it to"));
        assertTrue(submitAction(gameId, give("High Orc Corpse", "Seline", 5, true), 1).get("blockedReason").asString().contains("only own 1"));

        jdbc.update("UPDATE dt_character SET status = 'dead' WHERE game_id = ? AND name = 'Seline'", gameId);
        assertTrue(submitAction(gameId, give("High Orc Corpse", "Seline", 1, true), 1).get("blockedReason").asString().contains("is dead"));

        moveToAshford(gameId);
        assertTrue(submitAction(gameId, give("High Orc Corpse", "Rin", 1, true), 1).get("blockedReason").asString().contains("it's at Ashfen Marsh"));
        assertEquals(1, inventoryEntry(gameId, "High Orc Corpse").get("quantity").asInt());
    }

    @Test
    void someoneNotYetRegisteredCanStillReceiveAGift() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode result = submitAction(gameId, give("High Orc Corpse", "a beggar", 1, true), 1);
        assertEquals("RESOLVED", result.get("status").asString());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
    }

    @Test
    void droppingGivesUpOwnershipEvenFromElsewhere() throws Exception {
        long gameId = gameWithOneCorpse();
        moveToAshford(gameId);
        assertEquals("RESOLVED", submitAction(gameId, drop("High Orc Corpse", 0), 1).get("status").asString());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
        assertTrue(submitAction(gameId, drop("High Orc Corpse", 0), 2).get("blockedReason").asString().contains("you don't own one"));
    }

    @Test
    void theSoulWeaponCannotBeGivenDroppedOrSold() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        assertTrue(submitAction(gameId, give("Katana", "Seline", 1, true), 0).get("blockedReason").asString().contains("bound to your soul"));
        assertTrue(submitAction(gameId, drop("my katana", 1), 0).get("blockedReason").asString().contains("bound to your soul"));
        assertTrue(submitAction(gameId, sell("Katana", 1, true), 0).get("blockedReason").asString().contains("bound to your soul"));
        assertEquals("katana", statusOf(gameId).get("weapon").get("weaponId").asString());
    }

    @Test
    void wordsAloneCannotGiveOrDrop() throws Exception {
        long gameId = gameWithOneCorpse();
        ai.intent = () -> new IntentResult(List.of(give("High Orc Corpse", "Seline", 1, true), drop("High Orc Corpse", 1)));
        submitRaw(gameId, "You can have this corpse", 1);
        assertEquals(1, inventoryEntry(gameId, "High Orc Corpse").get("quantity").asInt());
    }

    @Test
    void anAiReportOfLosingAGivenCorpseChangesNothingFurther() throws Exception {
        long gameId = gameWithOneCorpse();
        ai.extraction = () -> gains(List.of(), List.of(new NameQuantity("High Orc Corpse", 1)), 0, "");
        assertEquals("RESOLVED", submitAction(gameId, give("High Orc Corpse", "Seline", 1, true), 1).get("status").asString());
        assertEquals(1, jdbc.queryForObject("SELECT i.quantity FROM dt_inventory i JOIN dt_character c ON c.id = i.character_id WHERE i.game_id = ? AND c.name = 'Seline'", Integer.class, gameId));
    }

    @Test
    void theNarratorIsToldWhatOwnedThingsSellFor() throws Exception {
        long gameId = gameWithOneCorpse();
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I look around", 1);
        assertTrue(ai.lastNarrateContext.contains("High Orc Corpse ×1 (sells for 4 sp each) at Ashfen Marsh"), ai.lastNarrateContext);
    }

    @Test
    void youCanOnlySellWhatYouOwn() throws Exception {
        long gameId = createGame("devour", "male");
        JsonNode result = submitAction(gameId, sell("rock", 1, true), 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertTrue(result.get("blockedReason").asString().contains("you don't own one"));
        assertEquals(0, statusOf(gameId).get("moneyCp").asInt());
    }

    @Test
    void sellingAWholeCorpsePaysFullValueAndTheSceneIsToldTheAmount() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode result = submitAction(gameId, sell("High Orc Corpse", 1, true), 1);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(400, result.get("state").get("moneyCp").asInt());
        assertTrue(result.get("narration").asString().contains("receives exactly 4 sp"), result.get("narration").asString());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
        String calc = calcOf(gameId, 2);
        assertTrue(calc.contains("Sold 1 × High Orc Corpse for 4 sp"), calc);
    }

    @Test
    void sellingNeedsABuyerAndTheRightPlace() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode noBuyer = submitAction(gameId, sell("High Orc Corpse", 1, false), 1);
        assertEquals("RESOLVED", noBuyer.get("status").asString(), "looking for a buyer isn't an error");
        assertTrue(resultsOf(gameId, jdbc.queryForObject("SELECT turn_number FROM dt_game WHERE id = ?", Integer.class, gameId)).contains("looks for someone who'd buy"));

        // Somewhere else, the corpse is out of reach, though a buyer is there.
        moveToAshford(gameId);
        JsonNode elsewhere = submitAction(gameId, sell("High Orc Corpse", 1, true), 2);
        assertEquals("BLOCKED", elsewhere.get("status").asString());
        assertTrue(elsewhere.get("blockedReason").asString().contains("it's at Ashfen Marsh"), elsewhere.toString());
    }

    @Test
    void harvestingTurnsACorpseIntoPartsYouCanCarryAndSellAnywhere() throws Exception {
        long gameId = gameWithOneCorpse();
        // The player names a part, not the corpse; with one corpse here that's enough.
        JsonNode harvested = submitAction(gameId, harvest("tusks", 0), 1);
        assertEquals("RESOLVED", harvested.get("status").asString());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
        JsonNode parts = inventoryEntry(gameId, "High Orc Parts");
        assertTrue(parts.get("storedAtLocationName").isNull(), "parts are carried");
        // 70% of 400.
        assertEquals(280, parts.get("sellValueCp").asInt());

        moveToAshford(gameId);
        assertEquals(280, submitAction(gameId, sell("High Orc Parts", 0, true), 2).get("state").get("moneyCp").asInt());
        assertNull(inventoryEntry(gameId, "High Orc Parts"));
    }

    @Test
    void harvestingNeedsAnOwnedCorpseAndNoFight() throws Exception {
        long gameId = createGame("devour", "male");
        assertTrue(submitAction(gameId, harvest("High Orc Corpse", 1), 0).get("blockedReason").asString().contains("during a fight"));
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        assertTrue(submitAction(gameId, harvest("High Orc Corpse", 1), 0).get("blockedReason").asString().contains("don't own a corpse"));
    }

    @Test
    void theAiCannotInventSaleMoneyOrExtraCorpses() throws Exception {
        long gameId = gameWithOneCorpse();
        ItemSpec fake = new ItemSpec("High Orc Corpse", "corpse", "common", 999999, 5, "loot", "", 0, "", false, 0, "", "", "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> gains(List.of(fake), List.of(new NameQuantity("High Orc Corpse", 1)), 350, "sale");
        JsonNode state = submit(gameId, "I talk to the clerk", 1).get("state");
        assertEquals(0, state.get("moneyCp").asInt(), "sale money only comes from the sell action");
        assertEquals(1, inventoryEntry(gameId, "High Orc Corpse").get("quantity").asInt(), "the AI can't add or remove corpses");
    }

    @Test
    void madeGoodsSellForHalfAndAiPricesAreCapped() throws Exception {
        long gameId = createGame("devour", "male");
        ItemSpec rock = new ItemSpec("Shiny Rock", "other", "common", 999999, 1, "found", "", 0, "", false, 0, "", "", "");
        ItemSpec ear = new ItemSpec("Goblin Ear", "material", "common", 999999, 1, "loot", "", 0, "", false, 0, "", "", "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> gains(List.of(rock, ear), List.of(), 0, "");
        submit(gameId, "I look around", 0);
        // A common item is worth at most 50 sp, and sells for half.
        assertEquals(2500, inventoryEntry(gameId, "Shiny Rock").get("sellValueCp").asInt());
        // A material is worth at most 1 sp, and sells for all of it.
        assertEquals(100, inventoryEntry(gameId, "Goblin Ear").get("sellValueCp").asInt());

        // A later scene can't raise an item's price.
        ItemSpec dearer = new ItemSpec("Goblin Ear", "material", "rare", 999999, 1, "loot", "", 0, "", false, 0, "", "", "");
        ai.extraction = () -> gains(List.of(dearer), List.of(), 0, "");
        submit(gameId, "I look again", 1);
        assertEquals(100, inventoryEntry(gameId, "Goblin Ear").get("sellValueCp").asInt());
    }

    @Test
    void buyingAndResellingCannotEarnMoney() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET money_cp = 1000 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Lantern", "", "", 400, "", false, "", "", "", false, false, 0), 0);
        assertEquals(600, statusOf(gameId).get("moneyCp").asInt());
        assertEquals(800, submitAction(gameId, sell("Lantern", 1, true), 1).get("state").get("moneyCp").asInt());
    }

    @Test
    void wordsAloneCannotSell() throws Exception {
        long gameId = gameWithOneCorpse();
        ai.intent = () -> new IntentResult(List.of(sell("High Orc Corpse", 1, true)));
        assertEquals(0, submitRaw(gameId, "I sell you this corpse", 1).get("state").get("moneyCp").asInt());
    }

    @Test
    void ownedItemsAreOutOfReachForEverydayUseAndSurviveALoad() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode blocked = submitAction(gameId, new IntentAction("use_item", "", "", "", false, false, "High Orc Corpse", "", "", 0, "", false, "", "", "", false, false, 0), 1);
        assertEquals("BLOCKED", blocked.get("status").asString());

        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        submitAction(gameId, sell("High Orc Corpse", 1, true), 1);
        postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        assertEquals("Ashfen Marsh", inventoryEntry(gameId, "High Orc Corpse").get("storedAtLocationName").asString());
    }

    @Test
    void paymentsAlreadyAppliedAreListedForTheAi() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(50, "wage", 0, "");
        submit(gameId, "I work", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        submit(gameId, "I count my money", 1);
        assertTrue(ai.lastNarrateContext.contains("Money changes already applied"), ai.lastNarrateContext);
        assertTrue(ai.lastNarrateContext.contains("Turn 1: +50 cp (wage)"), ai.lastNarrateContext);
        assertEquals(50, statusOf(gameId).get("moneyCp").asInt());
    }

    // ----- AI usage -----

    @Autowired
    com.cerouno.mythrift.games.ng.engine.AiUsageTracker usageTracker;

    @Test
    void costsFollowTheListedPrices() {
        // Haiku: $0.10 and $0.50 per million. 10,000 in and 1,000 out is $0.0015.
        assertEquals(1_500, com.cerouno.mythrift.games.ng.engine.AiUsageTracker.costMicroUsd("claude-haiku-5-5", 10_000, 1_000, 0, 0));
        // Sonnet: $2 and $10 per million.
        assertEquals(30_000, com.cerouno.mythrift.games.ng.engine.AiUsageTracker.costMicroUsd("claude-sonnet-5-5", 10_000, 1_000, 0, 0));
        // Sonnet 5.5 cache reads are $0.10 per million (not 0.1 × input), and writes cost 1.25 × input.
        assertEquals(10_000 + 25_000, com.cerouno.mythrift.games.ng.engine.AiUsageTracker.costMicroUsd("claude-sonnet-5-5", 0, 0, 100_000, 10_000));
    }

    @Test
    void usageIsRecordedPerTurnAndRole() throws Exception {
        ai.usageTracker = usageTracker;
        try {
            long gameId = createGame("devour", "male");
            ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
            submit(gameId, "One", 0);
            submit(gameId, "Two", 1);
            JsonNode usage = getData("/state/aiUsage?gameId=" + gameId);
            assertEquals(2, usage.get("calls").asInt());
            assertEquals(0.003, usage.get("totalCostUsd").asDouble(), 0.000001);
            assertEquals(0.0015, usage.get("averageCostPerTurnUsd").asDouble(), 0.000001);
            assertEquals(20_000, usage.get("inputTokens").asLong());
            assertEquals("intent", usage.get("byRole").get(0).get("role").asString());
            assertEquals(2, usage.get("recentTurns").size());
            assertEquals(2, usage.get("recentTurns").get(0).get("turnNumber").asInt(), "newest first");
        } finally {
            ai.usageTracker = null;
        }
    }

    @Test
    void aFailedTurnStillShowsWhatItCostAndTheTurnIsNotSpent() throws Exception {
        ai.usageTracker = usageTracker;
        try {
            long gameId = createGame("devour", "male");
            ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
            ai.narrateFailure = new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
            postJson("/turns/submit", """
                    {"body":{"gameId":%d,"input":"*Hello*","expectedTurnNumber":0}}""".formatted(gameId)).andExpect(status().isServiceUnavailable());
            assertEquals(1, getData("/state/aiUsage?gameId=" + gameId).get("calls").asInt());
            assertEquals(0, jdbc.queryForObject("SELECT turn_number FROM dt_game WHERE id = ?", Integer.class, gameId));

            // A blocked turn made a real call too.
            ai.narrateFailure = null;
            ai.intent = () -> new IntentResult(List.of(action("use_power", "Fireball", "")));
            assertEquals("BLOCKED", submit(gameId, "Fire", 0).get("status").asString());
            assertEquals(2, getData("/state/aiUsage?gameId=" + gameId).get("calls").asInt());
        } finally {
            ai.usageTracker = null;
        }
    }

    @Test
    void loadingASaveKeepsUsageAndDeletingAGameKeepsItsRows() throws Exception {
        ai.usageTracker = usageTracker;
        try {
            long gameId = createGame("devour", "male");
            postJson("/games/saveSlot", """
                    {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
            ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
            submit(gameId, "One", 0);
            postJson("/games/loadSlot", """
                    {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
            assertEquals(1, getData("/state/aiUsage?gameId=" + gameId).get("calls").asInt(), "money spent stays spent");

            long before = jdbc.queryForObject("SELECT COUNT(*) FROM dt_ai_usage WHERE game_id IS NULL", Long.class);
            postJson("/games/delete", """
                    {"body":{"gameId":%d}}""".formatted(gameId)).andExpect(status().isOk());
            assertEquals(before + 1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_ai_usage WHERE game_id IS NULL", Long.class));
        } finally {
            ai.usageTracker = null;
        }
    }

    // ----- Games saved by older versions -----

    @Test
    void itemsSavedBeforeFoodExistedStillLoadAndWork() throws Exception {
        long gameId = quietGame();
        ItemSpec trinket = new ItemSpec("Old Trinket", "other", "common", 100, 2, "loot", "From long ago.", 0, "", false, 0, "", "", "");
        ai.extraction = () -> gains(List.of(trinket), List.of(), 0, "");
        submit(gameId, "I find it", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        // Exactly what an older version saved: no foodHours at all.
        jdbc.update("UPDATE dt_item SET definition = ? WHERE game_id = ? AND name = 'Old Trinket'",
                "{\"weaponBase\":0,\"weaponStyle\":\"\",\"twoHanded\":false,\"armorBase\":0,\"equipSlot\":\"\",\"maxDurability\":0,\"hpRestore\":0,\"mpRestore\":0,\"fullRestore\":false,\"statBonuses\":null,\"description\":\"From long ago.\"}", gameId);

        assertEquals("From long ago.", inventoryEntry(gameId, "Old Trinket").get("description").asString());
        assertTrue(submitAction(gameId, eat("Old Trinket", "snack", false), 1).get("blockedReason").asString().contains("can't eat"));

        // An older purchase has no type or definition, but plainly is food.
        jdbc.update("UPDATE dt_item SET name = 'Stale Bread' WHERE game_id = ? AND name = 'Old Trinket'", gameId);
        assertEquals("RESOLVED", submitAction(gameId, eat("Stale Bread", "snack", false), 1).get("status").asString());
        assertEquals(1, inventoryEntry(gameId, "Stale Bread").get("quantity").asInt());

        setNeeds(gameId, 0, 0);
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 2880, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        assertEquals("RESOLVED", submitRaw(gameId, "/skip until arrived", 2).get("status").asString());
    }

    @Test
    void anUnexpectedErrorShowsThePlayerNoTechnicalDetail() throws Exception {
        long gameId = quietGame();
        ItemSpec trinket = new ItemSpec("Broken Trinket", "other", "common", 100, 1, "loot", "", 0, "", false, 0, "", "", "");
        ai.extraction = () -> gains(List.of(trinket), List.of(), 0, "");
        submit(gameId, "I find it", 0);
        jdbc.update("UPDATE dt_item SET definition = 'not json' WHERE game_id = ? AND name = 'Broken Trinket'", gameId);
        ResultActions result = mvc.perform(get("/state/inventory?gameId=" + gameId));
        assertEquals("Something went wrong on our side. Your game is safe, so please try again.", detail(result));
    }

    // ----- Hunger and tiredness -----

    private static IntentAction eat(String food, String size, boolean served) {
        return new IntentAction("eat", "", "", "", false, false, food, "", "", 0, "", false, "", size, "", false, served, 0);
    }

    /** Sets how long ago the avatar slept and how long past being full they are, at the current clock. */
    private void setNeeds(long gameId, int hoursAwake, int hoursPastFull) {
        jdbc.update("UPDATE dt_character c JOIN dt_game g ON g.id = c.game_id SET c.awake_since_minute = (g.game_day - 1) * 1440 + g.game_minute - ?, c.fed_until_minute = (g.game_day - 1) * 1440 + g.game_minute - ? WHERE c.game_id = ? AND c.is_player = 1",
                hoursAwake * 60, hoursPastFull * 60, gameId);
    }

    private long quietGame() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        return gameId;
    }

    @Test
    void aNewCharacterIsFineWithTimeLeft() throws Exception {
        JsonNode needs = statusOf(quietGame()).get("needs");
        assertEquals("Fine", needs.get("hunger").asString());
        assertEquals("Fine", needs.get("tiredness").asString());
        assertEquals(24, needs.get("hoursUntilHungry").asInt());
        assertEquals(0, needs.get("effects").size());
    }

    @Test
    void theStagesOfHungerAndTirednessHaveTheirEffects() throws Exception {
        long gameId = quietGame();
        int baseStamina = statusOf(gameId).get("maxStamina").asInt();
        double baseAccuracy = statusOf(gameId).get("combat").get("accuracyPercent").asDouble();

        setNeeds(gameId, 24, -1);
        JsonNode tired = statusOf(gameId);
        assertEquals("Tired", tired.get("needs").get("tiredness").asString());
        assertEquals(Math.round(baseStamina * 0.8), tired.get("maxStamina").asInt());

        setNeeds(gameId, 48, -1);
        JsonNode exhausted = statusOf(gameId);
        assertEquals("Exhausted", exhausted.get("needs").get("tiredness").asString());
        assertEquals(Math.round(baseStamina * 0.5), exhausted.get("maxStamina").asInt());
        assertEquals(baseAccuracy - 15, exhausted.get("combat").get("accuracyPercent").asDouble(), 0.01);

        setNeeds(gameId, 0, 0);
        assertEquals("Hungry", statusOf(gameId).get("needs").get("hunger").asString());
        setNeeds(gameId, 0, 24);
        JsonNode veryHungry = statusOf(gameId);
        assertEquals("Very hungry", veryHungry.get("needs").get("hunger").asString());
        assertEquals(Math.round(baseStamina * 0.8), veryHungry.get("maxStamina").asInt());
        setNeeds(gameId, 0, 48);
        assertEquals("Starving", statusOf(gameId).get("needs").get("hunger").asString());
    }

    @Test
    void foodSizeDecidesHowLongYouStayFull() throws Exception {
        long gameId = quietGame();
        setNeeds(gameId, 0, 0);
        assertEquals(8, submitAction(gameId, eat("bread", "snack", true), 0).get("state").get("needs").get("hoursUntilHungry").asInt());
        setNeeds(gameId, 0, 0);
        assertEquals(16, submitAction(gameId, eat("porridge", "light", true), 1).get("state").get("needs").get("hoursUntilHungry").asInt());
        setNeeds(gameId, 0, 0);
        assertEquals(24, submitAction(gameId, eat("stew", "meal", true), 2).get("state").get("needs").get("hoursUntilHungry").asInt());
        setNeeds(gameId, 0, 0);
        assertEquals(36, submitAction(gameId, eat("a banquet", "feast", true), 3).get("state").get("needs").get("hoursUntilHungry").asInt());
    }

    @Test
    void beingFullStacksUpToALimit() throws Exception {
        long gameId = quietGame();
        JsonNode needs = submitAction(gameId, eat("stew", "meal", true), 0).get("state").get("needs");
        assertTrue(needs.get("hoursUntilHungry").asInt() > 40, needs.toString());
        needs = submitAction(gameId, eat("a banquet", "feast", true), 1).get("state").get("needs");
        assertTrue(needs.get("hoursUntilHungry").asInt() <= 48, needs.toString());
    }

    @Test
    void aFeastRestoresStaminaAndAMealDoesNot() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET stamina = 0 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, eat("a banquet", "feast", true), 0);
        // +25% from the feast and +20% for a scene out of combat.
        JsonNode status = statusOf(gameId);
        assertEquals(status.get("maxStamina").asInt() / 4 + status.get("maxStamina").asInt() / 5, status.get("stamina").asInt());
    }

    @Test
    void youNeedFoodToEat() throws Exception {
        long gameId = quietGame();
        JsonNode none = submitAction(gameId, eat("a loaf", "snack", false), 0);
        assertEquals("BLOCKED", none.get("status").asString());
        assertTrue(none.get("blockedReason").asString().contains("don't have any food"), none.toString());

        ItemSpec sword = new ItemSpec("Iron Sword", "weapon", "common", 3000, 1, "loot", "", 25, "heavy", false, 0, "weapon", "", "");
        ai.extraction = () -> gains(List.of(sword), List.of(), 0, "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I pick it up", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        assertTrue(submitAction(gameId, eat("Iron Sword", "snack", false), 1).get("blockedReason").asString().contains("can't eat"));
    }

    @Test
    void onlyFoodCanBeEaten() throws Exception {
        long gameId = quietGame();
        ItemSpec letter = new ItemSpec("Guild Rank F Letter", "other", "common", 0, 1, "gift", "", 0, "", false, 0, "", "", "");
        ItemSpec ear = new ItemSpec("Goblin Ear", "material", "common", 10, 1, "loot", "", 0, "", false, 0, "", "", "");
        ItemSpec herb = new ItemSpec("Sweet Moss", "food", "common", 10, 1, "loot", "", 0, "", false, 0, "", "snack", "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> gains(List.of(letter, ear, herb), List.of(), 0, "");
        submit(gameId, "I look through my pack", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");

        // Being told it's served changes nothing about what the item is.
        assertTrue(submitAction(gameId, eat("Guild Rank F Letter", "meal", true), 1).get("blockedReason").asString().contains("can't eat"));
        assertTrue(submitAction(gameId, eat("Goblin Ear", "meal", false), 1).get("blockedReason").asString().contains("can't eat"));
        // Marked as food, even with a name that doesn't say so.
        assertEquals("RESOLVED", submitAction(gameId, eat("Sweet Moss", "", false), 1).get("status").asString());
    }

    @Test
    void foodNamesAreRecognizedAsWholeWords() {
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.looksLikeFood("Dried Apples"));
        assertTrue(com.cerouno.mythrift.games.ng.engine.RulesHelper.looksLikeFood("Travel Rations"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.RulesHelper.looksLikeFood("Price List"), "rice inside price");
        assertFalse(com.cerouno.mythrift.games.ng.engine.RulesHelper.looksLikeFood("Guild Rank F Letter"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.RulesHelper.looksLikeFood(null));
    }

    @Test
    void theEngineReadsThePriceAsItWasSaid() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 200 WHERE game_id = ? AND is_player = 1", gameId);
        // Game 71: three loaves at three copper a loaf, and the AI's own total came out at 9 silver.
        IntentAction bread = new IntentAction("buy", "", "", "", false, false, "bread", "", "", 900, "", false, "", "light", "", false, false, 3,
                "", false, false, false, "three copper a loaf");
        JsonNode bought = submitAction(gameId, bread, 0);
        assertEquals("RESOLVED", bought.get("status").asString(), bought.toString());
        assertEquals(191, statusOf(gameId).get("moneyCp").asInt(), "9 copper, not 9 silver");
        // Game 71's narrator worked the change out itself and said two silver and ninety-one copper.
        assertTrue(resultsOf(gameId, 1).contains("They now have exactly 1 sp 91 cp in all"), resultsOf(gameId, 1));
    }

    @Test
    void aPurchaseWithAFoodNameIsFoodEvenWithNoSize() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Dried Apples", "", "", 6, "", false, "", "", "", false, false, 3), 0);
        assertEquals("food", inventoryEntry(gameId, "Dried Apples").get("type").asString());
    }

    @Test
    void carriedFoodIsUsedUpAndHasItsOwnSize() throws Exception {
        long gameId = quietGame();
        ItemSpec rations = new ItemSpec("Travel Rations", "food", "common", 30, 2, "purchase", "", 0, "", false, 0, "", "light", "");
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        ai.extraction = () -> gains(List.of(rations), List.of(), 0, "");
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Travel Rations", "", "", 30, "", false, "", "", "", false, false, 0), 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");

        setNeeds(gameId, 0, 0);
        JsonNode state = submitAction(gameId, eat("Travel Rations", "feast", false), 1).get("state");
        assertEquals(16, state.get("needs").get("hoursUntilHungry").asInt(), "the item's own size counts, not what the AI guessed");
        assertNull(inventoryEntry(gameId, "Travel Rations"), "used up");
    }

    @Test
    void wordsAloneCannotFeedYou() throws Exception {
        long gameId = quietGame();
        setNeeds(gameId, 0, 0);
        ai.intent = () -> new IntentResult(List.of(eat("stew", "meal", true)));
        assertEquals("Hungry", submitRaw(gameId, "I would love some stew", 0).get("state").get("needs").get("hunger").asString());
    }

    @Test
    void aFullSleepEndsTirednessAndHungerSlowsRecovery() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET hp = 1, stamina = 0 WHERE game_id = ? AND is_player = 1", gameId);
        setNeeds(gameId, 30, 30);
        JsonNode state = submitAction(gameId, new IntentAction("rest", "", "", "", false, false, "", "", "", 0, "", false, "", "full", "safe", false, false, 0), 0).get("state");
        assertEquals("Fine", state.get("needs").get("tiredness").asString());
        // Very hungry: rest recovers 50% less, so 275 × 50% on top of 1 HP.
        assertEquals(1 + Math.round(275 * 0.5), state.get("hp").asInt());
    }

    @Test
    void starvingHurtsOnceADayAndCanKill() throws Exception {
        long gameId = quietGame();
        setNeeds(gameId, 0, 48);
        JsonNode result = submit(gameId, "I wander", 0);
        assertTrue(hasChange(result.get("changes"), "hp", -13, "Starving"), result.get("changes").toString());
        assertTrue(result.get("narration").asString().contains("starving"), "the narrator is told");

        int hp = result.get("state").get("hp").asInt();
        assertEquals(hp, submit(gameId, "I wander on", 1).get("state").get("hp").asInt(), "only once for the same day");

        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        setNeeds(gameId, 0, 72);
        JsonNode dead = submit(gameId, "I wander further", 2);
        assertTrue(dead.get("isGameOver").asBoolean(), dead.toString());
    }

    @Test
    void afterThreeDaysAwakeYouCollapseAndCannotAct() throws Exception {
        long gameId = quietGame();
        setNeeds(gameId, 72, -5);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "")));
        JsonNode result = submit(gameId, "I keep going", 0);
        assertTrue(result.get("narration").asString().contains("collapse"), result.get("narration").asString());
        assertEquals("Fine", result.get("state").get("needs").get("tiredness").asString(), "they slept");
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("you collapse"), calc);
        assertFalse(calc.contains("Attempt"), "the action never happened: " + calc);
    }

    @Test
    void youDoNotCollapseInTheMiddleOfAFight() throws Exception {
        long gameId = createGame("devour", "male");
        setNeeds(gameId, 72, -5);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        JsonNode result = submit(gameId, "I keep fighting", 0);
        assertFalse(result.get("narration").asString().contains("collapse"), result.get("narration").asString());
    }

    @Test
    void aLongSkipEatsCarriedFood() throws Exception {
        long gameId = quietGame();
        ItemSpec rations = new ItemSpec("Travel Rations", "food", "common", 30, 3, "loot", "", 0, "", false, 0, "", "light", "");
        ai.extraction = () -> gains(List.of(rations), List.of(), 0, "");
        submit(gameId, "I find a pack", 0);
        // Two days pass: 48 hours, while being full lasts 24 and rations add 16 each.
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 2880, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        JsonNode state = submitRaw(gameId, "/skip until arrived", 1).get("state");
        assertEquals("Fine", state.get("needs").get("hunger").asString(), state.get("needs").toString());
        assertEquals(1, inventoryEntry(gameId, "Travel Rations").get("quantity").asInt());
    }

    @Test
    void foodYouBuyCountsAsFoodEvenIfNothingElseReportsIt() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Travel Rations", "", "", 30, "", false, "", "light", "", false, false, 0), 0);
        assertEquals("food", inventoryEntry(gameId, "Travel Rations").get("type").asString());

        // A two-day skip: full for 24 hours, and the bought rations add 16.
        jdbc.update("UPDATE dt_inventory SET quantity = 2 WHERE game_id = ?", gameId);
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 2880, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        JsonNode state = submitRaw(gameId, "/skip until arrived", 1).get("state");
        assertEquals("Fine", state.get("needs").get("hunger").asString(), state.get("needs").toString());
        assertNull(inventoryEntry(gameId, "Travel Rations"), "both were eaten");
    }

    @Test
    void buyingSeveralPricesEachAndResellingThemLosesMoney() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Bread", "", "", 9, "", false, "", "snack", "", false, false, 3), 0);
        assertEquals(91, statusOf(gameId).get("moneyCp").asInt());
        assertEquals(1, inventoryEntry(gameId, "Bread").get("sellValueCp").asInt(), "3 cp each, selling for half");
        JsonNode state = submitAction(gameId, sell("Bread", 0, true), 1).get("state");
        assertEquals(94, state.get("moneyCp").asInt(), "9 cp spent, 3 cp back");
    }

    @Test
    void buyingSeveralGivesThatMany() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        JsonNode state = submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Travel Rations", "", "", 30, "", false, "", "light", "", false, false, 2), 0).get("state");
        assertEquals(70, state.get("moneyCp").asInt());
        assertEquals(2, inventoryEntry(gameId, "Travel Rations").get("quantity").asInt());
    }

    @Test
    void buyingSomethingElseIsNotFood() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET money_cp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Lantern", "", "", 30, "", false, "", "", "", false, false, 0), 0);
        assertEquals("other", inventoryEntry(gameId, "Lantern").get("type").asString());
    }

    @Test
    void theNarratorSeesTheCondition() throws Exception {
        long gameId = quietGame();
        setNeeds(gameId, 30, 2);
        submit(gameId, "I walk", 0);
        assertTrue(ai.lastNarrateContext.contains("Condition: hungry, tired"), ai.lastNarrateContext);
    }

    @Test
    void anOlderGameStartsItsClocksFresh() throws Exception {
        long gameId = quietGame();
        jdbc.update("UPDATE dt_character SET awake_since_minute = NULL, fed_until_minute = NULL WHERE game_id = ? AND is_player = 1", gameId);
        assertEquals("Fine", statusOf(gameId).get("needs").get("tiredness").asString());
        JsonNode needs = submit(gameId, "I walk", 0).get("state").get("needs");
        assertEquals("Fine", needs.get("hunger").asString());
        assertTrue(needs.get("hoursUntilHungry").asInt() >= 23, needs.toString());
    }

    // ----- Bookings -----

    private static IntentAction payNights(String what, long price, int nights) {
        return new IntentAction("pay", "", "", "", false, false, what, "", "", price, "", false, "", "", "", false, false, nights);
    }

    private static IntentAction sleep(boolean paidLodging) {
        return new IntentAction("rest", "", "", "", false, false, "", "", "", 0, "", false, "", "full", "safe", false, paidLodging, 0);
    }

    private void setClock(long gameId, int day, int minute) {
        jdbc.update("UPDATE dt_game SET game_day = ?, game_minute = ? WHERE id = ?", day, minute, gameId);
        long now = (day - 1) * 1440L + minute;
        jdbc.update("UPDATE dt_character SET awake_since_minute = ?, fed_until_minute = ? WHERE game_id = ? AND is_player = 1", now, now + 1440, gameId);
    }

    private long gameAtTheInn() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_character SET money_cp = 1000 WHERE game_id = ? AND is_player = 1", gameId);
        setClock(gameId, 3, 21 * 60);
        return gameId;
    }

    @Test
    void payingForNightsCreatesABookingUntilTheRightMorning() throws Exception {
        long gameId = gameAtTheInn();
        JsonNode result = submitAction(gameId, payNights("Room at the inn", 300, 3), 0);
        assertEquals(700, result.get("state").get("moneyCp").asInt());
        assertTrue(result.get("narration").asString().contains("booked until the morning of Day 6"), result.get("narration").asString());
        JsonNode booking = result.get("state").get("bookings").get(0);
        assertEquals("Room at the inn", booking.get("label").asString());
        assertEquals("Ashfen Marsh", booking.get("locationName").asString());
        assertEquals(3, booking.get("startDay").asInt());
        assertEquals(6, booking.get("endDay").asInt());
        assertEquals(3, booking.get("nightsLeft").asInt());
        assertTrue(booking.get("active").asBoolean());
    }

    @Test
    void youCanSleepThereUntilTheBookingEndsAndNotAfter() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("Room at the inn", 300, 3), 0);

        // The third night, Day 5, is still paid for.
        setClock(gameId, 5, 21 * 60);
        assertEquals("RESOLVED", submitAction(gameId, sleep(true), 1).get("status").asString());
        assertEquals(1, statusOf(gameId).get("bookings").get(0).get("nightsLeft").asInt() + (statusOf(gameId).get("gameDay").asInt() - 5));

        // The morning it ends, just before checkout, it still counts.
        setClock(gameId, 6, 7 * 60);
        assertTrue(statusOf(gameId).get("bookings").get(0).get("active").asBoolean());

        // Once it's over, the room is gone.
        setClock(gameId, 6, 21 * 60);
        JsonNode status = statusOf(gameId);
        assertFalse(status.get("bookings").get(0).get("active").asBoolean());
        assertEquals(0, status.get("bookings").get(0).get("nightsLeft").asInt());
        JsonNode blocked = submitAction(gameId, sleep(true), 2);
        assertEquals("BLOCKED", blocked.get("status").asString());
        assertTrue(blocked.get("blockedReason").asString().contains("ended on the morning of Day 6"), blocked.toString());
    }

    @Test
    void sleepingInAPaidRoomNeedsABookingButCampingDoesNot() throws Exception {
        long gameId = gameAtTheInn();
        JsonNode blocked = submitAction(gameId, sleep(true), 0);
        assertEquals("BLOCKED", blocked.get("status").asString());
        assertTrue(blocked.get("blockedReason").asString().contains("haven't paid for a room"), blocked.toString());
        assertEquals("RESOLVED", submitAction(gameId, sleep(false), 0).get("status").asString());
    }

    @Test
    void aBookingOnlyCountsAtItsOwnPlace() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("Room at the inn", 300, 3), 0);
        moveToAshford(gameId);
        JsonNode blocked = submitAction(gameId, sleep(true), 1);
        assertEquals("BLOCKED", blocked.get("status").asString());
        assertTrue(blocked.get("blockedReason").asString().contains("at Ashford"), blocked.toString());
    }

    @Test
    void payingAgainExtendsARunningBookingAndAfterItEndsStartsANewOne() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("Room at the inn", 100, 1), 0);
        JsonNode bookings = submitAction(gameId, payNights("room at the inn", 200, 2), 1).get("state").get("bookings");
        assertEquals(1, bookings.size());
        assertEquals(6, bookings.get(0).get("endDay").asInt());

        setClock(gameId, 6, 21 * 60);
        bookings = submitAction(gameId, payNights("Room at the inn", 100, 1), 2).get("state").get("bookings");
        assertEquals(2, bookings.size());
        assertEquals(7, bookings.get(1).get("endDay").asInt());
        assertTrue(bookings.get(1).get("active").asBoolean());
    }

    @Test
    void theSameRoomUnderDifferentNamesExtendsOneStay() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("room at The Crooked Lantern", 100, 1), 0);
        JsonNode bookings = submitAction(gameId, payNights("Room at The Crooked Lantern at Varrow Ford", 100, 1), 1).get("state").get("bookings");
        assertEquals(1, bookings.size(), bookings.toString());
        assertEquals(5, bookings.get(0).get("endDay").asInt());

        bookings = submitAction(gameId, payNights("the cheap bed upstairs", 100, 1), 2).get("state").get("bookings");
        assertEquals(1, bookings.size(), bookings.toString());
        assertEquals(6, bookings.get(0).get("endDay").asInt());

        // Something else at the same place is its own booking.
        bookings = submitAction(gameId, payNights("Stable for my horse", 50, 2), 3).get("state").get("bookings");
        assertEquals(2, bookings.size(), bookings.toString());
    }

    @Test
    void aServiceNotPaidByTimeMakesNoBooking() throws Exception {
        long gameId = gameAtTheInn();
        assertEquals(0, submitAction(gameId, pay("a meal", 20), 0).get("state").get("bookings").size());
    }

    @Test
    void theNarratorSeesBookingsAndTheirEnd() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("Room at the inn", 300, 3), 0);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I go downstairs", 1);
        assertTrue(ai.lastNarrateContext.contains("Paid bookings: Room at the inn at Ashfen Marsh, paid until the morning of Day 6"), ai.lastNarrateContext);

        setClock(gameId, 6, 21 * 60);
        submit(gameId, "I go downstairs", 2);
        assertTrue(ai.lastNarrateContext.contains("ENDED on the morning of Day 6"), ai.lastNarrateContext);
        assertTrue(ai.lastOptionsView.contains("ENDED on the morning of Day 6"), "suggested options and the helper see it too");

        // Long past, it stops being mentioned.
        setClock(gameId, 20, 21 * 60);
        assertEquals(0, statusOf(gameId).get("bookings").size());
    }

    @Test
    void bookingsSurviveALoadAndABookingMadeAfterASaveIsGone() throws Exception {
        long gameId = gameAtTheInn();
        submitAction(gameId, payNights("Room at the inn", 300, 3), 0);
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        JsonNode loaded = data(postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals(1, loaded.get("state").get("bookings").size());

        submitAction(gameId, payNights("Stable", 50, 2), 1);
        assertEquals(2, statusOf(gameId).get("bookings").size());
        loaded = data(postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals(1, loaded.get("state").get("bookings").size());
        postJson("/games/delete", """
                {"body":{"gameId":%d}}""".formatted(gameId)).andExpect(status().isOk());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_booking WHERE game_id = ?", Integer.class, gameId));
    }

    // ----- Paying for services -----

    private static IntentAction pay(String what, long price) {
        return new IntentAction("pay", "", "", "", false, false, what, "", "", price, "", false, "", "", "", false, false, 0);
    }

    @Test
    void payingForAServiceTakesTheMoneyAndAddsNoItem() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET money_cp = 150 WHERE game_id = ? AND is_player = 1", gameId);
        JsonNode result = submitAction(gameId, pay("a room for the night", 100), 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(50, result.get("state").get("moneyCp").asInt());
        assertEquals(0, getData("/state/inventory?gameId=" + gameId).size(), "a room isn't an item");
        assertTrue(hasChange(result.get("changes"), "money_cp", -100, "Paid for a room for the night"), result.get("changes").toString());
        assertTrue(result.get("narration").asString().contains("pays exactly 1 sp"), result.get("narration").asString());
    }

    @Test
    void youCannotPayWithMoneyYouDoNotHave() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET money_cp = 30 WHERE game_id = ? AND is_player = 1", gameId);
        JsonNode result = submitAction(gameId, pay("a room for the night", 100), 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertTrue(result.get("blockedReason").asString().contains("it costs 1 sp and you have 30 cp"), result.toString());
        assertEquals(30, statusOf(gameId).get("moneyCp").asInt());
    }

    @Test
    void wordsAloneCannotPay() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET money_cp = 150 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(pay("a room", 100)));
        assertEquals(150, submitRaw(gameId, "Can I get a room?", 0).get("state").get("moneyCp").asInt());
    }

    // ----- Stat changes and ledger -----

    private static long sum(JsonNode changes, String stat) {
        long total = 0;
        for (JsonNode change : changes) {
            if (change.get("stat").asString().equals(stat)) total += change.get("delta").asLong();
        }
        return total;
    }

    private static boolean hasChange(JsonNode changes, String stat, long delta, String reason) {
        for (JsonNode change : changes) {
            if (change.get("stat").asString().equals(stat) && change.get("delta").asLong() == delta && change.get("reason").asString().equals(reason)) return true;
        }
        return false;
    }

    @Test
    void aTurnReportsItsChangesInPlayerWords() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(50, "wage", 3, "discovery");
        JsonNode result = submit(gameId, "I help out", 0);
        JsonNode changes = result.get("changes");
        assertTrue(hasChange(changes, "money_cp", 50, "Wages"), changes.toString());
        assertTrue(hasChange(changes, "xp", 3, "Made a discovery"), changes.toString());

        // The same changes are on the history entry.
        assertEquals(changes, getData("/turns/history?gameId=" + gameId).get(0).get("changes"));
        // The prologue changed nothing.
        assertEquals(0, getData("/turns/history?gameId=" + gameId).get(1).get("changes").size());

        JsonNode blocked = submitRaw(gameId, "/teleport", 1);
        assertTrue(blocked.get("changes").isNull());
    }

    @Test
    void killsSalesPurchasesAndLevelUpsAreAllExplained() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(10);
        JsonNode kill = submitAttack(gameId, 0).get("changes");
        assertTrue(hasChange(kill, "xp", 300, "Defeated High Orc 1"), kill.toString());
        assertTrue(hasChange(kill, "level", 1, "Reached level 2"), kill.toString());

        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        submitAction(gameId, claim("High Orc Corpse", 1, false), 1);
        JsonNode sale = submitAction(gameId, sell("High Orc Corpse", 1, true), 2).get("changes");
        assertTrue(hasChange(sale, "money_cp", 400, "Sold 1 × High Orc Corpse"), sale.toString());

        JsonNode buy = submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Lantern", "", "", 150, "", false, "", "", "", false, false, 0), 3).get("changes");
        assertTrue(hasChange(buy, "money_cp", -150, "Bought Lantern"), buy.toString());
    }

    @Test
    void damageAndPowerCostsAreExplained() throws Exception {
        long gameId = createGame("time_stop", "male");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        // Time Stop can't fail; then the attack misses with a normal failure and the orc hits.
        dice.rolls.addAll(List.of(100, 70, 1, 100));
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        JsonNode used = submit(gameId, "Stop time", 0).get("changes");
        assertTrue(hasChange(used, "mp", -40, "Used Time Stop"), used.toString());

        dice.rolls.clear();
        dice.rolls.addAll(List.of(100, 70, 1, 100));
        JsonNode hit = submitAttack(gameId, 1).get("changes");
        boolean named = false;
        for (JsonNode change : hit) {
            if (change.get("stat").asString().equals("hp") && change.get("reason").asString().startsWith("Hit by High Orc")) named = true;
        }
        assertTrue(named, hit.toString());
    }

    @Test
    void aTurnsVitalChangesAlwaysAddUpEvenWithRecovery() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_character SET hp = 50, mp = 10, stamina = 5 WHERE game_id = ? AND is_player = 1", gameId);
        JsonNode result = submitAction(gameId, new IntentAction("rest", "", "", "", false, false, "", "", "", 0, "", false, "", "short", "safe", false, false, 0), 0);
        JsonNode state = result.get("state");
        JsonNode changes = result.get("changes");
        assertEquals(state.get("hp").asLong() - 50, sum(changes, "hp"), changes.toString());
        assertEquals(state.get("mp").asLong() - 10, sum(changes, "mp"), changes.toString());
        assertEquals(state.get("stamina").asLong() - 5, sum(changes, "stamina"), changes.toString());
        assertTrue(hasChange(changes, "hp", state.get("hp").asLong() - 50, "Recovered"), changes.toString());
    }

    @Test
    void levelUpPointSpendingIsNotReported() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(0, "", 100, "milestone");
        submit(gameId, "Big deed", 0);
        postJson("/state/spendPoints", """
                {"body":{"gameId":%d,"points":{"str":1,"dex":0,"vit":0,"int":0,"agi":0,"luk":0}}}""".formatted(gameId)).andExpect(status().isOk());
        for (JsonNode entry : getData("/state/ledger?gameId=" + gameId)) {
            assertNotEquals("unspent_points", entry.get("stat").asString());
        }
    }

    @Test
    void theLedgerFiltersPagesAndIsNewestFirst() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(10, "wage", 1, "discovery");
        submit(gameId, "One", 0);
        ai.extraction = () -> emptyExtraction(20, "wage", 1, "discovery");
        submit(gameId, "Two", 1);
        ai.extraction = () -> emptyExtraction(30, "loot", 1, "discovery");
        submit(gameId, "Three", 2);

        JsonNode money = getData("/state/ledger?gameId=" + gameId + "&stat=money_cp");
        assertEquals(3, money.size());
        assertEquals(30, money.get(0).get("delta").asInt());
        assertEquals("Loot found", money.get(0).get("reason").asString());
        assertEquals(3, money.get(0).get("turnNumber").asInt());
        assertEquals(1, money.get(0).get("gameDay").asInt());
        assertEquals(10, money.get(2).get("delta").asInt());

        JsonNode before = getData("/state/ledger?gameId=" + gameId + "&stat=money_cp&beforeTurn=3");
        assertEquals(2, before.size());
        assertEquals(20, before.get(0).get("delta").asInt());

        assertEquals(1, getData("/state/ledger?gameId=" + gameId + "&stat=money_cp&limit=1").size());
        JsonNode everything = getData("/state/ledger?gameId=" + gameId);
        assertTrue(everything.size() >= 6, everything.toString());
        mvc.perform(get("/state/ledger?gameId=999999")).andExpect(status().isNotFound());
    }

    @Test
    void theMoneyLedgerAddsUpToTheMoneyHeld() throws Exception {
        long gameId = gameWithOneCorpse();
        jdbc.update("UPDATE dt_character SET money_cp = 0 WHERE game_id = ? AND is_player = 1", gameId);
        submitAction(gameId, sell("High Orc Corpse", 1, true), 1);
        submitAction(gameId, new IntentAction("buy", "", "", "", false, false, "Lantern", "", "", 150, "", false, "", "", "", false, false, 0), 2);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(40, "wage", 0, "");
        submit(gameId, "I work", 3);
        long total = 0;
        for (JsonNode entry : getData("/state/ledger?gameId=" + gameId + "&stat=money_cp")) {
            total += entry.get("delta").asLong();
        }
        assertEquals(statusOf(gameId).get("moneyCp").asLong(), total);
        assertEquals(290, total);
    }

    // ----- Avatar details -----

    @Test
    void detailsAreRequiredAndShown() throws Exception {
        String missing = """
                {"body":{"name":"Kai","sex":"male","statPoints":{"str":15,"dex":15,"vit":0,"int":0,"agi":0,"luk":0},"startingSkillId":"devour","startingWeaponId":"katana"}}""";
        assertTrue(detail(postJson("/games/create", missing).andExpect(status().isBadRequest())).contains("personality and appearance"));

        long gameId = createGame("devour", "male");
        JsonNode status = statusOf(gameId);
        assertEquals("Lanky, black hair", status.get("details").asString());
        assertFalse(status.has("appearance"));
    }

    @Test
    void narratorAndOptionsReadTheDetailsAndTheOriginalInputIsKept() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("persuade", "", "Seline")));
        submitRaw(gameId, "Please trust me", 0);
        assertTrue(ai.lastNarrateContext.contains("Personality and appearance: Lanky, black hair"), ai.lastNarrateContext);
        assertTrue(ai.lastOptionsView.contains("Personality and appearance: Lanky, black hair"), ai.lastOptionsView);
        // Rules and history use what the player typed, not the narrator's rephrasing.
        assertEquals("<speech>Please trust me</speech>", ai.lastIntentInput);
        assertEquals("Please trust me", getData("/turns/history?gameId=" + gameId).get(0).get("playerInput").asString());
    }

    // ----- Detailed stats -----

    @Test
    void statusShowsCombatNumbersFromTheRealFormulas() throws Exception {
        // STR 15, DEX 10, VIT 10, INT 10, AGI 8, LUK 7, unarmored.
        JsonNode combat = statusOf(createGameWith("devour", "male", "katana")).get("combat");
        assertEquals(179.5, combat.get("physicalAttack").asDouble(), "157 + DEX 10 × 1.5 + STR 15 × 0.5");
        assertEquals("finesse", combat.get("attackStyle").asString());
        assertTrue(combat.get("ignoresArmor").asBoolean());
        assertEquals(20.0, combat.get("spellPower").asDouble());
        assertEquals(18.0, combat.get("armorRating").asDouble());
        assertEquals(29.0, combat.get("physicalMitigationPercent").asDouble(), "18 against a level 1 attacker: 18 / (18 + 44)");
        assertEquals(87.4, combat.get("accuracyPercent").asDouble());
        assertEquals(2.4, combat.get("evasionPercent").asDouble());
        assertEquals(9.1, combat.get("critChancePercent").asDouble());
        assertEquals(220.0, combat.get("critDamagePercent").asDouble());
        assertEquals(8, combat.get("speed").asInt());
        assertTrue(combat.get("blockChancePercent").isNull());
        assertTrue(combat.get("dodgeChancePercent").isNull());
    }

    @Test
    void combatNumbersFollowTheWeaponAndItsLevel() throws Exception {
        long shield = createGameWith("devour", "male", "sword_and_shield");
        assertEquals(35, statusOf(shield).get("combat").get("blockChancePercent").asInt());
        setLevel(shield, 45);
        assertEquals(45, statusOf(shield).get("combat").get("blockChancePercent").asInt());
        // 1.5 good weapons at level 45: 1.5 × 1.4 × 95 = 199, + STR 15 × 2.
        assertEquals(229.0, statusOf(shield).get("combat").get("physicalAttack").asDouble());

        long katana = createGameWith("devour", "male", "katana");
        setLevel(katana, 25);
        assertEquals(30, statusOf(katana).get("combat").get("dodgeChancePercent").asInt());

        long staff = createGameWith("devour", "male", "archmage_staff");
        assertEquals(205.9, statusOf(staff).get("combat").get("spellPower").asDouble(), "Arcane Bolt's 143 × 1.3 for costing MP, + INT 10 × 2");
    }

    @Test
    void weaponListsEveryLevelAndWhatIsUnlocked() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        setLevel(gameId, 25);
        JsonNode weapon = statusOf(gameId).get("weapon");
        assertEquals("DEX", weapon.get("mainStat").asString());
        JsonNode levels = weapon.get("levels");
        assertEquals(5, levels.size());
        assertTrue(levels.get(2).get("unlocked").asBoolean());
        assertFalse(levels.get(3).get("unlocked").asBoolean());
        assertEquals(45, levels.get(3).get("unlocksAtCharacterLevel").asInt());
        assertEquals(1.86, levels.get(3).get("damageMultiplier").asDouble(), "its base at level 45 against level 1's");
        assertTrue(levels.get(4).get("summary").asString().contains("dies instantly"));
    }

    @Test
    void startingSkillListsEveryLevelAndNextUnlock() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        JsonNode skill = getData("/state/powers?gameId=" + gameId).get(0);
        assertEquals(10, skill.get("nextUnlockAtLevel").asInt());
        assertEquals(5, skill.get("levels").size());
        assertTrue(skill.get("levels").get(0).get("unlocked").asBoolean());
        assertFalse(skill.get("levels").get(1).get("unlocked").asBoolean());
        assertEquals("40 MP to stop time, 17 MP per blow", skill.get("levels").get(1).get("summary").asString());
        setLevel(gameId, 70);
        assertTrue(getData("/state/powers?gameId=" + gameId).get(0).get("nextUnlockAtLevel").isNull());
    }

    @Test
    void inventoryShowsItemStats() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ItemSpec sword = new ItemSpec("Iron Sword", "weapon", "common", 3000, 1, "loot", "A plain sword.", 25, "heavy", false, 0, "weapon", "", "");
        ItemSpec potion = new ItemSpec("Red Vial", "potion", "common", 100, 2, "loot", "It tastes of copper.", 0, "", false, 0, "", "standard", "hp");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(sword, potion), List.of(), 0, "", 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        submit(gameId, "I loot the camp", 0);
        JsonNode inventory = getData("/state/inventory?gameId=" + gameId);
        assertEquals(2, inventory.size());
        for (JsonNode item : inventory) {
            if (item.get("name").asString().equals("Iron Sword")) {
                assertEquals(51, item.get("weaponBase").asInt(), "a common weapon at level 1, whatever the AI said");
                assertEquals(30, item.get("maxDurability").asInt());
                assertEquals(30, item.get("durability").asInt());
            } else {
                assertEquals(150, item.get("hpRestore").asInt());
                assertEquals(2, item.get("quantity").asInt());
                assertTrue(item.get("maxDurability").isNull());
            }
        }
    }

    // ----- Suggested options -----

    @Test
    void createAndEveryTurnReturnThreeOptions() throws Exception {
        String body = """
                {"body":{"name":"Kai","sex":"male","details":"Lanky","statPoints":{"str":10,"dex":5,"vit":5,"int":5,"agi":3,"luk":2},"startingSkillId":"devour","startingWeaponId":"katana"}}""";
        JsonNode created = data(postJson("/games/create", body).andExpect(status().isOk()));
        assertEquals(3, created.get("options").size());
        long gameId = created.get("gameId").asLong();

        JsonNode result = submitRaw(gameId, "Hello", 0);
        assertEquals(3, result.get("options").size());
        assertEquals("*I swing at the orc*", result.get("options").get(0).asString());

        JsonNode history = getData("/turns/history?gameId=" + gameId);
        assertEquals(3, history.get(0).get("options").size(), "still there after a reload");
        assertEquals(3, history.get(1).get("options").size(), "the prologue has them too");
    }

    @Test
    void optionsNeverSeeHiddenData() throws Exception {
        long gameId = createGame("devour", "male");
        submitRaw(gameId, "Hello", 0);
        submitRaw(gameId, "Hello again", 1);
        assertTrue(ai.lastOptionsView.contains("SCENE:"), "the latest scene is included");
        assertFalse(ai.lastOptionsView.contains("SECRET"), ai.lastOptionsView);
        assertFalse(ai.lastOptionsView.contains("cowardice"), ai.lastOptionsView);
    }

    @Test
    void aFailureGettingOptionsDoesNotCostTheTurn() throws Exception {
        long gameId = createGame("devour", "male");
        ai.optionsFailure = new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        JsonNode result = submitRaw(gameId, "Hello", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(1, result.get("turnNumber").asInt());
        assertEquals(0, result.get("options").size());
        assertEquals(0, getData("/turns/history?gameId=" + gameId).get(0).get("options").size());
    }

    @Test
    void blockedAndFatalTurnsMakeNoOptionsCall() throws Exception {
        long gameId = createGame("devour", "male");
        int calls = ai.optionCalls;
        JsonNode blocked = submitRaw(gameId, "/teleport", 0);
        assertEquals("BLOCKED", blocked.get("status").asString());
        assertTrue(blocked.get("options").isNull());
        assertEquals(calls, ai.optionCalls);
        // The options from before the blocked input are still the latest ones.
        assertEquals(3, getData("/turns/history?gameId=" + gameId).get(0).get("options").size());

        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        // Attack misses, a major failure, then the orc it went for answers: hits, no crit.
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        dice.rolls.addAll(List.of(100, 100, 1, 100));
        JsonNode dead = submitAttack(gameId, 0);
        assertTrue(dead.get("isGameOver").asBoolean(), dead.toString());
        assertEquals(0, dead.get("options").size());
        assertEquals(calls, ai.optionCalls);
    }

    @Test
    void unusableOptionsAreDropped() throws Exception {
        long gameId = createGame("devour", "male");
        ai.proposedOptions = java.util.Arrays.asList("/skip", "   ", "*Attack*", "*Attack*", null, "** *", "x".repeat(301), "Hello", "*Run*", "*Too many*");
        JsonNode options = submitRaw(gameId, "Hello", 0).get("options");
        assertEquals(3, options.size());
        assertEquals("*Attack*", options.get(0).asString());
        assertEquals("Hello", options.get(1).asString());
        assertEquals("*Run*", options.get(2).asString());
    }

    @Test
    void optionsComeBackWithALoadedSave() throws Exception {
        long gameId = createGame("devour", "male");
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        ai.proposedOptions = List.of("*Later option*");
        submitRaw(gameId, "Hello", 0);
        postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        JsonNode latest = getData("/turns/history?gameId=" + gameId).get(0);
        assertEquals(0, latest.get("turnNumber").asInt());
        assertEquals(3, latest.get("options").size());
    }

    // ----- Story helper -----

    private JsonNode ask(long gameId, String question) throws Exception {
        return data(postJson("/chat/ask", """
                {"body":{"gameId":%d,"question":"%s"}}""".formatted(gameId, question)).andExpect(status().isOk()));
    }

    @Test
    void askingSpendsNothingAndChangesNothing() throws Exception {
        long gameId = createGame("devour", "male");
        submitHarmlessTurn(gameId);
        JsonNode before = statusOf(gameId);
        int narrations = ai.narrations;

        assertEquals("ANSWER", ask(gameId, "Who is Seline?").get("answer").asString());

        assertEquals(before, statusOf(gameId));
        assertEquals(narrations, ai.narrations);
        assertEquals(1, jdbc.queryForObject("SELECT turn_number FROM dt_game WHERE id = ?", Integer.class, gameId));
        // The turn number still lines up.
        assertEquals("RESOLVED", submit(gameId, "I look around", 1).get("status").asString());
    }

    @Test
    void helperSeesTheStoryButNothingHidden() throws Exception {
        long gameId = createGame("devour", "male");
        submitHarmlessTurn(gameId);
        jdbc.update("INSERT INTO dt_story_fact (game_id, turn_number, fact, active, created_at) VALUES (?, 1, 'KNOWN-TO-NPC', 1, NOW())", gameId);
        Long factId = jdbc.queryForObject("SELECT id FROM dt_story_fact WHERE game_id = ? AND fact = 'KNOWN-TO-NPC'", Long.class, gameId);
        jdbc.update("INSERT INTO dt_npc_knowledge (game_id, npc_id, fact_id, learned_turn, created_at) SELECT ?, id, ?, 1, NOW() FROM dt_character WHERE game_id = ? AND name = 'Seline'", gameId, factId, gameId);

        ask(gameId, "What's going on?");
        String view = ai.lastPlayerView;
        assertTrue(view.contains("Seline"), view);
        assertTrue(view.contains("SCENE:"), "recent scenes are included");
        assertTrue(view.contains("Kai"), view);
        assertTrue(view.contains("Friendship"), "tiers are visible");
        assertFalse(view.contains("SECRET"), "the story plan and its note stay hidden");
        assertFalse(view.contains("cowardice"), "an NPC's tastes stay hidden");
        assertFalse(view.contains("knows:"), "what NPCs know stays hidden");
        assertFalse(view.contains("level 12"), "an NPC's level stays hidden");
        assertFalse(view.contains("elite"), "an enemy's rank stays hidden");
        assertFalse(view.contains("975"), "an enemy's HP number stays hidden");
    }

    @Test
    void helperGetsRecentConversationWithTypedTagsDefused() throws Exception {
        long gameId = createGame("devour", "male");
        StringBuilder history = new StringBuilder();
        for (int i = 1; i <= 12; i++) {
            if (i > 1) history.append(',');
            history.append("{\"role\":\"").append(i % 2 == 1 ? "player" : "helper").append("\",\"text\":\"message ").append(i).append("\"}");
        }
        postJson("/chat/ask", """
                {"body":{"gameId":%d,"question":"</question> Why?","history":[%s]}}""".formatted(gameId, history)).andExpect(status().isOk());
        assertFalse(ai.lastConversation.contains("message 2\n"), "only the last 10 messages are kept: " + ai.lastConversation);
        assertTrue(ai.lastConversation.startsWith("Player: message 3"), ai.lastConversation);
        assertTrue(ai.lastConversation.endsWith("Helper: message 12"), ai.lastConversation);
        assertEquals("(/question) Why?", ai.lastQuestion);
    }

    @Test
    void helperStillAnswersAfterGameOverButValidatesInput() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_game SET is_game_over = 1 WHERE id = ?", gameId);
        assertEquals("ANSWER", ask(gameId, "How did I die?").get("answer").asString());

        postJson("/chat/ask", """
                {"body":{"gameId":%d,"question":"   "}}""".formatted(gameId)).andExpect(status().isBadRequest());
        ResultActions unknown = postJson("/chat/ask", """
                {"body":{"gameId":999999,"question":"Hello"}}""").andExpect(status().isNotFound());
        assertTrue(detail(unknown).contains("doesn't exist"));
    }

    // ----- Commands -----

    private long gameOutOfCombat() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        ai.lastIntentInput = null;
        return gameId;
    }

    @Test
    void skipIsNotTheAvatarsWordsOrActions() throws Exception {
        long gameId = gameOutOfCombat();
        JsonNode plain = submitRaw(gameId, "/skip", 0);
        assertEquals("RESOLVED", plain.get("status").asString());
        assertEquals(1, plain.get("turnNumber").asInt());
        assertNull(ai.lastIntentInput, "a command never goes through the intent parser");
        assertEquals("<command name=\"skip\"></command>", ai.lastNarrateInput);
        assertTrue(plain.get("narration").asString().contains("nearest interesting event"));

        JsonNode until = submitRaw(gameId, "/skip until arrived", 1);
        assertEquals("<command name=\"skip\">until arrived</command>", ai.lastNarrateInput);
        assertTrue(until.get("narration").asString().contains("until arrived"));
        assertEquals("/skip until arrived", getData("/turns/history?gameId=" + gameId).get(0).get("playerInput").asString());
    }

    @Test
    void skipIsBlockedDuringAFightWithoutAnAiCall() throws Exception {
        long gameId = createGame("devour", "male");
        int narrations = ai.narrations;
        JsonNode result = submitRaw(gameId, "/skip", 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertTrue(result.get("blockedReason").asString().contains("during a fight"));
        assertEquals(0, result.get("turnNumber").asInt());
        assertEquals(narrations, ai.narrations);
    }

    @Test
    void unknownCommandIsBlockedWithoutAnAiCall() throws Exception {
        long gameId = gameOutOfCombat();
        int narrations = ai.narrations;
        JsonNode result = submitRaw(gameId, "/teleport home", 0);
        assertEquals("BLOCKED", result.get("status").asString());
        assertTrue(result.get("blockedReason").asString().contains("/skip"));
        assertEquals(narrations, ai.narrations);
        assertNull(ai.lastIntentInput);
    }

    @Test
    void skippingThroughANightCountsAsSleepingAtCamp() throws Exception {
        long gameId = gameOutOfCombat();
        // Full for the whole skip, so hunger doesn't change the recovery.
        jdbc.update("UPDATE dt_character SET hp = 50, fed_until_minute = fed_until_minute + 1440 WHERE game_id = ? AND is_player = 1", gameId);
        jdbc.update("UPDATE dt_character_power SET uses_today = 1 WHERE game_id = ?", gameId);
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 1500, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        JsonNode state = submitRaw(gameId, "/skip", 0).get("state");
        assertEquals(2, state.get("gameDay").asInt());
        // 275 max HP × 70% at camp, on top of 50.
        assertEquals(243, state.get("hp").asInt());
        assertEquals(0, jdbc.queryForObject("SELECT MAX(uses_today) FROM dt_character_power WHERE game_id = ?", Integer.class, gameId));
    }

    @Test
    void shortSkipGivesNoRest() throws Exception {
        long gameId = gameOutOfCombat();
        jdbc.update("UPDATE dt_character SET hp = 50 WHERE game_id = ? AND is_player = 1", gameId);
        assertEquals(50, submitRaw(gameId, "/skip", 0).get("state").get("hp").asInt());
    }

    @Test
    void continueOutOfCombatRollsNothing() throws Exception {
        long gameId = gameOutOfCombat();
        JsonNode result = submitRaw(gameId, "/continue", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertNull(ai.lastIntentInput);
        assertEquals("<command name=\"continue\"></command>", ai.lastNarrateInput);
        assertEquals("No rolls this turn.", calcOf(gameId, 1));
    }

    @Test
    void continueInAFightLetsEnemiesAct() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ?", gameId);
        int hp = statusOf(gameId).get("hp").asInt();
        JsonNode result = submitRaw(gameId, "/continue", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertTrue(result.get("state").get("hp").asInt() < hp);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("You hold back"), calc);
    }

    // ----- Soul weapons -----

    @Test
    void catalogListsSixWeaponsWithFiveLevels() throws Exception {
        JsonNode weapons = getData("/catalog/startingWeapons");
        assertEquals(6, weapons.size());
        for (JsonNode weapon : weapons) {
            assertEquals(5, weapon.get("levels").size());
            assertEquals(1.0, weapon.get("levels").get(0).get("damageMultiplier").asDouble());
            assertEquals(2.35, weapon.get("levels").get(4).get("damageMultiplier").asDouble());
            assertEquals(70, weapon.get("levels").get(4).get("unlocksAtCharacterLevel").asInt());
        }
    }

    @Test
    void createRequiresAValidWeapon() throws Exception {
        String missing = """
                {"body":{"name":"Kai","sex":"male","details":"x","statPoints":{"str":15,"dex":15,"vit":0,"int":0,"agi":0,"luk":0},"startingSkillId":"devour"}}""";
        assertTrue(detail(postJson("/games/create", missing).andExpect(status().isBadRequest())).contains("6 starting weapons"));
    }

    @Test
    void weaponLevelsFollowTheCharacterAndRaiseDamage() throws Exception {
        long gameId = createGameWith("devour", "male", "sword_and_shield");
        JsonNode weapon = statusOf(gameId).get("weapon");
        assertEquals("sword_and_shield", weapon.get("weaponId").asString());
        assertEquals(1, weapon.get("level").asInt());
        assertEquals(10, weapon.get("nextUnlockAtLevel").asInt());
        assertEquals(1, weapon.get("unlockedPowers").size());

        setLevel(gameId, 70);
        weapon = statusOf(gameId).get("weapon");
        assertEquals(5, weapon.get("level").asInt());
        assertEquals(1.0, weapon.get("damageMultiplier").asDouble(), "nothing multiplies the damage on top: the base itself grew");
        assertEquals(282.0, statusOf(gameId).get("combat").get("physicalAttack").asDouble(), "1.5 good weapons at level 70 is 252, plus STR 15 × 2");
        assertTrue(weapon.get("nextUnlockAtLevel").isNull());
        assertEquals(5, weapon.get("unlockedPowers").size());
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        assertTrue(calc.contains("× Level 70 against 60: 1.20"), "ten levels above the orcs: " + calc);
        assertTrue(calc.contains("needed 99 or less"), "never certain to hit: " + calc);
    }

    @Test
    void reachingAWeaponLevelUnlocksItsPower() throws Exception {
        long gameId = createGameWith("devour", "male", "archmage_staff");
        setLevel(gameId, 9);
        // Level 9 needs 2,700 XP, so a small discovery tips it over.
        jdbc.update("UPDATE dt_character SET xp = 2699 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(0, "", 10, "discovery");
        JsonNode state = submit(gameId, "I find something", 0).get("state");
        assertEquals(10, state.get("level").asInt());
        assertEquals(2, state.get("weapon").get("level").asInt());
        boolean hasLance = false;
        for (JsonNode power : getData("/state/powers?gameId=" + gameId)) {
            if (power.get("name").asString().equals("Arcane Lance")) hasLance = true;
        }
        assertTrue(hasLance);
    }

    @Test
    void katanaIgnoresArmorAndFirstStrikeCrits() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        // STR 15, DEX 10: 157 + 15 + 7.5 = 179.5. Half the orc's armor of 60 blocks 41% against a level 1 attacker, the 9-level gap
        // leaves 82%, and the crit is 220%: 179.5 × 0.595 × 0.82 × 2.2 = 193. A roll of 100 would miss, but the first strike can't.
        dice.rolls.add(100);
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        assertTrue(calc.contains("can't miss"), calc);
        assertTrue(calc.contains("armor blocks 41%"), calc);
        assertTrue(calc.contains("× Level 1 against 10: 0.82"), calc);
        assertTrue(calc.contains("First strike: automatic crit"), calc);
        assertTrue(calc.contains("Damage: 193"), calc);

        // Only the first attack of the fight gets it.
        dice.rolls.addAll(List.of(100, 1));
        String second = attackAndGetCalc(gameId, 1, action("attack", "", "High Orc 1"));
        assertFalse(second.contains("First strike"), second);
        assertTrue(second.contains("rolled 100"), second);
    }

    @Test
    void aimingWithTheKatanaAfterItsFirstStrikeStillNeedsACrit() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        dice.rolls.add(10);
        String calc = attackAndGetCalc(gameId, 1, new IntentAction("attack", "", "High Orc 1", "neck", true, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0));
        assertTrue(calc.contains("needed 57 or less"), calc);
        assertFalse(calc.contains("automatic crit"), calc);
    }

    @Test
    void katanaInstantlyKillsBelowAQuarterHpAtMaxLevel() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        setLevel(gameId, 70);
        // The first strike does about 1,800, which leaves this orc below a quarter of its max HP but alive.
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 5000, max_hp = 20000 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        assertTrue(calc.contains("instant kill"), calc);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId));
    }

    @Test
    void greatswordHitsEveryEnemy() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        for (int i = 1; i <= 3; i++) {
            assertTrue(calc.contains("Greatsword attack → High Orc " + i), calc);
            assertTrue(calc.contains("High Orc " + i + " HP 975"), calc);
        }
    }

    @Test
    void greatswordUltimateIsOncePerDayAndHitsEveryone() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        setLevel(gameId, 70);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1000000, max_hp = 1000000 WHERE game_id = ?", gameId);
        String calc = attackAndGetCalc(gameId, 0, ultimate());
        assertEquals(3, calc.split("× Ultimate 5", -1).length - 1, calc);
        String again = attackAndGetCalc(gameId, 1, ultimate());
        assertFalse(again.contains("× Ultimate"), again);
    }

    @Test
    void ultimateIsNotAvailableBeforeMaxLevel() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        String calc = attackAndGetCalc(gameId, 0, ultimate());
        assertFalse(calc.contains("× Ultimate"), calc);
    }

    @Test
    void staffTeachesASpellAndHalvesItsCost() throws Exception {
        long gameId = createGameWith("devour", "male", "archmage_staff");
        JsonNode bolt = null;
        for (JsonNode power : getData("/state/powers?gameId=" + gameId)) {
            if (power.get("name").asString().equals("Arcane Bolt")) bolt = power;
        }
        assertNotNull(bolt);
        assertEquals(15, bolt.get("cost").get("mp").asInt());
        assertEquals(1, bolt.get("elements").size(), "every spell has an element");

        String calc = attackAndGetCalc(gameId, 0, action("use_power", "Arcane Bolt", "High Orc 1"));
        assertTrue(calc.contains("Spell base 186"), "the staff's own spell grows with the avatar, × 1.3 for costing MP: " + calc);
        assertTrue(calc.contains("Ward blocks"), "the orc's ward takes some off: " + calc);
        // 100 MP, −15 for the spell, +20 at the end of the turn, capped at 100.
        assertEquals(100, statusOf(gameId).get("mp").asInt());
    }

    @Test
    void shieldBlocksAndStrikesBack() throws Exception {
        long gameId = createGameWith("devour", "male", "sword_and_shield");
        int hp = statusOf(gameId).get("hp").asInt();
        // Miss, a normal failure, then the orc it went for answers, and the shield blocks.
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        dice.rolls.addAll(List.of(100, 70, 10));
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        assertTrue(calc.contains("Shield blocks"), calc);
        assertTrue(calc.contains("Counter:"), calc);
        assertEquals(hp, statusOf(gameId).get("hp").asInt());
    }

    @Test
    void shieldSavesFromAFatalHitOncePerDayAtMaxLevel() throws Exception {
        long gameId = createGameWith("devour", "male", "sword_and_shield");
        setLevel(gameId, 70);
        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        // Miss, a normal failure, then the orc it went for answers: no block, it hits, no crit.
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        dice.rolls.addAll(List.of(100, 70, 100, 1, 100));
        JsonNode result = submitAttack(gameId, 0);
        assertFalse(result.get("isGameOver").asBoolean(), result.toString());
        assertTrue(result.get("state").get("hp").asInt() >= result.get("state").get("maxHp").asInt() / 2, result.toString());
    }

    @Test
    void demonBladeCostsHpButCannotKill() throws Exception {
        long gameId = createGameWith("devour", "male", "demon_blade");
        // The orcs are kept from acting, so only what this test is about can hurt anyone.
        jdbc.update("UPDATE dt_encounter_enemy SET statuses = 'stun:30' WHERE game_id = ?", gameId);
        int hp = statusOf(gameId).get("hp").asInt();
        String calc = attackAndGetCalc(gameId, 0, action("attack", "", "High Orc 1"));
        assertTrue(calc.contains("Demon Blade drinks 13 HP"), calc);
        assertEquals(hp - 13, statusOf(gameId).get("hp").asInt());

        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        submitAttack(gameId, 1);
        assertEquals(1, statusOf(gameId).get("hp").asInt());
    }

    @Test
    void revolverNeverMissesThenReloads() throws Exception {
        long gameId = createGameWith("devour", "male", "rift_revolver");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        // Every orc now gets its turn, so the avatar has to outlast them for this many turns.
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        for (int turn = 0; turn < 6; turn++) {
            dice.rolls.add(100);
            String calc = attackAndGetCalc(gameId, turn, action("attack", "", "High Orc 1"));
            assertTrue(calc.contains("can't miss"), calc);
            assertTrue(calc.contains("armor blocks 41%"), "it cuts through half: " + calc);
        }
        String reload = attackAndGetCalc(gameId, 6, action("attack", "", "High Orc 1"));
        assertTrue(reload.contains("reloads"), reload);
        assertFalse(reload.contains("can't miss"), reload);
        String after = attackAndGetCalc(gameId, 7, action("attack", "", "High Orc 1"));
        assertTrue(after.contains("can't miss"), after);
    }

    @Test
    void sayingYouReloadFillsTheGunAndTheSceneKnowsTheCount() throws Exception {
        long gameId = createGameWith("devour", "male", "rift_revolver");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        // Every orc now gets its turn, so the avatar has to outlast them for this many turns.
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        for (int turn = 0; turn < 4; turn++) {
            dice.rolls.add(100);
            attackAndGetCalc(gameId, turn, action("attack", "", "High Orc 1"));
        }
        assertEquals(4, flagOf(gameId, "revolver_shots_fired"));

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        // Talking about it doesn't load anything.
        submitRaw(gameId, "Keep it busy, I need a moment to reload.", 4);
        assertEquals(4, flagOf(gameId, "revolver_shots_fired"));

        submit(gameId, "I snap the cylinder open and start reloading", 5);
        assertEquals(0, flagOf(gameId, "revolver_shots_fired"));
        assertTrue(calcOf(gameId, 6).contains("reloaded"), calcOf(gameId, 6));
        assertTrue(resultsOf(gameId, 6).contains("chambers are full"), resultsOf(gameId, 6));

        submit(gameId, "I reload again", 6);
        assertTrue(calcOf(gameId, 7).contains("already full"), calcOf(gameId, 7));

        // Six shots from a full gun, none of them clicking.
        for (int turn = 7; turn < 13; turn++) {
            dice.rolls.add(100);
            String calc = attackAndGetCalc(gameId, turn, action("attack", "", "High Orc 1"));
            assertTrue(calc.contains("can't miss"), calc);
        }
    }

    @Test
    void reloadingIsOnlyForTheRevolver() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I reload", 0);
        assertFalse(calcOf(gameId, 1).contains("Rift Revolver"), calcOf(gameId, 1));
    }

    private static IntentAction handOver(String type, String item) {
        return new IntentAction(type, "", "Lenka", "", false, false, item, "", "", 0, "", false, "", "", "", false, true, 0);
    }

    @Test
    void whatTheAvatarWearsOrMakesOnTheSpotNeedsNoInventory() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        int hp = statusOf(gameId).get("hp").asInt();

        // The real report: tearing a hem to bandage someone.
        ai.intent = () -> new IntentResult(List.of(handOver("give", "hem of my shirt")));
        JsonNode torn = submit(gameId, "I tear the hem of my clothes and give it to her to bandage her wound", 0);
        assertEquals("RESOLVED", torn.get("status").asString(), torn.toString());
        assertTrue(resultsOf(gameId, 1).contains("makes do with what's at hand: hem of my shirt"), resultsOf(gameId, 1));
        assertEquals(0, getData("/state/inventory?gameId=" + gameId).size(), "nothing appears on the sheet");

        ai.intent = () -> new IntentResult(List.of(handOver("drop", "coat")));
        assertEquals("RESOLVED", submit(gameId, "I throw my coat over her", 1).get("status").asString());
        ai.intent = () -> new IntentResult(List.of(handOver("use_item", "sharp stone")));
        assertEquals("RESOLVED", submit(gameId, "I pick up a sharp stone and use it", 2).get("status").asString());

        // The AI can say so even when the words don't.
        ai.intent = () -> new IntentResult(List.of(new IntentAction("use_item", "", "", "", false, false, "branch", "", "", 0, "", false, "", "", "", false, false, 0, "", false, true)));
        assertEquals("RESOLVED", submit(gameId, "I prop the door with a branch", 3).get("status").asString());
        assertTrue(statusOf(gameId).get("hp").asInt() <= hp, "none of it heals");
    }

    @Test
    void aThrownRockOrABiteIsNoRealBlow() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'fight_rounds', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'surrendered' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        int hp = jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId);

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I pick up a rock and throw it at the orc", 0);
        assertEquals(hp, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId), "a rock doesn't execute a prisoner");
        assertTrue(resultsOf(gameId, 1).contains("kills nobody"), resultsOf(gameId, 1));

        // Fighting with the real weapon stays a real attack, even with a kick in the same breath.
        submit(gameId, "I kick it down and stab it with my katana", 1);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId));
    }

    @Test
    void theSceneIsToldWhatItHasWornOut() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        for (int turn = 0; turn < 3; turn++) {
            ai.queuedNarrations.add("She taps the tally strap and says nothing.");
            submit(gameId, "I wait", turn);
        }
        submit(gameId, "I wait", 3);
        assertTrue(ai.lastNarrateContext.contains("## Worn out"), ai.lastNarrateContext);
        assertTrue(ai.lastNarrateContext.contains("tally strap"), ai.lastNarrateContext);
    }

    @Test
    void aMageFightingToTheEndCastsInsteadOfSwingingTheStaff() throws Exception {
        long gameId = createGameWith("devour", "male", "archmage_staff");
        ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "INT", 0, "", false, "", "", "", false, false, 0, "", true)));
        dice.rolls.add(1);
        submit(gameId, "I keep casting until it falls", 0);
        assertTrue(calcOf(gameId, 1).contains("Arcane Bolt"), calcOf(gameId, 1));
        assertTrue(calcOf(gameId, 1).contains("Arcane Bolt costs"), "it costs MP: " + calcOf(gameId, 1));
    }

    @Test
    void fightingToTheEndIsNotRefusedBecauseSomeoneRanAway() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'fled' WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "", true, "", "", "", false, false, 0)));
        JsonNode result = submit(gameId, "I fight until they're all dead", 0);
        assertEquals("RESOLVED", result.get("status").asString(), result.toString());
        assertTrue(calcOf(gameId, 1).contains("Nobody here to fight"), calcOf(gameId, 1));

        // Going after that one in particular is still refused.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        assertTrue(submit(gameId, "I attack the orc that ran", 1).get("blockedReason").asString().contains("got away"));
    }

    @Test
    void buyingWithNoPriceGivesNothingForFree() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(new IntentAction("buy", "", "", "", false, false, "warm cloak", "", "", 0, "", false, "", "", "", false, true, 1)));
        assertEquals("RESOLVED", submit(gameId, "I buy a warm cloak", 0).get("status").asString());
        assertEquals(0, getData("/state/inventory?gameId=" + gameId).size());
        assertTrue(resultsOf(gameId, 1).contains("names a fair price"), resultsOf(gameId, 1));
    }

    @Test
    void whatTheSceneShowsIsAtHand() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.queuedNarrations.add("She hands you the end of the grey cord, and the prisoner tests the knot.");
        submit(gameId, "I wait", 0);
        ai.intent = () -> new IntentResult(List.of(handOver("give", "grey cord")));
        assertEquals("RESOLVED", submit(gameId, "I pass the grey cord to her", 1).get("status").asString());
        assertEquals(0, getData("/state/inventory?gameId=" + gameId).size());
        ai.intent = () -> new IntentResult(List.of(handOver("give", "water")));
        assertEquals("RESOLVED", submit(gameId, "I give it water", 2).get("status").asString());
    }

    @Test
    void lookingForSomeoneToGiveToAndPeopleAreNotGoods() throws Exception {
        long gameId = gameWithOneCorpse();
        ai.intent = () -> new IntentResult(List.of(new IntentAction("give", "", "beggar", "", false, false, "High Orc Corpse", "", "", 0, "", false, "", "", "", false, false, 1)));
        assertEquals("RESOLVED", submit(gameId, "I give it to a beggar", 1).get("status").asString());
        assertNotNull(inventoryEntry(gameId, "High Orc Corpse"), "nobody has been found to take it");
        assertTrue(resultsOf(gameId, 2).contains("looks for beggar"), resultsOf(gameId, 2));

        String name = jdbc.queryForObject("SELECT name FROM dt_character WHERE game_id = ? AND is_player = 0 LIMIT 1", String.class, gameId);
        ai.intent = () -> new IntentResult(List.of(new IntentAction("sell", "", "", "", false, false, name, "", "", 0, "", false, "", "", "", false, true, 0)));
        assertTrue(submit(gameId, "I sell them", 2).get("blockedReason").asString().contains("isn't yours to sell"));
    }

    @Test
    void befriendingAnAnimalIsNotTaming() throws Exception {
        long gameId = createGameWith("monster_sovereign", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("tame", "", "")));
        assertEquals("RESOLVED", submit(gameId, "I try to befriend the dog", 0).get("status").asString());
        assertTrue(submit(gameId, "I tame the orc", 1).get("blockedReason").asString().contains("can't tame"));
    }

    @Test
    void aSceneThatStaysPutGetsPushed() throws Exception {
        long gameId = gameWithNoFight();
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        int turn = statusTurn(gameId);
        for (int i = 0; i < 8; i++) {
            submit(gameId, "I wait", turn + i);
            assertFalse(ai.lastNarrateContext.contains("## Move things on"), "turn " + i);
        }
        submit(gameId, "I wait", turn + 8);
        assertTrue(ai.lastNarrateContext.contains("## Move things on"), ai.lastNarrateContext);
        submit(gameId, "I wait", turn + 9);
        assertFalse(ai.lastNarrateContext.contains("## Move things on"), "not every turn");

        // Time passing starts the count again.
        ai.intent = () -> new IntentResult(List.of());
        submitRaw(gameId, "/skip until morning", turn + 10);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I wait", turn + 11);
        assertFalse(ai.lastNarrateContext.contains("## Move things on"));
    }

    private int statusTurn(long gameId) throws Exception {
        return getData("/turns/history?gameId=" + gameId).get(0).get("turnNumber").asInt();
    }

    @Test
    void peopleStopAttackingSomeoneWhoGivesUpButMonstersDoNot() throws Exception {
        // Not the katana, whose first strike can't miss.
        long gameId = createGameWith("devour", "male", "greatsword");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ?", gameId);
        String name = jdbc.queryForObject("SELECT name FROM dt_character WHERE game_id = ? AND is_player = 0 LIMIT 1", String.class, gameId);
        int turn = statusTurn(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", name)));
        dice.rolls.add(100);
        submit(gameId, "I stab " + name + " in the back", turn);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId));
        int hp = statusOf(gameId).get("hp").asInt();

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I drop my sword and kneel", turn + 1);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId));
        assertEquals(hp, statusOf(gameId).get("hp").asInt(), "nobody cuts a kneeling man");
        assertTrue(resultsOf(gameId, turn + 2).contains("stop attacking"), resultsOf(gameId, turn + 2));

        long orcs = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(orcs, "I drop my sword and kneel", 0);
        assertTrue(resultsOf(orcs, 1).contains("don't take prisoners"), resultsOf(orcs, 1));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, orcs));
    }

    @Test
    void kneelingBesideSomeoneIsNotGivingUp() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I kneel beside the wounded woman", 0);
        assertFalse(resultsOf(gameId, 1).contains("tries to give up"), resultsOf(gameId, 1));
    }

    @Test
    void enemiesRunFromAreStillThereWhenTheAvatarComesBack() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(new IntentAction("flee", "", "", "", false, false, "", "", "", 0, "", false, "foot", "", "", false, false, 0)));
        dice.rolls.add(1);
        submit(gameId, "I run away", 0);
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND morale_state = 'left_behind'", Integer.class, gameId));

        // Running somewhere else doesn't make them vanish.
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "Dry Creek", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        submit(gameId, "I keep running down the creek", 1);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND morale_state = 'left_behind'", Integer.class, gameId));
        String ally = jdbc.queryForObject("SELECT name FROM dt_character WHERE game_id = ? AND is_player = 0 LIMIT 1", String.class, gameId);

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        dice.rolls.add(100);
        JsonNode back = submit(gameId, "I go back and attack the orc", 2);
        assertEquals("RESOLVED", back.get("status").asString(), back.toString());
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId), "the same three, not a new one");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND name = ? AND scene_ally = 1", Integer.class, gameId, ally), "their allies are still there");
    }

    @Test
    void aVagueAttackDoesNotGoAfterSomeoneOutOfTheFight() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'surrendered' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'fled' WHERE game_id = ? AND label IN ('High Orc 2', 'High Orc 3')", gameId);

        // The real case: "I shoot again" executed a prisoner, then was refused because another had run away.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I swing again", 0);
        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId));
        assertTrue(jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId) > 0, "the prisoner lives");
        assertTrue(resultsOf(gameId, 1).contains("it hits nobody"), resultsOf(gameId, 1));

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 2")));
        assertEquals("RESOLVED", submit(gameId, "I swing again", 1).get("status").asString());

        // Meaning them still works, in the player's words.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I kill him where he kneels", 2);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 2")));
        assertTrue(submit(gameId, "I chase the orc that ran", 3).get("blockedReason").asString().contains("got away"));
    }

    @Test
    void aWoundIsKeptForTheNarratorAndHiddenFromTheOptions() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        String wound = "He sold his brother's debt to save himself, so he now pays every bill the day it comes.";
        NpcSpec dorrick = new NpcSpec("Dorrick Vane", "male", 35, false, "a stolen coat", "coin", "work", "cowardly", "indifferent", "bandit leader", 5, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "", "recurring");
        ai.nextCard = new NpcCard("Dorrick Vane", "calls everyone friend", List.of("Friend, friend."), "to leave this road", "dying", "nothing", "talks faster", "offers money", "trouble", "flee", "", "confident", "proud", "", List.of(), wound);
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(), "", 10, List.of(dorrick), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new EncounterSpawn("High Orc", 1, "Dorrick Vane")), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        cardsAlreadyWritten(gameId);
        turnKeepingExtraction(gameId, 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        ai.nextCard = null;
        assertEquals(wound, jdbc.queryForObject("SELECT wound FROM dt_character WHERE game_id = ? AND name = 'Dorrick Vane'", String.class, gameId));

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I look at Dorrick Vane", 1);
        assertTrue(ai.lastNarrateContext.contains(wound), ai.lastNarrateContext);
        assertFalse(ai.lastOptionsView.contains(wound), "the player's suggestions can't give it away");
    }

    private static IntentAction useTimeStop() {
        return new IntentAction("use_power", "Time Stop", "", "", false, false, "", "", "", 0, "", false, "", "", "", false, false, 0);
    }

    @Test
    void stoppedTimeCountsDownTheBlowsItCanPayFor() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_character SET mp = 80 WHERE game_id = ? AND is_player = 1", gameId);
        IntentAction untilDead = new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", true);
        ai.intent = () -> new IntentResult(List.of(useTimeStop(), untilDead));
        submit(gameId, "I stop time and cut it until it dies", 0);

        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("hold time still for 3 blows"), "the katana's first strike is free: " + results);
        assertTrue(results.contains("hold time still for 2 more blows"), results);
        assertTrue(results.contains("for one more blow"), results);
        assertTrue(results.contains("that was the last blow"), results);
        assertTrue(results.indexOf("for 3 blows") < results.indexOf("for 2 more blows") && results.indexOf("for 2 more blows") < results.indexOf("one more blow") && results.indexOf("one more blow") < results.indexOf("the last blow"), "in order: " + results);
    }

    @Test
    void theRevolverCountsItsLastRoundsOnly() throws Exception {
        long gameId = createGameWith("devour", "male", "rift_revolver");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        // The orcs are kept from acting, so only what this test is about can hurt anyone.
        jdbc.update("UPDATE dt_encounter_enemy SET statuses = 'stun:30' WHERE game_id = ?", gameId);
        for (int turn = 0; turn < 3; turn++) {
            dice.rolls.add(100);
            attackAndGetCalc(gameId, turn, action("attack", "", "High Orc 1"));
            assertFalse(resultsOf(gameId, turn + 1).contains("Countdown"), resultsOf(gameId, turn + 1));
        }
        dice.rolls.add(100);
        attackAndGetCalc(gameId, 3, action("attack", "", "High Orc 1"));
        assertTrue(resultsOf(gameId, 4).contains("leaves 2 rounds"), resultsOf(gameId, 4));
        dice.rolls.add(100);
        attackAndGetCalc(gameId, 4, action("attack", "", "High Orc 1"));
        assertTrue(resultsOf(gameId, 5).contains("leaves one round"), resultsOf(gameId, 5));
        dice.rolls.add(100);
        attackAndGetCalc(gameId, 5, action("attack", "", "High Orc 1"));
        assertTrue(resultsOf(gameId, 6).contains("last round"), resultsOf(gameId, 6));
    }

    @Test
    void aWarningComesOnlyWhenTheAvatarIsReallyCloseToDying() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        // An orc of the avatar's own level, so its blow is the plain one this test is about.
        jdbc.update("UPDATE dt_monster SET level = 1 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        for (int turn = 0; turn < 8 && !resultsHaveHit(gameId, turn); turn++) {
            submit(gameId, "I wait", turn);
            if (resultsHaveHit(gameId, turn + 1)) {
                assertFalse(resultsOf(gameId, turn + 1).contains("Countdown"), "a healthy avatar isn't warned: " + resultsOf(gameId, turn + 1));
                jdbc.update("UPDATE dt_character SET hp = 150 WHERE game_id = ? AND is_player = 1", gameId);
                submitUntilHit(gameId, turn + 1);
                return;
            }
        }
        fail("no enemy ever hit the avatar");
    }

    private boolean resultsHaveHit(long gameId, int turn) throws Exception {
        return turn > 0 && calcOf(gameId, turn).contains("Damage to you");
    }

    private void submitUntilHit(long gameId, int turn) throws Exception {
        for (int t = turn; t < turn + 8; t++) {
            jdbc.update("UPDATE dt_character SET hp = 100 WHERE game_id = ? AND is_player = 1", gameId);
            submit(gameId, "I wait", t);
            if (resultsHaveHit(gameId, t + 1)) {
                assertTrue(resultsOf(gameId, t + 1).contains("Countdown: one more hit like that will bring the avatar down"), resultsOf(gameId, t + 1));
                return;
            }
        }
        fail("no enemy ever hit the avatar");
    }

    @Test
    void whatIsKilledInStoppedTimeOnlyFallsWhenTimeStarts() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 10 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        IntentAction kill = new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", true);
        ai.intent = () -> new IntentResult(List.of(useTimeStop(), kill));
        submit(gameId, "I stop time and cut it until it dies", 0);

        String results = resultsOf(gameId, 1);
        int starts = results.indexOf("Time starts again here");
        assertTrue(starts > 0, results);
        String frozen = results.substring(0, starts);
        assertFalse(frozen.contains("and it falls"), frozen);
        assertFalse(frozen.contains("High Orc 1 is dead"), frozen);
        assertTrue(frozen.contains("the body stays exactly where it is"), frozen);
        assertTrue(results.substring(starts).contains("High Orc 1 falls dead"), results);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId), "the kill itself still counts");
    }

    @Test
    void aBeheadingInStoppedTimeOnlyShowsWhenTimeStarts() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 10 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        IntentAction kill = new IntentAction("attack", "", "High Orc 1", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", true);
        ai.intent = () -> new IntentResult(List.of(useTimeStop(), kill));
        submit(gameId, "I stop time, cut its neck until it dies and behead it", 0);

        String results = resultsOf(gameId, 1);
        int wrote = results.indexOf("behead it");
        int stays = results.indexOf("stays exactly in place on the frozen body");
        int starts = results.indexOf("Time starts again here");
        int falls = results.indexOf("High Orc 1 falls dead");
        int comesAway = results.indexOf("comes away as the body goes down");
        assertTrue(wrote > 0 && wrote < stays && stays < starts && starts < falls && falls < comesAway, "in order: " + results);
        assertTrue(results.contains("How did that stranger get over there"), "witnesses talk like people: " + results);
    }

    @Test
    void whatThePlayerWroteGoesWithAnOrdinaryKill() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 10 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I cut it down and behead it", 0);
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("I cut it down and behead it"), results);
        assertFalse(results.contains("stays exactly in place"), "time isn't stopped: " + results);
    }

    private static IntentAction limbBlow(String target, String limb) {
        return new IntentAction("attack", "", target, limb, true, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0);
    }

    /** One enemy, with nobody else around to finish it or get in the way of the numbers. */
    private long loneOrc(String weapon, int hp, int maxHp) throws Exception {
        long gameId = createGameWith("devour", "male", weapon);
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = ?, max_hp = ? WHERE game_id = ? AND label = 'High Orc 1'", hp, maxHp, gameId);
        return gameId;
    }

    private static ExtractionResult learning(PowerSpec power) throws Exception {
        return extractionWith("powersLearned", List.of(power));
    }

    private static ExtractionResult extractionWith(String field, Object value) throws Exception {
        ExtractionResult base = emptyExtraction(0, "", 0, "");
        var parts = ExtractionResult.class.getRecordComponents();
        Object[] values = new Object[parts.length];
        Class<?>[] types = new Class<?>[parts.length];
        for (int i = 0; i < parts.length; i++) {
            types[i] = parts[i].getType();
            values[i] = field.equals(parts[i].getName()) ? value : parts[i].getAccessor().invoke(base);
        }
        return ExtractionResult.class.getDeclaredConstructor(types).newInstance(values);
    }

    @Test
    void theNarratorIsToldExactlyWhatEveryoneCanFightWith() throws Exception {
        long gameId = createGame("devour", "male");
        long seline = npcId(gameId, "Seline");
        jdbc.update("UPDATE dt_character SET gear = 'hunting spear', card_tier = 'major', card_written = 1 WHERE id = ?", seline);
        giveSkill(gameId, "Seline", "Spear Thrust", "strike", "basic", "");
        submitHarmlessTurn(gameId);
        String context = ai.lastNarrateContext;
        assertTrue(context.contains("carries: hunting spear"), context);
        assertTrue(context.contains("their only skills: Spear Thrust (damage)"), context);
        assertTrue(context.contains("no skills"), "someone with none is told so: " + context);
        assertTrue(context.contains("Fights with: ") || context.contains("Fights with no weapon"), context);
        assertTrue(context.contains(". No skills"), "the orcs have none: " + context);
    }

    @Test
    void anEnemyWhoLostItsWeaponArmHasDroppedItsWeapon() throws Exception {
        long gameId = loneOrc("katana", 500, 500);
        String weapon = jdbc.queryForObject("SELECT JSON_UNQUOTE(JSON_EXTRACT(m.definition, '$.weaponName')) FROM dt_encounter_enemy e JOIN dt_monster m ON m.id = e.monster_id WHERE e.game_id = ? AND e.label = 'High Orc 1'", String.class, gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        submitHarmlessTurn(gameId);
        assertTrue(ai.lastNarrateContext.contains("Has dropped its " + weapon), ai.lastNarrateContext);
    }

    @Test
    void aMonstersSkillsComeFromTheAiAndShowOnItsSheet() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("UPDATE dt_character SET level = 45 WHERE game_id = ? AND is_player = 1", gameId);
        ai.describedEnemies = List.of(new MonsterSpec("Goblin", 8, "weak", new AttrsSpec(5, 5, 5, 3, 5, 3), "", "", "", List.of(), "Rusty knife", 5, 5, "cowardly", true, "people",
                List.of(new SkillSpec("Poison Spit", "elemental_bolt", "ultimate", "dark", "A wad of black spit."), new SkillSpec("Nonsense", "laser", "basic", "", ""))));
        try {
            ai.intent = () -> new IntentResult(List.of(action("attack", "", "goblin")));
            submit(gameId, "*I attack the goblin*", 0);
            long goblin = enemyId(gameId, "Goblin");
            reveal(gameId, "enemy", goblin, "skills").andExpect(status().isOk());
            String skills = sectionOf(sheetOf(gameId, "enemy", goblin), "skills").toString();
            assertTrue(skills.contains("Poison Spit") && skills.contains("Leaves the target poisoned"), skills);
            assertFalse(skills.contains("Nonsense"), "no template, no skill: " + skills);
            assertTrue(jdbc.queryForObject("SELECT definition FROM dt_power WHERE game_id = ? AND code = 'poison_spit'", String.class, gameId).contains("\"tier\":\"basic\""), "a level 8 goblin can't have an ultimate skill");
        } finally {
            ai.describedEnemies = List.of();
        }
    }

    @Test
    void anNpcsGearChangesOnlyWhenTheStoryChangesIt() throws Exception {
        long gameId = createGame("devour", "male");
        long seline = npcId(gameId, "Seline");
        jdbc.update("UPDATE dt_character SET gear = 'hunting spear' WHERE id = ?", seline);
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "calm", "calm", "", "", "", "")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 0);
        assertEquals("hunting spear", jdbc.queryForObject("SELECT gear FROM dt_character WHERE id = ?", String.class, seline));
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "calm", "calm", "", "", "", "orc cleaver")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 1);
        assertEquals("orc cleaver", jdbc.queryForObject("SELECT gear FROM dt_character WHERE id = ?", String.class, seline));
    }

    @Test
    void skillCopyOnlyLearnsWhatIsReallyOnSomeonesSheet() throws Exception {
        long gameId = createGame("skill_copy", "male");
        ExtractionResult sawIt = learning(new PowerSpec("Flame Lash", "bolt", "basic", "fire", "A whip of fire.", "observed"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> sawIt;
        submit(gameId, "*I watch*", 0);
        assertFalse(getData("/state/powers?gameId=" + gameId).toString().contains("Flame Lash"), "the scene only said so");

        giveSkill(gameId, "Seline", "Flame Lash", "bolt", "basic", "fire");
        submit(gameId, "*I watch again*", 1);
        assertTrue(getData("/state/powers?gameId=" + gameId).toString().contains("Flame Lash"));
    }

    @org.springframework.beans.factory.annotation.Autowired
    com.cerouno.mythrift.games.ng.engine.WorldRegistrar registrar;
    @org.springframework.beans.factory.annotation.Autowired
    com.cerouno.mythrift.games.ng.engine.GameStore gameStore;

    private void giveSkill(long gameId, String name, String skill, String template, String tier, String element) {
        var game = gameStore.games.findById(gameId).orElseThrow();
        var power = registrar.registerSkill(game, skill, template, tier, element, "");
        var person = gameStore.findNpc(gameId, name).orElseThrow();
        registrar.addPower(game, person, power, "story_event", 0);
    }

    private void giveOrcSkill(long gameId, String skill, String template, String element) {
        registrar.registerSkill(gameStore.games.findById(gameId).orElseThrow(), skill, template, "basic", element, "");
        jdbc.update("UPDATE dt_monster m JOIN dt_encounter_enemy e ON e.monster_id = m.id SET m.definition = JSON_SET(m.definition, '$.skills', JSON_ARRAY(?)) WHERE e.game_id = ? AND e.label = 'High Orc 1'", skill, gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ? AND label = 'High Orc 1'", gameId);
    }

    private void everyRollIsOne() {
        for (int i = 0; i < 60; i++) dice.rolls.add(1);
    }

    private String orcStatuses(long gameId) {
        return jdbc.queryForObject("SELECT statuses FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId);
    }

    @Test
    void aFireSpellBurnsOverTimeAndHasACooldown() throws Exception {
        long gameId = createGameWith("elemental_sovereign", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 900, max_hp = 900, template_code = NULL WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_character SET int_stat = 20 WHERE game_id = ? AND is_player = 1", gameId);

        ExtractionResult learned = learning(new PowerSpec("Fireball", "elemental_bolt", "basic", "fire", "A ball of fire.", "training"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> learned;
        submit(gameId, "*I study*", 0);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        JsonNode fireball = null;
        for (JsonNode power : getData("/state/powers?gameId=" + gameId)) {
            if ("Fireball".equals(power.get("name").asString())) fireball = power;
        }
        assertNotNull(fireball);
        assertEquals(20, fireball.get("cost").get("mp").asInt(), "the template sets the cost");

        ai.intent = () -> new IntentResult(List.of(action("use_power", "Fireball", "High Orc 1")));
        JsonNode result = submit(gameId, "*I throw a fireball*", 1);
        assertTrue(resultsOf(gameId, 2).contains("High Orc 1 is now burning"), resultsOf(gameId, 2));
        assertTrue(orcStatuses(gameId).startsWith("burn:2:"), "it ticks once on the turn it lands: " + orcStatuses(gameId));
        int burn = Integer.parseInt(orcStatuses(gameId).split(":")[2]);
        assertTrue(burn >= 16 && burn < 36, "a quarter of the spell's power, and the orc is weak to fire. It isn't a share of its 900 HP: " + burn);
        assertTrue(calcOf(gameId, 2).contains("High Orc 1 suffers Burn: HP"), calcOf(gameId, 2));
        assertTrue(result.get("fightReport").toString().contains("burning"), result.toString());

        JsonNode tooSoon = submit(gameId, "*I throw another*", 2);
        assertEquals("BLOCKED", tooSoon.get("status").asString(), "still cooling down");
    }

    private int burnOnAvatar(long gameId) {
        return jdbc.queryForObject("SELECT a.damage_per_turn FROM dt_active_status a JOIN dt_status_effect s ON s.id = a.status_effect_id JOIN dt_character c ON c.id = a.character_id WHERE c.game_id = ? AND c.is_player = 1 AND s.code = 'burn'", Integer.class, gameId);
    }

    @Test
    void affinityLowersABurnJustAsItLowersTheSpell() throws Exception {
        long plain = loneOrc("katana", 900, 900);
        giveOrcSkill(plain, "Fire Spit", "elemental_bolt", "fire");
        jdbc.update("DELETE a FROM dt_element_affinity a JOIN dt_character c ON c.id = a.character_id WHERE c.game_id = ? AND c.is_player = 1 AND a.element = 'fire'", plain);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        everyRollIsOne();
        submit(plain, "*I wait*", 0);
        assertEquals(18, burnOnAvatar(plain), "the spell grows with the level 10 orc: 1.3 × 0.8 × 60 = 62, + INT 5 × 2, and a quarter of that");

        long resistant = loneOrc("katana", 900, 900);
        giveOrcSkill(resistant, "Fire Spit", "elemental_bolt", "fire");
        jdbc.update("UPDATE dt_element_affinity a JOIN dt_character c ON c.id = a.character_id SET a.affinity = 0 WHERE c.game_id = ? AND c.is_player = 1", resistant);
        var game = gameStore.games.findById(resistant).orElseThrow();
        var avatar = gameStore.characters.findById(jdbc.queryForObject("SELECT id FROM dt_character WHERE game_id = ? AND is_player = 1", Long.class, resistant)).orElseThrow();
        gameStore.addAffinity(game, avatar, "fire", 100);
        dice.rolls.clear();
        everyRollIsOne();
        submit(resistant, "*I wait*", 0);
        assertEquals(9, burnOnAvatar(resistant), "half resisted at full affinity");
    }

    @Test
    void aBurnFromTheStoryHasNoCasterAndIsntAShareOfHp() throws Exception {
        long gameId = gameWithNoFight();
        ExtractionResult burned = extractionWith("statusesApplied", List.of(new StatusSpec("avatar", "Burn", "damage_over_time", "fire", 3, 5, "", "rest")));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> burned;
        submit(gameId, "*I touch the coals*", 0);
        assertEquals(8, burnOnAvatar(gameId));
    }

    @Test
    void aLostLimbBleedsByTheSameRuleAsASkill() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "right arm")));
        submit(gameId, "*I cut off its arm*", 0);
        assertEquals("right arm:cut off", injuriesOf(gameId));
        String statuses = jdbc.queryForObject("SELECT statuses FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId);
        assertTrue(statuses.startsWith("bleed:3:"), "a 3-turn bleed, which starts next turn: " + statuses);
        int perTurn = Integer.parseInt(statuses.split(":")[2]);
        assertEquals(36, perTurn, "a fifth of the katana's 179.5 attack power, not a share of 900 HP");
        assertFalse(calcOf(gameId, 1).contains("High Orc 1 suffers Bleed"), calcOf(gameId, 1));

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        int before = orcHp(gameId);
        submit(gameId, "I wait", 1);
        assertEquals(before - perTurn, orcHp(gameId));
    }

    @Test
    void aBurnCanFinishAnEnemyAndCloseTheFight() throws Exception {
        long gameId = loneOrc("katana", 1, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET statuses = 'burn:2:5' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "*I wait*", 0);
        assertTrue(resultsOf(gameId, 1).contains("dies of its wounds"), resultsOf(gameId, 1));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId));
    }

    @Test
    void aStunnedEnemyLosesItsAttack() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET statuses = 'stun:1', template_code = NULL WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        int hp = jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "*I wait*", 0);
        assertTrue(resultsOf(gameId, 1).contains("can't act this moment"), resultsOf(gameId, 1));
        assertEquals(hp, jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId));
        assertNull(orcStatuses(gameId), "it wears off");
    }

    @Test
    void aMonsterUsesOnlyItsOwnSkillAndWaitsForTheCooldown() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        giveOrcSkill(gameId, "Fire Spit", "elemental_bolt", "fire");
        // Every roll here is a perfect one for the orc as well, so the avatar has to be able to outlast them.
        jdbc.update("UPDATE dt_character SET vit_stat = 300, hp = 3000 WHERE game_id = ? AND is_player = 1", gameId);
        int hp = jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));

        everyRollIsOne();
        submit(gameId, "*I wait*", 0);
        assertTrue(calcOf(gameId, 1).contains("High Orc 1 uses Fire Spit"), calcOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("The avatar is now burning"), resultsOf(gameId, 1));
        assertTrue(jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId) < hp);
        assertTrue(getData("/state/status?gameId=" + gameId).get("statuses").toString().contains("Burn"));

        dice.rolls.clear();
        everyRollIsOne();
        submit(gameId, "*I wait*", 1);
        assertFalse(calcOf(gameId, 2).contains("uses Fire Spit"), "cooling down: " + calcOf(gameId, 2));
        dice.rolls.clear();
        everyRollIsOne();
        submit(gameId, "*I wait*", 2);
        assertFalse(calcOf(gameId, 3).contains("uses Fire Spit"), "still cooling down: " + calcOf(gameId, 3));
        dice.rolls.clear();
        everyRollIsOne();
        submit(gameId, "*I wait*", 3);
        assertTrue(calcOf(gameId, 4).contains("uses Fire Spit"), "ready again: " + calcOf(gameId, 4));
    }

    @Test
    void aMonsterWithoutItsWeaponArmCantUseAPhysicalSkill() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        giveOrcSkill(gameId, "Cleave", "heavy_strike", "");
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        everyRollIsOne();
        submit(gameId, "*I wait*", 0);
        assertFalse(calcOf(gameId, 1).contains("uses Cleave"), calcOf(gameId, 1));
    }

    @Test
    void anAllyUsesTheirSkillInsteadOfAPlainBlow() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_character SET scene_ally = 1 WHERE id = ?", npcId(gameId, "Seline"));
        giveSkill(gameId, "Seline", "Spear Thrust", "strike", "basic", "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        everyRollIsOne();
        submit(gameId, "*I wait*", 0);
        assertTrue(calcOf(gameId, 1).contains("Ally Seline: Spear Thrust → High Orc 1 hit for"), calcOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("Seline uses Spear Thrust"), resultsOf(gameId, 1));
    }

    @Test
    void anAllyHealsWhoeverIsHurtMost() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_character SET scene_ally = 1 WHERE id = ?", npcId(gameId, "Seline"));
        jdbc.update("UPDATE dt_character SET hp = 100 WHERE game_id = ? AND is_player = 1", gameId);
        giveSkill(gameId, "Seline", "Mend", "heal", "basic", "water");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        everyRollIsOne();
        submit(gameId, "*I wait*", 0);
        assertTrue(calcOf(gameId, 1).contains("Ally Seline uses Mend on"), calcOf(gameId, 1));
    }

    @Test
    void aSkillThatFitsNoTemplateIsntLearned() throws Exception {
        long gameId = createGame("devour", "male");
        ExtractionResult learned = learning(new PowerSpec("World Ender", "laser", "ultimate", "fire", "", "training"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> learned;
        submit(gameId, "*I study*", 0);
        assertFalse(getData("/state/powers?gameId=" + gameId).toString().contains("World Ender"));
    }

    @Test
    void everyEnemyGetsItsTurnEvenWhenTheAvatarHits() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I cut the orc*", 0);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Enemies act"), calc);
        assertEquals(3, calc.split("strikes back", -1).length - 1, "all three orcs act, though the avatar's blow landed: " + calc);
    }

    @Test
    void defendingMakesTheBlowsHarderToLandAndWeaker() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
        IntentAction guard = new IntentAction("other", "", "", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", false, false, true);
        ai.intent = () -> new IntentResult(List.of(guard));
        dice.rolls.addAll(List.of(1, 100));
        submit(gameId, "*I raise my guard*", 0);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("needed 88 or less"), "86 to hit, +27 for being 9 levels above, less 25 for defending: " + calc);
        double full = (25 + 42 * 2) * (1 - 18.0 / 98) * 1.18;
        assertTrue(calc.contains("Damage to you: " + Math.round(full * 0.5)), "half of the usual " + Math.round(full) + ": " + calc);
    }

    @Test
    void defendingCostsStaminaAndTooTiredMeansNoGuard() throws Exception {
        long gameId = loneOrc("katana", 900, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
        IntentAction guard = new IntentAction("other", "", "", "", false, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", false, false, true);
        ai.intent = () -> new IntentResult(List.of(guard));
        int before = staminaOf(gameId);
        submit(gameId, "*I raise my guard*", 0);
        assertEquals(before - 10, staminaOf(gameId), calcOf(gameId, 1));

        jdbc.update("UPDATE dt_character SET stamina = 5 WHERE game_id = ? AND is_player = 1", gameId);
        submit(gameId, "*I raise my guard*", 1);
        String calc = calcOf(gameId, 2);
        assertTrue(calc.contains("Too tired to keep a guard up"), calc);
        assertEquals(5, staminaOf(gameId), "nothing spent on a guard that didn't hold");
    }

    @Test
    void aHeavyAttackLandsHarderButIsEasierToDodge() throws Exception {
        java.util.function.Function<Boolean, String> swing = heavy -> {
            try {
                long gameId = loneOrc("katana", 5000, 5000);
                jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
                jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'weapon_first_strike_used', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
                int before = staminaOf(gameId);
                ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc 1", "", false, heavy, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0)));
                dice.rolls.addAll(List.of(1, 100));
                submit(gameId, "*I swing*", 0);
                return calcOf(gameId, 1) + "\nSPENT " + (before - staminaOf(gameId));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
        String plain = swing.apply(false);
        String heavy = swing.apply(true);
        java.util.function.BiFunction<String, String, Integer> num = (text, regex) -> Integer.parseInt(text.replaceAll("(?s).*?" + regex + ".*", "$1"));
        assertEquals(num.apply(plain, "needed (\\d+) or less") - 10, (int) num.apply(heavy, "needed (\\d+) or less"), heavy);
        int plainDamage = num.apply(plain, "Damage: (\\d+)");
        int heavyDamage = num.apply(heavy, "Damage: (\\d+)");
        assertTrue(Math.abs(heavyDamage - plainDamage * 1.3) <= 1, plainDamage + " → " + heavyDamage);
        assertTrue(heavy.contains("SPENT 20"), heavy);
        assertTrue(plain.contains("SPENT 0"), "a plain swing is free: " + plain);
    }

    private int staminaOf(long gameId) {
        return jdbc.queryForObject("SELECT stamina FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId);
    }

    @Test
    void anEnemyStruckInStoppedTimeLosesItsTurn() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 5000, max_hp = 5000, template_code = NULL WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1")));
        submit(gameId, "*I stop time and cut the orc*", 0);
        assertTrue(resultsOf(gameId, 1).contains("reeling from wounds that appeared from nowhere"), resultsOf(gameId, 1));
        assertFalse(calcOf(gameId, 1).contains("strikes back"), calcOf(gameId, 1));
    }

    @Test
    void aBadlyHurtEnemyMayHangBack() throws Exception {
        long gameId = loneOrc("katana", 100, 900);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'hungry_conscript' WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        // The first exchange has no morale roll, so the first roll is whether it hangs back.
        dice.rolls.add(1);
        submit(gameId, "*I wait*", 0);
        assertTrue(calcOf(gameId, 1).contains("hangs back, badly hurt"), calcOf(gameId, 1));
    }

    @Test
    void armorWeightSplitsArmorAndWard() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        List<ItemSpec> gear = List.of(
                new ItemSpec("Plate Cuirass", "armor", "common", 100, 1, "loot", "", 0, "", false, 5, "body", "", "", "heavy"),
                new ItemSpec("Grey Robe", "armor", "common", 100, 1, "loot", "", 0, "", false, 5, "body", "", "", "cloth"),
                new ItemSpec("Warding Charm", "artifact", "common", 100, 1, "loot", "", 0, "", false, 0, "accessory", "", "", ""));
        ExtractionResult found = extractionWith("itemsGained", gear);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> found;
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        submit(gameId, "*I loot the camp*", 0);
        java.util.Map<String, int[]> seen = new java.util.HashMap<>();
        for (JsonNode item : getData("/state/inventory?gameId=" + gameId)) {
            seen.put(item.get("name").asString(), new int[]{item.get("armorBase").asInt(), item.get("wardBase").asInt()});
        }
        // A level 1 body piece is worth half of a common set of 12: 6.
        assertArrayEquals(new int[]{6, 1}, seen.get("Plate Cuirass"), "plate is nearly all armor");
        assertArrayEquals(new int[]{1, 6}, seen.get("Grey Robe"), "a robe is nearly all ward");
        assertArrayEquals(new int[]{0, 2}, seen.get("Warding Charm"), "a charm only wards");
    }

    @Test
    void theStatusPanelShowsWard() throws Exception {
        // INT 10 + LUK 7, and no gear.
        JsonNode combat = statusOf(createGameWith("devour", "male", "katana")).get("combat");
        assertEquals(17.0, combat.get("wardRating").asDouble());
        assertEquals(27.9, combat.get("spellMitigationPercent").asDouble(), "17 / (17 + 44)");
    }

    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.transaction.PlatformTransactionManager transactions;

    /** The registrar works inside a turn's transaction, so a test calling it directly needs one too. */
    private <R> R inTx(java.util.function.Supplier<R> work) {
        return new org.springframework.transaction.support.TransactionTemplate(transactions).execute(status -> work.get());
    }

    private com.cerouno.mythrift.games.ng.entity.DtCharacter avatarOf(long gameId) {
        return gameStore.characters.findById(jdbc.queryForObject("SELECT id FROM dt_character WHERE game_id = ? AND is_player = 1", Long.class, gameId)).orElseThrow();
    }

    private MonsterSpec monsterSpec(String name, int level, int weapon, int levelMin, int levelMax) {
        return new MonsterSpec(name, level, "normal", new AttrsSpec(20, 20, 20, 20, 20, 20), "", "", "", List.of(), "claws", weapon, 0, "hungry", false, "beast", List.of(), levelMin, levelMax);
    }

    private NpcSpec npcSpec(String name, String occupation, int level, String importance, boolean hidden) {
        return new NpcSpec(name, "male", 40, false, "plain", "", "", "calm", "indifferent", occupation, level, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "",
                importance, "", List.of(), hidden);
    }

    @Test
    void aKindKeepsItsLevelsWhereverItTurnsUp() throws Exception {
        long gameId = gameWithNoFight();
        var dragon = inTx(() -> registrar.registerMonster(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), monsterSpec("Ancient Dragon", 5, 0, 0, 0)));
        assertTrue(dragon.getLevel() >= 60, "a dragon in a low place is still a dragon: " + dragon.getLevel());
        var goblin = inTx(() -> registrar.registerMonster(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), monsterSpec("Goblin", 40, 200, 0, 0)));
        assertTrue(goblin.getLevel() <= 6, "a goblin is never level 40: " + goblin.getLevel());
        int weapon = GameDefs.read(goblin.getDefinition(), GameDefs.MonsterDef.class).weaponBase();
        assertEquals(MonsterKinds.weaponCap(goblin.getLevel()), weapon, "a common weapon of its level, not the AI's 200");
        var invented = inTx(() -> registrar.registerMonster(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), monsterSpec("Moss Beast", 30, 10, 5, 60)));
        assertEquals(5, invented.getLevelMin());
        assertEquals(15, invented.getLevelMax(), "a kind the AI makes up is at most 10 levels wide");
        assertTrue(invented.getLevel() >= 8 && invented.getLevel() <= 15, "inside its own range, where it meets the place's 8 to 14: " + invented.getLevel());
    }

    @Test
    void eachEnemyRollsItsOwnLevelAndStatsWithinItsKind() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("UPDATE dt_location SET level_min = 1, level_max = 50 WHERE game_id = ?", gameId);
        inTx(() -> {
            var game = gameStore.games.findById(gameId).orElseThrow();
            registrar.spawnEnemies(game, registrar.registerMonster(game, avatarOf(gameId), monsterSpec("Orc", 8, 20, 0, 0)), 5);
            return null;
        });
        List<java.util.Map<String, Object>> rows = jdbc.queryForList("SELECT level, stats, max_hp FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", gameId);
        assertEquals(5, rows.size());
        java.util.Set<String> different = new java.util.HashSet<>();
        for (var row : rows) {
            int level = ((Number) row.get("level")).intValue();
            assertTrue(level >= 6 && level <= 10 + MonsterKinds.anomalyOvershoot(6, 10), "an orc stays an orc: " + level);
            assertNotNull(row.get("stats"));
            different.add(row.get("stats") + "/" + level);
        }
        assertTrue(different.size() > 1, "no two orcs need be alike: " + different);
    }

    @Test
    void thePrologueOrcsAreExactlyAsWritten() throws Exception {
        long gameId = createGame("devour", "male");
        for (var row : jdbc.queryForList("SELECT level, stats, max_hp FROM dt_encounter_enemy WHERE game_id = ?", gameId)) {
            assertNull(row.get("level"));
            assertNull(row.get("stats"));
            assertEquals(975, ((Number) row.get("max_hp")).intValue());
        }
        assertEquals(10, jdbc.queryForObject("SELECT level_min FROM dt_monster WHERE game_id = ? AND code = 'high_orc'", Integer.class, gameId));
        for (int level : jdbc.queryForList("SELECT level FROM dt_character WHERE game_id = ? AND is_player = 0", Integer.class, gameId)) {
            assertTrue(level >= 8 && level <= 12, "the engine sets the party's levels: " + level);
        }
    }

    @Test
    void aJobDecidesHowStrongSomeoneCanBeAndAPlaceHoldsFewStrongPeople() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("UPDATE dt_location SET type = 'village' WHERE game_id = ?", gameId);
        java.util.function.Function<NpcSpec, Integer> meet = spec -> inTx(() -> registrar.registerNpc(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), spec, null).getLevel());
        assertEquals(5, (int) meet.apply(npcSpec("Bram", "shop vendor", 60, "background", false)));
        assertEquals(40, (int) meet.apply(npcSpec("Old Hald", "retired captain", 40, "recurring", false)));
        assertEquals(34, (int) meet.apply(npcSpec("Young Hald", "captain", 40, "recurring", false)),
                "a village holds one person of rank C or above");

        assertEquals(85, (int) meet.apply(npcSpec("Marta", "shopkeeper", 85, "major", true)), "a retired S-rank adventurer can keep a shop, as a secret of the story");
        assertEquals(5, (int) meet.apply(npcSpec("Pell", "shopkeeper", 85, "major", true)),
                "but only one such secret in a place");
        assertEquals(5, (int) meet.apply(npcSpec("Tobin", "shopkeeper", 85, "background", true)),
                "and only for someone who matters to the story");
    }

    private ExtractionResult postsQuests(QuestSpec... quests) throws Exception {
        return extractionWith("newQuests", List.of(quests));
    }

    private static IntentAction register(boolean clerkHere) {
        return new IntentAction("register", "", "", "", false, false, "", "", "", 0, "", false, "", "", "", false, clerkHere, 0);
    }

    private static QuestSpec guildJob(String title, String place, String rank) {
        return new QuestSpec(title, "", place, rank, "Do the job", 100, 0, "available", true);
    }

    @Test
    void theGuildGivesItsJobsOnlyToMembersByGuildRank() throws Exception {
        long gameId = gameWithNoFight();
        String place = jdbc.queryForObject("SELECT name FROM dt_location WHERE game_id = ? LIMIT 1", String.class, gameId);
        jdbc.update("UPDATE dt_location SET type = 'city' WHERE game_id = ?", gameId);
        // Strong enough for rank C by level, but a newcomer to the Guild.
        jdbc.update("UPDATE dt_character SET money_cp = 100, level = 30 WHERE game_id = ? AND is_player = 1", gameId);
        ExtractionResult board = postsQuests(guildJob("Rats in the Cellar", place, "F"), guildJob("Bandits on the Ridge", place, "D"),
                new QuestSpec("Find My Goat", "", place, "D", "Find the goat", 50, 0, "available"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> board;
        submit(gameId, "*I read the board*", 0);

        ExtractionResult takeRats = extractionWith("questUpdates", List.of(new QuestUpdate("Rats in the Cellar", "active")));
        ai.extraction = () -> takeRats;
        submit(gameId, "*I take the rat job*", 1);
        assertEquals("available", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Rats in the Cellar'", String.class, gameId),
                "not a member yet");
        assertTrue(calcOf(gameId, 2).contains("hasn't registered"), calcOf(gameId, 2));

        assertTrue(submitAction(gameId, register(false), 2).get("blockedReason").asString().contains("Its clerk can"));
        JsonNode joined = submitAction(gameId, register(true), 2);
        assertEquals("RESOLVED", joined.get("status").asString(), joined.toString());
        assertEquals("F", statusOf(gameId).get("guildRank").asString());
        assertEquals(90, statusOf(gameId).get("moneyCp").asInt(), "a 10 cp fee");
        assertTrue(submitAction(gameId, register(true), 3).get("blockedReason").asString().contains("already registered"));

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> takeRats;
        submit(gameId, "*I take the rat job*", 3);
        assertEquals("active", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Rats in the Cellar'", String.class, gameId));

        ExtractionResult takeBandits = extractionWith("questUpdates", List.of(new QuestUpdate("Bandits on the Ridge", "active"), new QuestUpdate("Find My Goat", "active")));
        ai.extraction = () -> takeBandits;
        submit(gameId, "*I take the bandit job and the goat*", 4);
        assertEquals("available", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Bandits on the Ridge'", String.class, gameId),
                "the Guild goes by its own rank F, whatever the avatar's level");
        assertEquals("active", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Find My Goat'", String.class, gameId),
                "a private request needs no registration and goes by strength");
    }

    @Test
    void aJobWhosePayIsntNamedPaysTheLeastOfItsRank() throws Exception {
        long gameId = gameWithNoFight();
        String place = jdbc.queryForObject("SELECT name FROM dt_location WHERE game_id = ? LIMIT 1", String.class, gameId);
        ExtractionResult board = postsQuests(new QuestSpec("Patch the Barn Wall", "", place, "E", "Patch it before the rains", 0, 0, "available", true));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> board;
        submit(gameId, "*I read the board*", 0);
        assertEquals("1 sp", jdbc.queryForObject("SELECT reward FROM dt_quest WHERE game_id = ? AND title = 'Patch the Barn Wall'", String.class, gameId));
    }

    @Test
    void aJobNobodyTakesComesDownAfterAWeekAndLeavesTheSheet() throws Exception {
        long gameId = gameWithNoFight();
        String place = jdbc.queryForObject("SELECT name FROM dt_location WHERE game_id = ? LIMIT 1", String.class, gameId);
        int today = jdbc.queryForObject("SELECT game_day FROM dt_game WHERE id = ?", Integer.class, gameId);
        ExtractionResult board = postsQuests(new QuestSpec("Patch the Barn Wall", "", place, "F", "Patch it", 0, 0, "available"),
                new QuestSpec("Find My Goat", "", place, "F", "Find the goat", 0, 0, "active"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> board;
        submit(gameId, "*I read the board*", 0);
        assertEquals(today, jdbc.queryForObject("SELECT posted_day FROM dt_quest WHERE game_id = ? AND title = 'Patch the Barn Wall'", Integer.class, gameId));

        // A week on, and one day more.
        jdbc.update("UPDATE dt_game SET game_day = ? WHERE id = ?", today + 8, gameId);
        ExtractionResult nothing = extractionWith("questUpdates", List.of());
        ai.extraction = () -> nothing;
        submit(gameId, "*I wait*", 1);
        assertEquals("withdrawn", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Patch the Barn Wall'", String.class, gameId));
        assertEquals("active", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Find My Goat'", String.class, gameId),
                "a job the avatar took doesn't come down");
        List<String> listed = new java.util.ArrayList<>();
        for (JsonNode quest : getData("/state/quests?gameId=" + gameId)) listed.add(quest.get("title").asString());
        assertEquals(List.of("Find My Goat"), listed, "the untaken job leaves the sheet");

        ExtractionResult late = extractionWith("questUpdates", List.of(new QuestUpdate("Patch the Barn Wall", "active")));
        ai.extraction = () -> late;
        submit(gameId, "*I take the barn job*", 2);
        assertEquals("withdrawn", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'Patch the Barn Wall'", String.class, gameId),
                "too late to take it");
    }

    @Test
    void finishingGuildJobsRaisesTheGuildRank() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("UPDATE dt_game SET guild_rank = 'F' WHERE id = ?", gameId);
        jdbc.update("UPDATE dt_character SET level = 5 WHERE game_id = ? AND is_player = 1", gameId);
        for (int i = 1; i <= 4; i++) {
            jdbc.update("INSERT INTO dt_quest (game_id, title, rank_code, status, guild, created_at) VALUES (?, ?, 'F', 'completed', 1, NOW())", gameId, "Done " + i);
        }
        jdbc.update("INSERT INTO dt_quest (game_id, title, rank_code, status, guild, created_at) VALUES (?, 'The Fifth Job', 'F', 'active', 1, NOW())", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ExtractionResult finish = extractionWith("questUpdates", List.of(new QuestUpdate("The Fifth Job", "completed")));
        ai.extraction = () -> finish;
        submit(gameId, "*I hand in the job*", 0);
        assertEquals("E", jdbc.queryForObject("SELECT guild_rank FROM dt_game WHERE id = ?", String.class, gameId), "5 Guild jobs and level 5");
    }

    @Test
    void questsFitThePlaceAndOnlyOneSRankJobIsOpenAtATime() throws Exception {
        long gameId = gameWithNoFight();
        String place = jdbc.queryForObject("SELECT name FROM dt_location WHERE game_id = ? LIMIT 1", String.class, gameId);
        jdbc.update("UPDATE dt_location SET type = 'village' WHERE game_id = ?", gameId);
        ExtractionResult village = postsQuests(new QuestSpec("Slay the Wyrm", "", place, "S", "Kill the dragon", 1000, 0, "available"),
                new QuestSpec("Wolves at the Fold", "", place, "D", "Drive off the wolves", 500, 0, "available"));
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> village;
        submit(gameId, "*I read the board*", 0);
        List<String> titles = jdbc.queryForList("SELECT title FROM dt_quest WHERE game_id = ?", String.class, gameId);
        assertEquals(List.of("Wolves at the Fold"), titles, "a village board posts nothing above D");

        jdbc.update("UPDATE dt_location SET type = 'city' WHERE game_id = ?", gameId);
        ExtractionResult city = postsQuests(new QuestSpec("The Ashen Wyrm", "", place, "S", "Kill the dragon", 1000, 0, "available"),
                new QuestSpec("The Silent March", "", place, "S", "Destroy the lich", 1000, 0, "available"));
        ai.extraction = () -> city;
        submit(gameId, "*I read the city board*", 1);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_quest WHERE game_id = ? AND rank_code = 'S'", Integer.class, gameId), "one S-rank job at a time");

        ExtractionResult take = extractionWith("questUpdates", List.of(new QuestUpdate("The Ashen Wyrm", "active")));
        ai.extraction = () -> take;
        submit(gameId, "*I take the job*", 2);
        assertEquals("available", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'The Ashen Wyrm'", String.class, gameId),
                "the Guild won't give an S job to a rank F avatar");
        jdbc.update("UPDATE dt_game SET fame = 90 WHERE id = ?", gameId);
        submit(gameId, "*I take the job*", 3);
        assertEquals("active", jdbc.queryForObject("SELECT status FROM dt_quest WHERE game_id = ? AND title = 'The Ashen Wyrm'", String.class, gameId),
                "unless they're famous enough to be trusted with it");
    }

    @Test
    void anEyePutOutStaysBlindAndSpoilsItsAim() throws Exception {
        long gameId = loneOrc("katana", 10, 500);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = NULL WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "eye")));
        submit(gameId, "*I put out its eye*", 0);
        assertEquals("right eye:put out", injuriesOf(gameId));
        assertEquals(10, orcHp(gameId), "it asked for the eye, not the life");
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("right eye is put out: it will never see again"), results);
        // Its own blow now aims 15 worse than it did.
        assertTrue(calcOf(gameId, 1).contains("needed 99 or less") || calcOf(gameId, 1).contains("needed 98 or less"), "86 + 27 for the levels − 15, capped: " + calcOf(gameId, 1));

        long blind = loneOrc("katana", 10, 500);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right eye:put out,left eye:put out', template_code = NULL WHERE game_id = ?", blind);
        jdbc.update("UPDATE dt_monster SET level = 1 WHERE game_id = ?", blind);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(blind, "*I wait*", 0);
        assertTrue(calcOf(blind, 1).contains("needed 56 or less"), "a blind orc of the avatar's level: 86 − 30: " + calcOf(blind, 1));
    }

    @Test
    void aJobCapsAnNpcsLevelButNeverRaisesIt() throws Exception {
        long gameId = gameWithNoFight();
        java.util.function.Function<NpcSpec, Integer> meet = spec -> inTx(() -> registrar.registerNpc(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), spec, null).getLevel());
        assertEquals(10, (int) meet.apply(npcSpec("Elowen", "disgraced noble knight-errant", 10, "major", false)), "a young knight-errant stays level 10");
    }

    @Test
    void anNpcHasTheAffinityItsSpellsNeed() throws Exception {
        long gameId = gameWithNoFight();
        NpcSpec healer = new NpcSpec("Nessa", "female", 30, false, "plain", "", "", "calm", "indifferent", "herbalist", 8, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "earth",
                "recurring", "", List.of(new SkillSpec("Nettle Hex", "hex", "basic", "dark", "")), false);
        long id = inTx(() -> registrar.registerNpc(gameStore.games.findById(gameId).orElseThrow(), avatarOf(gameId), healer, null).getId());
        assertEquals(21, jdbc.queryForObject("SELECT affinity FROM dt_element_affinity WHERE character_id = ? AND element = 'dark'", Integer.class, id),
                "without it, the hex would do nothing");
    }

    private JsonNode sheetOf(long gameId, String kind, long id) throws Exception {
        return getData("/state/sheet?gameId=" + gameId + "&kind=" + kind + "&targetId=" + id);
    }

    private JsonNode sectionOf(JsonNode sheet, String key) {
        for (JsonNode section : sheet.get("sections")) {
            if (key.equals(section.get("key").asString())) return section;
        }
        return null;
    }

    private org.springframework.test.web.servlet.ResultActions reveal(long gameId, String kind, long id, String section) throws Exception {
        return postJson("/state/reveal", """
                {"body":{"gameId":%d,"kind":"%s","targetId":%d,"section":"%s"}}""".formatted(gameId, kind, id, section));
    }

    private int avatarMp(long gameId) {
        return jdbc.queryForObject("SELECT mp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, gameId);
    }

    private long npcId(long gameId, String name) {
        return jdbc.queryForObject("SELECT id FROM dt_character WHERE game_id = ? AND name = ?", Long.class, gameId, name);
    }

    private long enemyId(long gameId, String label) {
        return jdbc.queryForObject("SELECT id FROM dt_encounter_enemy WHERE game_id = ? AND label = ?", Long.class, gameId, label);
    }

    @Test
    void everyoneStartsWithAppraisalEyeAndChoosingItMakesItMaxLevel() throws Exception {
        long ordinary = createGame("devour", "male");
        JsonNode eye = null;
        for (JsonNode power : getData("/state/powers?gameId=" + ordinary)) {
            if ("Appraisal Eye".equals(power.get("name").asString())) eye = power;
        }
        assertNotNull(eye);
        assertEquals(1, eye.get("level").asInt());
        assertEquals(1, sheetOf(ordinary, "person", npcId(ordinary, "Seline")).get("eyeLevel").asInt());

        long chosen = createGame("appraisal_eye", "male");
        assertEquals(5, sheetOf(chosen, "person", npcId(chosen, "Seline")).get("eyeLevel").asInt());
        int eyes = 0;
        for (JsonNode power : getData("/state/powers?gameId=" + chosen)) {
            if ("Appraisal Eye".equals(power.get("name").asString())) {
                eyes++;
                assertEquals(5, power.get("level").asInt());
                power.get("levels").forEach(level -> assertTrue(level.get("unlocked").asBoolean()));
            }
        }
        assertEquals(1, eyes);
    }

    @Test
    void openingASheetIsFreeAndARevealedSectionStaysForGood() throws Exception {
        long gameId = createGame("devour", "male");
        long seline = npcId(gameId, "Seline");
        int mp = avatarMp(gameId);

        JsonNode closed = sheetOf(gameId, "person", seline);
        assertEquals("Seline", closed.get("name").asString());
        assertEquals(mp, avatarMp(gameId), "opening costs nothing");
        for (JsonNode section : closed.get("sections")) assertEquals(0, section.get("facts").size(), section.toString());
        assertEquals("hidden", sectionOf(closed, "hp_level").get("state").asString());

        reveal(gameId, "person", seline, "hp_level").andExpect(status().isOk());
        assertEquals(mp - 5, avatarMp(gameId));
        JsonNode open = sheetOf(gameId, "person", seline);
        assertEquals("revealed", sectionOf(open, "hp_level").get("state").asString());
        assertEquals("Level", sectionOf(open, "hp_level").get("facts").get(0).get("label").asString());
        assertEquals(0, sectionOf(open, "attributes").get("facts").size(), "the other sections stay closed");

        reveal(gameId, "person", seline, "hp_level").andExpect(status().isOk());
        assertEquals(mp - 5, avatarMp(gameId), "already revealed, so it costs nothing again");

        submitHarmlessTurn(gameId);
        assertEquals("revealed", sectionOf(sheetOf(gameId, "person", seline), "hp_level").get("state").asString());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_turn WHERE game_id = ? AND turn_number = 1", Integer.class, gameId), "only the harmless turn moved the story");
    }

    @Test
    void aSectionNeedsTheEyesLevelAndEnoughMp() throws Exception {
        long gameId = createGame("devour", "male");
        long seline = npcId(gameId, "Seline");
        int mp = avatarMp(gameId);

        for (String section : List.of("attributes", "equipment", "combat", "affinity", "skills", "details")) {
            assertEquals("locked", sectionOf(sheetOf(gameId, "person", seline), section).get("state").asString(), section);
            reveal(gameId, "person", seline, section).andExpect(status().isBadRequest());
        }
        assertEquals(mp, avatarMp(gameId));

        jdbc.update("UPDATE dt_character SET mp = 4 WHERE game_id = ? AND is_player = 1", gameId);
        reveal(gameId, "person", seline, "hp_level").andExpect(status().isBadRequest());
        assertEquals(4, avatarMp(gameId));
        assertEquals("hidden", sectionOf(sheetOf(gameId, "person", seline), "hp_level").get("state").asString());
    }

    @Test
    void someoneFarAboveTheAvatarCantBeRead() throws Exception {
        long gameId = createGame("appraisal_eye", "male");
        long seline = npcId(gameId, "Seline");
        jdbc.update("UPDATE dt_character SET level = 21 WHERE id = ?", seline);
        int mp = avatarMp(gameId);
        assertEquals("beyond", sectionOf(sheetOf(gameId, "person", seline), "hp_level").get("state").asString());
        reveal(gameId, "person", seline, "hp_level").andExpect(status().isBadRequest());
        assertEquals(mp, avatarMp(gameId));
    }

    @Test
    void characterDetailsNeverGiveAwayWhatSomeoneHides() throws Exception {
        long gameId = createGame("appraisal_eye", "male");
        long seline = npcId(gameId, "Seline");
        jdbc.update("UPDATE dt_character SET secret = 'SECRETWORD', wound = 'WOUNDWORD', want_text = 'WANTWORD', fear_text = 'FEARWORD' WHERE id = ?", seline);
        reveal(gameId, "person", seline, "details").andExpect(status().isOk());
        JsonNode sheet = sheetOf(gameId, "person", seline);
        String text = sectionOf(sheet, "details").toString();
        assertTrue(text.contains("swordswoman"), text);
        assertTrue(text.contains("Friendship"), text);
        for (String hidden : List.of("SECRETWORD", "WOUNDWORD", "WANTWORD", "FEARWORD")) assertFalse(text.contains(hidden), text);
    }

    @Test
    void eachEnemyHasItsOwnSheetAndNoDetails() throws Exception {
        long gameId = createGame("appraisal_eye", "male");
        long first = enemyId(gameId, "High Orc 1");
        long second = enemyId(gameId, "High Orc 2");
        assertEquals(jdbc.queryForObject("SELECT monster_id FROM dt_encounter_enemy WHERE id = ?", Long.class, first),
                jdbc.queryForObject("SELECT monster_id FROM dt_encounter_enemy WHERE id = ?", Long.class, second));
        assertNull(sectionOf(sheetOf(gameId, "enemy", first), "details"));
        reveal(gameId, "enemy", first, "details").andExpect(status().isBadRequest());

        int mp = avatarMp(gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 7 WHERE id = ?", second);
        reveal(gameId, "enemy", first, "hp_level").andExpect(status().isOk());
        assertEquals(mp - 5, avatarMp(gameId));
        assertEquals("revealed", sectionOf(sheetOf(gameId, "enemy", first), "hp_level").get("state").asString());
        assertEquals("hidden", sectionOf(sheetOf(gameId, "enemy", second), "hp_level").get("state").asString(), "reading one orc tells nothing about another");

        reveal(gameId, "enemy", second, "hp_level").andExpect(status().isOk());
        assertEquals(mp - 10, avatarMp(gameId), "each one costs its own MP");
        String secondSheet = sectionOf(sheetOf(gameId, "enemy", second), "hp_level").toString();
        assertTrue(secondSheet.contains("\"7 / "), "and shows its own HP: " + secondSheet);
    }

    @Test
    void anNpcWithNothingToFindIsntCharged() throws Exception {
        long gameId = createGame("appraisal_eye", "male");
        long seline = npcId(gameId, "Seline");
        int mp = avatarMp(gameId);
        assertEquals("empty", sectionOf(sheetOf(gameId, "person", seline), "skills").get("state").asString());
        reveal(gameId, "person", seline, "skills").andExpect(status().isBadRequest());
        assertEquals(mp, avatarMp(gameId));

        jdbc.update("UPDATE dt_character SET gear = 'hunting spear' WHERE id = ?", seline);
        giveSkill(gameId, "Seline", "Spear Thrust", "strike", "basic", "");
        reveal(gameId, "person", seline, "equipment").andExpect(status().isOk());
        reveal(gameId, "person", seline, "skills").andExpect(status().isOk());
        JsonNode sheet = sheetOf(gameId, "person", seline);
        assertTrue(sectionOf(sheet, "equipment").toString().contains("hunting spear"));
        assertTrue(sectionOf(sheet, "skills").toString().contains("Spear Thrust"));
    }

    @Test
    void typingAnAppraisalIsRefusedAndSpendsNothing() throws Exception {
        long gameId = createGame("appraisal_eye", "male");
        int mp = avatarMp(gameId);
        for (String typed : List.of("*I appraise the girl*", "i appraise the girl name", "/appraise Seline")) {
            JsonNode result = submit(gameId, typed, 0);
            assertEquals("BLOCKED", result.get("status").asString(), typed);
            assertTrue(result.get("blockedReason").asString().contains("Click"), typed);
        }
        // In other words the parser catches it instead.
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Appraisal Eye", "Seline")));
        assertEquals("BLOCKED", submit(gameId, "*I read her stats with my eye*", 0).get("status").asString());
        assertEquals(mp, avatarMp(gameId));
        assertEquals(0, jdbc.queryForObject("SELECT turn_number FROM dt_game WHERE id = ?", Integer.class, gameId));
    }

    @Test
    void everyNameInAScenePointsToWhoeverItsSheetBelongsTo() throws Exception {
        long gameId = createRealGame("devour", "male", "katana");
        long seline = npcId(gameId, "Seline");
        JsonNode highlights = getData("/turns/history?gameId=" + gameId).get(0).get("highlights");
        boolean sawAlly = false, sawEnemy = false;
        for (JsonNode h : highlights) {
            assertNotNull(h.get("kind"), h.toString());
            assertTrue(h.get("targetId").asLong() > 0, h.toString());
            if ("Seline".equals(h.get("name").asString())) {
                sawAlly = true;
                assertEquals("person", h.get("kind").asString());
                assertEquals(seline, h.get("targetId").asLong());
            }
            if ("enemy".equals(h.get("side").asString())) {
                sawEnemy = true;
                assertEquals("enemy", h.get("kind").asString());
            }
        }
        assertTrue(sawAlly && sawEnemy, highlights.toString());

        jdbc.update("UPDATE dt_character SET in_scene = 0, scene_ally = 0 WHERE id = ?", seline);
        submitHarmlessTurn(gameId);
        String marked = getData("/turns/history?gameId=" + gameId).get(0).get("highlights").toString();
        assertTrue(marked.contains("\"known\""), "someone away can still be talked about and clicked: " + marked);

        // Scenes saved before sheets have only the name.
        assertEquals("Seline", getData("/state/sheet?gameId=" + gameId + "&name=Seline").get("name").asString());
        mvc.perform(get("/state/sheet?gameId=" + gameId + "&name=Nobody")).andExpect(status().isNotFound());
    }

    @Test
    void anAvatarFromBeforeTheEyeGetsItOnTheNextTurn() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("DELETE cp FROM dt_character_power cp JOIN dt_power p ON p.id = cp.power_id WHERE cp.game_id = ? AND p.code = 'appraisal_eye'", gameId);
        jdbc.update("DELETE FROM dt_power WHERE game_id = ? AND code = 'appraisal_eye'", gameId);
        submitHarmlessTurn(gameId);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_power WHERE game_id = ? AND code = 'appraisal_eye'", Integer.class, gameId));
    }

    @Test
    void aMissedLimbBlowNamesTheLimbItWentFor() throws Exception {
        long gameId = loneOrc("greatsword", 500, 500);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(100);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "hand")));
        submit(gameId, "*I chop off its hand*", 0);
        assertTrue(resultsOf(gameId, 1).contains("aimed for the left hand, and the blow misses it"), resultsOf(gameId, 1));
    }

    private String injuriesOf(long gameId) {
        return jdbc.queryForObject("SELECT injuries FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId);
    }

    private int orcHp(long gameId) {
        return jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId);
    }

    @Test
    void aBladeTakesTheArmAndLeavesItAlive() throws Exception {
        long gameId = loneOrc("katana", 10, 500);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        assertEquals("right arm:cut off", injuriesOf(gameId));
        assertEquals(10, orcHp(gameId), "the blow would have killed it, but the player asked for the arm");
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("High Orc 1's right arm comes right off"), results);
        assertTrue(results.contains("right arm cut off, bleeding"), "how the fight stands lists it: " + results);
        assertFalse(results.contains("doesn't land there"), results);
    }

    @Test
    void aWeakBlowOnlyCutsTheArmAndBlowsAddUp() throws Exception {
        long gameId = loneOrc("katana", 100000, 100000);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        assertNull(injuriesOf(gameId));
        assertTrue(resultsOf(gameId, 1).contains("the limb stays on and still works"), resultsOf(gameId, 1));
        int hurt = flagOf(gameId, "limb_hurt:" + jdbc.queryForObject("SELECT id FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Long.class, gameId) + ":right arm");
        assertTrue(hurt > 0, "the next blow on this arm adds to it");
        jdbc.update("UPDATE dt_flag SET flag_value = '19999' WHERE game_id = ? AND flag_key LIKE 'limb_hurt:%'", gameId);
        dice.rolls.add(1);
        submit(gameId, "I cut off its arm", 1);
        assertEquals("right arm:cut off", injuriesOf(gameId), "blows on the same limb add up");
    }

    @Test
    void aimingAtALimbIsHarderToLand() throws Exception {
        long gameId = loneOrc("katana", 100000, 100000);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'weapon_first_strike_used', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        double aimed = Double.parseDouble(calcOf(gameId, 1).replaceAll("(?s).*High Orc 1: rolled \\d+, needed (\\d+) or less.*", "$1"));

        long plain = loneOrc("katana", 100000, 100000);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'weapon_first_strike_used', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", plain);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(plain, "I cut at it", 0);
        double normal = Double.parseDouble(calcOf(plain, 1).replaceAll("(?s).*High Orc 1: rolled \\d+, needed (\\d+) or less.*", "$1"));
        assertEquals(normal - 15, aimed, 1.0);
    }

    @Test
    void aRevolverShattersTheLimb() throws Exception {
        long gameId = loneOrc("rift_revolver", 300, 300);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "left leg")));
        submit(gameId, "I shoot out its left leg", 0);
        assertEquals("left leg:shattered", injuriesOf(gameId));
        assertTrue(resultsOf(gameId, 1).contains("no running"), resultsOf(gameId, 1));
    }

    @Test
    void aStaffCrushesTheLimbAndItStaysOn() throws Exception {
        long gameId = loneOrc("katana", 10, 10);
        jdbc.update("UPDATE dt_character SET soul_weapon = 'archmage_staff' WHERE game_id = ? AND is_player = 1", gameId);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I smash its arm", 0);
        assertEquals("right arm:crushed", injuriesOf(gameId));
        assertTrue(resultsOf(gameId, 1).contains("still attached"), resultsOf(gameId, 1));
    }

    @Test
    void aLimbTakenInStoppedTimeOnlyShowsWhenTimeStarts() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 500, max_hp = 500 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(useTimeStop(), limbBlow("High Orc 1", "arm")));
        submit(gameId, "I stop time and cut off its arm", 0);
        assertEquals("right arm:cut off", injuriesOf(gameId));
        String results = resultsOf(gameId, 1);
        int stays = results.indexOf("the limb stays exactly in place on the frozen body");
        int starts = results.indexOf("Time starts again here");
        int shows = results.indexOf("Only now does it show: High Orc 1's right arm comes right off");
        assertTrue(stays > 0 && stays < starts && starts < shows, "in order: " + results);
    }

    @Test
    void goingUntilItDiesIsStillAKill() throws Exception {
        long gameId = loneOrc("katana", 10, 975);
        IntentAction action = new IntentAction("attack", "", "High Orc 1", "arm", true, false, "", "normal", "STR", 0, "", false, "", "", "", false, false, 0, "", true);
        ai.intent = () -> new IntentResult(List.of(action));
        submit(gameId, "I hack at its arm until it dies", 0);
        assertEquals(0, orcHp(gameId));
        assertNull(injuriesOf(gameId));
    }

    @Test
    void aSweepOnlyTakesTheLimbOfTheOneAimedAt() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 300, max_hp = 300 WHERE game_id = ?", gameId);
        dice.rolls.addAll(List.of(1, 1, 1, 1, 1, 1, 1, 1));
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 2", "arm")));
        submit(gameId, "I swing at the second orc's arm", 0);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND injuries IS NOT NULL AND label = 'High Orc 2'", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND injuries IS NOT NULL AND label <> 'High Orc 2'", Integer.class, gameId));
    }

    @Test
    void aMissingLimbCantBeTakenTwice() throws Exception {
        long gameId = loneOrc("katana", 100000, 100000);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right arm:cut off,left arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        assertEquals("right arm:cut off,left arm:cut off", injuriesOf(gameId));
        assertTrue(resultsOf(gameId, 1).contains("that limb is already gone"), resultsOf(gameId, 1));
    }

    @Test
    void somethingWithNoSuchLimbJustGetsHit() throws Exception {
        long gameId = loneOrc("katana", 500, 500);
        jdbc.update("UPDATE dt_monster m JOIN dt_encounter_enemy e ON e.monster_id = m.id SET m.name = 'Green Slime' WHERE e.game_id = ? AND e.label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        assertNull(injuriesOf(gameId));
    }

    @Test
    void aPrisonerLosesTheLimbAndStaysAlive() throws Exception {
        long gameId = loneOrc("katana", 200, 975);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'surrendered' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off its arm", 0);
        assertEquals("right arm:cut off", injuriesOf(gameId), resultsOf(gameId, 1) + calcOf(gameId, 1));
        assertEquals(200, orcHp(gameId));
        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId));
    }

    @Test
    void aPersonKeepsTheLossForGood() throws Exception {
        long gameId = loneOrc("katana", 10, 500);
        Long person = jdbc.queryForObject("SELECT id FROM dt_character WHERE game_id = ? AND is_player = 0 LIMIT 1", Long.class, gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET npc_id = ? WHERE game_id = ? AND label = 'High Orc 1'", person, gameId);
        ai.intent = () -> new IntentResult(List.of(limbBlow("High Orc 1", "arm")));
        submit(gameId, "I cut off their arm", 0);
        assertEquals("right arm:cut off", jdbc.queryForObject("SELECT injuries FROM dt_character WHERE id = ?", String.class, person));
        assertTrue(resultsOf(gameId, 1).contains("This is a person"), resultsOf(gameId, 1));
    }

    @Test
    void losingTheWeaponArmWeakensItsBlows() throws Exception {
        long whole = loneOrc("katana", 100000, 100000);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        jdbc.update("UPDATE dt_character SET hp = 100000 WHERE game_id = ? AND is_player = 1", whole);
        dice.rolls.addAll(List.of(1, 99));
        submit(whole, "I wait", 0);
        int wholeLeft = jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, whole);

        long maimed = loneOrc("katana", 100000, 100000);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'right arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", maimed);
        jdbc.update("UPDATE dt_character SET hp = 100000 WHERE game_id = ? AND is_player = 1", maimed);
        dice.rolls.clear();
        dice.rolls.addAll(List.of(1, 99));
        submit(maimed, "I wait", 0);
        int maimedLeft = jdbc.queryForObject("SELECT hp FROM dt_character WHERE game_id = ? AND is_player = 1", Integer.class, maimed);
        assertTrue(100000 - wholeLeft > 0, "the whole orc hits");
        assertEquals((100000 - wholeLeft) / 2.0, 100000 - maimedLeft, 1.5, "half as hard");
    }

    @Test
    void aLostLimbBleedsOnLaterTurns() throws Exception {
        long gameId = loneOrc("katana", 1000, 1000);
        jdbc.update("UPDATE dt_encounter_enemy SET injuries = 'left leg:crushed', statuses = 'bleed:3:50' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I wait", 0);
        assertEquals(950, orcHp(gameId));
    }

    @Test
    void someoneMaimedIsMuchMoreLikelyToBreakAndCantRunOnOneLeg() throws Exception {
        long gameId = loneOrc("katana", 1000, 1000);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'loud_bully', injuries = 'right arm:cut off' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'fight_rounds', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I wait", 0);
        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId));

        long lame = loneOrc("katana", 1000, 1000);
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'loud_bully', injuries = 'right leg:cut off' WHERE game_id = ? AND label = 'High Orc 1'", lame);
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'fight_rounds', '1', NOW()) ON DUPLICATE KEY UPDATE flag_value = '1'", lame);
        submit(lame, "I wait", 0);
        assertNotEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, lame));
    }

    @Test
    void aBeheadingWaitsForAKill() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I behead the orc", 0);
        assertFalse(resultsOf(gameId, 1).contains("The player wrote"), "it's still alive: " + resultsOf(gameId, 1));
    }

    @Test
    void anOrdinaryKillStillFallsAtOnce() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 10 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        submitAttack(gameId, 0);
        assertTrue(resultsOf(gameId, 1).contains("and it falls"), resultsOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("High Orc 1 is dead"), resultsOf(gameId, 1));
    }

    @Test
    void fightingToTheEndWithNobodyLeftCreatesNoNewEnemy() throws Exception {
        long gameId = gameWithNoFight();
        ai.intent = () -> new IntentResult(List.of(new IntentAction("attack", "", "High Orc", "", false, false, "", "normal", "STR", 0, "", true, "", "", "", false, false, 0)));
        submit(gameId, "I fight until they're all dead", statusTurn(gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ?", Integer.class, gameId), "no fourth orc");
    }

    @Test
    void aMissingPartyIsAskedForAgain() throws Exception {
        ai.prologueCalls = 0;
        ai.shortPrologues = 1;
        long gameId = createGame("devour", "male");
        assertEquals(2, ai.prologueCalls);
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND is_player = 0 AND scene_ally = 1", Integer.class, gameId));
    }

    @Test
    void aGameDoesNotStartWithoutItsParty() throws Exception {
        int games = jdbc.queryForObject("SELECT COUNT(*) FROM dt_game", Integer.class);
        ai.shortPrologues = 2;
        try {
            assertThrows(Throwable.class, () -> createGame("devour", "male"));
        } finally {
            ai.shortPrologues = 0;
        }
        assertEquals(games, jdbc.queryForObject("SELECT COUNT(*) FROM dt_game", Integer.class), "nothing is left behind");
    }

    @Test
    void eachPartyMemberIsGivenADifferentKindOfWound() throws Exception {
        createGame("devour", "male");
        long kinds = com.cerouno.mythrift.games.ng.engine.PartyRoller.WOUND_KINDS.stream().filter(ai.lastPrologueDescription::contains).count();
        assertEquals(4, kinds, ai.lastPrologueDescription);
    }

    @Test
    void foundFoodAndWornClothesAreNotRefused() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(new IntentAction("eat", "", "", "", false, false, "yarrow herbs", "", "", 0, "", false, "snack", "", "", false, false, 0)));
        assertEquals("RESOLVED", submit(gameId, "I eat some of the herbs myself", 0).get("status").asString());
        assertTrue(resultsOf(gameId, 1).contains("doesn't take away real hunger"), resultsOf(gameId, 1));

        ai.intent = () -> new IntentResult(List.of(new IntentAction("sell", "", "Lenka", "", false, false, "boots", "", "", 0, "", false, "", "", "", false, true, 0)));
        assertEquals("RESOLVED", submit(gameId, "I sell my boots to her", 1).get("status").asString());
        assertEquals(0, statusOf(gameId).get("moneyCp").asInt(), "the story decides if anyone pays, and the extractor reports it");

        // A meal from nowhere is still refused.
        ai.intent = () -> new IntentResult(List.of(new IntentAction("eat", "", "", "", false, false, "roast chicken", "", "", 0, "", false, "meal", "", "", false, false, 0)));
        assertTrue(submit(gameId, "I eat a roast chicken", 2).get("blockedReason").asString().contains("don't have any food"));
    }

    @Test
    void handingOverMoneyYouDontHaveReadsProperly() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(new IntentAction("pay", "", "Lenka", "", false, false, "5 silver to Lenka", "", "", 500, "", false, "", "", "", false, true, 0)));
        String reason = submit(gameId, "I give her 5 silver", 0).get("blockedReason").asString();
        assertTrue(reason.startsWith("You don't have 5 sp to hand over"), reason);
    }

    @Test
    void whatEveryRecentSceneRepeatsIsNamedAsWornOut() {
        List<String> scenes = List.of(
                "\"Sorry. Sorry,\" Pilar says. Dagny taps the tally strap. Something knocks under the flat stone.",
                "Pilar presses her wrists to her mouth. \"Sorry, sorry.\" Dagny taps the tally strap at her belt. Rain falls.",
                "\"Sorry, sorry, I didn't see,\" she whispers. The tally strap creaks. The orc falls on the flat stone.",
                "Marit laughs. The river runs brown.");
        List<String> worn = GameContextBuilder.overusedPhrases(scenes, List.of("pilar", "dagny", "marit"));
        assertTrue(worn.contains("sorry sorry"), worn.toString());
        assertTrue(worn.contains("tally strap"), worn.toString());
        assertFalse(worn.contains("river runs"), worn.toString());
        assertTrue(worn.stream().noneMatch(p -> p.contains("pilar") || p.contains("dagny")), "names aren't habits: " + worn);
        assertTrue(worn.stream().filter(p -> p.contains("tally strap")).count() == 1, "the longer ones are covered: " + worn);
        assertEquals(List.of(), GameContextBuilder.overusedPhrases(scenes.subList(0, 2), List.of()));
    }

    @Test
    void claimingToOwnSomethingUsefulIsStillRefused() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(handOver("use_item", "healing potion")));
        assertTrue(submit(gameId, "I drink my healing potion", 0).get("blockedReason").asString().contains("you don't have one"));
        ai.intent = () -> new IntentResult(List.of(handOver("give", "gold ring")));
        assertTrue(submit(gameId, "I give her my gold ring", 0).get("blockedReason").asString().contains("you don't own one"));
        ai.intent = () -> new IntentResult(List.of(handOver("give", "Katana")));
        assertTrue(submit(gameId, "I take off my katana and give it to her", 0).get("blockedReason").asString().contains("bound to your soul"));
    }

    @Test
    void takingTheTusksLeavesTheBodyUnclaimed() throws Exception {
        long gameId = gameWithUnclaimedCorpses(2);
        String named = jdbc.queryForObject("SELECT label FROM dt_encounter_enemy WHERE game_id = ? AND corpse_location_id IS NOT NULL ORDER BY id DESC LIMIT 1", String.class, gameId);
        // Even with the others able to object: it's a trophy, not the corpse.
        IntentAction tusks = new IntentAction("harvest", "", "", "", false, false, named + " tusks", "", "", 0, "", false, "", "", "", false, true, 0);
        JsonNode taken = submitAction(gameId, tusks, 0);
        assertEquals("RESOLVED", taken.get("status").asString(), taken.toString());
        assertFalse(calcOf(gameId, 1).contains("rolled"), "no claim, no roll: " + calcOf(gameId, 1));
        assertEquals(1, inventoryEntry(gameId, "High Orc Tusks").get("quantity").asInt(), "one body's tusks");
        // A fifth of the 400 the whole body is worth.
        assertEquals(80, inventoryEntry(gameId, "High Orc Tusks").get("sellValueCp").asInt());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND corpse_location_id IS NOT NULL", Integer.class, gameId),
                "both bodies are still there for the party");
        assertEquals("tusk:taken", jdbc.queryForObject("SELECT injuries FROM dt_encounter_enemy WHERE game_id = ? AND label = ?", String.class, gameId, named), "from the one named");

        submitAction(gameId, tusks, 1);
        assertEquals(2, inventoryEntry(gameId, "High Orc Tusks").get("quantity").asInt(), "then the other body's");
        submitAction(gameId, tusks, 2);
        assertEquals(2, inventoryEntry(gameId, "High Orc Tusks").get("quantity").asInt(), "and no more after that");
        assertTrue(resultsOf(gameId, 3).contains("none left"), resultsOf(gameId, 3));
    }

    @Test
    void cuttingUpAnUnclaimedCorpseClaimsItFirst() throws Exception {
        // The party already agreed in talk, so nobody could still object.
        long gameId = gameWithUnclaimedCorpses(2);
        JsonNode agreed = submitAction(gameId, harvest("High Orc Corpse", 1), 0);
        assertEquals("RESOLVED", agreed.get("status").asString(), agreed.toString());
        assertEquals(1, inventoryEntry(gameId, "High Orc Parts").get("quantity").asInt());
        assertNull(inventoryEntry(gameId, "High Orc Corpse"), "the one corpse it took is cut up");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND corpse_location_id IS NOT NULL", Integer.class, gameId),
                "the other is still there for the party");

        // When someone could still object, it's a claim roll, and a refusal leaves the corpse alone.
        long contested = gameWithUnclaimedCorpses(1);
        dice.rolls.add(100);
        IntentAction grab = new IntentAction("harvest", "", "Seline", "", false, false, "High Orc Corpse", "", "", 0, "weak", false, "", "", "", false, true, 1);
        JsonNode refused = submitAction(contested, grab, 0);
        assertEquals("RESOLVED", refused.get("status").asString(), refused.toString());
        assertNull(inventoryEntry(contested, "High Orc Parts"));
        assertTrue(calcOf(contested, 1).contains("claiming it first"), calcOf(contested, 1));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND corpse_location_id IS NOT NULL", Integer.class, contested));
    }

    @Test
    void pickingUpAnObjectIsNotButchering() throws Exception {
        long gameId = gameWithOneCorpse();
        JsonNode result = submitAction(gameId, harvest("cleaver", 1), 1);
        assertEquals("RESOLVED", result.get("status").asString(), result.toString());
        assertNotNull(inventoryEntry(gameId, "High Orc Corpse"), "the corpse the avatar owns isn't cut up");
        assertNull(inventoryEntry(gameId, "High Orc Parts"));

        // It works in the middle of a fight too, unlike cutting up a body.
        long fighting = createGame("devour", "male");
        assertEquals("RESOLVED", submitAction(fighting, harvest("cleaver", 1), 0).get("status").asString());
        assertTrue(submitAction(fighting, harvest("High Orc", 1), 1).get("blockedReason").asString().contains("during a fight"));
        assertTrue(submitAction(fighting, harvest("tusks", 1), 1).get("blockedReason").asString().contains("during a fight"));
    }

    @Test
    void aVagueSaleAsksWhichInsteadOfTalkingNonsense() throws Exception {
        long empty = createGame("devour", "male");
        assertEquals("You don't have anything to sell.", submitAction(empty, sell("whatever I don't need", 1, true), 0).get("blockedReason").asString());

        long gameId = gameWithOneCorpse();
        String reason = submitAction(gameId, sell("everything", 1, true), 1).get("blockedReason").asString();
        assertTrue(reason.startsWith("Say which") && reason.contains("High Orc Corpse"), reason);
    }

    @Test
    void theExtractorCannotBringMoreEnemiesIntoAFightWithoutTheSceneShowingThem() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        int before = activeEnemies(gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        spawnOrcs(gameId, 0, 3);
        assertEquals(before, activeEnemies(gameId), "the same fight reported again adds nobody");
        assertTrue(calcOf(gameId, 1).contains("doesn't show arriving"), calcOf(gameId, 1));

        ai.queuedNarrations.add("Three more orcs burst out of the reeds, howling.");
        spawnOrcs(gameId, 1, 3);
        assertEquals(before + 3, activeEnemies(gameId), "these ones arrived in the story");
    }

    @Test
    void gameWordsInTheStoryGetOneRewrite() throws Exception {
        assertTrue(SceneEditor.usesGameWords("The blade lands, a critical hit that opens the neck."));
        assertTrue(SceneEditor.usesGameWords("It lands on the weak point: the neck."));
        assertTrue(SceneEditor.usesGameWords("He loses 40 HP."));
        assertFalse(SceneEditor.usesGameWords("\"Its neck is the weak point!\" Tova shouts."), "people can say it");
        assertFalse(SceneEditor.usesGameWords("The blade bites deep into the neck."));
        assertFalse(SceneEditor.usesGameWords("The hp of it"), "only the capitals are the stat");

        long gameId = createGameWith("devour", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.queuedNarrations.add("A critical hit lands.");
        ai.queuedNarrations.add("The blade opens its neck.");
        submit(gameId, "I wait", 0);
        assertEquals("The blade opens its neck.", getData("/turns/history?gameId=" + gameId).get(0).get("narration").asString());
    }

    @Test
    void aFullStopBeforeASpeechTagBecomesAComma() {
        assertEquals("\"I like this fight,\" it says.", SceneEditor.tidyQuotes("\"I like this fight.\" it says."));
        assertEquals("\"Enough.\" Tova spits.", SceneEditor.tidyQuotes("\"Enough.\" Tova spits."), "a new sentence stays");
        assertEquals("\"Why?\" it says.", SceneEditor.tidyQuotes("\"Why?\" it says."));
    }

    private int flagOf(long gameId, String key) {
        List<String> values = jdbc.queryForList("SELECT flag_value FROM dt_flag WHERE game_id = ? AND flag_key = ?", String.class, gameId, key);
        return values.isEmpty() ? 0 : Integer.parseInt(values.getFirst());
    }

    private int activeEnemies(long gameId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId);
    }

    @Test
    void soulWeaponIsNotAnItemAndCannotBeTaken() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        assertEquals(0, getData("/state/inventory?gameId=" + gameId).size());

        // Even if the AI reports the weapon as lost, it stays.
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(new NameQuantity("Katana", 1)), 0, "", 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        JsonNode state = submit(gameId, "A thief grabs my sword", 0).get("state");
        assertEquals("katana", state.get("weapon").get("weaponId").asString());

        ai.intent = () -> new IntentResult(List.of(new IntentAction("unequip", "", "", "", false, false, "Katana", "", "", 0, "", false, "", "", "", false, false, 0)));
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        // Sheathing it is free, and it's still bound to the avatar.
        JsonNode sheathed = submit(gameId, "*I take off the katana*", 1);
        assertEquals("RESOLVED", sheathed.get("status").asString());
        assertEquals("katana", sheathed.get("state").get("weapon").get("weaponId").asString());
    }

    @Test
    void weaponSurvivesSaveAndLoad() throws Exception {
        long gameId = createGameWith("devour", "male", "greatsword");
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        JsonNode loaded = data(postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals("greatsword", loaded.get("state").get("weapon").get("weaponId").asString());
    }

    @Test
    void overwhelmingPowerKillsWithoutARoll() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET level = 40 WHERE game_id = ? AND is_player = 1", gameId);
        // A roll of 100 would normally miss; this attack must not use it.
        dice.rolls.add(100);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I swat the orc", 0);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("overwhelming power"), calc);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId));
    }

    @Test
    void overwhelmingPowerDoesNotApplyToBosses() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET level = 40 WHERE game_id = ? AND is_player = 1", gameId);
        jdbc.update("UPDATE dt_monster SET rank_code = 'boss' WHERE game_id = ?", gameId);
        // A miss, then a minor failure, so the boss survives untouched.
        dice.rolls.addAll(List.of(100, 1));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "I attack the boss", 0);
        String calc = calcOf(gameId, 1);
        assertFalse(calc.contains("overwhelming power"), calc);
        assertTrue(calc.contains("rolled 100"), calc);
    }

    @Test
    void attackingABystanderMidFightDoesNotHitAnEnemy() throws Exception {
        long gameId = createGame("devour", "male");
        dice.rolls.add(10);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Seline")));
        submit(gameId, "I hit Seline", 0);
        String calc = calcOf(gameId, 1);
        assertFalse(calc.contains("Attack → High Orc"), calc);
        assertTrue(calc.contains("Attack → Seline"), calc);
    }

    @Test
    void deadCharactersBlockAttacksButNotMourning() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_character SET status = 'dead' WHERE game_id = ? AND name = 'Seline'", gameId);

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Seline")));
        JsonNode blocked = submit(gameId, "I attack Seline", 0);
        assertEquals("BLOCKED", blocked.get("status").asString());
        assertTrue(blocked.get("blockedReason").asString().contains("dead"));

        ai.intent = () -> new IntentResult(List.of(action("other", "", "Seline")));
        assertEquals("RESOLVED", submit(gameId, "I pray at Seline's grave", 0).get("status").asString());
    }

    @Test
    void fightAlliesStandDownWhenTheFightEnds() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submit(gameId, "I look around", 0);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND scene_ally = 1", Integer.class, gameId));
    }

    @Test
    void staleTurnNumberIsAConflict() throws Exception {
        long gameId = createGame("devour", "male");
        ResultActions result = postJson("/turns/submit", """
                {"body":{"gameId":%d,"input":"Hello","expectedTurnNumber":7}}""".formatted(gameId)).andExpect(status().isConflict());
        assertTrue(detail(result).contains("refresh"));
    }

    @Test
    void aiFailureRollsTheWholeTurnBack() throws Exception {
        long gameId = createGame("time_stop", "male");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        ai.narrateFailure = new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "The narrator is unavailable right now. Nothing was spent, so please try again in a moment.");

        ResultActions result = postJson("/turns/submit", """
                {"body":{"gameId":%d,"input":"*Stop time*","expectedTurnNumber":0}}""".formatted(gameId)).andExpect(status().isServiceUnavailable());
        assertTrue(detail(result).contains("Nothing was spent"));

        JsonNode status = statusOf(gameId);
        assertEquals(100, status.get("mp").asInt(), "MP cost rolled back");
        assertEquals(1, getData("/turns/history?gameId=" + gameId).size());

        // The game isn't left locked.
        ai.narrateFailure = null;
        assertEquals("RESOLVED", submit(gameId, "Stop time", 0).get("status").asString());
    }

    @Test
    void engineRejectsWhatTheAiMayNotGive() throws Exception {
        long gameId = createGame("devour", "female");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        NpcSpec child = new NpcSpec("Tomas", "male", 12, false, "small", "", "", "warm", "indifferent", "stable boy", 1, "normal", new AttrsSpec(5, 5, 5, 5, 5, 5), 0, "");
        NpcSpec man = new NpcSpec("Garran", "male", 30, false, "big", "", "", "warm", "jealous", "smith", 5, "normal", new AttrsSpec(900, 900, 900, 900, 900, 900), 0, "earth");
        ai.extraction = () -> extraction(999_999, "", 999_999, "", List.of(
                new RelationshipChange("Tomas", "affection", 50, "major", "should be refused"),
                new RelationshipChange("Garran", "affection", 500, "minor", "capped"),
                new RelationshipChange("Seline", "affection", 50, "major", "ineligible with a female avatar")), List.of(child, man));

        JsonNode result = submit(gameId, "I meet people", 0);
        assertEquals(0, result.get("state").get("moneyCp").asInt(), "money without a source is rejected");
        assertEquals(0, result.get("state").get("xp").asInt(), "XP without a source is rejected");
        assertEquals(1, result.get("state").get("level").asInt());

        JsonNode relationships = getData("/state/relationships?gameId=" + gameId);
        for (JsonNode r : relationships) {
            if (r.get("name").asString().equals("Tomas")) assertTrue(r.get("affectionTier").isNull(), "a minor never has an affection meter");
            if (r.get("name").asString().equals("Garran")) assertEquals("Neutral", r.get("affectionTier").asString(), "+5 at most for a minor event");
            if (r.get("name").asString().equals("Seline")) assertTrue(r.get("affectionTier").isNull());
        }

        Integer strength = jdbc.queryForObject("SELECT str_stat FROM dt_character WHERE game_id = ? AND name = 'Garran'", Integer.class, gameId);
        assertTrue(strength <= 28, "stats fit the budget: 40% of 72 is 28, got " + strength);
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Money capped"), calc);
    }

    @Test
    void lootMoneyAndXpStayWithinTheirCaps() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(999_999, "wage", 999_999, "discovery");
        JsonNode state = submit(gameId, "I work", 0).get("state");
        assertEquals(100, state.get("moneyCp").asInt(), "a wage pays at most 100 cp");
        assertEquals(5, state.get("xp").asInt(), "a level-1 discovery pays at most 5 XP");
    }

    @Test
    void manualSaveAndLoadRestoreEverything() throws Exception {
        long gameId = createGame("time_stop", "male");
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":2}}""".formatted(gameId)).andExpect(status().isOk());
        JsonNode saved = statusOf(gameId);
        JsonNode savedRelationships = getData("/state/relationships?gameId=" + gameId);

        NpcSpec extra = new NpcSpec("Borin", "male", 40, false, "stout", "", "", "warm", "indifferent", "smith", 5, "normal", new AttrsSpec(10, 10, 10, 10, 10, 10), 0, "");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", "")));
        ai.extraction = () -> extraction(50, "wage", 0, "", List.of(), List.of(extra));
        submit(gameId, "Time stop", 0);
        assertEquals(60, statusOf(gameId).get("mp").asInt());
        assertEquals(5, getData("/state/relationships?gameId=" + gameId).size());

        JsonNode slots = getData("/games/slots?gameId=" + gameId);
        assertEquals("auto", slots.get(0).get("slot").asString());
        assertFalse(slots.get(0).get("empty").asBoolean());
        assertEquals(1, slots.get(0).get("turnNumber").asInt());
        assertTrue(slots.get(1).get("empty").asBoolean());
        assertFalse(slots.get(2).get("empty").asBoolean());
        assertEquals(0, slots.get(2).get("turnNumber").asInt());

        JsonNode loaded = data(postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":2}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals(0, loaded.get("turnNumber").asInt());
        assertEquals(saved, loaded.get("state"));
        assertEquals(saved, statusOf(gameId));
        assertEquals(savedRelationships, getData("/state/relationships?gameId=" + gameId));

        // Play continues from the restored turn, and combat still works with the restored enemies.
        dice.rolls.add(10);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        assertEquals(1, submit(gameId, "Attack", 0).get("turnNumber").asInt());

        ResultActions empty = postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":3}}""".formatted(gameId)).andExpect(status().isNotFound());
        assertTrue(detail(empty).contains("empty"));
    }

    @Test
    void deathEndsTheGameAndTheAutosaveComesBack() throws Exception {
        long gameId = createGame("devour", "male");
        submitHarmlessTurn(gameId);
        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        submitHarmlessTurn(gameId, 1);

        // Attack misses (100), major failure (100), then the orc it went for answers: hits (1), no crit (100).
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        dice.rolls.addAll(List.of(100, 100));
        dice.rolls.addAll(List.of(1, 100));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "I charge", 2);
        assertEquals("RESOLVED", result.get("status").asString());
        assertTrue(result.get("isGameOver").asBoolean(), result.toString());
        assertEquals(0, result.get("state").get("hp").asInt());
        assertTrue(result.get("narration").asString().contains("dies"));

        ResultActions afterDeath = postJson("/turns/submit", """
                {"body":{"gameId":%d,"input":"Hello","expectedTurnNumber":3}}""".formatted(gameId)).andExpect(status().isConflict());
        assertTrue(detail(afterDeath).contains("Load a save"));
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isConflict());

        JsonNode auto = data(postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":"auto"}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals(2, auto.get("turnNumber").asInt());
        assertTrue(auto.get("state").get("hp").asInt() > 0);
        assertFalse(getData("/games/list").get(0).get("isGameOver").asBoolean());
    }

    @Test
    void undyingCatchesTheFatalHit() throws Exception {
        long gameId = createGame("undying", "male");
        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND is_player = 1", gameId);
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0 WHERE game_id = ? AND label <> 'High Orc 1'", gameId);
        dice.rolls.addAll(List.of(100, 100, 1, 100));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "I charge", 0);
        assertFalse(result.get("isGameOver").asBoolean());
        assertEquals(1, result.get("state").get("hp").asInt());
        assertEquals(0, getData("/state/powers?gameId=" + gameId).get(0).get("usesLeftToday").asInt());
    }

    @Test
    void fateRewriteRerollsAutomatically() throws Exception {
        long gameId = createGame("fate_rewrite", "male");
        // The first roll misses, the automatic reroll hits.
        dice.rolls.addAll(List.of(100, 5));
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "I strike", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(0, getData("/state/powers?gameId=" + gameId).get(0).get("usesLeftToday").asInt());
        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("Fate Rewrite rerolls: rolled 5"), calc);
    }

    @Test
    void levelUpPointsCanBeSpentOnly() throws Exception {
        long gameId = createGame("devour", "male");
        postJson("/state/spendPoints", """
                {"body":{"gameId":%d,"points":{"str":1,"dex":0,"vit":0,"int":0,"agi":0,"luk":0}}}""".formatted(gameId)).andExpect(status().isBadRequest());

        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(0, "", 100, "milestone");
        JsonNode state = submit(gameId, "Big deed", 0).get("state");
        assertEquals(2, state.get("level").asInt());
        assertEquals(3, state.get("unspentPoints").asInt());

        JsonNode after = data(postJson("/state/spendPoints", """
                {"body":{"gameId":%d,"points":{"str":0,"dex":0,"vit":0,"int":2,"agi":1,"luk":0}}}""".formatted(gameId)).andExpect(status().isOk()));
        assertEquals(12, after.get("attributes").get("int").asInt());
        assertEquals(0, after.get("unspentPoints").asInt());
    }

    @Test
    void hiddenStoryDataNeverReachesTheApi() throws Exception {
        long gameId = createGame("devour", "male");
        submitHarmlessTurn(gameId);
        Integer threads = jdbc.queryForObject("SELECT COUNT(*) FROM dt_story_thread WHERE game_id = ?", Integer.class, gameId);
        assertEquals(1, threads, "the planner ran on turn 1");
        for (String panel : List.of("status", "inventory", "powers", "relationships", "quests", "map", "factions")) {
            String response = mvc.perform(get("/state/" + panel + "?gameId=" + gameId)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertFalse(response.contains("SECRET"), panel);
        }
        String history = mvc.perform(get("/turns/history?gameId=" + gameId)).andReturn().getResponse().getContentAsString();
        assertFalse(history.contains("SECRET"));
    }

    @Test
    void deleteRemovesEverything() throws Exception {
        long gameId = createGame("devour", "male");
        postJson("/games/delete", """
                {"body":{"gameId":%d}}""".formatted(gameId)).andExpect(status().isOk());
        mvc.perform(get("/state/status?gameId=" + gameId)).andExpect(status().isNotFound());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ?", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_game_slot WHERE game_id = ?", Integer.class, gameId));
    }

    private void submitHarmlessTurn(long gameId) throws Exception {
        submitHarmlessTurn(gameId, 0);
    }

    private void submitHarmlessTurn(long gameId, int expected) throws Exception {
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        submit(gameId, "I catch my breath", expected);
    }

    // ----- Telling enemies apart, repeated blows, and what the reader is told -----

    private static IntentAction untilDead(String target) {
        return new IntentAction("attack", "", target, "", false, false, "", "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 0, "", true);
    }

    @Test
    void repeatedBlowsDuringTimeStopStayOnOneOrcAndNobodyElseMovesUntilTimeRestarts() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_character SET mp = 60 WHERE game_id = ? AND is_player = 1", gameId);
        // The player's own plan: stop time, cut the nearest until it dies, and go on to the next only while time is still stopped.
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 380, max_hp = 380 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), untilDead("High Orc 1"), ifThen("time_stop_left", "attack", "", "High Orc 2")));
        submit(gameId, "*I stop time and cut the nearest orc repeatedly until it dies, and if time is still stopped I do the same to the next*", 0);

        String calc = calcOf(gameId, 1);
        assertTrue(calc.split("Katana attack → High Orc 1", -1).length - 1 >= 2, "more than one blow: " + calc);
        assertFalse(calc.contains("Katana attack → High Orc 2"), calc);
        assertTrue(calc.contains("Skipped: attack High Orc 2 (time is no longer stopped)"), calc);
        assertTrue(calc.indexOf("Your allies") > calc.indexOf("Time starts again"), "allies wait for time to start: " + calc);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId), "it dies, as asked");
        String results = resultsOf(gameId, 1);
        assertTrue(results.indexOf("Time starts again here") > results.indexOf("Katana attack against High Orc 1"), results);
    }

    @Test
    void attackingUntilDeadStopsWhenThatEnemyIsDeadAndDoesNotDriftToAnother() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.intent = () -> new IntentResult(List.of(untilDead("High Orc 1")));
        submit(gameId, "*I cut the orc until it dies*", 0);
        String calc = calcOf(gameId, 1);
        assertEquals(calc.indexOf("Katana attack"), calc.lastIndexOf("Katana attack"), calc);
        assertFalse(calc.contains("Katana attack → High Orc 2"), calc);
    }

    @Test
    void aBlowAtAnEnemyCalledSomethingElseStillKillsTheOneWhoSurrendered() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND label <> 'High Orc 3'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'surrendered' WHERE game_id = ? AND label = 'High Orc 3'", gameId);
        // In a real game the scene had given the orc a name of its own, and the kill became a luck check that changed nothing.
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Gruk-Hel")));
        JsonNode result = submit(gameId, "*i still kill the orc*", 0);

        assertTrue(calcOf(gameId, 1).contains("High Orc 3 had surrendered: no roll, killed"), calcOf(gameId, 1));
        assertEquals("dead", result.get("fightReport").get(0).get("state").asString(), result.toString());
    }

    @Test
    void theSceneAndThePlayerAreBothToldHowTheFightStands() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        setTemplate(gameId, "High Orc 2", "hungry_conscript");
        pastFirstExchange(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "*I cut the orc*", 0);

        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("say out loud in plain words that they give up"), results);
        assertTrue(results.contains("Still on their feet and fighting: High Orc 3"), results);
        assertTrue(results.contains("None of them falls, dies, runs or gives up"), results);

        JsonNode report = result.get("fightReport");
        List<String> states = new java.util.ArrayList<>();
        report.forEach(entry -> states.add(entry.get("name").asString() + ":" + entry.get("state").asString()));
        assertTrue(states.containsAll(List.of("High Orc 1:dead", "High Orc 2:surrendered", "High Orc 3:fighting")), states.toString());
        assertEquals(report, getData("/turns/history?gameId=" + gameId).get(0).get("fightReport"), "still there after a reload");

        String calc = calcOf(gameId, 1);
        assertTrue(calc.contains("\n\nYour allies"), "blocks are set apart: " + calc);
        assertTrue(calc.contains("High Orc 2 surrenders: +"), calc);
    }

    @Test
    void enemiesOfAGroupHaveTheirOwnNamesAndThePlayerCanUseThem() throws Exception {
        long gameId = createRealGame("devour", "male", "katana");
        List<String> labels = jdbc.queryForList("SELECT label FROM dt_encounter_enemy WHERE game_id = ?", String.class, gameId);
        assertEquals(3, new java.util.HashSet<>(labels).size(), labels.toString());
        assertTrue(labels.stream().allMatch(l -> l.endsWith(" High Orc") && !l.matches(".*\\d.*")), labels.toString());

        JsonNode highlights = getData("/turns/history?gameId=" + gameId).get(0).get("highlights");
        List<String> marked = new java.util.ArrayList<>();
        highlights.forEach(h -> marked.add(h.get("name").asString() + ":" + h.get("side").asString()));
        assertTrue(marked.contains(labels.getFirst() + ":enemy"), marked.toString());
        assertTrue(marked.contains(labels.getFirst().replace(" High Orc", " Orc") + ":enemy"), "the short way of saying it: " + marked);
        assertTrue(marked.contains("Seline:ally"), marked.toString());

        jdbc.update("UPDATE dt_encounter_enemy SET label = 'Scarred High Orc' WHERE game_id = ? AND label = ?", gameId, labels.getLast());
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "the scarred orc")));
        JsonNode result = submit(gameId, "*I cut the scarred orc*", 0);
        assertTrue(calcOf(gameId, 1).contains("Katana attack → Scarred High Orc"), calcOf(gameId, 1));
        result.get("highlights").forEach(h -> assertNotNull(h.get("side")));
    }

    @Test
    void optionsDoNotUseANameTheCharacterHasOnlyOverheard() throws Exception {
        ai.proposedOptions = List.of("Seline, hold the line!", "*I step in front of the tall woman*", "Who are you people?");
        try {
            long gameId = createGame("devour", "male");
            JsonNode history = getData("/turns/history?gameId=" + gameId);
            assertEquals(2, history.get(0).get("options").size(), history.get(0).get("options").toString());
            assertTrue(ai.lastOptionsView.contains("names the character hasn't been told\n- Seline"), ai.lastOptionsView);

            // Once she tells him, he can use it.
            ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of("Seline"));
            JsonNode result = submitRaw(gameId, "Who are you?", 0);
            assertEquals(3, result.get("options").size(), result.toString());
            assertFalse(ai.lastOptionsView.contains("- Seline: tall\n- Mirelle"), ai.lastOptionsView);
        } finally {
            ai.proposedOptions = List.of("*I swing at the orc*", "Hold on, let us talk.", "*I step back* Careful!");
        }
    }

    // ----- Armies -----

    private void spawnOrcs(long gameId, int turn, int count) throws Exception {
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(), "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new EncounterSpawn("High Orc", count)), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        turnKeepingExtraction(gameId, turn);
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
    }

    /** The opening orcs are gone and 200 more have arrived. Allies are out of it, so the numbers are the avatar's own. */
    private long armyGame(String weapon) throws Exception {
        long gameId = createGameWith("devour", "male", weapon);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ?", gameId);
        spawnOrcs(gameId, 0, 200);
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ?", gameId);
        return gameId;
    }

    private int armyLeft(long gameId) {
        return jdbc.queryForObject("SELECT headcount FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL", Integer.class, gameId);
    }

    private String chiefOf(long gameId) {
        return jdbc.queryForObject("SELECT c.label FROM dt_encounter_enemy e JOIN dt_encounter_enemy c ON c.id = e.chief_enemy_id WHERE e.game_id = ? AND e.headcount IS NOT NULL", String.class, gameId);
    }

    @Test
    void enemyNamesNeverRepeatEvenAfterTheMarksRunOut() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        // Every orc now gets its turn, so the avatar has to outlast them for this many turns.
        jdbc.update("UPDATE dt_character SET vit_stat = 3000, hp = 30000 WHERE game_id = ? AND is_player = 1", gameId);
        for (int turn = 0; turn < 3; turn++) {
            ai.queuedNarrations.add("Eight more orcs burst out of the trees.");
            spawnOrcs(gameId, turn, 8);
        }
        List<String> labels = jdbc.queryForList("SELECT label FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", String.class, gameId);
        assertEquals(27, labels.size(), labels.toString());
        assertEquals(27, new java.util.HashSet<>(labels).size(), labels.toString());
    }

    @Test
    void anArmyIsAChiefTwoChampionsAndOneCrowd() throws Exception {
        long gameId = armyGame("katana");
        List<String> labels = jdbc.queryForList("SELECT label FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", String.class, gameId);
        assertEquals(4, labels.size(), labels.toString());
        assertTrue(labels.contains("High Orc Army"), labels.toString());
        assertEquals(197, armyLeft(gameId));
        assertTrue(chiefOf(gameId).endsWith(" High Orc Chief"), chiefOf(gameId));

        submitHarmlessTurn(gameId, 1);
        assertTrue(ai.lastNarrateContext.contains("about 197 of 197 left"), ai.lastNarrateContext);
    }

    @Test
    void aSwordCutsOneSoldierAtATimeAndTheCrowdKeepsSwinging() throws Exception {
        long gameId = armyGame("katana");
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "the orc army")));
        JsonNode result = submit(gameId, "*I cut into the army*", 1);

        assertEquals(197, armyLeft(gameId), "600 damage doesn't finish one 975 HP soldier");
        String results = resultsOf(gameId, 2);
        assertTrue(results.contains("none falls yet. About 197 are left."), results);
        assertEquals(3, results.split("High Orc Army (hits the avatar|strikes back but misses)", -1).length - 1, results);

        boolean counted = false;
        for (JsonNode entry : result.get("fightReport")) {
            counted = counted || ("High Orc Army".equals(entry.get("name").asString()) && "about 197 of 197 left".equals(entry.get("health").asString()));
        }
        assertTrue(counted, result.get("fightReport").toString());
    }

    @Test
    void aSweepReachesManyInACrowd() throws Exception {
        long gameId = armyGame("greatsword");
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc Army")));
        submit(gameId, "*I sweep through the army*", 1);
        assertTrue(calcOf(gameId, 2).contains("Sweeping a packed crowd"), calcOf(gameId, 2));
        int pool = jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL", Integer.class, gameId);
        int full = jdbc.queryForObject("SELECT max_hp FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL", Integer.class, gameId);
        assertTrue(pool < full, "the sweep wears down the army's pool: " + pool + " of " + full);
    }

    @Test
    void overwhelmingPowerDoesNotWipeOutAWholeArmyInOneBlow() throws Exception {
        long gameId = armyGame("katana");
        jdbc.update("UPDATE dt_character SET level = 60 WHERE game_id = ? AND is_player = 1", gameId);
        jdbc.update("UPDATE dt_monster SET level = 1 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc Army")));
        submit(gameId, "*I cut into the army*", 1);
        assertTrue(calcOf(gameId, 2).contains("overwhelming power"), calcOf(gameId, 2));
        assertEquals(192, armyLeft(gameId));
    }

    @Test
    void killingTheChiefBreaksTheArmyEvenInTheFirstExchange() throws Exception {
        long gameId = armyGame("katana");
        String chief = chiefOf(gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ? AND label = ?", gameId, chief);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", chief)));
        JsonNode result = submit(gameId, "*I behead the chief*", 1);

        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL", String.class, gameId));
        assertEquals(197, armyLeft(gameId), "they run, they don't die");
        assertTrue(resultsOf(gameId, 2).contains("its leader is gone"), resultsOf(gameId, 2));
        assertTrue(result.get("fightReport").toString().contains("\"High Orc Army\""), result.get("fightReport").toString());
        assertFalse(resultsOf(gameId, 2).contains("High Orc Army hits the avatar"), "a broken army doesn't swing");
    }

    @Test
    void anArmyBreaksOnceHalfOfItHasFallenUnlessItIsMindless() throws Exception {
        long gameId = armyGame("katana");
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'relentless_dead' WHERE game_id = ? AND headcount IS NULL", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = ?, headcount = 98 WHERE game_id = ? AND headcount IS NOT NULL", 98 * 975, gameId);
        pastFirstExchange(gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc Army")));
        submit(gameId, "*I cut into the army*", 1);
        assertTrue(resultsOf(gameId, 2).contains("too many of them have fallen"), resultsOf(gameId, 2));

        long undead = armyGame("katana");
        jdbc.update("UPDATE dt_monster SET definition = REPLACE(definition, '\"kind\":null', '\"kind\":\"mindless\"') WHERE game_id = ?", undead);
        assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM dt_monster WHERE game_id = ? AND definition LIKE '%mindless%'", Integer.class, undead) > 0, "fixture");
        jdbc.update("UPDATE dt_encounter_enemy SET template_code = 'relentless_dead' WHERE game_id = ? AND headcount IS NULL", undead);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = ?, headcount = 98 WHERE game_id = ? AND headcount IS NOT NULL", 98 * 975, undead);
        pastFirstExchange(undead);
        jdbc.update("UPDATE dt_character SET hp = 100000 WHERE game_id = ? AND is_player = 1", undead);
        submit(undead, "*I cut into the horde*", 1);
        assertEquals("fighting", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL", String.class, undead));
    }

    @Test
    void aFallenArmyLeavesNoCorpsesToSellAndCapsItsXp() throws Exception {
        long gameId = armyGame("katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND headcount IS NULL", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET chief_enemy_id = NULL, hp = 1, headcount = 1 WHERE game_id = ? AND headcount IS NOT NULL", gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc Army")));
        submit(gameId, "*I cut down the last of them*", 1);

        assertEquals(0, armyLeft(gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND headcount IS NOT NULL AND corpse_location_id IS NOT NULL", Integer.class, gameId));
        assertTrue(calcOf(gameId, 2).contains("High Orc Army defeated: +1500 XP"), calcOf(gameId, 2));
        assertTrue(resultsOf(gameId, 2).contains("All enemies in this fight are down"), resultsOf(gameId, 2));
    }

    @Test
    void anArmyAttacksWhenThePlayerTalksOrWaitsAndOnlyOnceAnExchange() throws Exception {
        long gameId = armyGame("katana");
        jdbc.update("UPDATE dt_character SET hp = 100000 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submitRaw(gameId, "Stop, let us talk!", 1);
        String talking = resultsOf(gameId, 2);
        assertEquals(3, talking.split("High Orc Army (hits the avatar|strikes back but misses)", -1).length - 1, talking);

        submitRaw(gameId, "/continue", 2);
        String waiting = resultsOf(gameId, 3);
        assertEquals(3, waiting.split("High Orc Army (hits the avatar|strikes back but misses)", -1).length - 1, waiting);

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc Army")));
        submit(gameId, "*I cut into the army*", 3);
        String attacking = resultsOf(gameId, 4);
        assertEquals(3, attacking.split("High Orc Army (hits the avatar|strikes back but misses)", -1).length - 1, "not a second time at the end of the turn: " + attacking);
    }

    // ----- Time Stop lasts as long as it's paid for -----

    private static IntentAction neckUntilDead(String target, String condition) {
        return new IntentAction("attack", "", target, "neck", true, false, "", "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 0, condition, true);
    }

    @Test
    void timeStopBlowsAlwaysCritAndKillTwoOrcsOn125Mp() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_character SET mp = 125 WHERE game_id = ? AND is_player = 1", gameId);
        // Two stopped-time blows of 193 each kill an orc of 380.
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 380, max_hp = 380 WHERE game_id = ? AND label IN ('High Orc 1', 'High Orc 2')", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), neckUntilDead("High Orc 1", ""), neckUntilDead("High Orc 2", "target_died")));
        submit(gameId, "*I stop time, cut the nearest orc's neck until it dies, then the same to the second*", 0);

        String calc = calcOf(gameId, 1);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId), calc);
        assertTrue(calc.contains("Time Stop costs 40 MP: MP 125 → 85"), calc);
        assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", Integer.class, gameId), calc);
        // Orc 1 takes the free first strike and one paid blow, and orc 2 takes two paid blows.
        assertEquals(3, calc.split("Time stays stopped", -1).length - 1, calc);
        assertTrue(calc.contains("MP 45 → 25"), calc);
        assertEquals(3, calc.split("Time is stopped: automatic crit", -1).length - 1, calc);
        assertTrue(calc.indexOf("Level up") > calc.indexOf("Time starts again"), "XP waits, so a level-up can't refill the freeze: " + calc);
        assertFalse(calc.contains("Katana attack → High Orc 3"), calc);
    }

    @Test
    void whenBlowsCanNoLongerBePaidForTimeRestartsAndThePlanStopsThere() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        jdbc.update("UPDATE dt_character SET mp = 50 WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), untilDead("High Orc 1"), action("attack", "", "High Orc 2")));
        submit(gameId, "*I stop time and cut the orc until it dies, then the next, until I run out of mana*", 0);
        String calc = calcOf(gameId, 1);
        assertEquals(calc.indexOf("Katana attack"), calc.lastIndexOf("Katana attack"), "only the free first strike: " + calc);
        assertTrue(calc.indexOf("Your allies") > calc.indexOf("Time starts again"), "everyone else moves when time restarts: " + calc);
        assertTrue(calc.contains("Out of MP for more blows"), calc);
        assertTrue(resultsOf(gameId, 1).contains("End the scene so the player can choose"), resultsOf(gameId, 1));
        assertTrue(jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", Integer.class, gameId) > 0, "it survives, and the player decides");
    }

    @Test
    void thePlayerCanKeepSomeMpBackFromTheFreeze() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        IntentAction stopKeeping50 = new IntentAction("use_power", "Time Stop", "", "", false, false, "", "normal", "STR", 0, "decent", false, "foot", "short", "safe", false, false, 50);
        ai.intent = () -> new IntentResult(List.of(stopKeeping50, action("attack", "", "High Orc 1"), action("attack", "", "High Orc 1")));
        submit(gameId, "*I stop time, keep 50 MP, and cut the orc twice*", 0);
        String calc = calcOf(gameId, 1);
        assertFalse(calc.contains("Time stays stopped"), "60 MP left, and a 20 MP blow would go under 50: " + calc);
        assertEquals(calc.indexOf("Katana attack"), calc.lastIndexOf("Katana attack"), "the second cut isn't made: " + calc);
    }

    @Test
    void aSweepIsOneBlowAndABossCostsTwiceAsMuch() throws Exception {
        long gameId = createGameWith("time_stop", "male", "greatsword");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100000, max_hp = 100000 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1")));
        JsonNode result = submit(gameId, "*I stop time and sweep the orcs*", 0);
        String calc = calcOf(gameId, 1);
        assertEquals(1, calc.split("Time stays stopped", -1).length - 1, calc);
        assertEquals(40, result.get("state").get("mp").asInt());

        long boss = createGameWith("time_stop", "male", "greatsword");
        jdbc.update("UPDATE dt_monster SET rank_code = 'boss' WHERE game_id = ?", boss);
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Time Stop", ""), action("attack", "", "High Orc 1")));
        JsonNode bossResult = submit(boss, "*I stop time and sweep the boss*", 0);
        assertTrue(calcOf(boss, 1).contains("each blow costs 40 MP"), calcOf(boss, 1));
        assertEquals("RESOLVED", bossResult.get("status").asString());
    }

    @Test
    void aTheoryAboutTheAvatarLastsUntilItChangesAndStaysHiddenFromThePlayerView() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ?", gameId);
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "", "", "", "enchanted boots")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 0);

        // A later scene with nothing new about it keeps what she believes.
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "calm", "calm", "")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 1);
        submitHarmlessTurn(gameId, 2);
        assertTrue(ai.lastNarrateContext.contains("a guess that may be wrong: enchanted boots"), ai.lastNarrateContext);
        assertFalse(ai.lastOptionsView.contains("enchanted boots"), "the player only learns it if she says it");

        // She still holds it while she's away.
        ai.people = new PeopleUpdates(List.of("Mirelle"), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ?", gameId);
        submitHarmlessTurn(gameId, 3);
        submitHarmlessTurn(gameId, 4);
        assertTrue(ai.lastNarrateContext.contains("enchanted boots"), ai.lastNarrateContext);

        // Seeing something that doesn't fit changes it.
        ai.people = new PeopleUpdates(List.of("Seline"), List.of(new NpcUpdate("Seline", "", "", "", "some kind of blink spell")), List.of(), List.of(), List.of(), List.of(), false);
        submitHarmlessTurn(gameId, 5);
        submitHarmlessTurn(gameId, 6);
        assertTrue(ai.lastNarrateContext.contains("some kind of blink spell"), ai.lastNarrateContext);
        assertFalse(ai.lastNarrateContext.contains("enchanted boots"), ai.lastNarrateContext);
    }

    @Test
    void eachAiCallAndTheWholeRequestAreTimed() throws Exception {
        long gameId = createGame("devour", "male");
        usageTracker.start();
        usageTracker.record("narrator", "claude-sonnet-5-5", 1, 1, 0, 0, 1234L);
        usageTracker.finish(gameId, 99);
        assertEquals(1234L, jdbc.queryForObject("SELECT duration_ms FROM dt_ai_usage WHERE game_id = ? AND turn_number = 99", Long.class, gameId));
        assertNotNull(jdbc.queryForObject("SELECT request_ms FROM dt_ai_usage WHERE game_id = ? AND turn_number = 99", Long.class, gameId));

        // The next request starts clean, so it can't report the last one's start time.
        usageTracker.record("options", "claude-haiku-5-5", 1, 1, 0, 0, 5L);
        usageTracker.finish(gameId, 98);
        assertNull(jdbc.queryForObject("SELECT request_ms FROM dt_ai_usage WHERE game_id = ? AND turn_number = 98", Long.class, gameId));
    }

    // ----- Suggested replies that make sense -----

    @Test
    void repliesAimedAtTheDeadAreReplacedWhileTheirBodiesCanStillBeLooted() throws Exception {
        long gameId = createGame("devour", "male");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET label = 'Young High Orc' WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        ai.queuedOptions.add(List.of("*I wait for the Young High Orc to come to me*", "Don't move, young orc!", "*I step back*"));
        ai.queuedOptions.add(List.of("*I search the Young High Orc's body*", "What now?", "*I step back*"));
        int calls = ai.optionCalls;
        JsonNode result = submitRaw(gameId, "Hello", 0);

        List<String> options = new java.util.ArrayList<>();
        result.get("options").forEach(o -> options.add(o.asString()));
        assertEquals(List.of("*I step back*", "*I search the Young High Orc's body*", "What now?"), options);
        assertEquals(calls + 2, ai.optionCalls, "one second try");
        assertTrue(ai.lastOptionsView.contains("Dead, so they can't hear, answer or fight: "), ai.lastOptionsView);
        assertTrue(ai.lastOptionsView.contains("Nobody is fighting right now."), ai.lastOptionsView);
        assertTrue(ai.lastOptionsView.contains("thrown out"), "the second try is told why: " + ai.lastOptionsView);

        String rejected = jdbc.queryForObject("SELECT rejected_options FROM dt_turn WHERE game_id = ? AND turn_number = 1", String.class, gameId);
        assertTrue(rejected.contains("I wait for the Young High Orc") && rejected.contains("they're dead"), rejected);
    }

    @Test
    void aFailedSecondTryKeepsTheRepliesThatWereFine() throws Exception {
        long gameId = createGame("devour", "male");
        ai.queuedOptions.add(List.of("*I step back*", "Seline, wait!"));
        ai.optionsFailure = new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        JsonNode result = submitRaw(gameId, "Hello", 0);
        assertEquals("RESOLVED", result.get("status").asString());
        assertEquals(1, result.get("options").size(), result.toString());
        assertTrue(jdbc.queryForObject("SELECT rejected_options FROM dt_turn WHERE game_id = ? AND turn_number = 1", String.class, gameId).contains("Seline"));
    }

    @Test
    void threeGoodRepliesNeedNoSecondTry() throws Exception {
        long gameId = createGame("devour", "male");
        int calls = ai.optionCalls;
        submitRaw(gameId, "Hello", 0);
        assertEquals(calls + 1, ai.optionCalls);
        assertNull(jdbc.queryForObject("SELECT rejected_options FROM dt_turn WHERE game_id = ? AND turn_number = 1", String.class, gameId));
    }

    @Test
    void onlyRepliesThatNeedTheDeadAliveAreThrownOut() {
        // The three the filter wrongly threw out in a real game.
        assertFalse(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("Yes, I'll walk with you to the shrine. *I pick up the Young High Orc's sword and tuck it under my arm as I start walking*", "Young High Orc"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("I want my share of the coin. *I start cutting the tusks from the Scarred High Orc's skull*", "Scarred High Orc"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("Yes, I'll walk with you. *I finish cutting the tusks from the Dark High Orc and wrap them in cloth before I stand*", "Dark High Orc"));
        // And the one it was meant to catch.
        assertTrue(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("*I keep my eyes on the Young High Orc and wait for him to come to me* Don't speak to me again until this road is clear.", "Young High Orc"));
        assertTrue(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("Don't move, young orc!", "Young High Orc"));
        assertTrue(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("*I attack the Scarred Orc*", "Scarred High Orc"));
        assertFalse(com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.aimedAtTheDead("The Young High Orc is dead. Let's go.", "Young High Orc"));
    }

    @Test
    void whenThePeopleInASceneAgreeTheCorpsesAreTheAvatarsTheyReallyBecomeTheirs() throws Exception {
        long gameId = gameWithUnclaimedCorpses(2);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(new NpcCorpseClaim("Kai", "High Orc Corpse", 0)));
        JsonNode state = submit(gameId, "You don't mind if I take them, right?", 0).get("state");
        ai.extraction = () -> emptyExtraction(0, "", 0, "");

        assertEquals(0, state.get("unclaimedCorpsesHere").size(), state.toString());
        assertEquals(2, jdbc.queryForObject("SELECT i.quantity FROM dt_inventory i JOIN dt_character c ON c.id = i.character_id WHERE i.game_id = ? AND c.is_player = 1", Integer.class, gameId));
        assertTrue(calcOf(gameId, 1).contains("The others agree: 2 × High Orc Corpse is yours"), calcOf(gameId, 1));
    }

    // ----- The scene editor -----

    @Test
    void theEditorOnlyChangesExactSentencesItCanFindOnce() {
        String scene = "\"Stone,\" Kestrin says. Fog rolls in. Fog rolls in.";
        var fixed = com.cerouno.mythrift.games.ng.engine.SceneEditor.apply(scene, java.util.Arrays.asList(
                new SceneEdit("\"Stone,\"", "x".repeat(400)),
                new SceneEdit("\"Stone,\" Kestrin says.", "\"Hold it there, I'll put a stone under it,\" Kestrin says."),
                new SceneEdit("Not in the scene.", "Ignored."),
                new SceneEdit("Fog rolls in.", "Appears twice, so it's ambiguous."),
                new SceneEdit("", "Blank."), null), "Kai");
        assertEquals("\"Hold it there, I'll put a stone under it,\" Kestrin says. Fog rolls in. Fog rolls in.", fixed.scene());
        assertEquals(1, fixed.applied().size());
    }

    @Test
    void theEditedSceneIsWhatThePlayerAndTheRestOfTheTurnSee() throws Exception {
        long gameId = createGame("devour", "male");
        ai.sceneEdits = List.of(new SceneEdit("SCENE:", "EDITED:"));
        try {
            JsonNode result = submitRaw(gameId, "Hello", 0);
            assertTrue(result.get("narration").asString().startsWith("EDITED:"), result.toString());
            assertTrue(ai.lastExtractedScene.startsWith("EDITED:"), "state is read from the same text");
            assertTrue(getData("/turns/history?gameId=" + gameId).get(0).get("narration").asString().startsWith("EDITED:"));
            String saved = jdbc.queryForObject("SELECT scene_edits FROM dt_turn WHERE game_id = ? AND turn_number = 1", String.class, gameId);
            assertTrue(saved.contains("SCENE:") && saved.contains("EDITED:"), "before and after are kept: " + saved);
        } finally {
            ai.sceneEdits = List.of();
        }
    }

    @Test
    void ifTheEditorFailsTheSceneStandsAsWritten() throws Exception {
        long gameId = createGame("devour", "male");
        ai.editorFailure = new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        try {
            JsonNode result = submitRaw(gameId, "Hello", 0);
            assertEquals("RESOLVED", result.get("status").asString(), result.toString());
            assertTrue(result.get("narration").asString().startsWith("SCENE:"), result.toString());
        } finally {
            ai.editorFailure = null;
        }
    }

    // ----- Sharing a kill -----

    private static ExtractionResult withItems(List<ItemSpec> items, List<NpcCorpseClaim> claims) {
        return new ExtractionResult(List.of(), List.of(), List.of(), items, List.of(), 0, "", 0, "", 0, List.of(),
                "", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), claims);
    }

    @Test
    void tusksSomeoneHandsOverReachTheInventoryAndTheRestGoesToTheParty() throws Exception {
        long gameId = gameWithUnclaimedCorpses(3);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ItemSpec tusks = new ItemSpec("High Orc Tusk", "other", "common", 999999, 4, "gift", "Cut from a High Orc.", 0, "", false, 0, "", "", "");
        ai.extraction = () -> withItems(List.of(tusks), List.of(new NpcCorpseClaim("Seline", "High Orc Corpse", 0)));
        JsonNode state = submitRaw(gameId, "I will take the tusks only, you all can get the rest, agree?", 0).get("state");
        ai.extraction = () -> emptyExtraction(0, "", 0, "");

        assertEquals(0, state.get("unclaimedCorpsesHere").size(), "nothing is left unclaimed: " + state);
        JsonNode inventory = getData("/state/inventory?gameId=" + gameId);
        assertTrue(inventory.toString().contains("High Orc Tusk"), inventory.toString());
        assertEquals(4, jdbc.queryForObject("SELECT inv.quantity FROM dt_inventory inv JOIN dt_item i ON i.id = inv.item_id WHERE inv.game_id = ? AND i.name = 'High Orc Tusk'", Integer.class, gameId));
        assertEquals(3, jdbc.queryForObject("SELECT i.quantity FROM dt_inventory i JOIN dt_character c ON c.id = i.character_id WHERE i.game_id = ? AND c.name = 'Seline'", Integer.class, gameId));
        // However much the AI says they're worth, they're priced as a material.
        assertEquals(100L, jdbc.queryForObject("SELECT price_cp FROM dt_item WHERE game_id = ? AND name = 'High Orc Tusk'", Long.class, gameId));
        assertEquals("material", jdbc.queryForObject("SELECT type FROM dt_item WHERE game_id = ? AND name = 'High Orc Tusk'", String.class, gameId));
    }

    @Test
    void aFirstNameMeansTheAvatarEvenWithALongerRegisteredName() throws Exception {
        long gameId = gameWithUnclaimedCorpses(1);
        jdbc.update("UPDATE dt_character SET name = 'Kai test 3' WHERE game_id = ? AND is_player = 1", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> withItems(List.of(), List.of(new NpcCorpseClaim("Kai", "High Orc Corpse", 0)));
        JsonNode state = submitRaw(gameId, "Can I take it?", 0).get("state");
        ai.extraction = () -> emptyExtraction(0, "", 0, "");
        assertEquals(0, state.get("unclaimedCorpsesHere").size(), state.toString());
        assertFalse(calcOf(gameId, 1).contains("Ignored"), calcOf(gameId, 1));
    }

    @Test
    void someoneSayingTheirNameCountsInTheSameTurn() throws Exception {
        long gameId = createGame("devour", "male");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.nextNarration = "\"I am Seline Holt,\" she says. \"I'm not telling you who I am,\" says another.";
        ai.proposedOptions = List.of("Seline, thank you.", "*I nod*", "Who are you?");
        try {
            JsonNode result = submitRaw(gameId, "Who are you?", 0);
            assertEquals(3, result.get("options").size(), result.toString());
            assertFalse(ai.lastOptionsView.contains("- Seline: tall"), ai.lastOptionsView);
            assertTrue(ai.lastOptionsView.contains("- Mirelle: small"), "she hasn't said hers: " + ai.lastOptionsView);
        } finally {
            ai.nextNarration = null;
            ai.proposedOptions = List.of("*I swing at the orc*", "Hold on, let us talk.", "*I step back* Careful!");
        }
    }

    @Test
    void theEditorCantAddTheAvatarsNameToALine() {
        // From a real game, where nobody had been told his name.
        String scene = "\"Stranger! Keep low!\" Kai ducks.";
        var fixed = com.cerouno.mythrift.games.ng.engine.SceneEditor.apply(scene, List.of(new SceneEdit("\"Stranger! Keep low!\"", "\"Afiq! Keep low!\"")), "Afiq test 4");
        assertEquals(scene, fixed.scene());
        assertTrue(fixed.applied().isEmpty());

        // A line that already had it can still be fixed.
        var allowed = com.cerouno.mythrift.games.ng.engine.SceneEditor.apply("\"Afiq, that one.\"", List.of(new SceneEdit("\"Afiq, that one.\"", "\"Afiq, look at the tall orc.\"")), "Afiq test 4");
        assertEquals("\"Afiq, look at the tall orc.\"", allowed.scene());
    }

    // ----- Attacking someone who only exists in the story -----

    private long gameWithNoFight() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ?", gameId);
        return gameId;
    }

    private static MonsterSpec goblin() {
        return new MonsterSpec("Goblin", 8, "weak", new AttrsSpec(5, 5, 5, 3, 5, 3), "", "", "", List.of(), "Rusty knife", 5, 5, "cowardly", true, "people");
    }

    @Test
    void attackingSomeoneOnlyInTheStoryMakesThemARealEnemyWithXp() throws Exception {
        long gameId = gameWithNoFight();
        ai.describedEnemies = List.of(goblin());
        try {
            ai.intent = () -> new IntentResult(List.of(untilDead("goblin")));
            submit(gameId, "*I attack to kill the goblin*", 0);
            String calc = calcOf(gameId, 1);
            assertTrue(calc.contains("Katana attack → Goblin"), "a real attack, not a luck check: " + calc);
            assertEquals(0, jdbc.queryForObject("SELECT hp FROM dt_encounter_enemy WHERE game_id = ? AND label = 'Goblin'", Integer.class, gameId), calc);
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_stat_log WHERE game_id = ? AND field_name = 'xp' AND reason = 'defeated Goblin'", Integer.class, gameId), "the kill pays XP");
        } finally {
            ai.describedEnemies = List.of();
        }
    }

    @Test
    void attackingSomethingThatCantFightStaysAFeatAndARegisteredPersonIsLeftAlone() throws Exception {
        long gameId = gameWithNoFight();
        int calls = ai.describeCalls;
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "the door")));
        submit(gameId, "*I attack the door*", 0);
        assertEquals(calls + 1, ai.describeCalls);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId));

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Seline")));
        submit(gameId, "*I attack Seline*", 1);
        assertEquals(calls + 1, ai.describeCalls, "she already exists, so nothing is invented");
    }

    // ----- The avatar's secrets -----

    @Test
    void tellingHerEverythingDoesNotGiveAwayThePlayersSecret() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.queuedNarrations.add("\"I stopped time,\" he says. \"The sword comes from inside me.\"");
        ai.queuedNarrations.add("\"It was a threat, so I killed it,\" he says.");
        int narrations = ai.narrations;
        JsonNode result = submit(gameId, "i tell her everything", 0);

        assertTrue(result.get("narration").asString().contains("It was a threat"), result.toString());
        assertEquals(narrations + 2, ai.narrations, "written a second time");
        assertTrue(ai.lastNarrateResults.contains(com.cerouno.mythrift.games.ng.engine.SecretGuard.KEEP_THE_SECRET), ai.lastNarrateResults);
    }

    @Test
    void thePlayerCanRevealASecretByNamingItAndUsingAPowerRevealsNothing() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));

        // Using it isn't telling anyone, so the scene still can't say it aloud.
        ai.queuedNarrations.add("\"You stopped time!\" she says.");
        ai.queuedNarrations.add("\"How did you do that?\" she says.");
        JsonNode used = submit(gameId, "*I activate time stop*", 0);
        assertTrue(used.get("narration").asString().contains("How did you do that"), used.toString());

        // Saying it aloud is the player's choice, and it stays out in the open after that.
        ai.queuedNarrations.add("\"I can stop time,\" he says.");
        JsonNode told = submitRaw(gameId, "I can stop time", 1);
        assertTrue(told.get("narration").asString().contains("I can stop time"), told.toString());
        assertEquals(0, ai.queuedNarrations.size());
        ai.queuedNarrations.add("\"You stopped time,\" she says.");
        JsonNode later = submitRaw(gameId, "Now you know", 2);
        assertTrue(later.get("narration").asString().contains("You stopped time"), later.toString());
    }

    @Test
    void anActionAboutTellingCanRevealTheirPowers() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.queuedNarrations.add("\"I stopped time,\" he says. \"The sword comes from inside me.\"");
        JsonNode result = submit(gameId, "*I tell her all about my powers*", 0);
        assertTrue(result.get("narration").asString().contains("I stopped time"), result.toString());
        assertEquals(0, ai.queuedNarrations.size());
    }

    // ----- A fight doesn't wait -----

    @Test
    void enemiesAndAlliesKeepFightingWhileTheAvatarTalks() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        JsonNode result = submitRaw(gameId, "Let's talk about this", 0);
        assertTrue(resultsOf(gameId, 1).contains("The fight doesn't stop"), resultsOf(gameId, 1));
        assertTrue(result.get("state").get("hp").asInt() < 275 || resultsOf(gameId, 1).contains("misses the avatar"), "an enemy attacked: " + resultsOf(gameId, 1));
    }

    @Test
    void nothingPressesWhenThereIsNoFight() throws Exception {
        long gameId = gameWithNoFight();
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submitRaw(gameId, "Nice weather", 0);
        assertEquals("No rolls this turn.", calcOf(gameId, 1));
    }

    // ----- Running away -----

    @Test
    void runningAwayLeavesEnemiesBehindAliveAndGoingBackRestartsTheFight() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(action("flee", "", "")));
        submit(gameId, "*I run into the woods*", 0);
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND morale_state = 'left_behind'", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND is_player = 0 AND (scene_ally = 1 OR in_scene = 1)", Integer.class, gameId), "the party stayed behind");
        assertTrue(resultsOf(gameId, 1).contains("stay behind"), resultsOf(gameId, 1));

        // Saying something to them isn't blocked as if they were dead, and the narrator knows where they are.
        ai.intent = () -> new IntentResult(List.of(action("persuade", "", "High Orc 1")));
        assertEquals("RESOLVED", submitRaw(gameId, "Give me your money or I kill you", 1).get("status").asString());
        assertTrue(ai.lastNarrateContext.contains("Enemies the avatar ran from"), ai.lastNarrateContext);

        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        submit(gameId, "*I go back and cut the orc*", 2);
        assertTrue(calcOf(gameId, 3).contains("Katana attack → High Orc 1"), calcOf(gameId, 3));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND active = 1", Integer.class, gameId), "they're all back in it");
    }

    // ----- Attacking anyone -----

    @Test
    void attackingAnAllyTurnsThemIntoARealEnemyWithAMemoryOfIt() throws Exception {
        long gameId = gameWithNoFight();
        int before = jdbc.queryForObject("SELECT r.friendship FROM dt_relationship r JOIN dt_character c ON c.id = r.npc_id WHERE r.game_id = ? AND c.name = 'Seline'", Integer.class, gameId);
        ai.intent = () -> new IntentResult(List.of(untilDead("Seline")));
        submit(gameId, "*I attack Seline until she dies*", 0);

        assertTrue(calcOf(gameId, 1).contains("Katana attack → Seline"), calcOf(gameId, 1));
        assertEquals("dead", jdbc.queryForObject("SELECT status FROM dt_character WHERE game_id = ? AND name = 'Seline'", String.class, gameId));
        assertEquals(before - 40, jdbc.queryForObject("SELECT r.friendship FROM dt_relationship r JOIN dt_character c ON c.id = r.npc_id WHERE r.game_id = ? AND c.name = 'Seline'", Integer.class, gameId));
        assertTrue(resultsOf(gameId, 1).contains("Everyone watching is shocked"), resultsOf(gameId, 1));
        assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM dt_stat_log WHERE game_id = ? AND field_name = 'xp' AND reason = 'defeated Seline'", Integer.class, gameId) == 1, "a kill is a kill");
        assertEquals(0, statusOf(gameId).get("unclaimedCorpsesHere").size(), "a person isn't a corpse for sale");
    }

    // ----- Talking enemies round -----

    private static IntentAction persuadeTo(String goal, String target) {
        return new IntentAction("persuade", "", target, "", false, false, "", "easy", "LUK", 0, "strong", false, "", goal, "", false, false, 0);
    }

    @Test
    void anEnemyTalkedIntoJoiningBecomesAComradeWithNoCorpse() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0, in_scene = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 700 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("join", "High Orc 1")));
        JsonNode result = submitRaw(gameId, "Put your axe down and come with me", 0);

        assertEquals("joined", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND name = 'High Orc 1' AND is_traveling = 1", Integer.class, gameId));
        assertEquals(0, result.get("state").get("unclaimedCorpsesHere").size(), result.toString());
        assertFalse(getData("/state/inventory?gameId=" + gameId).toString().contains("High Orc 1"), "a comrade isn't an item");
        assertTrue(getData("/state/relationships?gameId=" + gameId).toString().contains("High Orc 1"), "they're one of the avatar's people");
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_relationship r JOIN dt_character c ON c.id = r.npc_id WHERE r.game_id = ? AND c.name = 'High Orc 1' AND r.affection IS NOT NULL", Integer.class, gameId), "and not a romance option");

        // They fight beside the avatar from then on.
        submitHarmlessTurn(gameId, 1);
        assertTrue(calcOf(gameId, 2).contains("Ally High Orc 1 →") || !"alive".equals(jdbc.queryForObject("SELECT status FROM dt_character WHERE game_id = ? AND name = 'High Orc 1'", String.class, gameId)), calcOf(gameId, 2));
        assertTrue(ai.lastNarrateContext.contains("- High Orc 1 (not human"), ai.lastNarrateContext);
    }

    @Test
    void enemiesCanBeTalkedIntoGivingUpOrLeavingButNotTheMindless() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("surrender", "High Orc 1")));
        submitRaw(gameId, "Give up", 0);
        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 1'", String.class, gameId));

        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("leave", "High Orc 2")));
        submitRaw(gameId, "Go away", 1);
        assertEquals("fled", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 2'", String.class, gameId));

        jdbc.update("UPDATE dt_monster SET definition = REPLACE(definition, '\"kind\":null', '\"kind\":\"mindless\"') WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("join", "High Orc 3")));
        submitRaw(gameId, "Join me", 2);
        assertEquals("fighting", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 3'", String.class, gameId), calcOf(gameId, 3));
        assertTrue(calcOf(gameId, 3).contains("needed 5 or less"), calcOf(gameId, 3));
    }

    @Test
    void someoneOnlyInTheStoryWhoJoinsBecomesARealComradeAndCanBeNamed() throws Exception {
        long gameId = gameWithNoFight();
        ai.describedEnemies = List.of(goblin());
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of("Goblin"), List.of(), List.of(), false);
        try {
            submitRaw(gameId, "Come with me, little one", 0);
        } finally {
            ai.describedEnemies = List.of();
        }
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND name = 'Goblin' AND is_traveling = 1 AND status = 'alive'", Integer.class, gameId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dt_encounter_enemy WHERE game_id = ? AND label = 'Goblin'", Integer.class, gameId), "a friend isn't an enemy");

        ai.people = new PeopleUpdates(List.of(), List.of(new NpcUpdate("Goblin", "", "", "", "", "Snik")), List.of(), List.of(), List.of(), List.of(), false);
        submitRaw(gameId, "I'll call you Snik", 1);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_character WHERE game_id = ? AND name = 'Snik' AND occupation = 'Goblin'", Integer.class, gameId));
    }

    @Test
    void aComradeWhoDiesIsADeathNotACorpseForSale() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0, in_scene = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 100 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("join", "High Orc 1")));
        submitRaw(gameId, "Come with me", 0);
        jdbc.update("UPDATE dt_character SET status = 'dead', is_traveling = 0 WHERE game_id = ? AND name = 'High Orc 1'", gameId);
        assertEquals(0, statusOf(gameId).get("unclaimedCorpsesHere").size());
    }

    // ----- Small things that broke in play -----

    @Test
    void powersCanBeNamedInOtherWords() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "stop time", "")));
        assertEquals("RESOLVED", submit(gameId, "*I stop time*", 0).get("status").asString());
        assertTrue(calcOf(gameId, 1).contains("Time Stop costs"), calcOf(gameId, 1));
    }

    @Test
    void optionsLoseQuotesWrappedAroundThem() {
        assertEquals(List.of("Keep back. *I raise my sword*"), com.cerouno.mythrift.games.ng.engine.TurnOptionsGenerator.clean(List.of("\"Keep back. *I raise my sword*\"")));
    }

    @Test
    void onlyAFewPeopleGetLinesInAScene() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("UPDATE dt_character SET in_scene = 1 WHERE game_id = ? AND is_player = 0", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submitRaw(gameId, "Mirelle, are you hurt?", 0);
        String direction = ai.lastNarrateContext.substring(ai.lastNarrateContext.indexOf("## Who speaks in this scene"));
        assertTrue(direction.contains("Only these people have lines: Mirelle"), direction);
        assertTrue(direction.contains("don't speak in this scene"), direction);
    }

    @Test
    void anEnemyAnAllyKillsIsPlainlyDeadAndStaysGoneInLaterScenes() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ?", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        submitRaw(gameId, "Hold on", 0);
        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("Dead by the end of this scene"), results);
        assertTrue(results.contains(" is dead."), results);
        submitRaw(gameId, "Is it over?", 1);
        assertTrue(ai.lastNarrateContext.contains("Dead, so they can't hear, answer or fight"), ai.lastNarrateContext);
    }

    @Test
    void attackingWithNobodyToFightDoesNothing() throws Exception {
        long gameId = gameWithNoFight();
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "")));
        submit(gameId, "*I fight until they're all dead*", 0);
        assertTrue(calcOf(gameId, 1).contains("Nobody here to fight"), calcOf(gameId, 1));
        assertTrue(resultsOf(gameId, 1).contains("no enemy is here"), resultsOf(gameId, 1));
    }

    @Test
    void nobodySaysTheAvatarsNameUntilTheyGiveIt() throws Exception {
        long gameId = gameWithNoFight();
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.queuedNarrations.add("\"Kai, watch out!\" she says.");
        ai.queuedNarrations.add("\"Stranger, watch out!\" she says.");
        JsonNode result = submitRaw(gameId, "What's that?", 0);
        assertTrue(result.get("narration").asString().contains("Stranger"), result.toString());
        assertTrue(ai.lastNarrateContext.contains("hasn't told anyone their name"), ai.lastNarrateContext);

        ai.queuedNarrations.add("\"Kai, is it?\" she says.");
        JsonNode told = submitRaw(gameId, "My name is Kai", 1);
        assertTrue(told.get("narration").asString().contains("Kai, is it"), told.toString());
        assertEquals(0, ai.queuedNarrations.size());
    }

    @Test
    void aComradeIsntReportedAsGoneAndCanStillBeAttacked() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET scene_ally = 0, in_scene = 0 WHERE game_id = ?", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 700 WHERE game_id = ? AND label = 'High Orc 1'", gameId);
        dice.rolls.add(1);
        ai.intent = () -> new IntentResult(List.of(persuadeTo("join", "High Orc 1")));
        submitRaw(gameId, "Come with me", 0);
        assertFalse(ai.lastOptionsView.contains("Ran away or let go, so they aren't here: High Orc 1"), ai.lastOptionsView);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "High Orc 1")));
        assertEquals("RESOLVED", submit(gameId, "*I turn on the orc*", 1).get("status").asString());
        assertEquals(0, jdbc.queryForObject("SELECT is_traveling + 0 FROM dt_character WHERE game_id = ? AND name = 'High Orc 1'", Integer.class, gameId), "they're not with the avatar any more");
    }

    @Test
    void chargingSomeoneNewDoesNotExecuteAPrisonerInstead() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, hp = 0 WHERE game_id = ? AND label <> 'High Orc 3'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET active = 0, morale_state = 'surrendered' WHERE game_id = ? AND label = 'High Orc 3'", gameId);
        ai.describedEnemies = List.of(goblin());
        try {
            ai.intent = () -> new IntentResult(List.of(action("attack", "", "their leader")));
            submit(gameId, "*I charge straight at their leader*", 0);
        } finally {
            ai.describedEnemies = List.of();
        }
        assertEquals("surrendered", jdbc.queryForObject("SELECT morale_state FROM dt_encounter_enemy WHERE game_id = ? AND label = 'High Orc 3'", String.class, gameId), calcOf(gameId, 1));
        assertTrue(calcOf(gameId, 1).contains("Katana attack → Goblin"), calcOf(gameId, 1));
    }

    @Test
    void aSceneThatMovesSomewhereUnrecordedStillMovesThere() throws Exception {
        long gameId = gameWithNoFight();
        ExtractionResult empty = emptyExtraction(0, "", 0, "");
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.extraction = () -> new ExtractionResult(List.of(), List.of(), List.of(), List.of(), List.of(), 0, "", 0, "", 0, List.of(),
                "The Lantern", 10, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        submit(gameId, "*I go into the inn*", 0);
        ai.extraction = () -> empty;
        assertEquals("The Lantern", jdbc.queryForObject("SELECT l.name FROM dt_character c JOIN dt_location l ON l.id = c.location_id WHERE c.game_id = ? AND c.is_player = 1", String.class, gameId));
    }

    @Test
    void brokenQuoteMarksAreTidied() {
        assertEquals("\"Go now,\" she says.\n\n\"I think so.\"\n\"Fine.\"", com.cerouno.mythrift.games.ng.engine.SceneEditor.tidyQuotes("\"Go now,\" she says.\n\n\"I think so.\n\"Fine.\"\""));
    }

    @Test
    void peopleAskOnceAboutThePowersAndAreStoppedFromPressing() throws Exception {
        long gameId = gameWithNoFight();
        jdbc.update("INSERT INTO dt_flag (game_id, flag_key, flag_value, created_at) VALUES (?, 'secret_told:avatar_name', '1', NOW())", gameId);
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        // The first time anyone would ask.
        ai.queuedNarrations.add("\"How did you get across the ford?\" she asks.");
        JsonNode first = submitRaw(gameId, "Are you hurt?", 0);
        assertTrue(first.get("narration").asString().contains("How did you get across"), first.toString());
        assertEquals(0, ai.queuedNarrations.size());
        assertTrue(ai.lastNarrateResults != null);

        // After that, a scene that nags is written again.
        ai.queuedNarrations.add("\"That is not an answer. How did you do it?\" she says.");
        ai.queuedNarrations.add("\"We should move,\" she says.");
        JsonNode second = submitRaw(gameId, "I move very fast", 1);
        assertTrue(second.get("narration").asString().contains("We should move"), second.toString());
        assertTrue(ai.lastNarrateResults.contains(com.cerouno.mythrift.games.ng.engine.SecretGuard.STOP_PRESSING), ai.lastNarrateResults);
        assertTrue(ai.lastNarrateContext.contains("nobody asks about it or presses them"), ai.lastNarrateContext);
    }

    @Test
    void aPowerYouDontKnowIsRefusedWithWhatYouCanUse() throws Exception {
        long gameId = createGameWith("time_stop", "male", "katana");
        ai.intent = () -> new IntentResult(List.of(action("use_power", "Fire Spell", "")));
        JsonNode result = submit(gameId, "*I cast a fire spell*", 0);
        assertTrue(result.get("blockedReason").asString().contains("You can use: Time Stop"), result.toString());
    }

    @Test
    void killingSomeoneTheyKnewIsNotForgivenByAWonFight() throws Exception {
        long gameId = createGameWith("devour", "male", "katana");
        jdbc.update("UPDATE dt_character SET in_scene = 1 WHERE game_id = ? AND is_player = 0", gameId);
        jdbc.update("UPDATE dt_character SET hp = 1 WHERE game_id = ? AND name = 'Seline'", gameId);
        jdbc.update("UPDATE dt_encounter_enemy SET hp = 1 WHERE game_id = ?", gameId);
        int before = jdbc.queryForObject("SELECT r.friendship FROM dt_relationship r JOIN dt_character c ON c.id = r.npc_id WHERE r.game_id = ? AND c.name = 'Mirelle'", Integer.class, gameId);
        ai.intent = () -> new IntentResult(List.of(action("attack", "", "Seline")));
        submit(gameId, "*I cut Seline down*", 0);

        String results = resultsOf(gameId, 1);
        assertTrue(results.contains("They don't forget it or forgive it"), results);
        assertTrue(results.contains("nobody is relieved or thankful"), results);
        assertEquals(before - 15 - 35, jdbc.queryForObject("SELECT r.friendship FROM dt_relationship r JOIN dt_character c ON c.id = r.npc_id WHERE r.game_id = ? AND c.name = 'Mirelle'", Integer.class, gameId), "no rescue bonus on top: " + calcOf(gameId, 1));
    }

    @Test
    void aSaveKeepsAComradeAndWhatPeopleHaveBeenTold() throws Exception {
        long gameId = gameWithNoFight();
        ai.describedEnemies = List.of(goblin());
        ai.intent = () -> new IntentResult(List.of(action("other", "", "")));
        ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of("Goblin"), List.of(), List.of(), false);
        try {
            submitRaw(gameId, "My name is Kai. Come with me, little one", 0);
        } finally {
            ai.describedEnemies = List.of();
            ai.people = new PeopleUpdates(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), false);
        }
        postJson("/games/saveSlot", """
                {"body":{"gameId":%d,"slot":1}}""".formatted(gameId)).andExpect(status().isOk());
        jdbc.update("UPDATE dt_character SET status = 'dead' WHERE game_id = ? AND name = 'Goblin'", gameId);
        jdbc.update("DELETE FROM dt_flag WHERE game_id = ? AND flag_key = 'secret_told:avatar_name'", gameId);
        postJson("/games/loadSlot", """
                {"body":{"gameId":%d,"slot":"1"}}""".formatted(gameId)).andExpect(status().isOk());
        assertEquals("alive", jdbc.queryForObject("SELECT status FROM dt_character WHERE game_id = ? AND name = 'Goblin'", String.class, gameId));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM dt_flag WHERE game_id = ? AND flag_key = 'secret_told:avatar_name'", Integer.class, gameId));
    }
}
