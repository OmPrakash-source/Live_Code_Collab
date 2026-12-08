package com.codeeditor.service;

import com.codeeditor.model.Room;
import com.codeeditor.repository.ChatMessageRepository;
import com.codeeditor.repository.RoomRepository;
import com.codeeditor.repository.UserSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Automatic Database Cleanup Job (Database load kam rakhne ke liye):
 * Har 5 minute me check karta hai aur un rooms (plus unke chats aur sessions)
 * ko delete kar deta hai jo:
 *   1) 6 ghante (FILE_EXPIRY_HOURS) se zyada purane hain, OR
 *   2) Khali hain (0 active users) aur 2 minute se zyada ho chuke hain.
 */
@Component
public class CleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(CleanupScheduler.class);

    private final RoomRepository roomRepository;
    private final UserSessionRepository userSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final long expiryHours;
    private final long emptyGraceMinutes;

    public CleanupScheduler(
            RoomRepository roomRepository,
            UserSessionRepository userSessionRepository,
            ChatMessageRepository chatMessageRepository,
            @Value("${app.file-expiry-hours:6}") long expiryHours,
            @Value("${app.empty-room-grace-minutes:2}") long emptyGraceMinutes
    ) {
        this.roomRepository = roomRepository;
        this.userSessionRepository = userSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.expiryHours = expiryHours;
        this.emptyGraceMinutes = emptyGraceMinutes;
    }

    // Server restart hone par purane orphaned sessions saaf kar do
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void clearStaleSessionsOnStartup() {
        long count = userSessionRepository.count();
        if (count > 0) {
            userSessionRepository.deleteAll();
            log.info("Cleared {} stale user sessions from previous server run", count);
        }
    }

    // Har 5 minute (300,000 ms) me auto-cleanup chalega
    @Scheduled(fixedRate = 300_000)
    @Transactional
    public void cleanupUnusedRooms() {
        Instant now = Instant.now();
        Instant maxAgeCutoff = now.minus(expiryHours, ChronoUnit.HOURS);
        Instant emptyGraceCutoff = now.minus(emptyGraceMinutes, ChronoUnit.MINUTES);

        // Simple JPA findAll() + basic for-loop (easy to read & explain!)
        List<Room> allRooms = roomRepository.findAll();
        int deletedCount = 0;

        for (Room room : allRooms) {
            String roomId = room.getRoomId();
            Instant lastUpdated = room.getLastUpdated();

            boolean isOlderThanMaxHours = lastUpdated.isBefore(maxAgeCutoff);
            boolean hasNoActiveUsers = !userSessionRepository.existsByRoomId(roomId);
            boolean isEmptyLongEnough = hasNoActiveUsers && lastUpdated.isBefore(emptyGraceCutoff);

            if (isOlderThanMaxHours || isEmptyLongEnough) {
                chatMessageRepository.deleteByRoomId(roomId);
                userSessionRepository.deleteByRoomId(roomId);
                roomRepository.delete(room);
                deletedCount++;
            }
        }

        if (deletedCount > 0) {
            log.info("Auto-cleanup deleted {} rooms (empty >{}m or older than {}h)",
                    deletedCount, emptyGraceMinutes, expiryHours);
        }
    }
}
