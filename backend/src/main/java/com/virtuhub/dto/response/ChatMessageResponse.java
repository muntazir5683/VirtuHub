package com.virtuhub.dto.response;

import com.virtuhub.model.entity.ChatMessage;

import java.time.Instant;

public record ChatMessageResponse(
        Long id,
        Long projectId,
        Long senderId,
        String senderName,
        String senderRole,
        String content,
        Instant createdAt
) {
    public static ChatMessageResponse from(ChatMessage m) {
        return new ChatMessageResponse(
                m.getId(),
                m.getProject().getId(),
                m.getSender().getId(),
                m.getSender().getFullName(),
                m.getSender().getRole().name(),
                m.getContent(),
                m.getCreatedAt()
        );
    }
}