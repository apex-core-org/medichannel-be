package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.channelsession.ChannelSessionResponse;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Room;
import com.medichannel.api.entities.Specialisation;
import org.springframework.stereotype.Component;

@Component
public class ChannelSessionMapper {

    public ChannelSessionResponse toResponse(ChannelSession session) {
        Doctor doctor = session.getDoctor();
        Specialisation specialisation = doctor.getSpecialisation();
        Room room = session.getRoom();
        short numbersLeft = (short) Math.max(0, session.getMaxPatients() - session.getLastNumberIssued());

        return ChannelSessionResponse.builder()
                .id(session.getId())
                .doctorId(doctor.getId())
                .doctorName(doctor.getDisplayName())
                .specialisationId(specialisation.getId())
                .specialisationName(specialisation.getName())
                .roomId(room != null ? room.getId() : null)
                .roomCode(room != null ? room.getRoomCode() : null)
                .roomName(room != null ? room.getName() : null)
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .sessionType(session.getSessionType())
                .maxPatients(session.getMaxPatients())
                .minutesPerPatient(session.getMinutesPerPatient())
                .feeLkr(session.getFeeLkr())
                .status(session.getStatus())
                .delayMinutes(session.getDelayMinutes())
                .lastNumberIssued(session.getLastNumberIssued())
                .nowServingNumber(session.getNowServingNumber())
                .numbersLeft(numbersLeft)
                .cancelReason(session.getCancelReason())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }
}
