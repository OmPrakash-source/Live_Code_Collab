package com.codeeditor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Table 1: 'rooms'
 * Har coding room ka language, Screen A code, Screen B code, aur lastUpdated time store karta hai.
 */
@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @Column(name = "room_id", length = 32, nullable = false, updatable = false)
    private String roomId;

    @Column(name = "language", length = 20, nullable = false)
    private String language = "javascript";

    @Column(name = "code_a", columnDefinition = "TEXT", nullable = false)
    private String codeA = "";

    @Column(name = "code_b", columnDefinition = "TEXT", nullable = false)
    private String codeB = "";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;

    public Room() {
    }

    public Room(String roomId, String language, String codeA, String codeB) {
        this.roomId = roomId;
        this.language = language;
        this.codeA = (codeA != null) ? codeA : "";
        this.codeB = (codeB != null) ? codeB : "";
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.lastUpdated = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.lastUpdated = Instant.now();
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCodeA() {
        return codeA;
    }

    public void setCodeA(String codeA) {
        this.codeA = codeA;
    }

    public String getCodeB() {
        return codeB;
    }

    public void setCodeB(String codeB) {
        this.codeB = codeB;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
