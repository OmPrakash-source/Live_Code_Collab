package com.codeeditor.config;

import com.codeeditor.dto.RoomEventPayload;
import com.codeeditor.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Map;

/**
 * Jab koi user browser tab close karta hai ya internet disconnect hota hai,
 * toh ye listener automatically uska session DB se hata kar baaki users ko notify karta hai.
 */
@Component
public class WebSocketEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    private final RoomService roomService;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketEventListener(RoomService roomService, SimpMessagingTemplate messagingTemplate) {
        this.roomService = roomService;
        this.messagingTemplate = messagingTemplate;
    }

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        Map<String, Object> attrs = headerAccessor.getSessionAttributes();

        String roomId = null;
        String userId = null;
        String username = null;

        if (attrs != null) {
            roomId = (String) attrs.get("roomId");
            userId = (String) attrs.get("userId");
            username = (String) attrs.get("username");
        }

        RoomService.LeaveResult result = roomService.removeSession(sessionId, roomId, userId, username);
        if (result != null) {
            log.info("User {} disconnected from room {}", result.username(), result.roomId());
            messagingTemplate.convertAndSend(
                    "/topic/room/" + result.roomId(),
                    RoomEventPayload.userLeft(result.userId(), result.username(), result.activeCount())
            );
        }
    }
}
