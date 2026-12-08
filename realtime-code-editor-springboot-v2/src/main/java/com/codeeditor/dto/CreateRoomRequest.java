package com.codeeditor.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateRoomRequest(
        @Size(max = 32, message = "Room ID must be at most 32 characters")
        @Pattern(regexp = "^$|^[A-Za-z0-9_-]+$", message = "Room ID can only contain letters, numbers, hyphens, and underscores")
        String roomId,
        String language
) {}
