
package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.room.CreateRoomRequest;
import com.medichannel.api.dto.request.room.UpdateRoomActiveRequest;
import com.medichannel.api.dto.request.room.UpdateRoomRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.RoomResponse;
import com.medichannel.api.services.RoomService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    // Create a new room
    @PostMapping
    @PreAuthorize("hasAuthority('ROOM_WRITE')")
    public ResponseEntity<ApiResponse<RoomResponse>> create(
            @Valid @RequestBody CreateRoomRequest request
    ) {
        RoomResponse data = roomService.createRoom(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Room created successfully", data));
    }

    // Get all rooms
    @GetMapping
    @PreAuthorize("hasAuthority('ROOM_READ')")
    public ResponseEntity<ApiResponse<List<RoomResponse>>> getAll() {

        List<RoomResponse> data = roomService.getAllRooms();

        return ResponseEntity.ok(
                ApiResponse.ok("Rooms retrieved successfully", data)
        );
    }

    // Get room by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROOM_READ')")
    public ResponseEntity<ApiResponse<RoomResponse>> getById(
            @PathVariable Long id
    ) {
        RoomResponse data = roomService.getRoomById(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Room retrieved successfully", data)
        );
    }

    // Update an existing room
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROOM_UPDATE')")
    public ResponseEntity<ApiResponse<RoomResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoomRequest request
    ) {
        RoomResponse data = roomService.updateRoom(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok("Room updated successfully", data)
        );
    }

    // Deactivate a room
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROOM_UPDATE')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id
    ) {
        roomService.deleteRoom(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Room deactivated successfully", null)
        );
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('ROOM_UPDATE')")
    public ResponseEntity<ApiResponse<RoomResponse>> updateActive(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoomActiveRequest request
    ) {
        RoomResponse data = roomService.updateActive(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        Boolean.TRUE.equals(request.active())
                                ? "Room activated successfully"
                                : "Room deactivated successfully",
                        data
                )
        );
    }
}
