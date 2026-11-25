package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.consultation.ChatMessageResponse;
import com.medichannel.api.dto.response.consultation.ConsultationResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.ChatMessage;
import com.medichannel.api.entities.Consultation;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultationMapper {

    private final AesGcmService aesGcmService;

    public ConsultationResponse toResponse(Consultation consultation) {
        Appointment appointment = consultation.getAppointment();
        ChannelSession session = appointment.getSession();
        Doctor doctor = consultation.getDoctor();
        Patient patient = appointment.getPatient();

        return ConsultationResponse.builder()
                .id(consultation.getId())
                .appointmentId(appointment.getId())
                .appointmentNumber(appointment.getAppointmentNumber())
                .appointmentStatus(appointment.getStatus())
                .bookingReference(appointment.getBookingReference())
                .sessionId(session.getId())
                .sessionType(session.getSessionType())
                .sessionStatus(session.getStatus())
                .sessionDate(session.getSessionDate())
                .sessionStartTime(session.getStartTime())
                .sessionEndTime(session.getEndTime())
                .doctorId(doctor.getId())
                .doctorName(doctor.getDisplayName())
                .patientId(patient.getId())
                .patientName(decryptName(patient))
                .status(consultation.getStatus())
                .diagnosis(decryptOptional(consultation.getDiagnosisEnc()))
                .advice(decryptOptional(consultation.getAdviceEnc()))
                .prescription(decryptOptional(consultation.getPrescriptionEnc()))
                .startedAt(consultation.getStartedAt())
                .endedAt(consultation.getEndedAt())
                .build();
    }

    public ChatMessageResponse toMessageResponse(ChatMessage message) {
        return ChatMessageResponse.builder()
                .id(message.getId())
                .consultationId(message.getConsultation().getId())
                .senderUserId(message.getSender().getId())
                .content(aesGcmService.decrypt(message.getContentEnc()))
                .sentAt(message.getSentAt())
                .build();
    }

    private String decryptName(Patient patient) {
        if (patient.getUser() == null || patient.getUser().getFullNameEnc() == null) {
            return null;
        }
        try {
            return aesGcmService.decrypt(patient.getUser().getFullNameEnc());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private String decryptOptional(String enc) {
        if (enc == null || enc.isBlank()) {
            return null;
        }
        return aesGcmService.decrypt(enc);
    }
}
