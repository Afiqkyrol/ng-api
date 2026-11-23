package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.entity.DtAiUsage;
import com.cerouno.mythrift.games.ng.repository.DtAiUsageRepository;
import com.cerouno.mythrift.games.ng.repository.DtGameRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Records what each AI call used. Calls are collected during a request and saved after its transaction ends, so a turn that
 * rolls back still shows what it cost, because it's still billed. Costs are estimates from the listed prices.
 */
@Component
public class AiUsageTracker {

    private static final Logger log = LoggerFactory.getLogger(AiUsageTracker.class);

    /** One AI call's usage. */
    public record Call(String role, String model, long input, long output, long cacheRead, long cacheWrite, Long durationMs) {
        public long costMicroUsd() {
            return AiUsageTracker.costMicroUsd(model, input, output, cacheRead, cacheWrite);
        }
    }

    private record Prices(double input, double output, double cacheRead) {
    }

    private final ThreadLocal<List<Call>> calls = ThreadLocal.withInitial(ArrayList::new);
    private final ThreadLocal<Long> requestStart = new ThreadLocal<>();
    private final DtAiUsageRepository usage;
    private final DtGameRepository games;
    private final TransactionTemplate tx;

    public AiUsageTracker(DtAiUsageRepository usage, DtGameRepository games, PlatformTransactionManager transactionManager) {
        this.usage = usage;
        this.games = games;
        this.tx = new TransactionTemplate(transactionManager);
    }

    /** Marks the start of a request, so its total time can be compared with the time its AI calls took. */
    public void start() {
        requestStart.set(System.nanoTime());
    }

    public void record(String role, String model, long input, long output, long cacheRead, long cacheWrite) {
        record(role, model, input, output, cacheRead, cacheWrite, null);
    }

    public void record(String role, String model, long input, long output, long cacheRead, long cacheWrite, Long durationMs) {
        calls.get().add(new Call(role, model, input, output, cacheRead, cacheWrite, durationMs));
    }

    /** Dollars per million tokens. Cache writes cost 1.25 × the input price. */
    private static Prices prices(String model) {
        if (model != null && model.contains("sonnet")) return new Prices(2.0, 10.0, 0.10);
        // Gemini paid tier as listed on 2026-11-10. 3.8 and 3.6 Flash double on 2027-01-01.
        if (model != null && model.contains("gemini-3.5-flash-lite")) return new Prices(0.30, 2.50, 0.03);
        if (model != null && model.contains("gemini-3.1-flash-lite")) return new Prices(0.25, 1.50, 0.025);
        if (model != null && model.contains("gemini-3.8-flash") || model != null && model.contains("gemini-3.6-flash")) {
            return new Prices(0.75, 3.75, 0.075);
        }
        // Listed 2026-05 (Simon Willison; Google Cloud's Vertex AI pricing), checked 2026-11-24 for the model comparison.
        // After the Flash-Lite checks, which contain these names.
        if (model != null && model.contains("gemini-3.5-flash")) return new Prices(1.50, 9.00, 0.15);
        if (model != null && model.contains("gemini-3-flash")) return new Prices(0.50, 3.00, 0.05);
        return new Prices(0.10, 0.50, 0.01);
    }

    public static long costMicroUsd(String model, long input, long output, long cacheRead, long cacheWrite) {
        Prices p = prices(model);
        return Math.round(input * p.input() + output * p.output() + cacheRead * p.cacheRead() + cacheWrite * p.input() * 1.25);
    }

    /**
     * Hands over this request's calls without saving them, for a game that keeps its own usage table (xianxia's
     * dt_xx_ai_usage).
     */
    public List<Call> takeCalls() {
        List<Call> taken = new ArrayList<>(calls.get());
        calls.remove();
        requestStart.remove();
        return taken;
    }

    /** Saves this request's calls. gameId is null when a new game failed to be created. A failure here never affects the game. */
    public void finish(Long gameId, Integer turnNumber) {
        List<Call> finished = new ArrayList<>(calls.get());
        calls.remove();
        Long startedAt = requestStart.get();
        requestStart.remove();
        Long requestMs = startedAt == null ? null : (System.nanoTime() - startedAt) / 1_000_000;
        if (finished.isEmpty()) return;
        logTiming(gameId, turnNumber, finished, requestMs);
        long totalCost = 0;
        long totalInput = 0;
        long totalOutput = 0;
        for (Call call : finished) {
            totalCost += costMicroUsd(call.model(), call.input(), call.output(), call.cacheRead(), call.cacheWrite());
            totalInput += call.input() + call.cacheRead() + call.cacheWrite();
            totalOutput += call.output();
        }
        log.info("AI usage: game {} turn {}: {} calls, {} tokens in, {} tokens out, about ${}", gameId, turnNumber, finished.size(), totalInput, totalOutput,
                String.format(Locale.ROOT, "%.4f", totalCost / 1_000_000.0));
        try {
            tx.executeWithoutResult(status -> {
                var game = gameId == null ? null : games.findById(gameId).orElse(null);
                for (Call call : finished) {
                    DtAiUsage row = new DtAiUsage();
                    row.setGame(game);
                    row.setTurnNumber(turnNumber);
                    row.setRole(call.role());
                    row.setModel(call.model());
                    row.setInputTokens(call.input());
                    row.setOutputTokens(call.output());
                    row.setCacheReadTokens(call.cacheRead());
                    row.setCacheWriteTokens(call.cacheWrite());
                    row.setCostMicroUsd(costMicroUsd(call.model(), call.input(), call.output(), call.cacheRead(), call.cacheWrite()));
                    row.setDurationMs(call.durationMs());
                    row.setRequestMs(requestMs);
                    usage.save(row);
                }
            });
        } catch (RuntimeException e) {
            log.warn("Couldn't save AI usage for game {} turn {}: {}", gameId, turnNumber, e.getMessage());
        }
    }

    /** One line per request, such as: 34.2s total: intent 1.2s, narrator 21.0s, state 5.1s, everything else 0.4s. */
    private static void logTiming(Long gameId, Integer turnNumber, List<Call> finished, Long requestMs) {
        if (requestMs == null) return;
        long aiMs = 0;
        StringBuilder parts = new StringBuilder();
        for (Call call : finished) {
            if (call.durationMs() == null) continue;
            aiMs += call.durationMs();
            parts.append(call.role()).append(' ').append(seconds(call.durationMs())).append(", ");
        }
        log.info("AI timing: game {} turn {}: {} total: {}everything else {}", gameId, turnNumber, seconds(requestMs), parts, seconds(Math.max(0, requestMs - aiMs)));
    }

    private static String seconds(long ms) {
        return String.format(Locale.ROOT, "%.1fs", ms / 1000.0);
    }
}
