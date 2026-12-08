package com.codeeditor.repository;

import com.codeeditor.model.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Pure Spring Data JPA methods for active user sessions
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {

    Optional<UserSession> findBySessionId(String sessionId);

    // Check karta hai ki room me kam se kam 1 user online hai ya nahi
    boolean existsByRoomId(String roomId);

    // Room me kitne users online hain count karta hai
    long countByRoomId(String roomId);

    // Room ke saare sessions delete karta hai
    void deleteByRoomId(String roomId);
}
