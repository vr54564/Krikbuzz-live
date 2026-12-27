package com.krikbuzz.service;

import com.krikbuzz.dto.ChatDtos.*;
import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.ChatMessageRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {

    private static final int MAX_MESSAGES = 5;
    private static final long WINDOW_MS = 10_000L;

    private final ChatMessageRepository chatMessageRepository;
    private final MatchRepository matchRepository;
    private final AiService aiService;
    private final MatchWebSocketHandler webSocketHandler;

    private final Map<Long, Deque<Long>> rateLimitMap = new ConcurrentHashMap<>();

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            MatchRepository matchRepository,
            AiService aiService,
            MatchWebSocketHandler webSocketHandler) {
        this.chatMessageRepository = chatMessageRepository;
        this.matchRepository = matchRepository;
        this.aiService = aiService;
        this.webSocketHandler = webSocketHandler;
    }

    public ChatMessageDto postMessage(String matchId, User user, ChatRequest req) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));

        String text = req.text().trim();
        if (aiService.isAbusive(text)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Message blocked by AI chat moderation");
        }

        checkRateLimit(user.getId());

        ChatMessage msg = new ChatMessage();
        msg.setMatch(match);
        msg.setUser(user);
        msg.setSenderName(user.getName());
        msg.setText(text);
        msg = chatMessageRepository.save(msg);

        ChatMessageDto dto = ChatMessageDto.from(msg);
        webSocketHandler.broadcastChat(matchId, dto);
        return dto;
    }

    public List<ChatMessageDto> getRecentMessages(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found");
        }
        List<ChatMessage> list = chatMessageRepository.findByMatchIdOrderByCreatedAtDesc(matchId, PageRequest.of(0, 50));
        List<ChatMessageDto> dtos = new ArrayList<>(list.stream().map(ChatMessageDto::from).toList());
        Collections.reverse(dtos);
        return dtos;
    }

    private void checkRateLimit(Long userId) {
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = rateLimitMap.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && (now - timestamps.peekFirst()) > WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_MESSAGES) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Rate limit exceeded: max 5 messages per 10 seconds");
            }
            timestamps.addLast(now);
        }
    }
}
