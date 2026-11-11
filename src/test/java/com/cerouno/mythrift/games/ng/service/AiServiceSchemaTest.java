package com.cerouno.mythrift.games.ng.service;

import com.anthropic.models.messages.MessageCreateParams;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.GainAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.MonsterAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.NpcCard;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PeopleUpdates;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.SceneEdits;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.PrologueResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StateChanges;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.StoryPlanResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.TurnOptionsResult;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.WorldAdditions;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.implementation.AiServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** No network: the SDK derives and validates each structured-output schema when the request is built. */
class AiServiceSchemaTest {

    private void assertSchemaBuilds(Class<?> type) {
        assertDoesNotThrow(() -> MessageCreateParams.builder()
                .model("claude-haiku-5-5")
                .maxTokens(100L)
                .addUserMessage("schema check")
                .outputConfig(type)
                .build());
    }

    @Test
    void everyStructuredOutputHasAValidSchema() {
        assertSchemaBuilds(IntentResult.class);
        assertSchemaBuilds(StateChanges.class);
        assertSchemaBuilds(WorldAdditions.class);
        assertSchemaBuilds(MonsterAdditions.class);
        assertSchemaBuilds(GainAdditions.class);
        assertSchemaBuilds(PrologueResult.class);
        assertSchemaBuilds(StoryPlanResult.class);
        assertSchemaBuilds(TurnOptionsResult.class);
        assertSchemaBuilds(PeopleUpdates.class);
        assertSchemaBuilds(SceneEdits.class);
        assertSchemaBuilds(NpcCard.class);
    }

    @Test
    void missingKeyGivesAReadable503() {
        AiServiceImpl ai = new AiServiceImpl(null, "", "claude-haiku-5-5", "claude-sonnet-5-5", "claude-sonnet-5-5", "claude-sonnet-5-5",
                null, "anthropic", null);
        BusinessException e = assertThrows(BusinessException.class, () -> ai.parseIntent("context", "I look around"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, e.getStatus());
        assertEquals(true, e.getMessage().contains("ANTHROPIC_API_KEY"));
    }
}
