package com.codeeditor.dto;

public record CursorChangePayload(
        String userId,
        String username,
        CursorPosition cursor
) {}
