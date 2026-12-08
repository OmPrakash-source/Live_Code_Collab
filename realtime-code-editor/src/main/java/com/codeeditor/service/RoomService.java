package com.codeeditor.service;

import com.codeeditor.dto.ChatMessageDto;
import com.codeeditor.dto.RoomResponse;
import com.codeeditor.dto.RoomStateResponse;
import com.codeeditor.model.Room;
import com.codeeditor.model.UserSession;
import com.codeeditor.repository.RoomRepository;
import com.codeeditor.repository.UserSessionRepository;
import com.codeeditor.util.IdGenerator;
import com.codeeditor.util.LanguageTemplates;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Core Room Service:
 * 1) Room create aur load karta hai
 * 2) User sessions (online users) manage karta hai
 * 3) Debouncing use karta hai: har keystroke pe DB write nahi karta,
 *    balki 3 second ruk kar latest code MySQL/PostgreSQL me save karta hai.
 */
@Service
public class RoomService {

    private static final Logger log = LoggerFactory.getLogger(RoomService.class);

    private final RoomRepository roomRepository;
    private final UserSessionRepository userSessionRepository;
    private final ChatService chatService;
    private final long saveDebounceMs;

    // In-memory buffers taaki DB pe unnecessary load na pade
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final ConcurrentHashMap<String, String> pendingCodeA = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> pendingCodeB = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ScheduledFuture<?>> timersA = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ScheduledFuture<?>> timersB = new ConcurrentHashMap<>();

    public record LeaveResult(String roomId, String userId, String username, long activeCount) {}

    public RoomService(
            RoomRepository roomRepository,
            UserSessionRepository userSessionRepository,
            ChatService chatService,
            @Value("${app.save-debounce-ms:3000}") long saveDebounceMs
    ) {
        this.roomRepository = roomRepository;
        this.userSessionRepository = userSessionRepository;
        this.chatService = chatService;
        this.saveDebounceMs = saveDebounceMs;
    }

    @Transactional
    public RoomResponse createRoom(String requestedRoomId, String language) {
        String normalizedLang = LanguageTemplates.normalize(language);
        String roomId;

        if (requestedRoomId != null && !requestedRoomId.isBlank()) {
            roomId = requestedRoomId.trim();
            if (roomRepository.existsById(roomId)) {
                throw new IllegalArgumentException("Room ID already exists. Choose another.");
            }
        } else {
            // Jab tak unique ID na mile loop chalao
            do {
                roomId = IdGenerator.generateRoomId(8);
            } while (roomRepository.existsById(roomId));
        }

        String starterCode = LanguageTemplates.getStarterCode(normalizedLang);
        Room room = new Room(roomId, normalizedLang, starterCode, starterCode);
        roomRepository.save(room);

        return new RoomResponse(room.getRoomId(), room.getLanguage());
    }

    @Transactional
    public RoomStateResponse getOrCreateRoomState(String roomId, String fallbackLanguage, boolean createIfMissing) {
        Optional<Room> roomOpt = roomRepository.findById(roomId);
        Room room;

        if (roomOpt.isPresent()) {
            room = roomOpt.get();
        } else {
            if (!createIfMissing) {
                throw new IllegalArgumentException("Room not found: " + roomId);
            }
            String normalizedLang = LanguageTemplates.normalize(fallbackLanguage);
            String starterCode = LanguageTemplates.getStarterCode(normalizedLang);
            room = roomRepository.save(new Room(roomId, normalizedLang, starterCode, starterCode));
        }

        // Agar memory buffer me abhi unsaved latest code hai toh wahi return karo
        String latestA = pendingCodeA.getOrDefault(roomId, room.getCodeA());
        String latestB = pendingCodeB.getOrDefault(roomId, room.getCodeB());
        long activeCount = userSessionRepository.countByRoomId(roomId);
        List<ChatMessageDto> messages = chatService.getRecentMessages(roomId);

        return new RoomStateResponse(
                room.getRoomId(),
                room.getLanguage(),
                latestA,
                latestB,
                activeCount,
                room.getCreatedAt(),
                room.getLastUpdated(),
                messages
        );
    }

    @Transactional
    public long registerSession(String sessionId, String roomId, String userId, String username, String language) {
        if (!roomRepository.existsById(roomId)) {
            String normalizedLang = LanguageTemplates.normalize(language);
            String starterCode = LanguageTemplates.getStarterCode(normalizedLang);
            roomRepository.save(new Room(roomId, normalizedLang, starterCode, starterCode));
        }

        String safeName = ChatService.sanitizeUsername(username, userId);

        Optional<UserSession> existing = userSessionRepository.findBySessionId(sessionId);
        if (existing.isPresent()) {
            UserSession session = existing.get();
            session.setRoomId(roomId);
            session.setUserId(userId);
            session.setUsername(safeName);
            userSessionRepository.save(session);
        } else {
            UserSession newSession = new UserSession(sessionId, userId, safeName, roomId);
            userSessionRepository.save(newSession);
        }

        return userSessionRepository.countByRoomId(roomId);
    }

