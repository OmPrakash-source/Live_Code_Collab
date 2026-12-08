package com.codeeditor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Table 2: 'user_sessions'
 * Track karta hai ki abhi kis room me kaun-kaun online hai.
 * Jab room me 0 users bachte hain, toh auto-cleanup job room ko delete kar deta hai.
 */
@Entity
@Table(name = "user_sessions")
public class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", length = 64, nullable = false, unique = true)
    private String sessionId;

    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Column(name = "username", length = 32, nullable = false)
    private String username;

    @Column(name = "room_id", length = 32, nullable = false)
    private String roomId;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    public UserSession() {
    }

    public UserSession(String sessionId, String userId, String username, String roomId) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.username = username;
        this.roomId = roomId;
    }

    @PrePersist
    protected void onCreate() {
        if (this.joinedAt == null) {
            this.joinedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }
}
