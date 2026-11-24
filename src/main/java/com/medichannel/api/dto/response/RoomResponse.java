
package com.medichannel.api.dto.response;

public record RoomResponse(
        Long id,
        String roomCode,
        String name,
        String floor,
        Boolean active
) {
}
