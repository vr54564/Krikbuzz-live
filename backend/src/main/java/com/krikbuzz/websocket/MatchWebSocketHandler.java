package com.krikbuzz.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.ChatDtos.ChatMessageDto;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;

    private final Map<String, CopyOnWriteArraySet<SessionState>> matchSessions = new ConcurrentHashMap<>();
    private final Map<String, SessionState> sessionMap = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(BallRepository ballRepository, ObjectMapper objectMapper) {
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
    }

    private static class SessionState {
        final WebSocketSession session;
        final String matchId;
        int lastSentSeq;
        final Object lock = new Object();

        SessionState(WebSocketSession session, String matchId, int initialSince) {
            this.session = session;
            this.matchId = matchId;
            this.lastSentSeq = initialSince;
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        URI uri = session.getUri();
        String matchId = "demo";
        int since = 0;

        if (uri != null) {
            var params = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
            String m = params.getFirst("matchId");
            if (m != null && !m.isBlank()) {
                matchId = m.trim();
            }
            String s = params.getFirst("since");
            if (s != null && !s.isBlank()) {
                try {
                    since = Math.max(0, Integer.parseInt(s.trim()));
                } catch (NumberFormatException ignored) {
                    since = 0;
                }
            }
        }

        SessionState state = new SessionState(session, matchId, since);
        sessionMap.put(session.getId(), state);
        matchSessions.computeIfAbsent(matchId, k -> new CopyOnWriteArraySet<>()).add(state);

        // Replay all missed balls in ascending seq order before any live balls
        synchronized (state.lock) {
            List<Ball> missed = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);
            for (Ball ball : missed) {
                if (ball.getSeq() > state.lastSentSeq) {
                    sendJsonLocked(state, buildBallPayload(BallDto.from(ball), null));
                    state.lastSentSeq = ball.getSeq();
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SessionState state = sessionMap.remove(session.getId());
        if (state != null) {
            Set<SessionState> set = matchSessions.get(state.matchId);
            if (set != null) {
                set.remove(state);
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        afterConnectionClosed(session, CloseStatus.SERVER_ERROR);
    }

    public void broadcastBall(String matchId, BallDto ball, MatchDto matchSnapshot) {
        Set<SessionState> sessions = matchSessions.get(matchId);
        if (sessions == null || sessions.isEmpty()) return;

        Map<String, Object> payload = buildBallPayload(ball, matchSnapshot);
        for (SessionState state : sessions) {
            if (!state.session.isOpen()) {
                afterConnectionClosed(state.session, CloseStatus.GOING_AWAY);
                continue;
            }
            synchronized (state.lock) {
                if (ball.seq() > state.lastSentSeq) {
                    sendJsonLocked(state, payload);
                    state.lastSentSeq = ball.seq();
                } else if (ball.seq() == 1 && state.lastSentSeq > 1) {
                    // Match looped/reset: reset cursor so looped balls are delivered
                    state.lastSentSeq = 0;
                    sendJsonLocked(state, payload);
                    state.lastSentSeq = ball.seq();
                }
            }
        }
    }

    public void broadcastEvent(String matchId, String type, Object data) {
        Set<SessionState> sessions = matchSessions.get(matchId);
        if (sessions == null || sessions.isEmpty()) return;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", type);
        payload.put("matchId", matchId);
        payload.put("data", data);

        for (SessionState state : sessions) {
            if (!state.session.isOpen()) continue;
            synchronized (state.lock) {
                sendJsonLocked(state, payload);
            }
        }
    }

    public void broadcastChat(String matchId, ChatMessageDto msg) {
        broadcastEvent(matchId, "chat", msg);
    }

    private Map<String, Object> buildBallPayload(BallDto ball, MatchDto matchSnapshot) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "ball");
        payload.put("seq", ball.seq());
        payload.put("ball", ball);
        if (matchSnapshot != null) {
            payload.put("match", matchSnapshot);
        }
        return payload;
    }

    private void sendJsonLocked(SessionState state, Map<String, Object> payload) {
        try {
            if (state.session.isOpen()) {
                String json = objectMapper.writeValueAsString(payload);
                state.session.sendMessage(new TextMessage(json));
            }
        } catch (IOException ignored) {
        }
    }
}