    @Transactional
    public LeaveResult removeSession(String sessionId, String fallbackRoomId, String fallbackUserId, String fallbackUsername) {
        Optional<UserSession> existing = userSessionRepository.findBySessionId(sessionId);

        if (existing.isPresent()) {
            UserSession session = existing.get();
            String roomId = session.getRoomId();
            String userId = session.getUserId();
            String username = session.getUsername();

            userSessionRepository.delete(session);
            userSessionRepository.flush();

            long remaining = userSessionRepository.countByRoomId(roomId);
            if (remaining == 0) {
                // Jab last user room chhode, pending code turant save karo aur lastUpdated refresh karo
                flushRoomNow(roomId);
            }
            return new LeaveResult(roomId, userId, username, remaining);
        }

        if (fallbackRoomId != null && fallbackUserId != null) {
            long remaining = userSessionRepository.countByRoomId(fallbackRoomId);
            String safeName = ChatService.sanitizeUsername(fallbackUsername, fallbackUserId);
            return new LeaveResult(fallbackRoomId, fallbackUserId, safeName, remaining);
        }

        return null;
    }

    @Transactional
    public String updateLanguage(String roomId, String language) {
        String normalized = LanguageTemplates.normalize(language);
        Optional<Room> roomOpt = roomRepository.findById(roomId);
        if (roomOpt.isPresent()) {
            Room room = roomOpt.get();
            room.setLanguage(normalized);
            room.setLastUpdated(Instant.now());
            roomRepository.save(room);
        }
        return normalized;
    }

    // Typing rukne ke 3 second baad DB me save schedule karta hai (Debounce)
    public void scheduleCodeSave(String roomId, char screen, String code) {
        if (screen == 'A') {
            pendingCodeA.put(roomId, code);
            ScheduledFuture<?> oldTimer = timersA.get(roomId);
            if (oldTimer != null) {
                oldTimer.cancel(false);
            }
            ScheduledFuture<?> newTimer = scheduler.schedule(
                    new Runnable() {
                        @Override
                        public void run() {
                            flushScreen(roomId, 'A');
                        }
                    },
                    saveDebounceMs,
                    TimeUnit.MILLISECONDS
            );
            timersA.put(roomId, newTimer);
        } else {
            pendingCodeB.put(roomId, code);
            ScheduledFuture<?> oldTimer = timersB.get(roomId);
            if (oldTimer != null) {
                oldTimer.cancel(false);
            }
            ScheduledFuture<?> newTimer = scheduler.schedule(
                    new Runnable() {
                        @Override
                        public void run() {
                            flushScreen(roomId, 'B');
                        }
                    },
                    saveDebounceMs,
                    TimeUnit.MILLISECONDS
            );
            timersB.put(roomId, newTimer);
        }
    }

    private void flushScreen(String roomId, char screen) {
        try {
            if (screen == 'A') {
                String code = pendingCodeA.remove(roomId);
                timersA.remove(roomId);
                if (code != null) {
                    Optional<Room> roomOpt = roomRepository.findById(roomId);
                    if (roomOpt.isPresent()) {
                        Room room = roomOpt.get();
                        room.setCodeA(code);
                        room.setLastUpdated(Instant.now());
                        roomRepository.save(room);
                    }
                }
            } else {
                String code = pendingCodeB.remove(roomId);
                timersB.remove(roomId);
                if (code != null) {
                    Optional<Room> roomOpt = roomRepository.findById(roomId);
                    if (roomOpt.isPresent()) {
                        Room room = roomOpt.get();
                        room.setCodeB(code);
                        room.setLastUpdated(Instant.now());
                        roomRepository.save(room);
                    }
                }
            }
        } catch (Exception ex) {
            log.error("Auto-save failed for room {} screen {}: {}", roomId, screen, ex.getMessage());
        }
    }

    public void flushRoomNow(String roomId) {
        ScheduledFuture<?> tA = timersA.remove(roomId);
        if (tA != null) {
            tA.cancel(false);
        }
        ScheduledFuture<?> tB = timersB.remove(roomId);
        if (tB != null) {
            tB.cancel(false);
        }
        flushScreen(roomId, 'A');
        flushScreen(roomId, 'B');
    }

    // Server band hone se pehle saara pending code DB me save kar do
    @PreDestroy
    public void shutdown() {
        log.info("Flushing pending code buffers before server shutdown...");
        for (String roomId : pendingCodeA.keySet()) {
            flushScreen(roomId, 'A');
        }
        for (String roomId : pendingCodeB.keySet()) {
            flushScreen(roomId, 'B');
        }
        scheduler.shutdownNow();
    }
}
