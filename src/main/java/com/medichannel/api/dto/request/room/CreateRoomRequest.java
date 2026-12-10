package com.medichannel.api.dto.request.room;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoomRequest(

        @NotBlank(message = "Room code is required")
        @Size(max = 20, message = "Room code cannot exceed 20 characters")
        String roomCode,

        @NotBlank(message = "Room name is required")
        @Size(max = 100, message = "Room name cannot exceed 100 characters")
        String name,

        @Size(max = 20, message = "Floor cannot exceed 20 characters")
        String floor

) {
}
