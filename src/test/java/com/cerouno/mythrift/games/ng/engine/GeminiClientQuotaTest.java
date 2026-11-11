package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Choosing a model when one runs out of free quota. No network: only the bookkeeping is exercised. */
class GeminiClientQuotaTest {

    private static final String A = "gemini-3.5-flash-lite";
    private static final String B = "gemini-3.1-flash-lite";
    private static final RuntimeException QUOTA = new RuntimeException("429 RESOURCE_EXHAUSTED. You exceeded your current quota");

    private final GeminiClient client = new GeminiClient(null, "test-key", A, -1);

    private Object call(String name, Class<?>[] types, Object... args) throws Throwable {
        Method m = GeminiClient.class.getDeclaredMethod(name, types);
        m.setAccessible(true);
        try {
            return m.invoke(client, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private String pick(String wanted) throws Throwable {
        return (String) call("pick", new Class<?>[]{String.class}, wanted);
    }

    private String onQuota(String model) throws Throwable {
        return (String) call("onQuota", new Class<?>[]{String.class, RuntimeException.class}, model, QUOTA);
    }

    private void sent(String model, int times) throws Throwable {
        for (int i = 0; i < times; i++) call("sent", new Class<?>[]{String.class}, model);
    }

    @Test
    void usesTheChosenModelUntilItRunsOut() throws Throwable {
        assertEquals(A, pick(A));
        assertEquals(B, pick(B));
        assertEquals(B, onQuota(A));
        assertEquals(B, pick(A), "a story on 3.5 moves to 3.1 for the rest of the day");
        assertEquals(B, pick(B));
    }

    @Test
    void unknownModelsUseTheDefault() {
        assertEquals(A, client.normalModel(null));
        assertEquals(A, client.normalModel("gemini-9"));
        assertEquals(B, client.normalModel(B));
    }

    @Test
    void bothOutForTheDaySaysSo() throws Throwable {
        assertEquals(B, onQuota(A));
        BusinessException e = assertThrows(BusinessException.class, () -> onQuota(B));
        assertTrue(e.getMessage().contains("for today"), e.getMessage());
        assertThrows(BusinessException.class, () -> pick(A));
    }

    @Test
    void fastCallingMeansTheMinuteLimitNotTheDay() throws Throwable {
        sent(A, 12);
        sent(B, 12);
        assertEquals(B, onQuota(A));
        BusinessException e = assertThrows(BusinessException.class, () -> onQuota(B));
        assertTrue(e.getMessage().contains("last minute"), e.getMessage());
    }
}
