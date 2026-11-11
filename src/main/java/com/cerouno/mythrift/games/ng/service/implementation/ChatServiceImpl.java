package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.AskRequest;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.AskResponse;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.ChatMessageDto;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GameContextBuilder;
import com.cerouno.mythrift.games.ng.engine.GameStore;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import com.cerouno.mythrift.games.ng.service.ChatService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatServiceImpl implements ChatService {

    private static final int MAX_QUESTION = 1000;
    private static final int MAX_HISTORY_MESSAGES = 10;
    private static final int MAX_HISTORY_MESSAGE = 2000;

    private final GameStore store;
    private final GameContextBuilder contextBuilder;
    private final AiService ai;
    private final AiUsageTracker usageTracker;
    private final TransactionTemplate readOnlyTx;

    public ChatServiceImpl(GameStore store, GameContextBuilder contextBuilder, AiService ai, AiUsageTracker usageTracker, PlatformTransactionManager transactionManager) {
        this.store = store;
        this.contextBuilder = contextBuilder;
        this.ai = ai;
        this.usageTracker = usageTracker;
        this.readOnlyTx = new TransactionTemplate(transactionManager);
        this.readOnlyTx.setReadOnly(true);
    }

    @Override
    public AskResponse ask(AskRequest request) {
        if (request.gameId() == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please say which game you mean.");
        String question = request.question() == null ? "" : request.question().trim();
        if (question.isEmpty()) throw new BusinessException(HttpStatus.BAD_REQUEST, "Please type a question.");
        if (question.length() > MAX_QUESTION) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Please keep your question under " + MAX_QUESTION + " characters.");
        }

        // The database work ends before the AI call, so a question never holds anything up.
        String playerView = readOnlyTx.execute(status -> {
            DtGame game = store.games.findById(request.gameId())
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "That game doesn't exist."));
            return contextBuilder.buildPlayerView(game, game.getAvatar());
        });
        try {
            return new AskResponse(ai.answerQuestion(playerView, formatHistory(request.history()), safe(question)));
        } finally {
            usageTracker.finish(request.gameId(), null);
        }
    }

    private static String formatHistory(List<ChatMessageDto> history) {
        if (history == null || history.isEmpty()) return "";
        List<ChatMessageDto> recent = history.subList(Math.max(0, history.size() - MAX_HISTORY_MESSAGES), history.size());
        return recent.stream()
                .filter(m -> m != null && m.text() != null && !m.text().isBlank())
                .map(m -> ("helper".equalsIgnoreCase(m.role()) ? "Helper: " : "Player: ") + safe(truncate(m.text())))
                .collect(Collectors.joining("\n"));
    }

    private static String truncate(String text) {
        return text.length() > MAX_HISTORY_MESSAGE ? text.substring(0, MAX_HISTORY_MESSAGE) : text;
    }

    /** Typed text can't pose as the tags around it. */
    private static String safe(String text) {
        return text.replace('<', '(').replace('>', ')');
    }
}
