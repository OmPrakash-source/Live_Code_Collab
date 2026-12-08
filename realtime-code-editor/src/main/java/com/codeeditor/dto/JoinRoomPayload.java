package com.codeeditor.dto;

public record JoinRoomPayload(
        String userId,
        String username,
        String language
) {}
