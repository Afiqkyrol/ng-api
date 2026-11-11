package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.GainAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.MonsterAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcCard;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PeopleUpdates;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PrologueResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.SceneEdits;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StateChanges;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StoryPlanResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.TurnOptionsResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.WorldAdditions;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In game mode Gemini gets the schemas the Anthropic SDK derives; each must come out as a plain JSON object schema. They are
 * also written to target/game-schemas.json for checking against the Gemini API.
 */
class AiSchemaExportTest {

    @Test
    void everySchemaConvertsToPlainMaps() throws Exception {
        Map<String, Object> all = new LinkedHashMap<>();
        for (Class<?> type : List.of(IntentResult.class, StateChanges.class, WorldAdditions.class, MonsterAdditions.class, GainAdditions.class,
                PrologueResult.class, StoryPlanResult.class, TurnOptionsResult.class, PeopleUpdates.class, SceneEdits.class, NpcCard.class)) {
            Map<String, Object> schema = AiServiceImpl.schemaOf(type);
            assertEquals("object", schema.get("type"), type.getSimpleName());
            all.put(type.getSimpleName(), schema);
        }
        Files.writeString(Path.of("target", "game-schemas.json"), GameDefs.write(all));
    }
}
