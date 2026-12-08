package com.codeeditor.repository;

import com.codeeditor.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

// Pure Spring Data JPA interface - koi custom SQL likhne ki zarurat nahi
public interface RoomRepository extends JpaRepository<Room, String> {

    // Wo saare rooms laao jo given time se pehle update hue the
    List<Room> findByLastUpdatedBefore(Instant cutoffTime);
}
