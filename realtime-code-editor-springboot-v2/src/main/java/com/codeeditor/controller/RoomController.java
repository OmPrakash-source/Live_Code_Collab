package com.codeeditor.controller;

import com.codeeditor.dto.CreateRoomRequest;
import com.codeeditor.dto.RoomResponse;
import com.codeeditor.dto.RoomStateResponse;
import com.codeeditor.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Room create aur fetch karne ke REST APIs
@RestController
@RequestMapping("/room")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping("/create")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody(required = false) CreateRoomRequest request) {
        String requestedId = null;
        String language = null;
        if (request != null) {
            requestedId = request.roomId();
            language = request.language();
        }
        RoomResponse response = roomService.createRoom(requestedId, language);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<RoomStateResponse> getRoom(
            @PathVariable String roomId,
            @RequestParam(defaultValue = "false") boolean createIfMissing,
            @RequestParam(required = false) String language
    ) {
        String cleanId = roomId.trim();
        if (cleanId.isEmpty() || cleanId.length() > 32 || !cleanId.matches("^[A-Za-z0-9_-]+$")) {
            throw new IllegalArgumentException("Invalid Room ID format");
        }
        RoomStateResponse state = roomService.getOrCreateRoomState(cleanId, language, createIfMissing);
        return ResponseEntity.ok(state);
    }
}
