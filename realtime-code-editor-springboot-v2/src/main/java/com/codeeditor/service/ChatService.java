package com.codeeditor.service;

import com.codeeditor.dto.ChatMessageDto;
import com.codeeditor.model.ChatMessage;
import com.codeeditor.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Room chat messages save aur fetch karne ke liye simple JPA service
@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;

    public ChatService(ChatMessageRepository chatMessageRepository) {
        this.chatMessageRepository = chatMessageRepository;
    }

    @Transactional
    public ChatMessage saveMessage(String roomId, String userId, String username, String message) {
        String safeUser = sanitizeUsername(username, userId);
        String trimmed = message.trim();
        if (trimmed.length() > 500) {
            trimmed = trimmed.substring(0, 500);
        }
        ChatMessage chat = new ChatMessage(roomId, userId, safeUser, trimmed);
        return chatMessageRepository.save(chat);
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getRecentMessages(String roomId) {
        // DB se latest 50 messages descending order me aate hain
        List<ChatMessage> recentDesc = chatMessageRepository.findTop50ByRoomIdOrderByCreatedAtDesc(roomId);

        List<ChatMessageDto> result = new ArrayList<>();
        for (ChatMessage msg : recentDesc) {
            result.add(new ChatMessageDto(
                    msg.getUserId(),
                    msg.getUsername(),
                    msg.getMessage(),
                    msg.getCreatedAt()
            ));
        }

        // Oldest-to-newest order me reverse karo taaki chat box me sahi sequence dikhe
        Collections.reverse(result);
        return result;
    }

    public static String sanitizeUsername(String username, String fallbackUserId) {
        if (username != null && !username.trim().isEmpty()) {
            String trimmed = username.trim();
            if (trimmed.length() > 24) {
                return trimmed.substring(0, 24);
            }
            return trimmed;
        }
        if (fallbackUserId != null && fallbackUserId.length() >= 4) {
            return "User-" + fallbackUserId.substring(0, 4);
        }
        return "Guest";
    }
}
