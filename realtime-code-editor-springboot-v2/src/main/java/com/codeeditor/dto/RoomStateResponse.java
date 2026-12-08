package com.codeeditor.dto;

import java.time.Instant;
import java.util.List;

public record RoomStateResponse(
        String roomId,
        String language,
        String codeA,
        String codeB,
        long activeCount,
        Instant createdAt,
        Instant lastUpdated,
        List<ChatMessageDto> messages
) {}
