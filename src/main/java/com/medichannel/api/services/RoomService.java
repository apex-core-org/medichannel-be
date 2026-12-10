
package com.medichannel.api.services;

import com.medichannel.api.dto.request.room.CreateRoomRequest;
import com.medichannel.api.dto.request.room.UpdateRoomActiveRequest;
import com.medichannel.api.dto.request.room.UpdateRoomRequest;
import com.medichannel.api.dto.response.RoomResponse;
import com.medichannel.api.entities.Room;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.RoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomService {

    private final RoomRepository roomRepository;

    // Create a new room
    public RoomResponse createRoom(CreateRoomRequest request) {

        String roomCode = request.roomCode().trim();

        if (roomRepository.existsByRoomCode(roomCode)) {
            throw new ConflictException("Room code already exists");
        }

        Room room = Room.builder()
                .roomCode(roomCode)
                .name(request.name().trim())
                .floor(request.floor() == null || request.floor().isBlank()
                        ? null : request.floor().trim())
                .active(true)
                .build();

        Room savedRoom = roomRepository.save(room);

        return mapToResponse(savedRoom);
    }

    // Get all rooms
    @Transactional(readOnly = true)
    public List<RoomResponse> getAllRooms() {

        return roomRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get room by ID
    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long id) {

        Room room = findRoomById(id);

        return mapToResponse(room);
    }

    // Update an existing room
    public RoomResponse updateRoom(Long id, UpdateRoomRequest request) {

        Room room = findRoomById(id);

        String newRoomCode = request.roomCode().trim();

        roomRepository.findByRoomCode(newRoomCode)
                .filter(existingRoom -> !existingRoom.getId().equals(id))
                .ifPresent(existingRoom -> {
                    throw new ConflictException("Room code already exists");
                });

        room.setRoomCode(newRoomCode);
        room.setName(request.name().trim());
        room.setFloor(request.floor() == null || request.floor().isBlank()
                ? null : request.floor().trim());

        Room updatedRoom = roomRepository.save(room);

        return mapToResponse(updatedRoom);
    }

    // Deactivate a room (soft delete)
    public void deleteRoom(Long id) {

        Room room = findRoomById(id);

        if (!room.isActive()) {
            throw new ConflictException("Room is already inactive");
        }

        room.setActive(false);

        roomRepository.save(room);
    }

    public RoomResponse updateActive(Long id, UpdateRoomActiveRequest request) {

        Room room = findRoomById(id);
        boolean nextActive = Boolean.TRUE.equals(request.active());

        if (room.isActive() == nextActive) {
            throw new ConflictException(
                    nextActive
                            ? "Room is already active"
                            : "Room is already inactive"
            );
        }

        room.setActive(nextActive);

        return mapToResponse(roomRepository.save(room));
    }

    // Find room by ID or throw exception
    private Room findRoomById(Long id) {

        return roomRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Room not found with ID: " + id
                        ));
    }

    // Convert Room entity to response DTO
    private RoomResponse mapToResponse(Room room) {

        return new RoomResponse(
                room.getId(),
                room.getRoomCode(),
                room.getName(),
                room.getFloor(),
                room.isActive()
        );
    }
}
