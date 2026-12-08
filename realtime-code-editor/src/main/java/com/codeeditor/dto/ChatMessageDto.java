package com.codeeditor.dto;

import java.time.Instant;

public record ChatMessageDto(
        String userId,
        String username,
        String message,
        Instant timestamp
) {}
