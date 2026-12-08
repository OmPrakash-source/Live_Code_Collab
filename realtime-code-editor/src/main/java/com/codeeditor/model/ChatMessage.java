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
 * Table 3: 'chat_messages'
 * Room ke andar bheje gaye chat messages store karta hai.
 * Jab room delete hota hai, iske saare chats bhi automatically delete ho jaate hain.
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", length = 32, nullable = false)
    private String roomId;

    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Column(name = "username", length = 32, nullable = false)
    private String username;

    @Column(name = "message", length = 500, nullable = false)
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ChatMessage() {
    }

    public ChatMessage(String roomId, String userId, String username, String message) {
        this.roomId = roomId;
        this.userId = userId;
        this.username = username;
        this.message = message;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
