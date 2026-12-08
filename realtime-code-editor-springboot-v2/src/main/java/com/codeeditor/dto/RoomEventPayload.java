package com.codeeditor.dto;

import java.time.Instant;

// Ek single unified object jo WebSocket topic par broadcast hota hai
public record RoomEventPayload(
        String type,
        String senderId,
        String username,
        String code,
        String language,
        CursorPosition cursor,
        String message,
        Instant timestamp,
        Long activeCount
) {
    public static RoomEventPayload codeUpdateA(String senderId, String code) {
        return new RoomEventPayload("CODE_UPDATE_A", senderId, null, code, null, null, null, null, null);
    }

    public static RoomEventPayload codeUpdateB(String senderId, String code) {
        return new RoomEventPayload("CODE_UPDATE_B", senderId, null, code, null, null, null, null, null);
    }

    public static RoomEventPayload cursorUpdateA(String senderId, String username, CursorPosition cursor) {
        return new RoomEventPayload("CURSOR_UPDATE_A", senderId, username, null, null, cursor, null, null, null);
    }

    public static RoomEventPayload cursorUpdateB(String senderId, String username, CursorPosition cursor) {
        return new RoomEventPayload("CURSOR_UPDATE_B", senderId, username, null, null, cursor, null, null, null);
    }

    public static RoomEventPayload languageChange(String senderId, String language) {
        return new RoomEventPayload("LANGUAGE_CHANGE", senderId, null, null, language, null, null, null, null);
    }

    public static RoomEventPayload chatMessage(String senderId, String username, String message, Instant timestamp) {
        return new RoomEventPayload("CHAT_MESSAGE", senderId, username, null, null, null, message, timestamp, null);
    }

    public static RoomEventPayload userJoined(String userId, String username, long activeCount) {
        return new RoomEventPayload("USER_JOINED", userId, username, null, null, null, null, Instant.now(), activeCount);
    }

    public static RoomEventPayload userLeft(String userId, String username, long activeCount) {
        return new RoomEventPayload("USER_LEFT", userId, username, null, null, null, null, Instant.now(), activeCount);
    }
}
