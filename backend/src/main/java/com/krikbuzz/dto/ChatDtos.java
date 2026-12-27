package com.krikbuzz.dto;

import com.krikbuzz.entity.ChatMessage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public class ChatDtos {

    public record ChatRequest(
            @NotBlank @Size(max = 500) String text
    ) {}

    public record ChatMessageDto(
            Long id,
            String matchId,
            Long userId,
            String senderName,
            String text,
            Instant createdAt
    ) {
        public static ChatMessageDto from(ChatMessage m) {
            return new ChatMessageDto(
                    m.getId(),
                    m.getMatch().getId(),
                    m.getUser().getId(),
                    m.getSenderName(),
                    m.getText(),
                    m.getCreatedAt()
            );
        }
    }
}
