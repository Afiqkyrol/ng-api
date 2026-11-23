package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Choosing a model and key when one runs out of quota or credit. No network: only the bookkeeping is exercised. */
class GeminiClientQuotaTest {

    private static final String A = "gemini-3.5-flash-lite";
    private static final String B = "gemini-3.1-flash-lite";
    private static final RuntimeException QUOTA = new RuntimeException("429 RESOURCE_EXHAUSTED. You exceeded your current quota");
    private static final RuntimeException CREDIT = new RuntimeException("402 RESOURCE_EXHAUSTED. Your prepayment credits are depleted.");

    private final GeminiClient one = new GeminiClient(null, "key-1", A, -1);
    private final GeminiClient two = new GeminiClient(null, "key-1", "key-2", A, -1);

    private static GeminiClient.Route r(String model, int key) {
        return new GeminiClient.Route(model, key);
    }

    @Test
    void usesTheChosenModelUntilItRunsOut() {
        assertEquals(r(A, 0), one.pick(A));
        assertEquals(r(B, 0), one.pick(B));
        assertEquals(r(B, 0), one.onQuota(r(A, 0), A, QUOTA));
        assertEquals(r(B, 0), one.pick(A), "a story on 3.5 moves to 3.1 for the rest of the day");
        assertEquals(r(B, 0), one.pick(B));
    }

    /** The player's order (2026-11-23): 3.5 on key 1, 3.5 on key 2, 3.1 on key 1, 3.1 on key 2. */
    @Test
    void theSecondKeyComesBeforeTheOtherModel() {
        assertEquals(List.of(r(A, 0), r(A, 1), r(B, 0), r(B, 1)), two.routes(A));
        assertEquals(List.of(r(B, 0), r(B, 1), r(A, 0), r(A, 1)), two.routes(B));
        assertEquals(r(A, 1), two.onQuota(r(A, 0), A, CREDIT));
        assertEquals(r(B, 0), two.onQuota(r(A, 1), A, QUOTA));
        assertEquals(r(B, 1), two.onQuota(r(B, 0), A, QUOTA));
        BusinessException e = assertThrows(BusinessException.class, () -> two.onQuota(r(B, 1), A, QUOTA));
        assertTrue(e.getMessage().contains("every API key"), e.getMessage());
    }

    /** The model comparison (2026-11-24): Flash models think by default and get minimal thinking; Flash-Lite as it is. */
    @Test
    void onlyFlashModelsHaveTheirThinkingTurnedDown() {
        assertTrue(GeminiClient.thinksByDefault("gemini-3.5-flash"));
        assertTrue(GeminiClient.thinksByDefault("gemini-3-flash-preview"));
        assertTrue(GeminiClient.thinksByDefault("gemini-3.6-flash"));
        assertEquals(false, GeminiClient.thinksByDefault("gemini-3.5-flash-lite"));
        assertEquals(false, GeminiClient.thinksByDefault("gemini-3.1-flash-lite"));
        // A Flash model is never a fallback for a Flash-Lite story
        assertEquals(List.of(r(A, 0), r(A, 1), r(B, 0), r(B, 1)), two.routes(A));
        assertEquals(List.of(r("gemini-3.5-flash", 0), r("gemini-3.5-flash", 1), r(A, 0), r(A, 1), r(B, 0), r(B, 1)), two.routes("gemini-3.5-flash"));
    }

    @Test
    void theSameKeyTwiceCountsOnce() {
        assertEquals(List.of(r(A, 0), r(B, 0)), new GeminiClient(null, "key-1", "key-1", A, -1).routes(A));
    }

    @Test
    void unknownModelsUseTheDefault() {
        assertEquals(A, one.normalModel(null));
        assertEquals(A, one.normalModel("gemini-9"));
        assertEquals(B, one.normalModel(B));
    }

    @Test
    void bothOutForTheDaySaysSo() {
        assertEquals(r(B, 0), one.onQuota(r(A, 0), A, QUOTA));
        BusinessException e = assertThrows(BusinessException.class, () -> one.onQuota(r(B, 0), A, QUOTA));
        assertTrue(e.getMessage().contains("for today"), e.getMessage());
        assertThrows(BusinessException.class, () -> one.pick(A));
    }

    @Test
    void fastCallingMeansTheMinuteLimitNotTheDay() {
        for (int i = 0; i < 12; i++) {
            one.sent(r(A, 0));
            one.sent(r(B, 0));
        }
        assertEquals(r(B, 0), one.onQuota(r(A, 0), A, QUOTA));
        BusinessException e = assertThrows(BusinessException.class, () -> one.onQuota(r(B, 0), A, QUOTA));
        assertTrue(e.getMessage().contains("last minute"), e.getMessage());
    }
}
