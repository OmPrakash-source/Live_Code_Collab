package com.codeeditor.dto;

public record ChatSendPayload(
        String userId,
        String username,
        String message
) {}
