package com.codeeditor.repository;

import com.codeeditor.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Pure Spring Data JPA methods for room chat messages
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    // Latest 50 chat messages fetch karta hai
    List<ChatMessage> findTop50ByRoomIdOrderByCreatedAtDesc(String roomId);

    // Room delete hone par uske saare chats delete karta hai
    void deleteByRoomId(String roomId);
}
