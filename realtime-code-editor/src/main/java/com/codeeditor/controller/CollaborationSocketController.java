package com.codeeditor.controller;

import com.codeeditor.dto.ChatSendPayload;
import com.codeeditor.dto.CodeChangePayload;
import com.codeeditor.dto.CursorChangePayload;
import com.codeeditor.dto.JoinRoomPayload;
import com.codeeditor.dto.LanguageChangePayload;
import com.codeeditor.dto.RoomEventPayload;
import com.codeeditor.model.ChatMessage;
import com.codeeditor.service.ChatService;
import com.codeeditor.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Map;

/**
 * Saare real-time WebSocket events (join, leave, code A/B, cursor A/B, language, chat)
 * yahan receive hote hain aur room ke sabhi connected users ko broadcast hote hain.
 */
@Controller
public class CollaborationSocketController {

    private static final Logger log = LoggerFactory.getLogger(CollaborationSocketController.class);

    private final RoomService roomService;
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public CollaborationSocketController(
            RoomService roomService,
            ChatService chatService,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.roomService = roomService;
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/room/{roomId}/join")
    public void joinRoom(
            @DestinationVariable String roomId,
            JoinRoomPayload payload,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        if (payload == null || payload.userId() == null || payload.userId().isBlank()) {
            return;
        }

        String sessionId = headerAccessor.getSessionId();
        String safeUsername = ChatService.sanitizeUsername(payload.username(), payload.userId());

        Map<String, Object> attrs = headerAccessor.getSessionAttributes();
        if (attrs != null) {
            // Agar user kisi purane room me tha toh pehle wahan se leave notify karo
            String previousRoom = (String) attrs.get("roomId");
            if (previousRoom != null && !previousRoom.equals(roomId)) {
                RoomService.LeaveResult left = roomService.removeSession(
                        sessionId, previousRoom, payload.userId(), safeUsername
                );
                if (left != null) {
                    messagingTemplate.convertAndSend(
                            "/topic/room/" + left.roomId(),
                            RoomEventPayload.userLeft(left.userId(), left.username(), left.activeCount())
                    );
                }
            }
            attrs.put("roomId", roomId);
            attrs.put("userId", payload.userId());
            attrs.put("username", safeUsername);
        }

        long activeCount = roomService.registerSession(
                sessionId, roomId, payload.userId(), safeUsername, payload.language()
        );
        log.info("User {} joined room {} (online={})", safeUsername, roomId, activeCount);

        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.userJoined(payload.userId(), safeUsername, activeCount)
        );
    }

    @MessageMapping("/room/{roomId}/leave")
    public void leaveRoom(
            @DestinationVariable String roomId,
            JoinRoomPayload payload,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        String sessionId = headerAccessor.getSessionId();
        Map<String, Object> attrs = headerAccessor.getSessionAttributes();
        if (attrs != null) {
            attrs.remove("roomId");
        }

        String userId = (payload != null) ? payload.userId() : null;
        String username = (payload != null) ? payload.username() : null;

        RoomService.LeaveResult left = roomService.removeSession(sessionId, roomId, userId, username);
        if (left != null) {
            messagingTemplate.convertAndSend(
                    "/topic/room/" + left.roomId(),
                    RoomEventPayload.userLeft(left.userId(), left.username(), left.activeCount())
            );
        }
    }

    @MessageMapping("/room/{roomId}/code/A")
    public void codeChangeA(@DestinationVariable String roomId, CodeChangePayload payload) {
        if (payload == null || payload.code() == null) {
            return;
        }
        roomService.scheduleCodeSave(roomId, 'A', payload.code());
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.codeUpdateA(payload.userId(), payload.code())
        );
    }

    @MessageMapping("/room/{roomId}/code/B")
    public void codeChangeB(@DestinationVariable String roomId, CodeChangePayload payload) {
        if (payload == null || payload.code() == null) {
            return;
        }
        roomService.scheduleCodeSave(roomId, 'B', payload.code());
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.codeUpdateB(payload.userId(), payload.code())
        );
    }

    @MessageMapping("/room/{roomId}/cursor/A")
    public void cursorChangeA(@DestinationVariable String roomId, CursorChangePayload payload) {
        if (payload == null || payload.userId() == null || payload.cursor() == null) {
            return;
        }
        String safeName = ChatService.sanitizeUsername(payload.username(), payload.userId());
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.cursorUpdateA(payload.userId(), safeName, payload.cursor())
        );
    }

    @MessageMapping("/room/{roomId}/cursor/B")
    public void cursorChangeB(@DestinationVariable String roomId, CursorChangePayload payload) {
        if (payload == null || payload.userId() == null || payload.cursor() == null) {
            return;
        }
        String safeName = ChatService.sanitizeUsername(payload.username(), payload.userId());
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.cursorUpdateB(payload.userId(), safeName, payload.cursor())
        );
    }

    @MessageMapping("/room/{roomId}/language")
    public void languageChange(@DestinationVariable String roomId, LanguageChangePayload payload) {
        if (payload == null || payload.language() == null) {
            return;
        }
        String normalized = roomService.updateLanguage(roomId, payload.language());
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.languageChange(payload.userId(), normalized)
        );
    }

    @MessageMapping("/room/{roomId}/chat")
    public void sendChat(@DestinationVariable String roomId, ChatSendPayload payload) {
        if (payload == null || payload.userId() == null || payload.message() == null || payload.message().isBlank()) {
            return;
        }
        ChatMessage saved = chatService.saveMessage(
                roomId, payload.userId(), payload.username(), payload.message()
        );
        messagingTemplate.convertAndSend(
                "/topic/room/" + roomId,
                RoomEventPayload.chatMessage(
                        saved.getUserId(),
                        saved.getUsername(),
                        saved.getMessage(),
                        saved.getCreatedAt()
                )
        );
    }
}
